package dev.jackson4rocks.appguard.ui.screens

import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.fragment.app.FragmentActivity
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.data.BiometricSupport
import dev.jackson4rocks.appguard.data.PinStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MAX_ATTEMPTS = 5
private const val LOCKOUT_MS = 30_000L

@Composable
fun LockScreen(
    prefs: AppPreferences,
    targetPackage: String,
    targetLabel: String,
    onUnlocked: () -> Unit,
    onGoHome: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var attempts by remember { mutableIntStateOf(0) }
    var lockoutUntil by remember { mutableStateOf(0L) }
    var now by remember { mutableStateOf(SystemClock.elapsedRealtime()) }
    val biometricEnabled by prefs.biometricEnabled.collectAsState(initial = false)
    val biometricAvailable = remember { BiometricSupport.isAvailable(context) }

    // Load the target app's icon and label.
    var appIcon by remember { mutableStateOf<Drawable?>(null) }
    val resolvedLabel = if (targetLabel.isNotBlank()) targetLabel else targetPackage

    LaunchedEffect(targetPackage) {
        val icon = try {
            context.packageManager.getApplicationIcon(targetPackage)
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
        appIcon = icon
    }

    LaunchedEffect(lockoutUntil) {
        while (lockoutUntil > 0) {
            now = SystemClock.elapsedRealtime()
            if (now >= lockoutUntil) {
                lockoutUntil = 0
                attempts = 0
                error = null
            } else delay(500)
        }
    }

    val lockedOut = lockoutUntil > now
    val secondsLeft = if (lockedOut) ((lockoutUntil - now) / 1000).toInt() + 1 else 0
    val canSubmit = pin.length >= PinStore.MIN_PIN_LENGTH && !lockedOut

    fun submit() {
        if (!canSubmit) return
        scope.launch {
            val ok = PinStore.verify(pin, prefs.getPinHash(), prefs.getPinSalt())
            if (ok) {
                onUnlocked()
            } else {
                attempts += 1
                pin = ""
                error = if (attempts >= MAX_ATTEMPTS) {
                    lockoutUntil = SystemClock.elapsedRealtime() + LOCKOUT_MS
                    "Too many attempts. Try again in 30 seconds."
                } else {
                    "Incorrect PIN. ${MAX_ATTEMPTS - attempts} attempts left."
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // App icon + name card.
        Box(
            modifier = Modifier.size(112.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            val iconDrawable = appIcon
            if (iconDrawable != null) {
                val bitmap = iconDrawable.toBitmap()
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp)
                )
            } else {
                Icon(
                    Icons.Filled.Lock, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(56.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(resolvedLabel, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(targetPackage, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Text("Unlock with AppGuard", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "Enter your AppGuard PIN to continue",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        PinDots(pin = pin, maxLength = 8)
        Spacer(Modifier.height(12.dp))
        Text(
            text = when {
                lockedOut -> "Locked out — try again in $secondsLeft s"
                error != null -> error!!
                else -> " "
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier.height(20.dp)
        )
        Spacer(Modifier.height(8.dp))
        PinPad(
            enabled = !lockedOut,
            onDigit = { digit -> if (pin.length < PinStore.MAX_PIN_LENGTH) { error = null; pin += digit } },
            onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) }
        )
        Spacer(Modifier.height(12.dp))
        Button(onClick = { submit() }, enabled = canSubmit, modifier = Modifier.fillMaxWidth()) {
            Text("Unlock")
        }
        Spacer(Modifier.height(8.dp))
        if (biometricEnabled && biometricAvailable && activity != null && !lockedOut) {
            FilledTonalButton(onClick = {
                BiometricSupport.showPrompt(
                    activity = activity,
                    title = "Unlock with AppGuard",
                    subtitle = "Use fingerprint / face",
                    onSuccess = onUnlocked,
                    onError = { error = it }
                )
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                Text("  Use biometrics", modifier = Modifier.padding(start = 4.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = onGoHome, modifier = Modifier.fillMaxWidth()) {
            Text("Go to home screen")
        }
    }
}
