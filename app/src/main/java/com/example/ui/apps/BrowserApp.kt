package com.example.ui.apps

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ErrorMonitor
import com.example.core.LogCategory
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState

private enum class BrowserDrawerPanel { NONE, TABS, BOOKMARKS, HISTORY, DOWNLOADS }

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ChromeBrowserApp(viewModel: ProEduViewModel) {
    val context = LocalContext.current
    val tabs by viewModel.browserTabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val history by viewModel.browserHistory.collectAsStateWithLifecycle()
    val downloads by viewModel.browserDownloads.collectAsStateWithLifecycle()
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val bookmarks = (bookmarksUi as? UiState.Success)?.data.orEmpty()

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var addressInput by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }
    var loadProgress by remember { mutableIntStateOf(100) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var panel by remember { mutableStateOf(BrowserDrawerPanel.NONE) }
    var webViewRef by remember(activeTab.id) { mutableStateOf<WebView?>(null) }
    var showInstallAppDialog by remember { mutableStateOf(false) }

    LaunchedEffect(activeTab.url) {
        val wv = webViewRef
        if (wv != null && wv.url != activeTab.url && activeTab.url.startsWith("http")) {
            wv.loadUrl(activeTab.url)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Chrome Top Address & Navigation Toolbar
        Surface(
            color = if (activeTab.incognito) Color(0xFF1F1630) else MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedTextField(
                        value = addressInput,
                        onValueChange = { addressInput = it },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = if (activeTab.incognito) Icons.Default.Shield else Icons.Default.Lock,
                                contentDescription = "HTTPS / Privacy",
                                tint = if (activeTab.incognito) Color(0xFFC084FC) else Color(0xFF10B981),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        placeholder = { Text("Search Google or type URL") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                val target = viewModel.normalizeUrlOrSearch(addressInput)
                                pageError = null
                                viewModel.updateActiveTabMeta(activeTab.id, target, target)
                                webViewRef?.loadUrl(target)
                            }
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chrome_address_bar")
                    )

                    IconButton(
                        onClick = {
                            panel = if (panel == BrowserDrawerPanel.TABS) BrowserDrawerPanel.NONE else BrowserDrawerPanel.TABS
                        },
                        modifier = Modifier.testTag("chrome_tabs_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Tab, contentDescription = "Tabs")
                            Text(
                                text = tabs.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Controls Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row {
                        IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Browser Back", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Browser Forward", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { pageError = null; webViewRef?.reload() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reload", modifier = Modifier.size(20.dp))
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { showInstallAppDialog = true },
                            modifier = Modifier.testTag("chrome_install_app_button")
                        ) {
                            Icon(
                                Icons.Default.InstallMobile,
                                contentDescription = "Install Website as Virtual App",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.addBookmark(activeTab.title, activeTab.url)
                            },
                            modifier = Modifier.testTag("chrome_bookmark_add")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = "Add Bookmark", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { panel = if (panel == BrowserDrawerPanel.BOOKMARKS) BrowserDrawerPanel.NONE else BrowserDrawerPanel.BOOKMARKS }) {
                            Icon(Icons.Default.Bookmark, contentDescription = "Bookmarks", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { panel = if (panel == BrowserDrawerPanel.HISTORY) BrowserDrawerPanel.NONE else BrowserDrawerPanel.HISTORY }) {
                            Icon(Icons.Default.History, contentDescription = "History", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { panel = if (panel == BrowserDrawerPanel.DOWNLOADS) BrowserDrawerPanel.NONE else BrowserDrawerPanel.DOWNLOADS }) {
                            Icon(Icons.Default.Download, contentDescription = "Downloads", modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeTab.url)))
                                }
                            },
                            modifier = Modifier.testTag("chrome_open_external")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in External Browser", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier.fillMaxWidth().height(3.dp)
            )
        }

        if (pageError != null) {
            Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pageError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { pageError = null; webViewRef?.reload() }) { Text("Retry") }
                }
            }
        }

        // Panel Overlays OR Live WebView
        if (panel != BrowserDrawerPanel.NONE) {
            BrowserUtilityPanel(
                panel = panel,
                tabs = tabs,
                activeTabId = activeTab.id,
                bookmarks = bookmarks,
                history = history,
                downloads = downloads,
                onSelectPanel = { panel = it },
                onClosePanel = { panel = BrowserDrawerPanel.NONE },
                onNewTab = { incognito ->
                    viewModel.addBrowserTab("https://www.google.com", incognito)
                    panel = BrowserDrawerPanel.NONE
                },
                onSelectTab = {
                    viewModel.selectBrowserTab(it)
                    panel = BrowserDrawerPanel.NONE
                },
                onCloseTab = viewModel::closeBrowserTab,
                onNavigateUrl = { url ->
                    viewModel.updateActiveTabMeta(activeTab.id, url, url)
                    webViewRef?.loadUrl(url)
                    panel = BrowserDrawerPanel.NONE
                },
                onDeleteBookmark = viewModel::deleteBookmark,
                onInstallDownloadAsApp = { label, url ->
                    viewModel.installWebAppToVirtualDevice(label, url, launchImmediately = true)
                    panel = BrowserDrawerPanel.NONE
                },
                onInstallDownloadAsVideo = { label, url ->
                    viewModel.downloadDirectVideo(url, label)
                    panel = BrowserDrawerPanel.NONE
                }
            )
        } else {
            key(activeTab.id) {
                EmbeddedLiveWebView(
                    initialUrl = activeTab.url,
                    incognito = activeTab.incognito,
                    onWebViewCreated = { webViewRef = it },
                    onProgressChanged = { loadProgress = it },
                    onPageUpdated = { title, url ->
                        addressInput = url
                        viewModel.updateActiveTabMeta(activeTab.id, title, url)
                    },
                    onDownloadRequested = { url, mime ->
                        viewModel.recordDownload(url, mime)
                    },
                    onLoadError = { err ->
                        pageError = err
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        }
    }

    if (showInstallAppDialog) {
        var installName by remember(activeTab.id, activeTab.title) {
            mutableStateOf(activeTab.title.ifBlank { Uri.parse(activeTab.url).host ?: "Web App" })
        }
        AlertDialog(
            onDismissRequest = { showInstallAppDialog = false },
            title = { Text("Install App to Virtual Device") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = installName,
                        onValueChange = { installName = it },
                        label = { Text("App Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = activeTab.url,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Adds an app icon to your Virtual Home Screen & App Drawer and lets you run it as a standalone virtual app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        viewModel.saveWebVideoLink(installName, activeTab.url)
                        showInstallAppDialog = false
                    }) { Text("Save Video") }
                    Button(
                        onClick = {
                            viewModel.installWebAppToVirtualDevice(installName, activeTab.url, launchImmediately = true)
                            showInstallAppDialog = false
                        },
                        modifier = Modifier.testTag("chrome_confirm_install_app")
                    ) { Text("Install & Run") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showInstallAppDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EmbeddedLiveWebView(
    initialUrl: String,
    incognito: Boolean = false,
    onWebViewCreated: (WebView) -> Unit = {},
    onProgressChanged: (Int) -> Unit = {},
    onPageUpdated: (String, String) -> Unit = { _, _ -> },
    onDownloadRequested: (String, String) -> Unit = { _, _ -> },
    onLoadError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = !incognito
                    databaseEnabled = !incognito
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = if (incognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                }
                CookieManager.getInstance().setAcceptCookie(!incognito)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, !incognito)
                setDownloadListener { url, _, _, mimetype, _ ->
                    onDownloadRequested(url, mimetype.orEmpty())
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        onProgressChanged(newProgress)
                    }
                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        val curUrl = view?.url ?: initialUrl
                        onPageUpdated(title.orEmpty(), curUrl)
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val url = request?.url?.toString() ?: return false
                        if (url.startsWith("http://") || url.startsWith("https://")) {
                            return false
                        }
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        return true
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (url != null) {
                            onPageUpdated(view?.title.orEmpty(), url)
                        }
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            val desc = error?.description?.toString() ?: "Page failed to load"
                            ErrorMonitor.logError(
                                category = LogCategory.BROWSER,
                                component = "Chrome WebView",
                                message = "${request.url}: $desc",
                                possibleCause = "Offline device, DNS issue, or blocked remote host.",
                                recommendedFix = "Check connectivity or tap Open in External Browser."
                            )
                            onLoadError(desc)
                        }
                    }
                }
                onWebViewCreated(this)
                loadUrl(initialUrl)
            }
        }
    )
}

@Composable
private fun BrowserUtilityPanel(
    panel: BrowserDrawerPanel,
    tabs: List<com.example.viewmodel.BrowserTabState>,
    activeTabId: String,
    bookmarks: List<com.example.data.BookmarkItem>,
    history: List<com.example.viewmodel.BrowserHistoryEntry>,
    downloads: List<com.example.viewmodel.BrowserDownloadEntry>,
    onSelectPanel: (BrowserDrawerPanel) -> Unit,
    onClosePanel: () -> Unit,
    onNewTab: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNavigateUrl: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onInstallDownloadAsApp: (String, String) -> Unit,
    onInstallDownloadAsVideo: (String, String) -> Unit
) {
    val tabIndex = when (panel) {
        BrowserDrawerPanel.TABS -> 0
        BrowserDrawerPanel.BOOKMARKS -> 1
        BrowserDrawerPanel.HISTORY -> 2
        BrowserDrawerPanel.DOWNLOADS -> 3
        BrowserDrawerPanel.NONE -> 0
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { onSelectPanel(BrowserDrawerPanel.TABS) }, text = { Text("Tabs (${tabs.size})") })
            Tab(selected = tabIndex == 1, onClick = { onSelectPanel(BrowserDrawerPanel.BOOKMARKS) }, text = { Text("Saved") })
            Tab(selected = tabIndex == 2, onClick = { onSelectPanel(BrowserDrawerPanel.HISTORY) }, text = { Text("History") })
            Tab(selected = tabIndex == 3, onClick = { onSelectPanel(BrowserDrawerPanel.DOWNLOADS) }, text = { Text("Downloads") })
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (panel == BrowserDrawerPanel.TABS) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onNewTab(false) }, modifier = Modifier.testTag("chrome_new_tab")) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("New Tab")
                    }
                    TextButton(onClick = { onNewTab(true) }, modifier = Modifier.testTag("chrome_new_incognito_tab")) {
                        Icon(Icons.Default.Shield, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Private Tab")
                    }
                }
            } else {
                Spacer(Modifier.width(4.dp))
            }
            TextButton(onClick = onClosePanel) { Text("Back to Page") }
        }
        HorizontalDivider()

        LazyColumn(
            modifier = Modifier.weight(1f).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (panel) {
                BrowserDrawerPanel.TABS -> {
                    items(tabs, key = { it.id }) { tab ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (tab.id == activeTabId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable { onSelectTab(tab.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = (if (tab.incognito) "[Private] " else "") + tab.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tab.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onCloseTab(tab.id) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Close Tab")
                                }
                            }
                        }
                    }
                }
                BrowserDrawerPanel.BOOKMARKS -> {
                    items(bookmarks, key = { it.id }) { bm ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable { onNavigateUrl(bm.url) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    Text(bm.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove bookmark")
                                }
                            }
                        }
                    }
                }
                BrowserDrawerPanel.HISTORY -> {
                    items(history, key = { it.id }) { h ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable { onNavigateUrl(h.url) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(h.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text(h.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                BrowserDrawerPanel.DOWNLOADS -> {
                    if (downloads.isEmpty()) {
                        item { Text("No downloads recorded in this session.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(downloads, key = { it.id }) { dl ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(dl.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(dl.url, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (dl.isVideo) {
                                            Button(onClick = { onInstallDownloadAsVideo(dl.label, dl.url) }) {
                                                Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Install Video")
                                            }
                                        }
                                        TextButton(onClick = { onInstallDownloadAsApp(dl.label, dl.url) }) {
                                            Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Install as App")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                BrowserDrawerPanel.NONE -> Unit
            }
        }
    }
}
