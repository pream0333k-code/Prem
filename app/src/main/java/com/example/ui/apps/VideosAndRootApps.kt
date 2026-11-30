package com.example.ui.apps

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BookmarkItem
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState
import com.example.viewmodel.VirtualVideoItem
import java.io.File

// --- VIRTUAL VIDEOS APP (Import via Zero-Permission Photo Picker, Direct URL Download & Native VideoView Playback) ---
@Composable
fun VideosApp(viewModel: ProEduViewModel) {
    val localVideos by viewModel.localVideos.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.videoDownloadProgress.collectAsStateWithLifecycle()
    val filesUi by viewModel.filesState.collectAsStateWithLifecycle()
    val savedWebVideos = (filesUi as? UiState.Success)?.data
        ?.filter { it.folderPath == "/Videos" && it.entryType == "FILE" }
        .orEmpty()

    var playingLocalVideo by remember { mutableStateOf<VirtualVideoItem?>(null) }
    var showUrlInstallDialog by remember { mutableStateOf(false) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importVideoUri(uri, sourceLabel = "Device Video Picker")
        }
    }

    if (playingLocalVideo != null) {
        val video = playingLocalVideo!!
        Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC060B17))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = video.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { playingLocalVideo = null }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Video Player", tint = Color.White)
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            video.localPath?.let { path ->
                                setVideoURI(Uri.fromFile(File(path)))
                            }
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Virtual Videos", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${localVideos.size} offline • ${savedWebVideos.size} web videos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                modifier = Modifier.weight(1f).testTag("videos_import_picker_button")
            ) {
                Icon(Icons.Default.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import Video")
            }
            OutlinedButton(
                onClick = { showUrlInstallDialog = true },
                modifier = Modifier.weight(1f).testTag("videos_install_url_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Install URL")
            }
        }

        if (downloadProgress != null) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Installing video into Virtual Device...", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                LinearProgressIndicator(
                    progress = { downloadProgress!!.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp)
                )
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Installed Offline Videos (${localVideos.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (localVideos.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No offline videos installed yet. Tap 'Import Video' (from device/Telegram), 'Install URL' for direct MP4/WebM files, or share a video from Telegram -> Pro Edu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(localVideos, key = { it.id }) { vid ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().clickable { playingLocalVideo = vid }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Color(0xFFF43F5E), modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(vid.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${vid.sizeBytes / 1024} KB • Native VideoView Ready", style = MaterialTheme.typography.labelSmall, color = EmeraldSignal)
                                }
                            }
                            Row {
                                IconButton(onClick = { playingLocalVideo = vid }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Play ${vid.title}", tint = ElectricCyan)
                                }
                                IconButton(onClick = { viewModel.deleteLocalVideo(vid) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete ${vid.title}")
                                }
                            }
                        }
                    }
                }
            }

            if (savedWebVideos.isNotEmpty()) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Saved Web & YouTube Videos (${savedWebVideos.size})", style = MaterialTheme.typography.titleMedium)
                }
                items(savedWebVideos, key = { it.id }) { webVid ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().clickable {
                            viewModel.launchInstalledWebApp(
                                BookmarkItem(
                                    id = webVid.id,
                                    userId = viewModel.currentUserId,
                                    title = webVid.name.removeSuffix(".vidlink"),
                                    url = webVid.contentText,
                                    folder = "Videos",
                                    pinnedToHome = false
                                )
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Link, contentDescription = null, tint = ElectricCyan)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(webVid.name.removeSuffix(".vidlink"), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(webVid.contentText, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row {
                                IconButton(onClick = { viewModel.deleteVirtualFile(webVid.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove web video")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUrlInstallDialog) {
        var videoTitle by remember { mutableStateOf("") }
        var videoUrl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showUrlInstallDialog = false },
            title = { Text("Install Video from URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = videoTitle,
                        onValueChange = { videoTitle = it },
                        label = { Text("Video Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { videoUrl = it },
                        label = { Text("Direct MP4/WebM URL or Web Video Link") },
                        placeholder = { Text("https://.../video.mp4") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Use 'Download Offline' for direct .mp4/.webm video files, or 'Save Web Link' for YouTube/web video pages.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = {
                        if (videoUrl.isNotBlank()) {
                            viewModel.saveWebVideoLink(videoTitle.ifBlank { "Web Video" }, videoUrl)
                            showUrlInstallDialog = false
                        }
                    }) { Text("Save Link") }
                    Button(onClick = {
                        if (videoUrl.isNotBlank()) {
                            viewModel.downloadDirectVideo(videoUrl, videoTitle.ifBlank { "video" })
                            showUrlInstallDialog = false
                        }
                    }) { Text("Download Offline") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlInstallDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// --- VIRTUAL DEVICE ROOT / SUPERUSER MANAGER & INTERACTIVE SHELL ---
@Composable
fun VirtualRootManagerApp(viewModel: ProEduViewModel) {
    val virtualRootEnabled by viewModel.virtualRootEnabled.collectAsStateWithLifecycle()
    val grantedApps by viewModel.rootGrantedApps.collectAsStateWithLifecycle()
    val shellLines by viewModel.rootShellLines.collectAsStateWithLifecycle()
    val hostRoot = viewModel.hostRootStatus

    var selectedTab by remember { mutableIntStateOf(0) }
    var shellInput by remember { mutableStateOf("") }

    val managedApps = remember {
        listOf("App Store", "Files", "Chrome", "Videos", "Diagnostics", "Root Access", "Settings")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Superuser Status Header
        Surface(
            color = if (virtualRootEnabled) Color(0xFF062C22) else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = if (virtualRootEnabled) EmeraldSignal else AmberSignal,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (virtualRootEnabled) "Virtual Root: GRANTED (uid=0)" else "Virtual Root: DISABLED",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (virtualRootEnabled) EmeraldSignal else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pro Edu Virtual OS Superuser Manager (su)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = virtualRootEnabled,
                    onCheckedChange = viewModel::toggleVirtualRoot,
                    modifier = Modifier.testTag("virtual_root_master_switch")
                )
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Superuser") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Root Shell #") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.weight(1f).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Virtual OS vs Physical Host Transparency", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                "Virtual Device Root: ${if (virtualRootEnabled) "ACTIVE (uid=0 virtual su inside Pro Edu)" else "LOCKED (u0_proedu)"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = MonoFontFamily,
                                color = if (virtualRootEnabled) EmeraldSignal else AmberSignal
                            )
                            Text(
                                "Physical Host Device: ${hostRoot.summary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Text("Per-App Virtual Superuser Grants", style = MaterialTheme.typography.titleMedium)
                }

                items(managedApps, key = { it }) { appName ->
                    val granted = appName in grantedApps && virtualRootEnabled
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(appName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (granted) "su access granted (uid=0)" else if (!virtualRootEnabled) "Enable Master Root first" else "Denied",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (granted) EmeraldSignal else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = appName in grantedApps,
                                enabled = virtualRootEnabled,
                                onCheckedChange = { viewModel.toggleAppRootGrant(appName) }
                            )
                        }
                    }
                }
            }
        } else {
            // Interactive Virtual Root Terminal
            Column(modifier = Modifier.weight(1f).background(Color(0xFF050A14)).padding(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    val quickCmds = listOf("su", "id", "uname -a", "pm list packages", "df -h", "free -m", "ls", "ls /videos", "getprop", "clear")
                    items(quickCmds) { cmd ->
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.runRootShellCommand(cmd) },
                            label = { Text(cmd, fontFamily = MonoFontFamily) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(shellLines) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = MonoFontFamily,
                            color = if (line.startsWith("root@")) EmeraldSignal else Color(0xFFE2E8F0)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = shellInput,
                        onValueChange = { shellInput = it },
                        leadingIcon = {
                            Icon(Icons.Default.Terminal, contentDescription = null, tint = EmeraldSignal, modifier = Modifier.size(18.dp))
                        },
                        placeholder = { Text(if (virtualRootEnabled) "root@proedu:/ # command" else "u0_proedu:/ $ command") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            viewModel.runRootShellCommand(shellInput)
                            shellInput = ""
                        }),
                        modifier = Modifier.weight(1f).testTag("virtual_root_shell_input")
                    )
                    IconButton(
                        onClick = {
                            viewModel.runRootShellCommand(shellInput)
                            shellInput = ""
                        },
                        modifier = Modifier.testTag("virtual_root_shell_send")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Execute Command", tint = EmeraldSignal)
                    }
                }
            }
        }
    }
}
