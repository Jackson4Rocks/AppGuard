package dev.jackson4rocks.appguard.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.data.BiometricSupport
import dev.jackson4rocks.appguard.data.LockTiming
import dev.jackson4rocks.appguard.data.PinStore
import kotlinx.coroutines.launch

private fun LockTiming.shortLabel() = when (this) {
    LockTiming.IMMEDIATE -> "Now"
    LockTiming.FIVE_SECONDS -> "5s"
    LockTiming.THIRTY_SECONDS -> "30s"
    LockTiming.ONE_MINUTE -> "1m"
    LockTiming.FIVE_MINUTES -> "5m"
    LockTiming.FIFTEEN_MINUTES -> "15m"
    LockTiming.THIRTY_MINUTES -> "30m"
    LockTiming.SCREEN_OFF -> "Screen off"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    onOpenUsageAccessSettings: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val biometricEnabled by prefs.biometricEnabled.collectAsState(initial = false)
    val timing by prefs.lockTiming.collectAsState(initial = LockTiming.IMMEDIATE)
    val lockOnOff by prefs.lockOnScreenOff.collectAsState(initial = true)
    val biometricAvailable = remember { BiometricSupport.isAvailable(context) }

    var newPin by remember { mutableStateOf("") }
    var pinMessage by remember { mutableStateOf<String?>(null) }
    var pinIsError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "App locking works locally via Usage access. No network permission, no data leaves your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        // App lock & privacy section.
        Text("App lock & privacy", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary)
        ListItem(
            headlineContent = { Text("Biometric unlock") },
            supportingContent = {
                Text(if (biometricAvailable) "Use fingerprint / face to unlock" else "Not available on this device")
            },
            leadingContent = { Icon(Icons.Filled.Fingerprint, contentDescription = null) },
            trailingContent = {
                Switch(
                    checked = biometricEnabled && biometricAvailable,
                    enabled = biometricAvailable,
                    onCheckedChange = { scope.launch { prefs.setBiometricEnabled(it) } }
                )
            },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        )
        ListItem(
            headlineContent = { Text("Lock when screen turns off") },
            supportingContent = { Text("Protected apps lock again when the screen goes off") },
            leadingContent = { Icon(Icons.Filled.Lock, contentDescription = null) },
            trailingContent = {
                Switch(
                    checked = lockOnOff,
                    onCheckedChange = { scope.launch { prefs.setLockOnScreenOff(it) } }
                )
            },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        )
        ListItem(
            headlineContent = { Text("Lock timing") },
            supportingContent = { Text("How long an unlocked app stays usable") },
            leadingContent = { Icon(Icons.Filled.Timer, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            LockTiming.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = timing == option,
                    onClick = { scope.launch { prefs.setLockTiming(option) } },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = LockTiming.entries.size)
                ) { Text(option.shortLabel()) }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Change PIN section.
        Text("Change PIN", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary)
        TextField(
            value = newPin,
            onValueChange = {
                newPin = it.filter(Char::isDigit).take(PinStore.MAX_PIN_LENGTH); pinMessage = null
            },
            label = { Text("New PIN (at least 4 digits)") },
            leadingIcon = { Icon(Icons.Filled.Pin, contentDescription = null) },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        )
        if (pinMessage != null) {
            Text(
                pinMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = if (pinIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
        Button(
            onClick = {
                if (!PinStore.isValidFormat(newPin)) {
                    pinMessage = "PIN must be at least 4 digits."; pinIsError = true; return@Button
                }
                scope.launch {
                    val salt = PinStore.generateSalt()
                    prefs.setPin(PinStore.hash(newPin, salt), salt)
                    newPin = ""; pinMessage = "PIN updated."; pinIsError = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save new PIN") }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // System section.
        Text("System", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary)
        OutlinedButton(onClick = onOpenUsageAccessSettings, modifier = Modifier.fillMaxWidth()) {
            Text("Manage Usage access")
            Spacer(Modifier.padding(horizontal = 4.dp))
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
        }
        OutlinedButton(
            onClick = {
                try {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    })
                } catch (_: Exception) { }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("App info"); Spacer(Modifier.padding(horizontal = 4.dp)); Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) }
        OutlinedButton(
            onClick = {
                try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Jackson4Rocks"))) }
                catch (_: Exception) { }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("View GitHub profile"); Spacer(Modifier.padding(horizontal = 4.dp)); Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) }

        Spacer(Modifier.height(16.dp))
        Text(
            "AppGuard 2.0.0 — protect your apps locally.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
