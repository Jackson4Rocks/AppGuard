package dev.jackson4rocks.appguard

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Security
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.data.AccentColor
import dev.jackson4rocks.appguard.repository.AppLockPolicyRepository
import dev.jackson4rocks.appguard.security.EncryptedStorage
import dev.jackson4rocks.appguard.ui.screens.AppsScreen
import dev.jackson4rocks.appguard.ui.screens.HomeScreen
import dev.jackson4rocks.appguard.ui.screens.MoreScreen
import dev.jackson4rocks.appguard.ui.screens.SecurityScreen
import dev.jackson4rocks.appguard.ui.screens.SetupScreen
import dev.jackson4rocks.appguard.ui.theme.AppGuardTheme

private enum class Tab(val label: String) {
    HOME("Home"), APPS("Apps"), SECURITY("Security"), MORE("More")
}

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = AppPreferences(this)
        val encryptedStorage = EncryptedStorage(this)
        val policyRepo = AppLockPolicyRepository(this, encryptedStorage)

        setContent {
            AppGuardRoot(
                prefs = prefs,
                encryptedStorage = encryptedStorage,
                policyRepo = policyRepo
            )
        }
    }

    private fun openUsageAccessSettings() {
        AppLockMonitorService.openMonitorSettings(this)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun AppGuardRoot(
        prefs: AppPreferences,
        encryptedStorage: EncryptedStorage,
        policyRepo: AppLockPolicyRepository
    ) {
        val accentColor by prefs.accentColor.collectAsState(initial = AccentColor.MINT)
        AppGuardTheme(accentColor) {
        val hasPin by prefs.hasPin.collectAsState(initial = null)
        val protectedPackages by policyRepo.protectedPackages.collectAsState(initial = emptySet())
        val protectedCount = protectedPackages.size
        val appLockEnabled by policyRepo.appLockEnabled.collectAsState(initial = true)
        var selectedTab by remember { mutableIntStateOf(0) }
        var monitoringEnabled by remember { mutableStateOf(AppLockMonitorService.isMonitoringEnabled(this@MainActivity)) }
        var overlayEnabled by remember { mutableStateOf(OverlayService.isOverlayPermissionGranted(this@MainActivity)) }

        LifecycleResumeEffect(Lifecycle.State.RESUMED) {
            monitoringEnabled = AppLockMonitorService.isMonitoringEnabled(this@MainActivity)
            overlayEnabled = OverlayService.isOverlayPermissionGranted(this@MainActivity)
            onPauseOrDispose { }
        }

        LaunchedEffect(appLockEnabled, monitoringEnabled, overlayEnabled, hasPin, protectedCount) {
            val shouldRun = appLockEnabled && monitoringEnabled && overlayEnabled &&
                hasPin == true && protectedCount > 0
            if (shouldRun) {
                AppLockMonitorService.startMonitoring(this@MainActivity)
            } else {
                AppLockMonitorService.stopMonitoring(this@MainActivity)
            }
        }

        when (hasPin) {
            null -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) { Text("Loading…") }
            }
            false -> SetupScreen(prefs = prefs, onDone = { })
            true -> {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.surface,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Tab.entries.forEachIndexed { index, tab ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = {
                                        Icon(
                                            when (tab) {
                                                Tab.HOME -> Icons.Filled.Home
                                                Tab.APPS -> Icons.Filled.Apps
                                                Tab.SECURITY -> Icons.Filled.Security
                                                Tab.MORE -> Icons.Filled.MoreHoriz
                                            },
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                ) { padding ->
                    Column(modifier = Modifier.padding(padding)) {
                        when (Tab.entries[selectedTab]) {
                            Tab.HOME -> HomeScreen(
                                prefs = prefs,
                                policyRepo = policyRepo,
                                monitoringEnabled = monitoringEnabled,
                                overlayEnabled = overlayEnabled,
                                appLockEnabled = appLockEnabled,
                                onOpenApps = { selectedTab = Tab.APPS.ordinal },
                                onOpenUsageAccessSettings = { openUsageAccessSettings() },
                                onOpenOverlaySettings = { OverlayService.openOverlaySettings(this@MainActivity) },
                                onOpenSecurity = { selectedTab = Tab.SECURITY.ordinal },
                                onOpenMore = { selectedTab = Tab.MORE.ordinal }
                            )
                            Tab.APPS -> AppsScreen(prefs = prefs)
                            Tab.SECURITY -> SecurityScreen(
                                prefs = prefs,
                                onOpenUsageAccessSettings = { openUsageAccessSettings() },
                                monitoringEnabled = monitoringEnabled,
                                overlayEnabled = overlayEnabled,
                                onOpenOverlaySettings = { OverlayService.openOverlaySettings(this@MainActivity) }
                            )
                            Tab.MORE -> MoreScreen(
                                prefs = prefs,
                                policyRepo = policyRepo,
                                encryptedStorage = encryptedStorage
                            )
                        }
                    }
                }
            }
        }
        }
    }

    private fun isMonitoringEnabled(): Boolean = AppLockMonitorService.isMonitoringEnabled(this)
}
