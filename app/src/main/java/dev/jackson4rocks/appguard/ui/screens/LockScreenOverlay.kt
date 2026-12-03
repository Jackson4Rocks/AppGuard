package dev.jackson4rocks.appguard.ui.screens

import android.content.Context
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import dev.jackson4rocks.appguard.LockActivity
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.data.BiometricSupport
import dev.jackson4rocks.appguard.data.PinStore
import dev.jackson4rocks.appguard.repository.recordSuccessfulUnlock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_ATTEMPTS = 5
private const val LOCKOUT_MS = 30_000L

@Composable
fun LockScreenOverlay(
    targetPackage: String,
    targetLabel: String,
    requestBiometric: Boolean = false,
    onUnlocked: () -> Unit,
    onGoHome: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    val prefs = remember(context) { AppPreferences(context) }

    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var attempts by remember { mutableIntStateOf(0) }
    var lockoutUntil by remember { mutableStateOf(0L) }
    var now by remember { mutableStateOf(SystemClock.elapsedRealtime()) }
    val biometricEnabled by prefs.biometricEnabled.collectAsState(initial = false)
    val biometricAvailable = remember(context) { BiometricSupport.isAvailable(context) }
    val canUseBiometric = biometricEnabled && biometricAvailable
    var showPinEntry by remember(canUseBiometric) { mutableStateOf(!canUseBiometric) }
    val resolvedLabel = targetLabel.ifBlank { targetPackage }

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

    fun recordUnlock(method: String) {
        scope.launch {
            recordSuccessfulUnlock(context, targetPackage, method)
            onUnlocked()
        }
    }

    LaunchedEffect(requestBiometric, canUseBiometric) {
        if (requestBiometric && canUseBiometric && context is FragmentActivity) {
            BiometricSupport.showPrompt(
                activity = context,
                title = "Unlock with AppGuard",
                subtitle = "Use fingerprint or face",
                onSuccess = { recordUnlock("Biometric") },
                onError = { error = it }
            )
        }
    }

    fun submit() {
        if (!canSubmit) return
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                PinStore.verify(pin, prefs.getPinHash(), prefs.getPinSalt())
            }
            if (ok) {
                if (vibrator.hasVibrator()) {
                    vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
                }
                recordUnlock("PIN")
            } else {
                attempts += 1
                pin = ""
                if (vibrator.hasVibrator()) {
                    vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
                }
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
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(104.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Security, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(58.dp))
            Icon(Icons.Filled.Lock, contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("AppGuard", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text("This app is locked", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(5.dp))
        Text(
            "Authenticate to continue · $resolvedLabel",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (canUseBiometric) {
            Spacer(Modifier.height(26.dp))
            FilledTonalButton(
                onClick = {
                    if (context is FragmentActivity) {
                        BiometricSupport.showPrompt(
                            activity = context,
                            title = "Unlock with AppGuard",
                            subtitle = "Use fingerprint or face",
                            onSuccess = { recordUnlock("Biometric") },
                            onError = { error = it }
                        )
                    } else {
                        LockActivity.startLockActivity(
                            context,
                            targetPackage,
                            resolvedLabel,
                            requestBiometric = true
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(21.dp))
                Text("  Use fingerprint / face")
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(modifier = Modifier.weight(1f))
            Text("  or  ", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))

        if (!showPinEntry) {
            OutlinedButton(
                onClick = { showPinEntry = true },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  Enter PIN")
            }
        } else {
            PinDots(pin = pin, maxLength = PinStore.MAX_PIN_LENGTH)
            Spacer(Modifier.height(12.dp))
            Text(
                text = when {
                    lockedOut -> "Locked out — try again in $secondsLeft s"
                    error != null -> error!!
                    else -> "Enter your AppGuard PIN"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (lockedOut || error != null) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.height(20.dp)
            )
            PinPad(
                enabled = !lockedOut,
                onDigit = { digit ->
                    if (pin.length < PinStore.MAX_PIN_LENGTH) {
                        error = null
                        pin += digit
                    }
                },
                onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) }
            )
            Spacer(Modifier.height(10.dp))
            Button(onClick = { submit() }, enabled = canSubmit, modifier = Modifier.fillMaxWidth()) {
                Text("Unlock")
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedButton(onClick = onGoHome, modifier = Modifier.fillMaxWidth()) {
            Text("Go to home screen")
        }
    }
}
