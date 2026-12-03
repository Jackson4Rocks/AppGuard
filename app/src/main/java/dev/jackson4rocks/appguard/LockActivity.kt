package dev.jackson4rocks.appguard

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import dev.jackson4rocks.appguard.data.AccentColor
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.ui.screens.LockScreenOverlay
import dev.jackson4rocks.appguard.ui.theme.AppGuardTheme

class LockActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        enableEdgeToEdge()

        val targetPackage = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val targetLabel = intent.getStringExtra(EXTRA_LABEL)?.takeIf(String::isNotBlank) ?: targetPackage
        val requestBiometric = intent.getBooleanExtra(EXTRA_BIOMETRIC_PROMPT, false)
        val prefs = AppPreferences(this)

        setContent {
            val accentColor by prefs.accentColor.collectAsState(initial = AccentColor.MINT)
            AppGuardTheme(accentColor) {
                LockScreenOverlay(
                    targetPackage = targetPackage,
                    targetLabel = targetLabel,
                    requestBiometric = requestBiometric,
                    onUnlocked = {
                        stopService(Intent(this@LockActivity, OverlayService::class.java))
                        finish()
                    },
                    onGoHome = {
                        stopService(Intent(this@LockActivity, OverlayService::class.java))
                        startHome()
                    }
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        stopService(Intent(this, OverlayService::class.java))
        startHome()
    }

    private fun startHome() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(home)
        } finally {
            finish()
        }
    }

    companion object {
        const val EXTRA_PACKAGE = "extra_package"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_BIOMETRIC_PROMPT = "extra_biometric_prompt"

        fun startLockActivity(
            context: Context,
            pkg: String,
            label: String,
            requestBiometric: Boolean = false
        ) {
            val intent = Intent(context, LockActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_PACKAGE, pkg)
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_BIOMETRIC_PROMPT, requestBiometric)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }
}
