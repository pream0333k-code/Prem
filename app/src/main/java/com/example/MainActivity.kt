package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.ErrorMonitor
import com.example.core.LogCategory
import com.example.core.NetworkDiagnosticsEngine
import com.example.data.ProEduRepository
import com.example.data.UserDeviceProfile
import com.example.ui.apps.CalculatorApp
import com.example.ui.apps.CalendarApp
import com.example.ui.apps.CameraApp
import com.example.ui.apps.ChromeBrowserApp
import com.example.ui.apps.ClockApp
import com.example.ui.apps.ContactsApp
import com.example.ui.apps.DebugConsoleApp
import com.example.ui.apps.DiagnosticsCenterApp
import com.example.ui.apps.FileManagerApp
import com.example.ui.apps.GalleryApp
import com.example.ui.apps.GmailIntegrationApp
import com.example.ui.apps.GoogleMapsApp
import com.example.ui.apps.GoogleSearchApp
import com.example.ui.apps.MessagesApp
import com.example.ui.apps.NotesApp
import com.example.ui.apps.OfficialWebServiceApp
import com.example.ui.apps.PhoneApp
import com.example.ui.apps.SettingsApp
import com.example.ui.apps.VideosApp
import com.example.ui.apps.VirtualAppStoreInstallerScreen
import com.example.ui.apps.VirtualRootManagerApp
import com.example.ui.apps.YouTubeApp
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOut
import com.example.ui.shell.SmartphoneShell
import com.example.ui.shell.VirtualApp
import com.example.ui.theme.ProEduTheme
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class MainActivity : ComponentActivity() {
    private val _incomingIntent = MutableStateFlow<Intent?>(null)
    private val incomingIntent: StateFlow<Intent?> = _incomingIntent.asStateFlow()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            ErrorMonitor.logError(
                category = LogCategory.SYSTEM,
                component = "Thread(${thread.name})",
                message = throwable.localizedMessage ?: throwable.javaClass.simpleName,
                possibleCause = "Unhandled runtime exception.",
                recommendedFix = "Inspect Debug Console stack entry.",
                surfaceBanner = true
            )
            previousHandler?.uncaughtException(thread, throwable)
        }

        if (intent?.action == Intent.ACTION_SEND || intent?.action == Intent.ACTION_VIEW) {
            _incomingIntent.value = intent
        }

        setContent {
            val pendingIntent by incomingIntent.collectAsStateWithLifecycle()
            ProEduAppRoot(
                incomingIntent = pendingIntent,
                onIntentConsumed = { _incomingIntent.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_VIEW) {
            _incomingIntent.value = intent
        }
    }
}

@Composable
fun ProEduAppRoot(
    incomingIntent: Intent? = null,
    onIntentConsumed: () -> Unit = {}
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        ProEduTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = { /* authStateFlow reacts automatically */ })
        }
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedVirtualSmartphone(
                currentUserId = uid,
                displayName = user.displayName,
                email = user.email,
                incomingIntent = incomingIntent,
                onIntentConsumed = onIntentConsumed
            )
        }
    }
}

@Composable
private fun AuthenticatedVirtualSmartphone(
    currentUserId: String,
    displayName: String?,
    email: String?,
    incomingIntent: Intent?,
    onIntentConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ProEduViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = ProEduRepository(db)
                val diagEngine = NetworkDiagnosticsEngine(app.applicationContext)
                val photosDir = File(app.filesDir, "captured_photos")
                val videosDir = File(app.filesDir, "virtual_videos")
                ProEduViewModel(
                    appContext = app.applicationContext,
                    repository = repo,
                    diagnosticsEngine = diagEngine,
                    databaseId = databaseId,
                    currentUserId = currentUserId,
                    userDisplayName = displayName,
                    userEmail = email,
                    photosDir = photosDir,
                    videosDir = videosDir
                )
            }
        }
    )

    LaunchedEffect(incomingIntent) {
        if (incomingIntent != null) {
            viewModel.handleIncomingShareIntent(incomingIntent)
            onIntentConsumed()
        }
    }

    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: UserDeviceProfile()

    val handleSignOut: () -> Unit = {
        signOut(credentialManager = credentialManager, scope = scope)
    }

    ProEduTheme(darkTheme = profile.darkMode) {
        SmartphoneShell(
            viewModel = viewModel,
            onSignOut = handleSignOut
        ) { activeApp ->
            when (activeApp) {
                VirtualApp.CHROME -> ChromeBrowserApp(viewModel)
                VirtualApp.GOOGLE_SEARCH -> GoogleSearchApp(viewModel)
                VirtualApp.GMAIL -> GmailIntegrationApp(viewModel, onSignOut = handleSignOut)
                VirtualApp.YOUTUBE -> YouTubeApp(viewModel)
                VirtualApp.MAPS -> GoogleMapsApp(viewModel)
                VirtualApp.DRIVE -> OfficialWebServiceApp(
                    title = "Google Drive",
                    serviceUrl = "https://drive.google.com",
                    subtitle = "Official Google Drive web workspace"
                )
                VirtualApp.GOOGLE_PHOTOS -> OfficialWebServiceApp(
                    title = "Google Photos",
                    serviceUrl = "https://photos.google.com",
                    subtitle = "Official Google Photos web integration"
                )
                VirtualApp.GOOGLE_KEEP -> OfficialWebServiceApp(
                    title = "Google Keep",
                    serviceUrl = "https://keep.google.com",
                    subtitle = "Official Google Keep notes portal"
                )
                VirtualApp.GOOGLE_TRANSLATE -> OfficialWebServiceApp(
                    title = "Google Translate",
                    serviceUrl = "https://translate.google.com",
                    subtitle = "Real-time translation powered by Google Translate"
                )
                VirtualApp.GOOGLE_ACCOUNT -> OfficialWebServiceApp(
                    title = "Google Account Settings",
                    serviceUrl = "https://myaccount.google.com",
                    subtitle = "Manage your official Google Account security & privacy"
                )
                VirtualApp.CALCULATOR -> CalculatorApp(viewModel)
                VirtualApp.PHONE -> PhoneApp(viewModel)
                VirtualApp.MESSAGES -> MessagesApp(viewModel)
                VirtualApp.CONTACTS -> ContactsApp(viewModel)
                VirtualApp.CAMERA -> CameraApp(viewModel)
                VirtualApp.GALLERY -> GalleryApp(viewModel)
                VirtualApp.FILES -> FileManagerApp(viewModel)
                VirtualApp.CLOCK -> ClockApp(viewModel)
                VirtualApp.CALENDAR -> CalendarApp(viewModel)
                VirtualApp.NOTES -> NotesApp(viewModel)
                VirtualApp.PLAY_DISCOVERY -> VirtualAppStoreInstallerScreen(viewModel)
                VirtualApp.VIDEOS -> VideosApp(viewModel)
                VirtualApp.ROOT_MANAGER -> VirtualRootManagerApp(viewModel)
                VirtualApp.DIAGNOSTICS -> DiagnosticsCenterApp(viewModel)
                VirtualApp.DEBUG_CONSOLE -> DebugConsoleApp()
                VirtualApp.SETTINGS -> SettingsApp(viewModel, onSignOut = handleSignOut)
            }
        }
    }
}
