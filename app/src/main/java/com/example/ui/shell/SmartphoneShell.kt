package com.example.ui.shell

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.ErrorMonitor
import com.example.core.LogSeverity
import com.example.core.RegionFormatter
import com.example.data.UserDeviceProfile
import com.example.ui.apps.IncomingInstallDialog
import com.example.ui.apps.StandaloneVirtualAppRunner
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun SmartphoneShell(
    viewModel: ProEduViewModel,
    onSignOut: () -> Unit,
    appContentRenderer: @Composable (VirtualApp) -> Unit
) {
    val context = LocalContext.current
    val shellState by viewModel.shell.collectAsStateWithLifecycle()
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val notesUi by viewModel.notesState.collectAsStateWithLifecycle()
    val eventsUi by viewModel.eventsState.collectAsStateWithLifecycle()
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val publicIpInfo by viewModel.publicIpInfo.collectAsStateWithLifecycle()
    val virtualRootEnabled by viewModel.virtualRootEnabled.collectAsStateWithLifecycle()
    val pendingIncomingInstall by viewModel.pendingIncomingInstall.collectAsStateWithLifecycle()
    val logs by ErrorMonitor.logs.collectAsStateWithLifecycle()
    val bannerError by ErrorMonitor.lastBannerError.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data ?: UserDeviceProfile()
    val notes = (notesUi as? UiState.Success)?.data.orEmpty()
    val events = (eventsUi as? UiState.Success)?.data.orEmpty()
    val pinnedWebApps = (bookmarksUi as? UiState.Success)?.data.orEmpty().filter { it.pinnedToHome }
    val errorCount = remember(logs) { logs.count { it.severity == LogSeverity.ERROR } }

    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(shellState.actionFeedback) {
        val msg = shellState.actionFeedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val (pct, charging) = readBatteryInfo(context)
            batteryPct = pct
            isCharging = charging
            delay(1000L)
        }
    }

    // Integrate Android system back gesture/button cleanly with the virtual smartphone OS
    BackHandler(enabled = shellState.activeApp != null || shellState.activeRunningWebApp != null || shellState.appDrawerOpen || shellState.recentsOpen || shellState.quickSettingsOpen || shellState.googleFolderOpen) {
        viewModel.handleSystemBack()
    }

    val wallpaperRes = when (profile.wallpaperId) {
        "sydney" -> R.drawable.img_wallpaper_sydney_1795664072408
        "obsidian" -> R.drawable.img_wallpaper_obsidian_1795664079349
        else -> R.drawable.img_wallpaper_aurora_1795664082751
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04070E))
    ) {
        val useHardwareFrame = profile.frameMode || maxWidth >= 600.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (useHardwareFrame) {
                        Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            val phoneModifier = if (useHardwareFrame) {
                Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(36.dp))
                    .border(3.dp, Color(0xFF334155), RoundedCornerShape(36.dp))
            } else {
                Modifier.fillMaxSize()
            }

            Box(modifier = phoneModifier) {
                // Wallpaper Layer
                Image(
                    painter = painterResource(id = wallpaperRes),
                    contentDescription = "Wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x55040812), Color(0x33040812), Color(0x88040812))
                            )
                        )
                )

                // Main Virtual Device Vertical Layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (!useHardwareFrame) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
                ) {
                    // 1. Dynamic Virtual Status Bar (tap to pull down Quick Settings)
                    VirtualStatusBar(
                        nowMs = nowMs,
                        profile = profile,
                        batteryPct = batteryPct,
                        isCharging = isCharging,
                        wifiEnabled = shellState.wifiSimulatedToggle && !shellState.airplaneModeToggle,
                        virtualRootEnabled = virtualRootEnabled,
                        errorCount = errorCount,
                        onPullShade = { viewModel.setQuickSettingsOpen(!shellState.quickSettingsOpen) }
                    )

                    // Global non-hiding error banner if critical error occurs
                    if (bannerError != null) {
                        Surface(
                            color = Color(0xDD991B1B),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.launchApp(VirtualApp.DEBUG_CONSOLE) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${bannerError?.component}: ${bannerError?.message}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                                TextButton(onClick = { ErrorMonitor.dismissBannerError() }) {
                                    Text("Dismiss", color = Color.White)
                                }
                            }
                        }
                    }

                    // 2. Display Area (Home Screen OR Active Virtual Application)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        val active = shellState.activeApp
                        val runningWebApp = shellState.activeRunningWebApp
                        when {
                            runningWebApp != null -> {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.background
                                ) {
                                    StandaloneVirtualAppRunner(
                                        app = runningWebApp,
                                        onClose = { viewModel.goHome() },
                                        onSaveVideo = { title, url -> viewModel.saveWebVideoLink(title, url) }
                                    )
                                }
                            }
                            active == null -> {
                                VirtualHomeScreen(
                                    nowMs = nowMs,
                                    profile = profile,
                                    publicIpInfo = publicIpInfo,
                                    homePage1Apps = shellState.homePageAppsOrder,
                                    pinnedWebApps = pinnedWebApps,
                                    notes = notes,
                                    events = events,
                                    errorCount = errorCount,
                                    onLaunchApp = viewModel::launchApp,
                                    onInspectApp = viewModel::inspectApp,
                                    onOpenDrawer = { viewModel.setAppDrawerOpen(true) },
                                    onOpenGoogleFolder = { viewModel.setGoogleFolderOpen(true) },
                                    onRunInstalledWebApp = viewModel::launchInstalledWebApp,
                                    onReorderHomeApp = viewModel::reorderHomeApp
                                )
                            }
                            else -> {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.background
                                ) {
                                    appContentRenderer(active)
                                }
                            }
                        }

                        // App Drawer Overlay
                        androidx.compose.animation.AnimatedVisibility(
                            visible = shellState.appDrawerOpen,
                            enter = slideInVertically { it / 2 } + fadeIn(),
                            exit = slideOutVertically { it / 2 } + fadeOut()
                        ) {
                            AppDrawerOverlay(
                                installedWebApps = pinnedWebApps,
                                onLaunchApp = viewModel::launchApp,
                                onRunInstalledWebApp = viewModel::launchInstalledWebApp,
                                onInspectApp = viewModel::inspectApp,
                                onClose = { viewModel.setAppDrawerOpen(false) }
                            )
                        }

                        // Recent Apps Switcher Overlay
                        androidx.compose.animation.AnimatedVisibility(
                            visible = shellState.recentsOpen,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            RecentAppsOverlay(
                                recentApps = shellState.recentApps,
                                activeApp = shellState.activeApp,
                                onSelectApp = viewModel::launchApp,
                                onCloseApp = viewModel::closeRecentApp,
                                onClearAll = viewModel::closeAllRecents,
                                onDismiss = { viewModel.toggleRecents() }
                            )
                        }

                        // Quick Settings Notification Shade Overlay
                        androidx.compose.animation.AnimatedVisibility(
                            visible = shellState.quickSettingsOpen,
                            enter = slideInVertically { -it } + fadeIn(),
                            exit = slideOutVertically { -it } + fadeOut()
                        ) {
                            QuickSettingsShade(
                                profile = profile,
                                shell = shellState,
                                publicIp = publicIpInfo.ipAddress,
                                publicCountry = publicIpInfo.country,
                                onToggleWifi = { viewModel.setQuickToggles(wifi = !shellState.wifiSimulatedToggle) },
                                onToggleBluetooth = { viewModel.setQuickToggles(bluetooth = !shellState.bluetoothSimulatedToggle) },
                                onToggleAirplane = { viewModel.setQuickToggles(airplane = !shellState.airplaneModeToggle) },
                                onToggleDarkMode = { viewModel.updateProfileSetting("darkMode", !profile.darkMode) },
                                onToggleFrameMode = { viewModel.updateProfileSetting("frameMode", !profile.frameMode) },
                                onBrightnessChange = { viewModel.setQuickToggles(brightness = it) },
                                onOpenSettings = { viewModel.launchApp(VirtualApp.SETTINGS) },
                                onOpenDiagnostics = { viewModel.launchApp(VirtualApp.DIAGNOSTICS) },
                                onClose = { viewModel.setQuickSettingsOpen(false) }
                            )
                        }

                        // Snackbar Feedback
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        )
                    }

                    // 3. Android Virtual Navigation Bar (Back • Home • Recents)
                    VirtualNavigationBar(
                        activeAppTitle = shellState.activeRunningWebApp?.title ?: shellState.activeApp?.title,
                        recentsCount = shellState.recentApps.size,
                        applySystemNavInsets = !useHardwareFrame,
                        onBack = { viewModel.handleSystemBack() },
                        onHome = { viewModel.goHome() },
                        onRecents = { viewModel.toggleRecents() }
                    )
                }

                // Dialogs
                if (shellState.googleFolderOpen) {
                    GoogleFolderDialog(
                        onLaunchApp = viewModel::launchApp,
                        onDismiss = { viewModel.setGoogleFolderOpen(false) }
                    )
                }
                shellState.inspectingApp?.let { inspected ->
                    AppInfoDialog(
                        app = inspected,
                        onOpen = { viewModel.launchApp(inspected) },
                        onDismiss = { viewModel.inspectApp(null) }
                    )
                }
                pendingIncomingInstall?.let { incoming ->
                    IncomingInstallDialog(
                        incoming = incoming,
                        onDismiss = viewModel::dismissPendingIncomingInstall,
                        onInstallWebApp = { title, url ->
                            viewModel.dismissPendingIncomingInstall()
                            viewModel.installWebAppToVirtualDevice(title, url, launchImmediately = true)
                        },
                        onInstallApk = { pkg, webUrl ->
                            viewModel.confirmInstallApkPackage(pkg, webUrl)
                        },
                        onImportVideo = { vid ->
                            viewModel.importVideoUri(vid.uri, sourceLabel = vid.sourceLabel, preferredName = vid.title)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VirtualStatusBar(
    nowMs: Long,
    profile: UserDeviceProfile,
    batteryPct: Int,
    isCharging: Boolean,
    wifiEnabled: Boolean,
    virtualRootEnabled: Boolean,
    errorCount: Int,
    onPullShade: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xAA060B17))
            .clickable(onClick = onPullShade)
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .testTag("virtual_status_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = RegionFormatter.formatTime(nowMs, profile.timeZoneId, profile.use24Hour),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = RegionFormatter.formatDate(nowMs, profile.timeZoneId, profile.dateFormat),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8)
            )
            if (virtualRootEnabled) {
                Text(
                    text = "#",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldSignal,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            if (errorCount > 0) {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = "Alerts",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Camera punch-hole aesthetic pill
        Box(
            modifier = Modifier
                .width(10.dp)
                .height(10.dp)
                .clip(CircleShape)
                .background(Color(0xFF020617))
                .border(1.dp, Color(0xFF1E293B), CircleShape)
        )

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = if (wifiEnabled) Icons.Default.Wifi else Icons.Default.AirplanemodeActive,
                contentDescription = "Network status",
                tint = if (wifiEnabled) EmeraldSignal else Color(0xFFF59E0B),
                modifier = Modifier.size(15.dp)
            )
            Icon(
                imageVector = if (isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                contentDescription = "Battery",
                tint = if (batteryPct > 20) Color.White else Color(0xFFEF4444),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "$batteryPct%",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
    }
}

@Composable
private fun VirtualNavigationBar(
    activeAppTitle: String?,
    recentsCount: Int,
    applySystemNavInsets: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit
) {
    Surface(
        color = Color(0xE6070C18),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applySystemNavInsets) Modifier.navigationBarsPadding() else Modifier)
            .testTag("virtual_navigation_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("nav_back_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color(0xFFE2E8F0)
                )
            }

            IconButton(
                onClick = onHome,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("nav_home_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (activeAppTitle == null) Color(0x3338BDF8) else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Home,
                        contentDescription = "Home",
                        tint = if (activeAppTitle == null) ElectricCyan else Color(0xFFE2E8F0)
                    )
                }
            }

            IconButton(
                onClick = onRecents,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("nav_recents_button")
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        Icons.Default.ViewCarousel,
                        contentDescription = "Recent Apps",
                        tint = Color(0xFFE2E8F0)
                    )
                    if (recentsCount > 0) {
                        Text(
                            text = recentsCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentAppsOverlay(
    recentApps: List<VirtualApp>,
    activeApp: VirtualApp?,
    onSelectApp: (VirtualApp) -> Unit,
    onCloseApp: (VirtualApp) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = Color(0xE8060B16),
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss)
            .testTag("recents_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Recent Applications",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Spacer(Modifier.height(16.dp))

            if (recentApps.isEmpty()) {
                Text(
                    text = "No running background applications.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8)
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(recentApps, key = { it.name }) { app ->
                        Surface(
                            onClick = { onSelectApp(app) },
                            shape = RoundedCornerShape(22.dp),
                            color = Color(0xFF131D33),
                            modifier = Modifier
                                .width(200.dp)
                                .height(250.dp)
                                .border(
                                    width = if (app == activeApp) 2.dp else 1.dp,
                                    color = if (app == activeApp) ElectricCyan else Color(0x33FFFFFF),
                                    shape = RoundedCornerShape(22.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = app.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    IconButton(
                                        onClick = { onCloseApp(app) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Close ${app.title}", tint = Color(0xFF94A3B8))
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.linearGradient(listOf(app.accentStart, app.accentEnd))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        app.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(54.dp)
                                    )
                                }

                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Tap to resume state",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(onClick = onClearAll, modifier = Modifier.testTag("clear_all_recents_button")) {
                    Text("Close All Apps")
                }
            }
        }
    }
}

@Composable
private fun QuickSettingsShade(
    profile: UserDeviceProfile,
    shell: com.example.viewmodel.ShellUiState,
    publicIp: String,
    publicCountry: String,
    onToggleWifi: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onToggleAirplane: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleFrameMode: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = Color(0xF50B1222),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .testTag("quick_settings_shade")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Quick Settings", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Row {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close Shade", tint = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickTile("Wi-Fi", Icons.Default.Wifi, shell.wifiSimulatedToggle, onToggleWifi, Modifier.weight(1f))
                QuickTile("Bluetooth", Icons.Default.Bluetooth, shell.bluetoothSimulatedToggle, onToggleBluetooth, Modifier.weight(1f))
                QuickTile("Dark UI", Icons.Default.DarkMode, profile.darkMode, onToggleDarkMode, Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickTile("Bezel Frame", Icons.Default.Smartphone, profile.frameMode, onToggleFrameMode, Modifier.weight(1f))
                QuickTile("Airplane", Icons.Default.AirplanemodeActive, shell.airplaneModeToggle, onToggleAirplane, Modifier.weight(1f))
            }

            Column {
                Text("Display Brightness (${(shell.brightnessLevel * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
                Slider(value = shell.brightnessLevel, onValueChange = onBrightnessChange)
            }

            Surface(
                onClick = onOpenDiagnostics,
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF152038),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Real Network IP: $publicIp", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        Text("Real Exit Country: $publicCountry • Virtual: ${profile.country}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                    }
                    Text("Verify", style = MaterialTheme.typography.labelLarge, color = EmeraldSignal)
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (active) ElectricCyan else Color(0xFF17223B),
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) Color(0xFF041A2B) else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) Color(0xFF041A2B) else Color.White,
                maxLines = 1
            )
        }
    }
}

private fun readBatteryInfo(context: Context): Pair<Int, Boolean> {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) ?: 100
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val pct = if (scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    return pct to charging
}
