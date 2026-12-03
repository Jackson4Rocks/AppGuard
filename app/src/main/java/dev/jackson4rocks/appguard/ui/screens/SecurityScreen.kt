package dev.jackson4rocks.appguard.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.data.BiometricSupport
import dev.jackson4rocks.appguard.data.PinStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SecurityScreen(
    prefs: AppPreferences,
    onOpenUsageAccessSettings: () -> Unit,
    monitoringEnabled: Boolean,
    overlayEnabled: Boolean,
    onOpenOverlaySettings: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val biometricEnabled by prefs.biometricEnabled.collectAsState(initial = false)
    val hasPin by prefs.hasPin.collectAsState(initial = false)
    val context = androidx.compose.ui.platform.LocalContext.current
    val biometricAvailable = remember(context) { BiometricSupport.isAvailable(context) }
    var showPinDialog by remember { mutableStateOf(false) }
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Security", style = MaterialTheme.typography.headlineSmall)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SecurityIcon(Icons.Filled.Fingerprint)
                Spacer(Modifier.size(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Biometric Unlock", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (biometricAvailable) "Use your fingerprint or face to unlock protected apps."
                        else "Biometrics are not available on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = biometricEnabled && biometricAvailable,
                    enabled = biometricAvailable,
                    onCheckedChange = { enabled -> scope.launch { prefs.setBiometricEnabled(enabled) } }
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            TextButton(
                onClick = { showPinDialog = true },
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            ) {
                SecurityIcon(Icons.Filled.Pin)
                Spacer(Modifier.size(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("PIN", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (hasPin) "Set or change your PIN."
                        else "Set a PIN to protect your apps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("›", style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text("Locking permissions", style = MaterialTheme.typography.titleMedium)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PermissionRow(
                    title = "Usage access",
                    detail = "Detect when a protected app is opened.",
                    enabled = monitoringEnabled,
                    buttonText = if (monitoringEnabled) null else "Grant access",
                    onClick = onOpenUsageAccessSettings
                )
                PermissionRow(
                    title = "Display over other apps",
                    detail = "Show the lock screen above protected apps.",
                    enabled = overlayEnabled,
                    buttonText = if (overlayEnabled) null else "Allow",
                    onClick = onOpenOverlaySettings
                )
                if (monitoringEnabled && overlayEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("App protection is ready to run.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.size(12.dp))
                Column {
                    Text("Security tips", style = MaterialTheme.typography.titleSmall)
                    Text("Use a PIN you do not share, and keep Android lock-screen security enabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = {
                showPinDialog = false
                currentPin = ""; newPin = ""; confirmPin = ""; pinError = null
            },
            title = { Text("Change PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasPin) {
                        PinField("Current PIN", currentPin) {
                            currentPin = it; pinError = null
                        }
                    }
                    PinField("New PIN", newPin) {
                        newPin = it; pinError = null
                    }
                    PinField("Confirm new PIN", confirmPin) {
                        confirmPin = it; pinError = null
                    }
                    pinError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val existingValid = !hasPin || withContext(Dispatchers.IO) {
                            PinStore.verify(currentPin, prefs.getPinHash(), prefs.getPinSalt())
                        }
                        when {
                            !existingValid -> pinError = "Current PIN is incorrect."
                            !PinStore.isValidFormat(newPin) -> pinError = "PIN must be 4–12 digits."
                            newPin != confirmPin -> pinError = "PINs do not match."
                            else -> {
                                withContext(Dispatchers.IO) {
                                    val salt = PinStore.generateSalt()
                                    prefs.setPin(PinStore.hash(newPin, salt), salt)
                                }
                                showPinDialog = false
                                currentPin = ""; newPin = ""; confirmPin = ""; pinError = null
                            }
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPinDialog = false
                    currentPin = ""; newPin = ""; confirmPin = ""; pinError = null
                }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SecurityIcon(icon: ImageVector) {
    Box(
        modifier = Modifier.size(44.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun PermissionRow(
    title: String,
    detail: String,
    enabled: Boolean,
    buttonText: String?,
    onClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (enabled) "Active" else "Not granted",
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        }
        if (buttonText != null) {
            OutlinedButton(onClick = onClick) { Text(buttonText) }
        }
    }
}

@Composable
private fun PinField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(PinStore.MAX_PIN_LENGTH)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth()
    )
}
