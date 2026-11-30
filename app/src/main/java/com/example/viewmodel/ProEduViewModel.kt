package com.example.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DiagnosticTestResult
import com.example.core.ErrorMonitor
import com.example.core.HostRootStatus
import com.example.core.IncomingVirtualInstall
import com.example.core.LogCategory
import com.example.core.NetworkDiagnosticsEngine
import com.example.core.PublicIpInfo
import com.example.core.RegionPreset
import com.example.core.VirtualPackageHelper
import com.example.data.AlarmItem
import com.example.data.BookmarkItem
import com.example.data.CalcHistoryItem
import com.example.data.CalendarEventItem
import com.example.data.CallLogItem
import com.example.data.ContactItem
import com.example.data.MessageItem
import com.example.data.NoteItem
import com.example.data.ProEduRepository
import com.example.data.UserDeviceProfile
import com.example.data.VirtualFileItem
import com.example.ui.shell.VirtualApp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class BrowserTabState(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "https://www.google.com",
    val incognito: Boolean = false
)

data class BrowserHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class GalleryPhotoItem(
    val id: String,
    val label: String,
    val uri: Uri,
    val isLocalFile: Boolean = false,
    val filePath: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class VirtualVideoItem(
    val id: String,
    val title: String,
    val localPath: String? = null,
    val remoteUrl: String? = null,
    val sizeBytes: Long = 0L,
    val sourceLabel: String = "Virtual Device",
    val timestampMs: Long = System.currentTimeMillis()
)

data class BrowserDownloadEntry(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val url: String,
    val isApk: Boolean = false,
    val isVideo: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ShellUiState(
    val activeApp: VirtualApp? = null,
    val activeRunningWebApp: BookmarkItem? = null,
    val recentApps: List<VirtualApp> = emptyList(),
    val appDrawerOpen: Boolean = false,
    val recentsOpen: Boolean = false,
    val quickSettingsOpen: Boolean = false,
    val googleFolderOpen: Boolean = false,
    val inspectingApp: VirtualApp? = null,
    val homePageAppsOrder: List<VirtualApp> = VirtualApp.homePage1Apps,
    val wifiSimulatedToggle: Boolean = true,
    val bluetoothSimulatedToggle: Boolean = false,
    val airplaneModeToggle: Boolean = false,
    val brightnessLevel: Float = 0.85f,
    val actionFeedback: String? = null
)

class ProEduViewModel(
    private val appContext: Context,
    private val repository: ProEduRepository,
    private val diagnosticsEngine: NetworkDiagnosticsEngine,
    private val databaseId: String,
    val currentUserId: String,
    val userDisplayName: String?,
    val userEmail: String?,
    private val photosDir: File,
    private val videosDir: File
) : ViewModel() {

    private val virtualPrefs = appContext.getSharedPreferences("proedu_virtual_os_$currentUserId", Context.MODE_PRIVATE)

    private val _shell = MutableStateFlow(ShellUiState())
    val shell: StateFlow<ShellUiState> = _shell.asStateFlow()

    // --- Cloud-Synced User Profile & Regional Settings ---
    val profileState: StateFlow<UiState<UserDeviceProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserDeviceProfile?, UiState<UserDeviceProfile>> { prof ->
            UiState.Success(
                prof ?: UserDeviceProfile(
                    userId = currentUserId,
                    displayName = userDisplayName.orEmpty(),
                    email = userEmail.orEmpty()
                )
            )
        }
        .catch { error -> handleStreamError("profile", error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(
                UserDeviceProfile(
                    userId = currentUserId,
                    displayName = userDisplayName.orEmpty(),
                    email = userEmail.orEmpty()
                )
            )
        )

    val notesState: StateFlow<UiState<List<NoteItem>>> = repository.observeNotes(currentUserId)
        .toUiStateFlow("notes")

    val contactsState: StateFlow<UiState<List<ContactItem>>> = repository.observeContacts(currentUserId)
        .toUiStateFlow("contacts")

    val bookmarksState: StateFlow<UiState<List<BookmarkItem>>> = repository.observeBookmarks(currentUserId)
        .toUiStateFlow("bookmarks")

    val calcHistoryState: StateFlow<UiState<List<CalcHistoryItem>>> = repository.observeCalcHistory(currentUserId)
        .toUiStateFlow("calc_history")

    val eventsState: StateFlow<UiState<List<CalendarEventItem>>> = repository.observeEvents(currentUserId)
        .toUiStateFlow("events")

    val alarmsState: StateFlow<UiState<List<AlarmItem>>> = repository.observeAlarms(currentUserId)
        .toUiStateFlow("alarms")

    val filesState: StateFlow<UiState<List<VirtualFileItem>>> = repository.observeFiles(currentUserId)
        .toUiStateFlow("files")

    val callLogsState: StateFlow<UiState<List<CallLogItem>>> = repository.observeCallLogs(currentUserId)
        .toUiStateFlow("call_logs")

    val messagesState: StateFlow<UiState<List<MessageItem>>> = repository.observeMessages(currentUserId)
        .toUiStateFlow("messages")

    // --- Persistent Multi-Tab Browser State ---
    private val initialTab = BrowserTabState(title = "Google", url = "https://www.google.com")
    private val _browserTabs = MutableStateFlow(listOf(initialTab))
    val browserTabs: StateFlow<List<BrowserTabState>> = _browserTabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(initialTab.id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _browserHistory = MutableStateFlow<List<BrowserHistoryEntry>>(emptyList())
    val browserHistory: StateFlow<List<BrowserHistoryEntry>> = _browserHistory.asStateFlow()

    private val _browserDownloads = MutableStateFlow<List<BrowserDownloadEntry>>(emptyList())
    val browserDownloads: StateFlow<List<BrowserDownloadEntry>> = _browserDownloads.asStateFlow()

    private val _searchHistory = MutableStateFlow(
        listOf("Android Jetpack Compose", "Sydney Australia time", "Open educational resources")
    )
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    // --- Gallery Local + Picked Photos ---
    private val _galleryPhotos = MutableStateFlow<List<GalleryPhotoItem>>(emptyList())
    val galleryPhotos: StateFlow<List<GalleryPhotoItem>> = _galleryPhotos.asStateFlow()

    // --- Virtual Videos (Local Downloaded/Imported) ---
    private val _localVideos = MutableStateFlow<List<VirtualVideoItem>>(emptyList())
    val localVideos: StateFlow<List<VirtualVideoItem>> = _localVideos.asStateFlow()

    private val _videoDownloadProgress = MutableStateFlow<Float?>(null)
    val videoDownloadProgress: StateFlow<Float?> = _videoDownloadProgress.asStateFlow()

    // --- Incoming Telegram / External Share Install Queue ---
    private val _pendingIncomingInstall = MutableStateFlow<IncomingVirtualInstall?>(null)
    val pendingIncomingInstall: StateFlow<IncomingVirtualInstall?> = _pendingIncomingInstall.asStateFlow()

    // --- Virtual Device Root / Superuser Manager ---
    private val _virtualRootEnabled = MutableStateFlow(virtualPrefs.getBoolean("virtual_root_enabled", true))
    val virtualRootEnabled: StateFlow<Boolean> = _virtualRootEnabled.asStateFlow()

    private val _rootGrantedApps = MutableStateFlow(
        virtualPrefs.getStringSet(
            "root_granted_apps",
            setOf("App Store", "Files", "Chrome", "Videos", "Diagnostics", "Root Access")
        ).orEmpty()
    )
    val rootGrantedApps: StateFlow<Set<String>> = _rootGrantedApps.asStateFlow()

    val hostRootStatus: HostRootStatus = VirtualPackageHelper.detectHostRootIndicators()

    private val _rootShellLines = MutableStateFlow(
        listOf(
            "Pro Edu Virtual Android OS • Superuser Shell v2.4",
            "Type 'help' for commands or tap a quick command chip below."
        )
    )
    val rootShellLines: StateFlow<List<String>> = _rootShellLines.asStateFlow()

    // --- Real Network & Diagnostics State ---
    private val _publicIpInfo = MutableStateFlow(PublicIpInfo())
    val publicIpInfo: StateFlow<PublicIpInfo> = _publicIpInfo.asStateFlow()

    private val _diagnosticResults = MutableStateFlow<List<DiagnosticTestResult>>(emptyList())
    val diagnosticResults: StateFlow<List<DiagnosticTestResult>> = _diagnosticResults.asStateFlow()

    private val _isRunningDiagnostics = MutableStateFlow(false)
    val isRunningDiagnostics: StateFlow<Boolean> = _isRunningDiagnostics.asStateFlow()

    private val _exportedBackupJson = MutableStateFlow<String?>(null)
    val exportedBackupJson: StateFlow<String?> = _exportedBackupJson.asStateFlow()

    init {
        ErrorMonitor.logInfo(LogCategory.SYSTEM, "ProEduOS", "Booted virtual smartphone session for ${userEmail ?: currentUserId}")
        viewModelScope.launch {
            repository.ensureUserProfileExists(userDisplayName, userEmail)
        }
        refreshLocalCapturedPhotos()
        refreshLocalVideos()
        refreshPublicIp()
    }

    private fun <T> Flow<List<T>>.toUiStateFlow(label: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error -> handleStreamError(label, error) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<UiState<T>>.handleStreamError(
        label: String,
        error: Throwable
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to sync $label"))
    }

    // --- OS Shell & Navigation ---
    fun launchApp(app: VirtualApp) {
        ErrorMonitor.logInfo(LogCategory.APP, "AppLauncher", "Opened ${app.title}")
        _shell.update { s ->
            val updatedRecents = listOf(app) + s.recentApps.filterNot { it == app }
            s.copy(
                activeApp = app,
                activeRunningWebApp = null,
                recentApps = updatedRecents.take(12),
                appDrawerOpen = false,
                recentsOpen = false,
                quickSettingsOpen = false,
                googleFolderOpen = false,
                inspectingApp = null
            )
        }
    }

    fun launchInstalledWebApp(app: BookmarkItem) {
        ErrorMonitor.logInfo(LogCategory.APP, "VirtualRuntime", "Running installed app: ${app.title}")
        _shell.update { s ->
            s.copy(
                activeApp = null,
                activeRunningWebApp = app,
                appDrawerOpen = false,
                recentsOpen = false,
                quickSettingsOpen = false,
                googleFolderOpen = false,
                inspectingApp = null
            )
        }
    }

    fun goHome() {
        _shell.update {
            it.copy(
                activeApp = null,
                activeRunningWebApp = null,
                appDrawerOpen = false,
                recentsOpen = false,
                quickSettingsOpen = false,
                googleFolderOpen = false,
                inspectingApp = null
            )
        }
    }

    fun handleSystemBack(): Boolean {
        val s = _shell.value
        return when {
            s.inspectingApp != null -> {
                _shell.update { it.copy(inspectingApp = null) }
                true
            }
            s.quickSettingsOpen -> {
                _shell.update { it.copy(quickSettingsOpen = false) }
                true
            }
            s.googleFolderOpen -> {
                _shell.update { it.copy(googleFolderOpen = false) }
                true
            }
            s.recentsOpen -> {
                _shell.update { it.copy(recentsOpen = false) }
                true
            }
            s.appDrawerOpen -> {
                _shell.update { it.copy(appDrawerOpen = false) }
                true
            }
            s.activeRunningWebApp != null -> {
                goHome()
                true
            }
            s.activeApp != null -> {
                goHome()
                true
            }
            else -> false
        }
    }

    fun setAppDrawerOpen(open: Boolean) {
        _shell.update {
            it.copy(
                appDrawerOpen = open,
                recentsOpen = false,
                quickSettingsOpen = false,
                googleFolderOpen = false
            )
        }
    }

    fun toggleRecents() {
        _shell.update {
            it.copy(
                recentsOpen = !it.recentsOpen,
                appDrawerOpen = false,
                quickSettingsOpen = false,
                googleFolderOpen = false
            )
        }
    }

    fun setQuickSettingsOpen(open: Boolean) {
        _shell.update { it.copy(quickSettingsOpen = open) }
    }

    fun setGoogleFolderOpen(open: Boolean) {
        _shell.update { it.copy(googleFolderOpen = open) }
    }

    fun inspectApp(app: VirtualApp?) {
        _shell.update { it.copy(inspectingApp = app) }
    }

    fun closeRecentApp(app: VirtualApp) {
        _shell.update { s ->
            val remaining = s.recentApps.filterNot { it == app }
            s.copy(
                recentApps = remaining,
                activeApp = if (s.activeApp == app) null else s.activeApp
            )
        }
    }

    fun closeAllRecents() {
        _shell.update {
            it.copy(recentApps = emptyList(), activeApp = null, recentsOpen = false)
        }
    }

    fun reorderHomeApp(fromIndex: Int, toIndex: Int) {
        _shell.update { s ->
            val list = s.homePageAppsOrder.toMutableList()
            if (fromIndex in list.indices && toIndex in list.indices) {
                val moved = list.removeAt(fromIndex)
                list.add(toIndex, moved)
            }
            s.copy(homePageAppsOrder = list)
        }
    }

    fun setQuickToggles(wifi: Boolean? = null, bluetooth: Boolean? = null, airplane: Boolean? = null, brightness: Float? = null) {
        _shell.update {
            it.copy(
                wifiSimulatedToggle = wifi ?: it.wifiSimulatedToggle,
                bluetoothSimulatedToggle = bluetooth ?: it.bluetoothSimulatedToggle,
                airplaneModeToggle = airplane ?: it.airplaneModeToggle,
                brightnessLevel = brightness ?: it.brightnessLevel
            )
        }
    }

    fun showFeedback(message: String) {
        _shell.update { it.copy(actionFeedback = message) }
    }

    fun clearFeedback() {
        _shell.update { it.copy(actionFeedback = null) }
    }

    // --- Profile / Region / Wallpaper Mutations ---
    fun applyRegionPreset(preset: RegionPreset) {
        viewModelScope.launch {
            val res = repository.updateProfileFields(
                mapOf(
                    "country" to preset.country,
                    "locale" to preset.locale,
                    "language" to preset.language,
                    "timeZoneId" to preset.timeZoneId,
                    "dateFormat" to preset.dateFormat,
                    "use24Hour" to preset.use24Hour,
                    "currencyCode" to preset.currencyCode,
                    "tempUnit" to preset.tempUnit,
                    "measurementSystem" to preset.measurementSystem,
                    "numberFormat" to preset.numberFormat
                )
            )
            if (res.isSuccess) showFeedback("Region set to ${preset.label}")
            else showFeedback("Failed to update region: ${res.exceptionOrNull()?.localizedMessage}")
        }
    }

    fun updateProfileSetting(key: String, value: Any) {
        viewModelScope.launch {
            val res = repository.updateProfileFields(mapOf(key to value))
            if (res.isFailure) {
                showFeedback("Save failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    // --- Browser Tab Management ---
    fun openUrlInChrome(rawUrl: String, openNewTab: Boolean = false, incognito: Boolean = false) {
        val normalized = normalizeUrlOrSearch(rawUrl)
        if (openNewTab) {
            val tab = BrowserTabState(title = normalized, url = normalized, incognito = incognito)
            _browserTabs.update { it + tab }
            _activeTabId.value = tab.id
        } else {
            val currentId = _activeTabId.value
            _browserTabs.update { tabs ->
                tabs.map { if (it.id == currentId) it.copy(url = normalized) else it }
            }
        }
        launchApp(VirtualApp.CHROME)
    }

    fun addBrowserTab(url: String = "https://www.google.com", incognito: Boolean = false) {
        val tab = BrowserTabState(
            title = if (incognito) "Private Tab" else "New Tab",
            url = url,
            incognito = incognito
        )
        _browserTabs.update { it + tab }
        _activeTabId.value = tab.id
    }

    fun selectBrowserTab(tabId: String) {
        _activeTabId.value = tabId
    }

    fun closeBrowserTab(tabId: String) {
        _browserTabs.update { tabs ->
            val remaining = tabs.filterNot { it.id == tabId }
            if (remaining.isEmpty()) {
                val fresh = BrowserTabState(title = "Google", url = "https://www.google.com")
                _activeTabId.value = fresh.id
                listOf(fresh)
            } else {
                if (_activeTabId.value == tabId) {
                    _activeTabId.value = remaining.last().id
                }
                remaining
            }
        }
    }

    fun updateActiveTabMeta(tabId: String, title: String, url: String) {
        val tab = _browserTabs.value.firstOrNull { it.id == tabId }
        _browserTabs.update { list ->
            list.map {
                if (it.id == tabId) it.copy(title = title.ifBlank { url }, url = url) else it
            }
        }
        if (tab?.incognito == false && url.startsWith("http")) {
            _browserHistory.update { hist ->
                if (hist.firstOrNull()?.url == url) hist
                else (listOf(BrowserHistoryEntry(title = title.ifBlank { url }, url = url)) + hist).take(100)
            }
        }
    }

    fun recordDownload(url: String, mimeHint: String = "") {
        val label = url.substringAfterLast('/').substringBefore('?').ifBlank { url }
        val lower = "$url $mimeHint".lowercase()
        val isApk = lower.contains(".apk") || lower.contains("package-archive")
        val isVideo = lower.contains(".mp4") || lower.contains(".webm") || lower.contains(".mkv") || lower.contains("video/")
        val entry = BrowserDownloadEntry(label = label, url = url, isApk = isApk, isVideo = isVideo)
        _browserDownloads.update { listOf(entry) + it }
        when {
            isVideo -> showFeedback("Video link detected: open Downloads to install into Virtual Videos")
            isApk -> showFeedback("App package detected: open Downloads to install in Virtual Device")
            else -> showFeedback("Download recorded: $label")
        }
    }

    fun addSearchHistory(query: String) {
        val q = query.trim()
        if (q.isNotBlank()) {
            _searchHistory.update { (listOf(q) + it.filterNot { item -> item.equals(q, true) }).take(25) }
        }
    }

    fun normalizeUrlOrSearch(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return "https://www.google.com"
        if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) return trimmed
        if (!trimmed.contains(" ") && trimmed.contains(".")) return "https://$trimmed"
        return "https://www.google.com/search?q=${Uri.encode(trimmed)}"
    }

    // --- Cloud CRUD Operations ---
    fun saveNote(noteId: String?, title: String, content: String, category: String, pinned: Boolean) {
        viewModelScope.launch {
            val res = repository.saveNote(noteId, title, content, category, pinned)
            if (res.isFailure) showFeedback("Note save error: ${res.exceptionOrNull()?.localizedMessage}")
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
            showFeedback("Note deleted")
        }
    }

    fun saveContact(
        contactId: String?,
        name: String,
        phone: String,
        email: String,
        company: String,
        favorite: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            val res = repository.saveContact(contactId, name, phone, email, company, favorite, notes)
            if (res.isSuccess) showFeedback("Contact saved")
            else showFeedback("Contact error: ${res.exceptionOrNull()?.localizedMessage}")
        }
    }

    fun toggleContactFavorite(contactId: String, favorite: Boolean) {
        viewModelScope.launch { repository.toggleContactFavorite(contactId, favorite) }
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch {
            repository.deleteContact(contactId)
            showFeedback("Contact deleted")
        }
    }

    fun addBookmark(title: String, url: String, folder: String = "Bookmarks", pinnedToHome: Boolean = false) {
        viewModelScope.launch {
            val res = repository.addBookmark(title, url, folder, pinnedToHome)
            if (res.isSuccess) showFeedback(if (pinnedToHome) "Added '$title' to Home" else "Bookmarked '$title'")
            else showFeedback("Bookmark failed: ${res.exceptionOrNull()?.localizedMessage}")
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch {
            repository.deleteBookmark(id)
            showFeedback("Bookmark removed")
        }
    }

    fun saveCalcHistory(expression: String, result: String, scientific: Boolean) {
        viewModelScope.launch {
            repository.addCalcHistory(expression, result, scientific)
        }
    }

    fun deleteCalcHistory(id: String) {
        viewModelScope.launch { repository.deleteCalcHistory(id) }
    }

    fun addCalendarEvent(title: String, dateIso: String, timeLabel: String, description: String, reminderMin: Int) {
        viewModelScope.launch {
            val res = repository.addCalendarEvent(title, dateIso, timeLabel, description, reminderMin)
            if (res.isSuccess) showFeedback("Event added for $dateIso")
            else showFeedback("Event error: ${res.exceptionOrNull()?.localizedMessage}")
        }
    }

    fun deleteCalendarEvent(id: String) {
        viewModelScope.launch { repository.deleteCalendarEvent(id) }
    }

    fun addAlarm(hour: Int, minute: Int, label: String) {
        viewModelScope.launch {
            val res = repository.addAlarm(hour, minute, label)
            if (res.isSuccess) showFeedback("Alarm set for %02d:%02d".format(hour, minute))
        }
    }

    fun toggleAlarm(id: String, enabled: Boolean) {
        viewModelScope.launch { repository.toggleAlarm(id, enabled) }
    }

    fun deleteAlarm(id: String) {
        viewModelScope.launch { repository.deleteAlarm(id) }
    }

    fun createVirtualFile(name: String, folderPath: String, isFolder: Boolean, mimeType: String, contentText: String) {
        viewModelScope.launch {
            val res = repository.createVirtualFile(name, folderPath, isFolder, mimeType, contentText)
            if (res.isSuccess) showFeedback(if (isFolder) "Folder '$name' created" else "File '$name' saved")
            else showFeedback("File error: ${res.exceptionOrNull()?.localizedMessage}")
        }
    }

    fun renameVirtualFile(id: String, newName: String) {
        viewModelScope.launch {
            val res = repository.renameVirtualFile(id, newName)
            if (res.isSuccess) showFeedback("Renamed to $newName")
        }
    }

    fun deleteVirtualFile(id: String) {
        viewModelScope.launch {
            repository.deleteVirtualFile(id)
            showFeedback("Item deleted")
        }
    }

    fun logCall(contactName: String, phoneNumber: String) {
        viewModelScope.launch {
            repository.addCallLog(contactName, phoneNumber, 0)
        }
    }

    fun sendMessage(recipientName: String, recipientAddress: String, body: String, channel: String = "SMS_SIM", subject: String = "") {
        viewModelScope.launch {
            val res = repository.sendMessage(recipientName, recipientAddress, body, channel, subject)
            if (res.isSuccess) showFeedback("Message saved")
            else showFeedback("Message failed: ${res.exceptionOrNull()?.localizedMessage}")
        }
    }

    fun deleteMessage(id: String) {
        viewModelScope.launch { repository.deleteMessage(id) }
    }

    // --- Gallery & Camera Photos ---
    fun refreshLocalCapturedPhotos() {
        if (!photosDir.exists()) photosDir.mkdirs()
        val files = photosDir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".jpg", true) || it.name.endsWith(".png", true)) }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        val capturedItems = files.map { f ->
            GalleryPhotoItem(
                id = "file_${f.name}",
                label = f.name,
                uri = Uri.fromFile(f),
                isLocalFile = true,
                filePath = f.absolutePath,
                timestampMs = f.lastModified()
            )
        }
        _galleryPhotos.update { existing ->
            val picked = existing.filterNot { it.isLocalFile }
            capturedItems + picked
        }
    }

    fun addPickedPhotos(uris: List<Uri>) {
        val newItems = uris.mapIndexed { idx, uri ->
            GalleryPhotoItem(
                id = "picked_${uri}_${System.currentTimeMillis()}_$idx",
                label = uri.lastPathSegment?.substringAfterLast('/') ?: "Imported Photo",
                uri = uri,
                isLocalFile = false
            )
        }
        _galleryPhotos.update { existing ->
            (newItems + existing).distinctBy { it.uri.toString() }
        }
        if (newItems.isNotEmpty()) showFeedback("Added ${newItems.size} photo(s) to Gallery")
    }

    fun deleteGalleryPhoto(photo: GalleryPhotoItem) {
        if (photo.isLocalFile && photo.filePath != null) {
            runCatching { File(photo.filePath).delete() }
        }
        _galleryPhotos.update { list -> list.filterNot { it.id == photo.id } }
        showFeedback("Photo removed from Gallery")
    }

    fun getPhotosDirectory(): File {
        if (!photosDir.exists()) photosDir.mkdirs()
        return photosDir
    }

    // --- Diagnostics & Network ---
    fun refreshPublicIp() {
        viewModelScope.launch {
            _publicIpInfo.value = diagnosticsEngine.fetchRealPublicIp()
        }
    }

    fun runFullDiagnostics() {
        if (_isRunningDiagnostics.value) return
        viewModelScope.launch {
            _isRunningDiagnostics.value = true
            val virtualCountry = (profileState.value as? UiState.Success)?.data?.country ?: "Australia"
            val (ipInfo, results) = diagnosticsEngine.runFullDiagnostics(databaseId, virtualCountry)
            _publicIpInfo.value = ipInfo
            _diagnosticResults.value = results
            _isRunningDiagnostics.value = false
            ErrorMonitor.logInfo(LogCategory.NETWORK, "Diagnostics", "Completed ${results.size} diagnostic checks")
        }
    }

    fun generateBackupExport() {
        viewModelScope.launch {
            val profile = (profileState.value as? UiState.Success)?.data ?: UserDeviceProfile()
            val notes = (notesState.value as? UiState.Success)?.data.orEmpty()
            val contacts = (contactsState.value as? UiState.Success)?.data.orEmpty()
            val bookmarks = (bookmarksState.value as? UiState.Success)?.data.orEmpty()
            val events = (eventsState.value as? UiState.Success)?.data.orEmpty()
            val json = repository.exportBackupJson(profile, notes, contacts, bookmarks, events)
            _exportedBackupJson.value = json
            showFeedback("Cloud backup snapshot exported (${json.length} bytes)")
        }
    }

    fun clearExportedBackup() {
        _exportedBackupJson.value = null
    }

    // --- Virtual App Installation (Browser, Store, Telegram & APK Inspector) ---
    fun installWebAppToVirtualDevice(title: String, rawUrl: String, launchImmediately: Boolean = false) {
        val cleanTitle = title.trim().ifBlank { "Web App" }.take(60)
        val cleanUrl = normalizeUrlOrSearch(rawUrl)
        viewModelScope.launch {
            val res = repository.addBookmark(
                title = cleanTitle,
                url = cleanUrl,
                folder = "Installed Apps",
                pinnedToHome = true
            )
            if (res.isSuccess) {
                ErrorMonitor.logInfo(LogCategory.APP, "VirtualInstaller", "Installed virtual app '$cleanTitle' ($cleanUrl)")
                showFeedback("Installed '$cleanTitle' to Virtual Device")
                if (launchImmediately) {
                    launchInstalledWebApp(
                        BookmarkItem(
                            id = "app_${System.currentTimeMillis()}",
                            userId = currentUserId,
                            title = cleanTitle,
                            url = cleanUrl,
                            folder = "Installed Apps",
                            pinnedToHome = true
                        )
                    )
                }
            } else {
                showFeedback("Install failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun inspectAndQueueApkUri(uri: Uri, sourceLabel: String = "Device / Telegram") {
        viewModelScope.launch {
            val pkg = VirtualPackageHelper.inspectApkUri(appContext, uri, sourceLabel)
            _pendingIncomingInstall.value = pkg
        }
    }

    fun handleIncomingShareIntent(intent: Intent?) {
        viewModelScope.launch {
            val parsed = VirtualPackageHelper.parseIncomingIntent(appContext, intent)
            if (parsed != null) {
                ErrorMonitor.logInfo(LogCategory.APP, "TelegramBridge", "Received incoming install from ${parsed.sourceLabel}")
                _pendingIncomingInstall.value = parsed
            }
        }
    }

    fun dismissPendingIncomingInstall() {
        _pendingIncomingInstall.value = null
    }

    fun confirmInstallApkPackage(pkg: IncomingVirtualInstall.ApkPackage, customWebUrl: String = "") {
        val resolvedWebUrl = customWebUrl.trim().ifBlank { pkg.suggestedWebUrl.orEmpty() }
        val metaSummary = buildString {
            appendLine("App Name: ${pkg.displayName}")
            appendLine("Package: ${pkg.packageName}")
            appendLine("Version: ${pkg.versionName}")
            appendLine("Source: ${pkg.sourceLabel}")
            appendLine("Archive Size: ${pkg.sizeBytes} bytes")
            if (resolvedWebUrl.isNotBlank()) appendLine("Virtual Web Runtime URL: $resolvedWebUrl")
            if (pkg.permissions.isNotEmpty()) {
                appendLine("Declared Permissions:")
                pkg.permissions.forEach { appendLine("  - $it") }
            }
        }
        viewModelScope.launch {
            repository.createVirtualFile(
                name = "${pkg.displayName}.apk",
                folderPath = "/Packages",
                isFolder = false,
                mimeType = "application/vnd.android.package-archive",
                contentText = metaSummary
            )
            if (resolvedWebUrl.isNotBlank()) {
                repository.addBookmark(
                    title = pkg.displayName,
                    url = normalizeUrlOrSearch(resolvedWebUrl),
                    folder = "Installed Apps",
                    pinnedToHome = true
                )
            }
            _pendingIncomingInstall.value = null
            showFeedback("Installed '${pkg.displayName}' into Virtual Device (${pkg.sourceLabel})")
            if (resolvedWebUrl.isNotBlank()) {
                launchInstalledWebApp(
                    BookmarkItem(
                        id = "temp_${System.currentTimeMillis()}",
                        userId = currentUserId,
                        title = pkg.displayName,
                        url = normalizeUrlOrSearch(resolvedWebUrl),
                        folder = "Installed Apps",
                        pinnedToHome = true
                    )
                )
            } else {
                launchApp(VirtualApp.PLAY_DISCOVERY)
            }
        }
    }

    // --- Virtual Videos (Import, Direct Download, Web Video Save & Playback) ---
    fun refreshLocalVideos() {
        if (!videosDir.exists()) videosDir.mkdirs()
        val files = videosDir.listFiles()
            ?.filter {
                it.isFile && (
                    it.name.endsWith(".mp4", true) ||
                        it.name.endsWith(".webm", true) ||
                        it.name.endsWith(".mkv", true) ||
                        it.name.endsWith(".mov", true)
                    )
            }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
        _localVideos.value = files.map { f ->
            VirtualVideoItem(
                id = "vid_${f.name}",
                title = f.name.substringAfter('_').ifBlank { f.name },
                localPath = f.absolutePath,
                sizeBytes = f.length(),
                sourceLabel = "Offline Virtual Storage",
                timestampMs = f.lastModified()
            )
        }
    }

    fun importVideoUri(uri: Uri, sourceLabel: String = "Device Picker", preferredName: String? = null) {
        viewModelScope.launch {
            _videoDownloadProgress.value = 0.2f
            val res = VirtualPackageHelper.copyVideoUriToVirtualStorage(appContext, uri, videosDir, preferredName)
            _videoDownloadProgress.value = null
            if (res.isSuccess) {
                refreshLocalVideos()
                _pendingIncomingInstall.value = null
                showFeedback("Video installed to Virtual Videos ($sourceLabel)")
                launchApp(VirtualApp.VIDEOS)
            } else {
                showFeedback("Video import failed: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun downloadDirectVideo(url: String, title: String) {
        viewModelScope.launch {
            _videoDownloadProgress.value = 0.05f
            val res = VirtualPackageHelper.downloadDirectVideoUrl(
                url = url,
                title = title,
                videosDir = videosDir,
                onProgress = { p -> _videoDownloadProgress.value = p }
            )
            _videoDownloadProgress.value = null
            if (res.isSuccess) {
                refreshLocalVideos()
                showFeedback("Video downloaded & installed to Virtual Videos")
                launchApp(VirtualApp.VIDEOS)
            } else {
                showFeedback(res.exceptionOrNull()?.localizedMessage ?: "Direct download failed")
            }
        }
    }

    fun saveWebVideoLink(title: String, url: String) {
        val cleanTitle = title.trim().ifBlank { "Saved Video" }.take(120)
        val cleanUrl = normalizeUrlOrSearch(url)
        viewModelScope.launch {
            val res = repository.createVirtualFile(
                name = "$cleanTitle.vidlink",
                folderPath = "/Videos",
                isFolder = false,
                mimeType = "video/mp4",
                contentText = cleanUrl
            )
            if (res.isSuccess) {
                showFeedback("Saved '$cleanTitle' to Virtual Videos")
            } else {
                showFeedback("Failed to save video: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun deleteLocalVideo(item: VirtualVideoItem) {
        if (item.localPath != null) {
            runCatching { File(item.localPath).delete() }
        }
        refreshLocalVideos()
        showFeedback("Video removed from Virtual Device")
    }

    // --- Virtual Device Root / Superuser Controls ---
    fun toggleVirtualRoot(enabled: Boolean) {
        _virtualRootEnabled.value = enabled
        virtualPrefs.edit().putBoolean("virtual_root_enabled", enabled).apply()
        ErrorMonitor.logInfo(
            LogCategory.SYSTEM,
            "VirtualRoot",
            if (enabled) "Virtual Device Root (uid=0) GRANTED" else "Virtual Device Root REVOKED"
        )
        showFeedback(if (enabled) "Virtual Root Access (su) Enabled" else "Virtual Root Access Disabled")
    }

    fun toggleAppRootGrant(appName: String) {
        val updated = _rootGrantedApps.value.toMutableSet()
        if (appName in updated) updated.remove(appName) else updated.add(appName)
        _rootGrantedApps.value = updated
        virtualPrefs.edit().putStringSet("root_granted_apps", updated).apply()
    }

    fun runRootShellCommand(command: String) {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return
        if (trimmed.equals("clear", ignoreCase = true)) {
            _rootShellLines.value = listOf("Terminal cleared.")
            return
        }
        val prompt = if (_virtualRootEnabled.value) "root@proedu:/ # $trimmed" else "u0_proedu:/ $ $trimmed"
        val installedNames = (bookmarksState.value as? UiState.Success)?.data
            ?.filter { it.pinnedToHome }
            ?.map { it.title }
            .orEmpty()
        val fileNames = (filesState.value as? UiState.Success)?.data
            ?.map { "${it.folderPath.trimEnd('/')}/${it.name}" }
            .orEmpty()
        val videoNames = _localVideos.value.map { it.title }

        val output = VirtualPackageHelper.executeVirtualShellCommand(
            context = appContext,
            command = trimmed,
            virtualRootEnabled = _virtualRootEnabled.value,
            installedAppNames = installedNames,
            virtualFileNames = fileNames,
            videoNames = videoNames
        )
        _rootShellLines.update { (it + prompt + output).takeLast(120) }
    }

    fun clearRootShell() {
        _rootShellLines.value = listOf("Pro Edu Virtual Shell cleared. Type 'help' for commands.")
    }

    private companion object {
        const val TAG = "ProEduVM"
    }
}
