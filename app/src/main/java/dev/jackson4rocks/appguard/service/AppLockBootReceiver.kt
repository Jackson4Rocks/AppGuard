package dev.jackson4rocks.appguard.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.jackson4rocks.appguard.AppLockMonitorService

class AppLockBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        try {
            val serviceIntent = Intent(context, AppLockMonitorService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (_: Exception) { }
    }
}

class ScreenOffReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != android.content.Intent.ACTION_SCREEN_OFF) return
        try {
            context.sendBroadcast(
                android.content.Intent("dev.jackson4rocks.appguard.ACTION_SCREEN_OFF")
                    .setPackage(context.packageName)
            )
        } catch (_: Exception) { }
    }
}
