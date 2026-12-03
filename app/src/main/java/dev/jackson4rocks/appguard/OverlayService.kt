package dev.jackson4rocks.appguard

import android.app.Service
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import dev.jackson4rocks.appguard.ui.screens.LockScreenOverlay
import dev.jackson4rocks.appguard.data.AccentColor
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.ui.theme.AppGuardTheme

/** Shows the lock screen as a system overlay window (draw over other apps). */
class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: FrameLayout
    private lateinit var composeView: ComposeView

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        overlayView = FrameLayout(this)
        composeView = ComposeView(this)

        overlayView.addView(composeView)

        val params = WindowManager.LayoutParams().apply {
            type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                WindowManager.LayoutParams.TYPE_PHONE
            }
            flags = WindowManager.LayoutParams.FLAG_SECURE or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            format = PixelFormat.TRANSLUCENT
            gravity = Gravity.START or Gravity.TOP
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            windowAnimations = 0
        }

        try {
            windowManager.addView(overlayView, params)
            // Set Compose content after view is attached to window
            Handler(Looper.getMainLooper()).post {
                composeView.setContent {
                    val preferences = remember { AppPreferences(this@OverlayService) }
                    val accentColor by preferences.accentColor.collectAsState(initial = AccentColor.MINT)
                    AppGuardTheme(accentColor) {
                        Surface(modifier = Modifier.fillMaxSize()) {
                            LockScreenOverlay(
                                targetPackage = overlayTargetPackage,
                                targetLabel = overlayTargetLabel,
                                onUnlocked = { stopSelf() },
                                onGoHome = {
                                    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                        addCategory(Intent.CATEGORY_HOME)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    startActivity(homeIntent)
                                    stopSelf()
                                }
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(OVERLAY_CHANNEL) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(OVERLAY_CHANNEL, "AppGuard Lock",
                        NotificationManager.IMPORTANCE_LOW).apply {
                        description = "AppGuard is displaying a lock screen overlay."
                    }
                )
            }
            startForeground(OVERLAY_FOREGROUND_ID,
                NotificationCompat.Builder(this, OVERLAY_CHANNEL)
                    .setContentTitle("AppGuard lock active")
                    .setContentText("An app is locked — authenticate to continue.")
                    .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
                    .setOngoing(true)
                    .build())
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        try {
            windowManager.removeView(overlayView)
        } catch (_: Exception) { }
        super.onDestroy()
    }

    companion object {
        private const val OVERLAY_CHANNEL = "appguard_overlay"
        private const val OVERLAY_FOREGROUND_ID = 1002

        private var overlayTargetPackage: String = ""
        private var overlayTargetLabel: String = ""

        fun show(context: Context, pkg: String, label: String) {
            overlayTargetPackage = pkg
            overlayTargetLabel = label
            val intent = Intent(context, OverlayService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun isOverlayPermissionGranted(context: Context): Boolean {
            return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                android.provider.Settings.canDrawOverlays(context)
            } else true
        }

        fun openOverlaySettings(context: Context) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    val intent = android.content.Intent(
                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        android.net.Uri.parse("package:${context.packageName}")
                    )
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            } catch (_: Exception) { }
        }
    }
}
