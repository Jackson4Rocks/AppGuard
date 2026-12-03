package dev.jackson4rocks.appguard

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.data.AuthSession
import dev.jackson4rocks.appguard.data.Schedule
import dev.jackson4rocks.appguard.repository.AppLockPolicyRepository
import dev.jackson4rocks.appguard.repository.AuthHistoryRepository
import dev.jackson4rocks.appguard.repository.AuthSessionRepository
import dev.jackson4rocks.appguard.repository.ScheduleRepository
import dev.jackson4rocks.appguard.security.EncryptedStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

const val FOREGROUND_SERVICE_ID = 1001
const val NOTIFICATION_CHANNEL = "appguard_monitor"
const val ACTION_SCREEN_OFF = "dev.jackson4rocks.appguard.ACTION_SCREEN_OFF"

class AppLockMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val appPrefs by lazy { AppPreferences(this) }
    private val policyRepo by lazy { AppLockPolicyRepository(this, EncryptedStorage(this)) }
    private val sessionRepo by lazy { AuthSessionRepository() }
    private val historyRepo by lazy { AuthHistoryRepository(this) }
    private val scheduleRepo by lazy { ScheduleRepository(this) }

    private var lastQueryTime = 0L
    private var lastLockedPackage: String? = null
    private var lastCheckAt = 0L
    private var lastLockLaunchAt = 0L
    private var lastForegroundPackage: String? = null
    @Volatile private var screenOffAt = 0L

    private val handlerThread = HandlerThread("AppLockMonitor", android.os.Process.THREAD_PRIORITY_BACKGROUND)
    private var handler: Handler? = null

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action
            if (action == ACTION_SCREEN_OFF || action == android.content.Intent.ACTION_SCREEN_OFF) {
                scope.launch(Dispatchers.IO) {
                    screenOffAt = SystemClock.elapsedRealtime()
                    if (policyRepo.getLockOnScreenOffPolicy()) {
                        sessionRepo.clearAll()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        handlerThread.start()
        handler = Handler(handlerThread.looper)
        val receiverFlag = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            Context.RECEIVER_NOT_EXPORTED
        } else {
            0
        }
        registerReceiver(screenOffReceiver, IntentFilter(ACTION_SCREEN_OFF), receiverFlag)
        registerReceiver(screenOffReceiver, IntentFilter(android.content.Intent.ACTION_SCREEN_OFF), receiverFlag)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat()
        schedulePoll()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        try { unregisterReceiver(screenOffReceiver) } catch (_: Exception) { }
        handler?.removeCallbacks(pollRunnable)
        handlerThread.quitSafely()
        scope.cancel()
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(NOTIFICATION_CHANNEL, "AppGuard protection",
                    NotificationManager.IMPORTANCE_LOW).apply {
                    description = "AppGuard is monitoring foreground apps to enforce locks."
                }
            )
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL)
            .setContentTitle("AppGuard protection active")
            .setContentText("Monitoring apps to enforce locks.")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
        startForeground(FOREGROUND_SERVICE_ID, notification)
        handler?.removeCallbacks(pollRunnable)
        handler?.postDelayed(pollRunnable, 900)
    }

    private fun schedulePoll() {
        handler?.removeCallbacks(pollRunnable)
        handler?.postDelayed(pollRunnable, 900)
    }

    private val pollRunnable = Runnable {
        checkForeground()
        schedulePoll()
    }

    private fun checkForeground() {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return
        val now = System.currentTimeMillis()
        val startTime = if (lastQueryTime == 0L) now - 3000 else lastQueryTime
        lastQueryTime = now
        try {
            val events = usm.queryEvents(startTime, now)
            val event = UsageEvents.Event()
            var foregroundPkg: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    val nextPackage = event.packageName
                    if (nextPackage != lastForegroundPackage) {
                        lastForegroundPackage?.let {
                            sessionRepo.markLeft(it, SystemClock.elapsedRealtime())
                        }
                        lastForegroundPackage = nextPackage
                    }
                    foregroundPkg = nextPackage
                }
            }
            foregroundPkg?.let {
                sessionRepo.markEntered(it, SystemClock.elapsedRealtime())
                handleForeground(it)
            }
        } catch (_: Exception) { }
    }

    private fun handleForeground(pkg: String) {
        if (pkg == packageName) return
        if (pkg == "com.android.systemui" || pkg.endsWith(".inputmethod")) return

        val elapsedNow = SystemClock.elapsedRealtime()
        if (pkg == lastLockedPackage && elapsedNow - lastCheckAt < 300) return
        lastCheckAt = elapsedNow

        scope.launch(Dispatchers.IO) {
            if (!policyRepo.appLockEnabled.first()) return@launch
            if (policyRepo.isMasterKillSwitchEnabled()) return@launch
            if (!appPrefs.hasPin.first()) return@launch

            val nowCal = java.util.Calendar.getInstance()
            val inScheduleWindow = scheduleRepo.getEnabledSchedules().any { sched ->
                sched.packageNames.contains(pkg) && sched.isActive(nowCal)
            }
            if (inScheduleWindow) {
                enforceLock(pkg, elapsedNow)
                return@launch
            }

            val isProtected = policyRepo.isProtected(pkg)
            if (!isProtected) return@launch

            val authenticated = sessionRepo.isAuthenticated(pkg, elapsedNow, screenOffAt)
            if (authenticated) return@launch

            lastLockedPackage = pkg
            launchLock(pkg)
        }
    }

    private fun enforceLock(pkg: String, now: Long) {
        scope.launch(Dispatchers.IO) {
            if (sessionRepo.isAuthenticated(pkg, now, screenOffAt)) return@launch
            lastLockedPackage = pkg
            launchLock(pkg)
        }
    }

    private fun launchLock(pkg: String) {
        val now = SystemClock.elapsedRealtime()
        if (lastLockLaunchAt > 0L && pkg == lastLockedPackage && now - lastLockLaunchAt < 1_500L) return
        lastLockedPackage = pkg
        lastLockLaunchAt = now
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Exception) {
            pkg
        }
        // Prefer the overlay window (TYPE_APPLICATION_OVERLAY): a foreground service
        // cannot start an activity from the background on Android 14 (BAL restriction),
        // but it can add an overlay window when SYSTEM_ALERT_WINDOW is granted.
        if (OverlayService.isOverlayPermissionGranted(this)) {
            OverlayService.show(this, pkg, label)
        } else {
            LockActivity.startLockActivity(this, pkg, label)
        }
    }

    companion object {
        fun isMonitoringEnabled(context: Context): Boolean {
            return try {
                val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.packageName
                ) == android.app.AppOpsManager.MODE_ALLOWED
            } catch (_: Exception) {
                false
            }
        }

        fun openMonitorSettings(context: Context) {
            try {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            } catch (_: Exception) { }
        }

        fun startMonitoring(context: Context) {
            val intent = Intent(context, AppLockMonitorService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopMonitoring(context: Context) {
            val intent = Intent(context, AppLockMonitorService::class.java)
            context.stopService(intent)
        }
    }
}

/** AuthSession validity check is a member method on AuthSession. */
