package dev.jackson4rocks.appguard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.repository.AppLockPolicyRepository
import dev.jackson4rocks.appguard.security.EncryptedStorage
import kotlinx.coroutines.launch

@Composable
fun AppLockDashboardScreen(
    prefs: AppPreferences,
    policyRepo: AppLockPolicyRepository,
    encryptedStorage: EncryptedStorage,
    onOpenApps: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appLockEnabled by policyRepo.appLockEnabled.collectAsState(initial = false)
    val protectedPackages by policyRepo.protectedPackages.collectAsState(initial = emptySet())
    val protectedCount = protectedPackages.size
    val monitoringEnabled = remember { mutableStateOf(dev.jackson4rocks.appguard.AppLockMonitorService.isMonitoringEnabled(context)) }
    val killSwitch by policyRepo.masterKillSwitch.collectAsState(initial = false)

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("App Lock", style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Protect installed apps behind PIN or biometric authentication.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = if (appLockEnabled) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        if (appLockEnabled) "APP LOCK ACTIVE" else "App Lock is off",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (appLockEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        when {
                            killSwitch -> "Master kill switch is on — all locking paused."
                            !monitoringEnabled.value -> "Usage access not granted — enforcement inactive."
                            protectedCount == 0 -> "No apps protected yet."
                            else -> "$protectedCount protected app${if (protectedCount != 1) "s" else ""}."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (appLockEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.fillMaxWidth())
                Switch(
                    checked = appLockEnabled && !killSwitch && monitoringEnabled.value && protectedCount > 0,
                    enabled = !killSwitch && monitoringEnabled.value && protectedCount > 0,
                    onCheckedChange = { enabled ->
                        scope.launch { policyRepo.setAppLockEnabled(enabled) }
                    }
                )
            }
        }

        if (!monitoringEnabled.value) {
            androidx.compose.material3.Button(
                onClick = { dev.jackson4rocks.appguard.AppLockMonitorService.openMonitorSettings(context) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Grant Usage access")
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Protected", protectedCount.toString())
            StatCard("Status", if (monitoringEnabled.value) "Active" else "Inactive")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("Protected apps", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary)
        LazyColumn(
            modifier = Modifier.fillMaxSize().height(200.dp),
        ) {
            items(protectedPackages.toList(), key = { it }) { pkg ->
                ListItem(
                    headlineContent = { Text(pkg, maxLines = 1) },
                    leadingContent = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        androidx.compose.material3.Button(
            onClick = onOpenApps,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Manage protected apps")
        }
    }
}

@Composable
private fun StatCard(label: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
