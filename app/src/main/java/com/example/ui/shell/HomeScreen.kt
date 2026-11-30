package com.example.ui.shell

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.PublicIpInfo
import com.example.core.RegionFormatter
import com.example.data.BookmarkItem
import com.example.data.CalendarEventItem
import com.example.data.NoteItem
import com.example.data.UserDeviceProfile
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VirtualHomeScreen(
    nowMs: Long,
    profile: UserDeviceProfile,
    publicIpInfo: PublicIpInfo,
    homePage1Apps: List<VirtualApp>,
    pinnedWebApps: List<BookmarkItem>,
    notes: List<NoteItem>,
    events: List<CalendarEventItem>,
    errorCount: Int,
    onLaunchApp: (VirtualApp) -> Unit,
    onInspectApp: (VirtualApp) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenGoogleFolder: () -> Unit,
    onRunInstalledWebApp: (BookmarkItem) -> Unit,
    onReorderHomeApp: (Int, Int) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    var editOrderMode by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            if (page == 0) {
                HomePageOne(
                    nowMs = nowMs,
                    profile = profile,
                    publicIpInfo = publicIpInfo,
                    homeApps = homePage1Apps,
                    errorCount = errorCount,
                    editOrderMode = editOrderMode,
                    onToggleEditMode = { editOrderMode = !editOrderMode },
                    onReorder = onReorderHomeApp,
                    onLaunchApp = onLaunchApp,
                    onInspectApp = onInspectApp,
                    onOpenGoogleFolder = onOpenGoogleFolder
                )
            } else {
                HomePageTwo(
                    notes = notes,
                    events = events,
                    pinnedWebApps = pinnedWebApps,
                    errorCount = errorCount,
                    onLaunchApp = onLaunchApp,
                    onInspectApp = onInspectApp,
                    onRunInstalledWebApp = onRunInstalledWebApp
                )
            }
        }

        // Page indicator + Drawer pill + Bottom Dock
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                repeat(2) { idx ->
                    Box(
                        modifier = Modifier
                            .size(if (pagerState.currentPage == idx) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == idx) ElectricCyan else Color(0x66FFFFFF))
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = onOpenDrawer,
                    shape = RoundedCornerShape(50),
                    color = Color(0x550E1729),
                    modifier = Modifier
                        .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(50))
                        .testTag("open_app_drawer_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Apps,
                            contentDescription = "All Apps",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "All Apps",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }

            // Glass Dock
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0x660B1325),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(26.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VirtualApp.dockApps.forEach { app ->
                        AppIconTile(
                            title = app.title,
                            icon = app.icon,
                            accentStart = app.accentStart,
                            accentEnd = app.accentEnd,
                            iconSize = 50.dp,
                            showLabel = false,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onInspectApp(app) },
                            testTagName = "dock_${app.name.lowercase()}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePageOne(
    nowMs: Long,
    profile: UserDeviceProfile,
    publicIpInfo: PublicIpInfo,
    homeApps: List<VirtualApp>,
    errorCount: Int,
    editOrderMode: Boolean,
    onToggleEditMode: () -> Unit,
    onReorder: (Int, Int) -> Unit,
    onLaunchApp: (VirtualApp) -> Unit,
    onInspectApp: (VirtualApp) -> Unit,
    onOpenGoogleFolder: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Clock & Weather/Region Widget
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0x660B1325),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
                .clickable { onLaunchApp(VirtualApp.CLOCK) }
                .testTag("home_clock_widget")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = RegionFormatter.formatTime(nowMs, profile.timeZoneId, profile.use24Hour),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${RegionFormatter.formatDayHeader(nowMs, profile.timeZoneId)} • ${RegionFormatter.formatDate(nowMs, profile.timeZoneId, profile.dateFormat)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Region: ${profile.country} (${profile.timeZoneId})",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.WbSunny,
                            contentDescription = "Weather",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = RegionFormatter.formatTempFromCelsius(22.0, profile.tempUnit),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "Exit IP: ${publicIpInfo.countryCode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (publicIpInfo.errorMessage == null) EmeraldSignal else Color(0xFFF59E0B),
                        modifier = Modifier.clickable { onLaunchApp(VirtualApp.DIAGNOSTICS) }
                    )
                }
            }
        }

        // Google Search Bar Widget
        Surface(
            onClick = { onLaunchApp(VirtualApp.GOOGLE_SEARCH) },
            shape = RoundedCornerShape(50),
            color = Color(0xBB101B32),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(50))
                .testTag("home_google_search_widget")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, contentDescription = "Google Search", tint = ElectricCyan)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Search Google or type URL...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )
                }
                Icon(Icons.Default.Mic, contentDescription = "Search", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
            }
        }

        // Google Folder & Edit Layout Chip Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenGoogleFolder,
                shape = RoundedCornerShape(16.dp),
                color = Color(0x77101B32),
                modifier = Modifier
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
                    .testTag("google_folder_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Public, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Google Apps (${VirtualApp.googleCollection.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }

            Surface(
                onClick = onToggleEditMode,
                shape = RoundedCornerShape(16.dp),
                color = if (editOrderMode) ElectricCyan else Color(0x55101B32),
                modifier = Modifier
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
                    .testTag("toggle_arrange_icons_button")
            ) {
                Text(
                    text = if (editOrderMode) "Done Arranging" else "Arrange Icons",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (editOrderMode) Color(0xFF041A2B) else Color(0xFFE2E8F0),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // 4-Column Home Grid (2 rows of 4)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            homeApps.chunked(4).forEachIndexed { rowIdx, rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowApps.forEachIndexed { colIdx, app ->
                        val flatIndex = rowIdx * 4 + colIdx
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AppIconTile(
                                title = app.title,
                                icon = app.icon,
                                accentStart = app.accentStart,
                                accentEnd = app.accentEnd,
                                badgeCount = if (app == VirtualApp.DIAGNOSTICS && errorCount > 0) errorCount else 0,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onInspectApp(app) }
                            )
                            if (editOrderMode) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (flatIndex > 0) {
                                        IconButton(
                                            onClick = { onReorder(flatIndex, flatIndex - 1) },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(Icons.Default.ArrowBack, contentDescription = "Move left", tint = ElectricCyan, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    if (flatIndex < homeApps.lastIndex) {
                                        IconButton(
                                            onClick = { onReorder(flatIndex, flatIndex + 1) },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(Icons.Default.ArrowForward, contentDescription = "Move right", tint = ElectricCyan, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Developed by Pro Edu • Swipe left for Productivity & Web Apps",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xAA94A3B8),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun HomePageTwo(
    notes: List<NoteItem>,
    events: List<CalendarEventItem>,
    pinnedWebApps: List<BookmarkItem>,
    errorCount: Int,
    onLaunchApp: (VirtualApp) -> Unit,
    onInspectApp: (VirtualApp) -> Unit,
    onRunInstalledWebApp: (BookmarkItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Productivity Live Widget
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = { onLaunchApp(VirtualApp.NOTES) },
                shape = RoundedCornerShape(20.dp),
                color = Color(0x770D172B),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.StickyNote2, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Notes (${notes.size})", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = notes.firstOrNull()?.title?.ifBlank { "Untitled Note" } ?: "Tap to create your first note",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = { onLaunchApp(VirtualApp.CALENDAR) },
                shape = RoundedCornerShape(20.dp),
                color = Color(0x770D172B),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Event, contentDescription = null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Events (${events.size})", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = events.firstOrNull()?.let { "${it.dateIso}: ${it.title}" } ?: "No scheduled events yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Page 2 Built-In Apps
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VirtualApp.homePage2Apps.chunked(4).forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowApps.forEach { app ->
                        AppIconTile(
                            title = app.title,
                            icon = app.icon,
                            accentStart = app.accentStart,
                            accentEnd = app.accentEnd,
                            badgeCount = if (app == VirtualApp.DEBUG_CONSOLE && errorCount > 0) errorCount else 0,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onInspectApp(app) }
                        )
                    }
                }
            }
        }

        // Pinned / Installed Virtual Apps (from App Store, Browser, or Telegram)
        if (pinnedWebApps.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0x660B1325),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Installed Virtual Apps (${pinnedWebApps.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(pinnedWebApps, key = { it.id }) { bm ->
                            AppIconTile(
                                title = bm.title,
                                icon = Icons.Default.Language,
                                accentStart = Color(0xFF0EA5E9),
                                accentEnd = Color(0xFF6366F1),
                                iconSize = 48.dp,
                                onClick = { onRunInstalledWebApp(bm) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppDrawerOverlay(
    installedWebApps: List<BookmarkItem>,
    onLaunchApp: (VirtualApp) -> Unit,
    onRunInstalledWebApp: (BookmarkItem) -> Unit,
    onInspectApp: (VirtualApp) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }

    val filtered = remember(query, selectedCategory) {
        VirtualApp.entries.filter { app ->
            val matchesCat = selectedCategory == AppCategory.ALL || app.category == selectedCategory
            val matchesQuery = query.isBlank() ||
                app.title.contains(query, ignoreCase = true) ||
                app.description.contains(query, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }
    val filteredInstalled = remember(query, selectedCategory, installedWebApps) {
        if (selectedCategory != AppCategory.ALL) emptyList()
        else installedWebApps.filter { bm ->
            query.isBlank() || bm.title.contains(query, ignoreCase = true) || bm.url.contains(query, ignoreCase = true)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_drawer_overlay"),
        color = Color(0xF2080E1C)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Applications (${filtered.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_app_drawer_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Close App Drawer", tint = Color.White)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search installed applications...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = Color(0x44FFFFFF)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_drawer_search_input")
            )

            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AppCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Long-press any icon for App Info, Storage & Permissions",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8)
            )
            Spacer(Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 80.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.name }) { app ->
                    AppIconTile(
                        title = app.title,
                        icon = app.icon,
                        accentStart = app.accentStart,
                        accentEnd = app.accentEnd,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onInspectApp(app) }
                    )
                }
                items(filteredInstalled, key = { "installed_${it.id}" }) { webApp ->
                    AppIconTile(
                        title = webApp.title,
                        icon = Icons.Default.Language,
                        accentStart = Color(0xFF0EA5E9),
                        accentEnd = Color(0xFF6366F1),
                        onClick = { onRunInstalledWebApp(webApp) }
                    )
                }
            }
        }
    }
}

@Composable
fun GoogleFolderDialog(
    onLaunchApp: (VirtualApp) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Google Services Collection") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VirtualApp.googleCollection.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { app ->
                            AppIconTile(
                                title = app.title,
                                icon = app.icon,
                                accentStart = app.accentStart,
                                accentEnd = app.accentEnd,
                                iconSize = 48.dp,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                onClick = { onLaunchApp(app) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun AppInfoDialog(
    app: VirtualApp,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${app.title} • App Info") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(app.description, style = MaterialTheme.typography.bodyMedium)
                Text("Category: ${app.category.label}", style = MaterialTheme.typography.labelLarge)
                Text("Estimated Sandbox Storage: ${app.storageEstimateMb} MB", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Permissions: ${if (app.requiredPermissions.isEmpty()) "None required" else app.requiredPermissions.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text("Runtime: Pro Edu OS Container", style = MaterialTheme.typography.labelSmall)
            }
        },
        confirmButton = {
            TextButton(onClick = onOpen) { Text("Open App") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
