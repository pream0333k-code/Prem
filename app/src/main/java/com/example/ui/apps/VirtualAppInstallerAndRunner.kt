package com.example.ui.apps

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.IncomingVirtualInstall
import com.example.data.BookmarkItem
import com.example.data.VirtualFileItem
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState

private data class VirtualStoreListing(
    val title: String,
    val developer: String,
    val category: String,
    val url: String,
    val summary: String
)

@Composable
fun VirtualAppStoreInstallerScreen(viewModel: ProEduViewModel) {
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val filesUi by viewModel.filesState.collectAsStateWithLifecycle()

    val installedWebApps = (bookmarksUi as? UiState.Success)?.data
        ?.filter { it.pinnedToHome }
        .orEmpty()
    val installedUrls = installedWebApps.map { it.url }.toSet()

    val importedApks = (filesUi as? UiState.Success)?.data
        ?.filter { it.folderPath == "/Packages" && it.entryType == "FILE" }
        .orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var customAppName by remember { mutableStateOf("") }
    var customAppUrl by remember { mutableStateOf("") }
    var inspectingPackage by remember { mutableStateOf<VirtualFileItem?>(null) }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectAndQueueApkUri(uri, sourceLabel = "Telegram / Device Storage")
        }
    }

    val catalog = remember {
        listOf(
            VirtualStoreListing("Telegram", "Telegram FZ-LLC", "Messaging", "https://web.telegram.org", "Run Telegram Web inside your Virtual Device & share APKs/videos"),
            VirtualStoreListing("WhatsApp Web", "Meta", "Messaging", "https://web.whatsapp.com", "Official WhatsApp Web messenger client"),
            VirtualStoreListing("Instagram", "Meta", "Social", "https://www.instagram.com", "Browse reels, photos & messages inside virtual runtime"),
            VirtualStoreListing("Discord", "Discord Inc.", "Community", "https://discord.com/app", "Voice, chat & servers inside virtual device"),
            VirtualStoreListing("Khan Academy", "Khan Academy", "Education", "https://www.khanacademy.org", "Free world-class math, science & CS courses"),
            VirtualStoreListing("Wikipedia", "Wikimedia Foundation", "Reference", "https://en.wikipedia.org", "Open multilingual encyclopedia"),
            VirtualStoreListing("Desmos Graphing", "Desmos Studio", "Math", "https://www.desmos.com/calculator", "Interactive graphing & geometry calculator"),
            VirtualStoreListing("GitHub", "GitHub Inc.", "Developer", "https://github.com", "Code repositories, issues & open-source projects"),
            VirtualStoreListing("WolframAlpha", "Wolfram Research", "Science", "https://www.wolframalpha.com", "Computational knowledge engine"),
            VirtualStoreListing("OpenStreetMap", "OSM Foundation", "Navigation", "https://www.openstreetmap.org", "Community-built open world map")
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text("Virtual App Store & Installer", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Install & run apps inside Pro Edu Virtual Device from Store, Browser, or Telegram",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Store") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Telegram / APK") })
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Installed (${installedWebApps.size + importedApks.size})") }
            )
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(catalog, key = { it.url }) { app ->
                        val installedBookmark = installedWebApps.firstOrNull { it.url == app.url }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Language, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(32.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(app.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${app.developer} • ${app.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text(app.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                if (installedBookmark != null) {
                                    Button(
                                        onClick = { viewModel.launchInstalledWebApp(installedBookmark) },
                                        modifier = Modifier.testTag("run_store_app_${app.title.lowercase()}")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Run")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            viewModel.installWebAppToVirtualDevice(app.title, app.url, launchImmediately = false)
                                        },
                                        modifier = Modifier.testTag("install_store_app_${app.title.lowercase()}")
                                    ) {
                                        Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Install")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Telegram Bridge Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Send, contentDescription = null, tint = ElectricCyan)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Install Apps & Videos from Telegram", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    "1. In Telegram, tap any APK file, video, or app link -> Share -> Pro Edu.\n" +
                                        "2. Pro Edu automatically parses the package & opens the Virtual Device Installer.\n" +
                                        "3. Or pick any downloaded Telegram .apk file directly from device storage below:",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = {
                                        apkPickerLauncher.launch(
                                            arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*")
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("import_apk_from_telegram_button")
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import .APK from Telegram / Storage")
                                }
                                Text(
                                    "Android Sandbox Policy: APK metadata (name, package ID, version & permissions) is parsed safely without dynamic native bytecode execution. Paired web apps run live in Pro Edu Virtual Runtime.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Custom Web App / Browser App Installer Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.InstallMobile, contentDescription = null, tint = EmeraldSignal)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Install Any Custom Web App / URL", style = MaterialTheme.typography.titleMedium)
                                }
                                OutlinedTextField(
                                    value = customAppName,
                                    onValueChange = { customAppName = it },
                                    label = { Text("App Name (e.g., My Portal)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("custom_install_app_name")
                                )
                                OutlinedTextField(
                                    value = customAppUrl,
                                    onValueChange = { customAppUrl = it },
                                    label = { Text("App URL (e.g., https://example.com)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("custom_install_app_url")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            if (customAppUrl.isNotBlank()) {
                                                viewModel.installWebAppToVirtualDevice(
                                                    title = customAppName.ifBlank { customAppUrl },
                                                    rawUrl = customAppUrl,
                                                    launchImmediately = true
                                                )
                                                customAppName = ""
                                                customAppUrl = ""
                                            }
                                        },
                                        modifier = Modifier.weight(1f).testTag("custom_install_and_run_button")
                                    ) {
                                        Text("Install & Run")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (customAppUrl.isNotBlank()) {
                                                viewModel.installWebAppToVirtualDevice(
                                                    title = customAppName.ifBlank { customAppUrl },
                                                    rawUrl = customAppUrl,
                                                    launchImmediately = false
                                                )
                                                customAppName = ""
                                                customAppUrl = ""
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Add to Home")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("Installed Virtual Apps (${installedWebApps.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    if (installedWebApps.isEmpty()) {
                        item {
                            Text(
                                "No virtual apps installed yet. Install from Store, Chrome Browser, or Telegram.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(installedWebApps, key = { it.id }) { app ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Apps, contentDescription = null, tint = ElectricCyan)
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(app.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(app.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Button(onClick = { viewModel.launchInstalledWebApp(app) }) {
                                            Text("Run")
                                        }
                                        IconButton(onClick = { viewModel.deleteBookmark(app.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Uninstall ${app.title}")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (importedApks.isNotEmpty()) {
                        item {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text("Imported APK Packages (${importedApks.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(importedApks, key = { it.id }) { pkgFile ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Android, contentDescription = null, tint = EmeraldSignal)
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(pkgFile.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Virtual Package Record", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Row {
                                        TextButton(onClick = { inspectingPackage = pkgFile }) { Text("Info") }
                                        IconButton(onClick = { viewModel.deleteVirtualFile(pkgFile.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove APK record")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingPackage?.let { pkg ->
        AlertDialog(
            onDismissRequest = { inspectingPackage = null },
            title = { Text(pkg.name) },
            text = {
                Text(pkg.contentText, style = MaterialTheme.typography.bodySmall, fontFamily = MonoFontFamily)
            },
            confirmButton = {
                TextButton(onClick = { inspectingPackage = null }) { Text("Close") }
            }
        )
    }
}

@Composable
fun StandaloneVirtualAppRunner(
    app: BookmarkItem,
    onClose: () -> Unit,
    onSaveVideo: (String, String) -> Unit
) {
    val context = LocalContext.current
    var currentUrl by remember(app.id) { mutableStateOf(app.url) }
    var currentTitle by remember(app.id) { mutableStateOf(app.title) }
    var progress by remember { mutableIntStateOf(100) }
    var webViewRef by remember(app.id) { mutableStateOf<WebView?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = {
                        if (webViewRef?.canGoBack() == true) webViewRef?.goBack() else onClose()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "App Back", modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Running in Pro Edu Virtual OS", style = MaterialTheme.typography.labelSmall, color = EmeraldSignal)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onSaveVideo(currentTitle, currentUrl) }) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = "Save Video Link", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl))) }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open External", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_virtual_app_runner")) {
                        Icon(Icons.Default.Close, contentDescription = "Close App", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(3.dp))
        }

        EmbeddedLiveWebView(
            initialUrl = app.url,
            onWebViewCreated = { webViewRef = it },
            onProgressChanged = { progress = it },
            onPageUpdated = { title, url ->
                currentUrl = url
                if (title.isNotBlank()) currentTitle = title
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}

@Composable
fun IncomingInstallDialog(
    incoming: IncomingVirtualInstall,
    onDismiss: () -> Unit,
    onInstallWebApp: (String, String) -> Unit,
    onInstallApk: (IncomingVirtualInstall.ApkPackage, String) -> Unit,
    onImportVideo: (IncomingVirtualInstall.VideoMedia) -> Unit
) {
    when (incoming) {
        is IncomingVirtualInstall.ApkPackage -> {
            var companionUrl by remember(incoming) { mutableStateOf(incoming.suggestedWebUrl.orEmpty()) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Virtual Device App Installer") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Received from: ${incoming.sourceLabel}", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        Text("App: ${incoming.displayName}", style = MaterialTheme.typography.titleMedium)
                        Text("Package: ${incoming.packageName}", style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily)
                        Text("Version: ${incoming.versionName} • Size: ${incoming.sizeBytes / 1024} KB", style = MaterialTheme.typography.bodySmall)
                        if (incoming.permissions.isNotEmpty()) {
                            Text(
                                "Declared Permissions: ${incoming.permissions.take(4).joinToString(", ") { it.substringAfterLast('.') }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = companionUrl,
                            onValueChange = { companionUrl = it },
                            label = { Text("Virtual Web Runtime URL (optional)") },
                            placeholder = { Text("https://...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Installs the package profile into Pro Edu Virtual Device. If a Web Runtime URL is provided, it also creates a runnable app icon on your Virtual Home Screen.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onInstallApk(incoming, companionUrl) },
                        modifier = Modifier.testTag("confirm_install_apk_virtual")
                    ) {
                        Text("Install in Virtual Device")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            )
        }

        is IncomingVirtualInstall.WebAppLink -> {
            var title by remember(incoming) { mutableStateOf(incoming.title) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Install Link as Virtual App") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Received from: ${incoming.sourceLabel}", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Virtual App Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(incoming.url, style = MaterialTheme.typography.labelSmall, fontFamily = MonoFontFamily, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                },
                confirmButton = {
                    Button(onClick = { onInstallWebApp(title, incoming.url) }) {
                        Text("Install & Run")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            )
        }

        is IncomingVirtualInstall.VideoMedia -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Install Video to Virtual Device") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Received from: ${incoming.sourceLabel}", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        Text("Video: ${incoming.title}", style = MaterialTheme.typography.titleMedium)
                        Text("Type: ${incoming.mimeType}", style = MaterialTheme.typography.labelSmall)
                        Text("Copies this video into your Pro Edu Virtual Videos library for native playback.", style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    Button(onClick = { onImportVideo(incoming) }) {
                        Text("Install Video")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                }
            )
        }
    }
}
