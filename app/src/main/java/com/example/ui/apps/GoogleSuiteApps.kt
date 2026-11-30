package com.example.ui.apps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ErrorMonitor
import com.example.core.LogCategory
import com.example.ui.theme.EmeraldSignal
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState
import com.google.android.gms.location.LocationServices

// 1. REAL GOOGLE SEARCH APP (Web, Images, Videos, News + History)
@Composable
fun GoogleSearchApp(viewModel: ProEduViewModel) {
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var searchCategory by remember { mutableStateOf("ALL") }
    var activeUrl by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun executeSearch(q: String, cat: String) {
        val clean = q.trim()
        if (clean.isEmpty()) return
        viewModel.addSearchHistory(clean)
        val encoded = Uri.encode(clean)
        val tbm = when (cat) {
            "IMAGES" -> "&tbm=isch"
            "VIDEOS" -> "&tbm=vid"
            "NEWS" -> "&tbm=nws"
            else -> ""
        }
        val url = "https://www.google.com/search?q=$encoded$tbm"
        activeUrl = url
        webViewRef?.loadUrl(url)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Google (real web results)...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { executeSearch(query, searchCategory) },
                            modifier = Modifier.testTag("google_search_submit")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Search")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { executeSearch(query, searchCategory) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val cats = listOf("ALL" to "Web", "IMAGES" to "Images", "VIDEOS" to "Videos", "NEWS" to "News")
                    items(cats) { (code, label) ->
                        FilterChip(
                            selected = searchCategory == code,
                            onClick = {
                                searchCategory = code
                                if (query.isNotBlank()) executeSearch(query, code)
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(3.dp))
        }

        if (activeUrl == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("Recent Searches", style = MaterialTheme.typography.titleMedium)
                }
                items(searchHistory) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                query = item
                                executeSearch(item, searchCategory)
                            }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(item, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        } else {
            EmbeddedLiveWebView(
                initialUrl = activeUrl!!,
                onWebViewCreated = { webViewRef = it },
                onProgressChanged = { progress = it },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    }
}

// 2. GMAIL & PRO EDU APP MAIL INTEGRATION
@Composable
fun GmailIntegrationApp(
    viewModel: ProEduViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val messagesUi by viewModel.messagesState.collectAsStateWithLifecycle()
    val appMails = (messagesUi as? UiState.Success)?.data
        ?.filter { it.channel == "APP_MAIL" }
        ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
        .orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var composeTo by remember { mutableStateOf("") }
    var composeSubject by remember { mutableStateOf("") }
    var composeBody by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(100) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Account & Auth") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Gmail Web") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Pro Edu Mail") })
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldSignal)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Authenticated Google Session", style = MaterialTheme.typography.titleMedium)
                                }
                                Text("Account: ${viewModel.userEmail ?: "Signed in"}", style = MaterialTheme.typography.bodyLarge)
                                Text("Display Name: ${viewModel.userDisplayName ?: "Google User"}", style = MaterialTheme.typography.bodyMedium)
                                Text("Session UID: ${viewModel.currentUserId.take(12)}...", style = MaterialTheme.typography.labelSmall)

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://mail.google.com")))
                                            }
                                        },
                                        modifier = Modifier.testTag("gmail_open_external_browser")
                                    ) {
                                        Text("Open Gmail")
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        modifier = Modifier.testTag("gmail_switch_account")
                                    ) {
                                        Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Switch / Sign Out")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Google Account Registration", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Need a new Google Account? Open Google's official registration portal. Phone verification and security checks are enforced directly by Google and are never bypassed.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://accounts.google.com/signup")))
                                        }
                                    }
                                ) {
                                    Text("Official Google Sign Up")
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("OAuth & Security Policy Transparency", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "Google blocks embedded WebView password entry for security (disallowed_useragent). Tap 'Open Gmail' above to authenticate in the host external browser, or use 'Pro Edu Mail' for private application-managed workspace memos (explicitly separate from Gmail).",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                if (progress in 1..99) {
                    LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(3.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Official Gmail Web", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://mail.google.com")))
                            }
                        }
                    ) {
                        Text("External Browser")
                    }
                }
                EmbeddedLiveWebView(
                    initialUrl = "https://mail.google.com",
                    onProgressChanged = { progress = it },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Pro Edu App Mail Workspace (Application-managed cloud drafts/sent records — NOT a @gmail.com SMTP server).",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = composeTo,
                            onValueChange = { composeTo = it },
                            label = { Text("Recipient Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = composeSubject,
                            onValueChange = { composeSubject = it },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = composeBody,
                            onValueChange = { composeBody = it },
                            label = { Text("Message Body") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (composeTo.isNotBlank() && composeBody.isNotBlank()) {
                                        viewModel.sendMessage(
                                            recipientName = composeTo,
                                            recipientAddress = composeTo,
                                            body = composeBody,
                                            channel = "APP_MAIL",
                                            subject = composeSubject
                                        )
                                        composeTo = ""
                                        composeSubject = ""
                                        composeBody = ""
                                    }
                                },
                                modifier = Modifier.testTag("app_mail_save_button")
                            ) {
                                Text("Save to App Mail")
                            }
                            OutlinedButton(
                                onClick = {
                                    val mailto = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${composeTo.trim()}")).apply {
                                        putExtra(Intent.EXTRA_SUBJECT, composeSubject)
                                        putExtra(Intent.EXTRA_TEXT, composeBody)
                                    }
                                    runCatching { context.startActivity(mailto) }
                                }
                            ) {
                                Text("Send via Mail App")
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Text("Saved Workspace Messages (${appMails.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(appMails, key = { it.id }) { msg ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("To: ${msg.recipientAddress}", style = MaterialTheme.typography.labelLarge)
                                if (msg.subject.isNotBlank()) {
                                    Text(msg.subject, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

// 3. REAL YOUTUBE INTEGRATION
@Composable
fun YouTubeApp(viewModel: ProEduViewModel) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf("https://m.youtube.com") }
    var progress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun loadYt(url: String) {
        currentUrl = url
        webViewRef?.loadUrl(url)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search YouTube videos & channels...") },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (query.isNotBlank()) {
                                    loadYt("https://m.youtube.com/results?search_query=${Uri.encode(query.trim())}")
                                }
                            }
                        ),
                        modifier = Modifier.weight(1f).testTag("youtube_search_input")
                    )
                    IconButton(
                        onClick = {
                            val label = query.ifBlank { "YouTube Video" }
                            viewModel.saveWebVideoLink(label, currentUrl)
                        },
                        modifier = Modifier.testTag("youtube_save_video_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Install Video to Virtual Videos")
                    }
                    IconButton(onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, currentUrl)
                        }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Video")) }
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Video")
                    }
                    IconButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl))) }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in External YouTube")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val shortcuts = listOf(
                        "Home" to "https://m.youtube.com",
                        "Shorts" to "https://m.youtube.com/shorts",
                        "Trending" to "https://m.youtube.com/feed/trending",
                        "Subscriptions" to "https://m.youtube.com/feed/subscriptions",
                        "Library" to "https://m.youtube.com/feed/library"
                    )
                    items(shortcuts) { (label, url) ->
                        FilterChip(
                            selected = currentUrl.startsWith(url),
                            onClick = { loadYt(url) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(3.dp))
        }

        EmbeddedLiveWebView(
            initialUrl = currentUrl,
            onWebViewCreated = { webViewRef = it },
            onProgressChanged = { progress = it },
            onPageUpdated = { _, url -> currentUrl = url },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}

// 4. GOOGLE MAPS WITH REAL GPS LOCATION PERMISSION
@SuppressLint("MissingPermission")
@Composable
fun GoogleMapsApp(viewModel: ProEduViewModel) {
    val context = LocalContext.current
    var searchLocation by remember { mutableStateOf("") }
    var gpsStatus by remember { mutableStateOf("GPS: Tap locate to check real device coordinates") }
    var mapUrl by remember { mutableStateOf("https://www.google.com/maps") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun fetchLastLocation() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            gpsStatus = "Location permission denied by user."
            return
        }
        val fused = LocationServices.getFusedLocationProviderClient(context)
        fused.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    gpsStatus = "Real GPS: %.5f, %.5f (±%.0fm)".format(loc.latitude, loc.longitude, loc.accuracy)
                    val target = "https://www.google.com/maps/search/?api=1&query=${loc.latitude},${loc.longitude}"
                    mapUrl = target
                    webViewRef?.loadUrl(target)
                } else {
                    gpsStatus = "GPS hardware returned no cached fix yet."
                }
            }
            .addOnFailureListener { e ->
                gpsStatus = "GPS error: ${e.localizedMessage}"
                ErrorMonitor.logWarning(LogCategory.APP, "GoogleMaps", gpsStatus)
            }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchLastLocation()
        } else {
            gpsStatus = "Location permission not granted (Virtual Region is NOT used as GPS)."
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = searchLocation,
                        onValueChange = { searchLocation = it },
                        placeholder = { Text("Search places or directions...") },
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (searchLocation.isNotBlank()) {
                                    val u = "https://www.google.com/maps/search/?api=1&query=${Uri.encode(searchLocation.trim())}"
                                    mapUrl = u
                                    webViewRef?.loadUrl(u)
                                }
                            }
                        ),
                        modifier = Modifier.weight(1f).testTag("maps_search_input")
                    )
                    IconButton(
                        onClick = {
                            if (searchLocation.isNotBlank()) {
                                val u = "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(searchLocation.trim())}"
                                mapUrl = u
                                webViewRef?.loadUrl(u)
                            }
                        },
                        modifier = Modifier.testTag("maps_directions_button")
                    ) {
                        Icon(Icons.Default.Directions, contentDescription = "Directions")
                    }
                    IconButton(
                        onClick = {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.testTag("maps_gps_locate_button")
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Real GPS Location")
                    }
                }
                Text(gpsStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        EmbeddedLiveWebView(
            initialUrl = mapUrl,
            onWebViewCreated = { webViewRef = it },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}

// 5. OFFICIAL GOOGLE WEB PORTAL (Drive, Photos, Keep, Translate, Account Settings)
@Composable
fun OfficialWebServiceApp(
    title: String,
    serviceUrl: String,
    subtitle: String
) {
    val context = LocalContext.current
    var progress by remember { mutableIntStateOf(100) }
    var currentUrl by remember { mutableStateOf(serviceUrl) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl))) }
                    }
                ) {
                    Text("Open External")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(3.dp))
        }

        EmbeddedLiveWebView(
            initialUrl = serviceUrl,
            onProgressChanged = { progress = it },
            onPageUpdated = { _, url -> currentUrl = url },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}
