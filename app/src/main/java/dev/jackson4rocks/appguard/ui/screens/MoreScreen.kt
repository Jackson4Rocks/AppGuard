package dev.jackson4rocks.appguard.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.jackson4rocks.appguard.data.AccentColor
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.data.LockTiming
import dev.jackson4rocks.appguard.repository.AppLockPolicyRepository
import dev.jackson4rocks.appguard.security.EncryptedStorage
import kotlinx.coroutines.launch

@Composable
fun MoreScreen(
    prefs: AppPreferences,
    policyRepo: AppLockPolicyRepository,
    encryptedStorage: EncryptedStorage
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lockTiming by prefs.lockTiming.collectAsState(initial = LockTiming.IMMEDIATE)
    val lockOnScreenOff by prefs.lockOnScreenOff.collectAsState(initial = true)
    val accentColor by prefs.accentColor.collectAsState(initial = AccentColor.MINT)
    val appLockEnabled by policyRepo.appLockEnabled.collectAsState(initial = true)
    var showTimingDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("More", style = MaterialTheme.typography.headlineSmall)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AccountCircle, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(58.dp))
                    Spacer(Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Leon Sony", style = MaterialTheme.typography.titleLarge)
                        Text("Android & Linux Developer", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Jackson4Rocks", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                TextButton(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/Jackson4Rocks")))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View on GitHub")
                    Spacer(Modifier.size(6.dp))
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        Text("App Settings", style = MaterialTheme.typography.titleMedium)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                SettingRow(
                    icon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
                    title = "Lock Timing",
                    subtitle = "Choose when protected apps relock",
                    trailing = lockTiming.label,
                    onClick = { showTimingDialog = true }
                )
                SettingRow(
                    icon = { Icon(Icons.Filled.PauseCircle, contentDescription = null) },
                    title = "Pause Protection",
                    subtitle = "Temporarily stop locking apps",
                    checked = !appLockEnabled,
                    onCheckedChange = { paused ->
                        scope.launch { policyRepo.setAppLockEnabled(!paused) }
                    }
                )
                SettingRow(
                    icon = { Icon(Icons.Filled.Security, contentDescription = null) },
                    title = "Lock on Screen Off",
                    subtitle = "Re-lock apps when the screen turns off",
                    checked = lockOnScreenOff,
                    onCheckedChange = { enabled ->
                        scope.launch { prefs.setLockOnScreenOff(enabled) }
                    }
                )
            }
        }

        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Accent Color", style = MaterialTheme.typography.bodyLarge)
                Text("Choose your preferred accent color",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AccentColor.entries.forEach { color ->
                        val selected = accentColor == color
                        BoxAccent(
                            color = color,
                            selected = selected,
                            onClick = { scope.launch { prefs.setAccentColor(color) } }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(accentColor.label, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().clickable { showAboutDialog = true },
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Security, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("About AppGuard", style = MaterialTheme.typography.titleSmall)
                    Text("Version 2.0.0 · Secure. Simple. Yours.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("›", style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showTimingDialog) {
        AlertDialog(
            onDismissRequest = { showTimingDialog = false },
            title = { Text("Lock Timing") },
            text = {
                Column {
                    Text("Choose when to lock protected apps after leaving them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    LockTiming.entries.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                scope.launch { prefs.setLockTiming(option) }
                                showTimingDialog = false
                            }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = lockTiming == option,
                                onClick = {
                                    scope.launch { prefs.setLockTiming(option) }
                                    showTimingDialog = false
                                }
                            )
                            Text(option.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimingDialog = false }) { Text("Done") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = { Icon(Icons.Filled.Security, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary) },
            title = { Text("AppGuard") },
            text = { Text("A simple, powerful and secure app locker for Android.\n\nVersion 2.0.0") },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun SettingRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    trailing: String? = null,
    checked: Boolean? = null,
    onClick: () -> Unit = {},
    onCheckedChange: (Boolean) -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(if (checked == null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            IconContent(icon)
        }
        Spacer(Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when {
            checked != null -> Switch(checked = checked, onCheckedChange = onCheckedChange)
            trailing != null -> Text("$trailing  ›", color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun IconContent(content: @Composable () -> Unit) {
    content()
}

@Composable
private fun BoxAccent(color: AccentColor, selected: Boolean, onClick: () -> Unit) {
    val accent = Color(color.argb)
    Box(
        modifier = Modifier.size(30.dp)
            .clip(CircleShape)
            .background(accent)
            .then(
                if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.onPrimary))
        }
    }
}
