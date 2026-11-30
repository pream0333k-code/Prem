package com.example.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.DiagnosticStatus
import com.example.core.ErrorMonitor
import com.example.core.LogSeverity
import com.example.data.UserDeviceProfile
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState

// --- REAL NETWORK & DEVICE DIAGNOSTICS CENTER ---
@Composable
fun DiagnosticsCenterApp(viewModel: ProEduViewModel) {
    val publicIp by viewModel.publicIpInfo.collectAsStateWithLifecycle()
    val results by viewModel.diagnosticResults.collectAsStateWithLifecycle()
    val running by viewModel.isRunningDiagnostics.collectAsStateWithLifecycle()
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: UserDeviceProfile()

    LaunchedEffect(Unit) {
        if (results.isEmpty()) viewModel.runFullDiagnostics()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Diagnostics Center", style = MaterialTheme.typography.headlineMedium)
                    Text("Real live network, IP, auth & device tests", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { viewModel.runFullDiagnostics() },
                    enabled = !running,
                    modifier = Modifier.testTag("diagnostics_run_all")
                ) {
                    if (running) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (running) "Testing..." else "Run All")
                }
            }
        }

        // Strict Separation Card: Virtual Region vs Real Public IP
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Network Identity Verification (Unspoofed)", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    Text("Actual Public IP: ${publicIp.ipAddress}", style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily))
                    Text("Actual Exit Country: ${publicIp.city}, ${publicIp.country} (${publicIp.countryCode})", style = MaterialTheme.typography.bodyMedium)
                    Text("ISP / Network: ${publicIp.isp}", style = MaterialTheme.typography.bodyMedium)
                    Text("Android VPN Transport: ${if (publicIp.isVpnActive) "ACTIVE" else "Not Detected"}", style = MaterialTheme.typography.labelLarge)
                    Text("Virtual Device Region: ${profile.country} (${profile.timeZoneId})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(R.string.region_disclaimer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(results, key = { it.id }) { res ->
            val (statusColor, statusIcon) = when (res.status) {
                DiagnosticStatus.PASS -> EmeraldSignal to Icons.Default.CheckCircle
                DiagnosticStatus.WARN -> AmberSignal to Icons.Default.Warning
                DiagnosticStatus.FAIL -> CrimsonError to Icons.Default.Error
                DiagnosticStatus.RUNNING -> ElectricCyan to Icons.Default.Refresh
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(statusIcon, contentDescription = res.status.name, tint = statusColor, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(res.testName, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = res.latencyMs?.let { "${res.status.name} • ${it}ms" } ?: res.status.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor
                        )
                    }
                    Text("Result: ${res.actualOutput}", style = MaterialTheme.typography.bodyMedium, fontFamily = MonoFontFamily)
                    if (res.possibleCause.isNotBlank()) {
                        Text("Possible Cause: ${res.possibleCause}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (res.recommendedFix.isNotBlank()) {
                        Text("Recommended Fix: ${res.recommendedFix}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

// --- CENTRALIZED DEBUG CONSOLE & ERROR MONITOR ---
@Composable
fun DebugConsoleApp() {
    val logs by ErrorMonitor.logs.collectAsStateWithLifecycle()
    val netRecords by ErrorMonitor.networkRequests.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var filterSeverity by remember { mutableStateOf<LogSeverity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Debug Console", style = MaterialTheme.typography.headlineMedium)
            IconButton(onClick = { ErrorMonitor.clearLogs() }, modifier = Modifier.testTag("debug_clear_logs")) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Logs")
            }
        }

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Events (${logs.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Network (${netRecords.size})") })
        }

        if (tab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = filterSeverity == null, onClick = { filterSeverity = null }, label = { Text("All") })
                FilterChip(selected = filterSeverity == LogSeverity.ERROR, onClick = { filterSeverity = LogSeverity.ERROR }, label = { Text("Errors") })
                FilterChip(selected = filterSeverity == LogSeverity.WARNING, onClick = { filterSeverity = LogSeverity.WARNING }, label = { Text("Warn") })
                FilterChip(selected = filterSeverity == LogSeverity.INFO, onClick = { filterSeverity = LogSeverity.INFO }, label = { Text("Info") })
            }

            val filtered = logs.filter { filterSeverity == null || it.severity == filterSeverity }
            LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it.id }) { log ->
                    val badgeColor = when (log.severity) {
                        LogSeverity.ERROR -> CrimsonError
                        LogSeverity.WARNING -> AmberSignal
                        LogSeverity.INFO -> EmeraldSignal
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("[${log.category}] ${log.component}", style = MaterialTheme.typography.labelLarge, color = badgeColor)
                                Text(log.formattedTime, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(log.message, style = MaterialTheme.typography.bodyMedium, fontFamily = MonoFontFamily)
                            if (log.possibleCause.isNotBlank()) {
                                Text("Cause: ${log.possibleCause}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (log.recommendedFix.isNotBlank()) {
                                Text("Fix: ${log.recommendedFix}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(netRecords, key = { it.id }) { req ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${req.method} • ${req.statusCode ?: "ERR"}", style = MaterialTheme.typography.labelLarge, color = if (req.error == null) EmeraldSignal else CrimsonError)
                                Text("${req.latencyMs}ms", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(req.url, style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                            if (req.error != null) Text(req.error, style = MaterialTheme.typography.bodyMedium, color = CrimsonError)
                        }
                    }
                }
            }
        }
    }
}

// --- PLAY STORE-INSPIRED WEB APP DISCOVERY ---
private data class WebAppListing(
    val title: String,
    val developer: String,
    val category: String,
    val url: String,
    val summary: String
)

@Composable
fun PlayDiscoveryApp(viewModel: ProEduViewModel) {
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val installedUrls = (bookmarksUi as? UiState.Success)?.data
        ?.filter { it.pinnedToHome }
        ?.map { it.url }
        ?.toSet()
        .orEmpty()

    val catalog = remember {
        listOf(
            WebAppListing("Khan Academy", "Khan Academy", "Education", "https://www.khanacademy.org", "Free world-class math, science & CS courses"),
            WebAppListing("Wikipedia", "Wikimedia Foundation", "Reference", "https://en.wikipedia.org", "Open multilingual encyclopedia"),
            WebAppListing("Desmos Graphing", "Desmos Studio", "Math", "https://www.desmos.com/calculator", "Interactive graphing & geometry calculator"),
            WebAppListing("MDN Web Docs", "Mozilla", "Developer", "https://developer.mozilla.org", "Web technology documentation & guides"),
            WebAppListing("GitHub", "GitHub Inc.", "Developer", "https://github.com", "Code repositories, issues & open-source projects"),
            WebAppListing("WolframAlpha", "Wolfram Research", "Science", "https://www.wolframalpha.com", "Computational knowledge engine"),
            WebAppListing("OpenStreetMap", "OSM Foundation", "Navigation", "https://www.openstreetmap.org", "Community-built open world map")
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Pro Edu Discovery", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(4.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.play_discovery_notice),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        items(catalog, key = { it.url }) { app ->
            val installed = app.url in installedUrls
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(app.title, style = MaterialTheme.typography.titleMedium)
                            Text("${app.developer} • ${app.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(app.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (installed) {
                        OutlinedButton(onClick = { viewModel.openUrlInChrome(app.url, openNewTab = true) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open")
                        }
                    } else {
                        Button(onClick = {
                            viewModel.addBookmark(app.title, app.url, folder = "Installed Apps", pinnedToHome = true)
                        }) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }
            }
        }
    }
}
