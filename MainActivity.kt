package com.example

import android.os.Bundle
import android.app.Activity
import android.view.WindowManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.media.TtsVoiceoverEngine
import com.example.data.remote.configureAppCheck
import com.example.data.repository.VaultRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.clipper.ClipperScreen
import com.example.ui.clipper.ClipperViewModel
import com.example.ui.components.VelocityTopBar
import com.example.ui.components.VelocityAssistantPanel
import com.example.ui.studio.StudioScreen
import com.example.ui.studio.StudioViewModel
import com.example.ui.theme.CoolMutedGray
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.CrispBorder
import com.example.ui.theme.CrispBorderBright
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.ElectricLightBlue
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.IceBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.VelocityStudioTheme
import com.example.ui.vault.GuestVaultGateScreen
import com.example.ui.vault.VaultScreen
import com.example.ui.vault.VaultViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class StudioWorkspace(
    val titleRes: Int,
    val navLabelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CLIPPER(
        R.string.clipper_title,
        R.string.nav_clipper,
        Icons.Filled.ContentCut,
        Icons.Outlined.ContentCut
    ),
    UGC_AUTO_EDITOR(
        R.string.clipper_title,
        R.string.nav_clipper,
        Icons.Filled.AutoAwesome,
        Icons.Outlined.AutoAwesome
    ),
    AUTOMATION_STUDIO(
        R.string.studio_title,
        R.string.nav_studio,
        Icons.Filled.AutoAwesome,
        Icons.Outlined.AutoAwesome
    ),
    PROJECT_VAULT(
        R.string.vault_title,
        R.string.nav_vault,
        Icons.Filled.FolderSpecial,
        Icons.Outlined.FolderSpecial
    ),
    AI_ASSISTANT(
        R.string.studio_title,
        R.string.nav_studio,
        Icons.Filled.AutoAwesome,
        Icons.Outlined.AutoAwesome
    ),
    SETTINGS(
        R.string.vault_title,
        R.string.nav_vault,
        Icons.Filled.Settings,
        Icons.Outlined.Settings
    ),
    LIVE_UPDATES(
        R.string.vault_title,
        R.string.nav_vault,
        Icons.Filled.Info,
        Icons.Outlined.Info
    )
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}


/** Persisted app preferences shared by the Settings screen and the workspaces. */
object AppUiPreferences {
    private const val FILE = "velocity_ui_preferences"
    private const val COMPACT = "compact_layout"
    private const val QUEUE = "show_processing_queue"
    private const val CONFIRM_DELETE = "confirm_delete"
    private const val KEEP_AWAKE = "keep_screen_awake"
    private const val START_CLIPPER = "start_in_clipper"
    private const val NAV_ICONS = "show_workspace_icons"
    private const val NAV_LABELS = "show_workspace_labels"
    private const val REDUCE_MOTION = "reduce_motion"

    var compactLayout by mutableStateOf(false)
        private set
    var showProcessingQueue by mutableStateOf(true)
        private set
    var confirmDelete by mutableStateOf(true)
        private set
    var keepScreenAwake by mutableStateOf(false)
        private set
    var startInClipper by mutableStateOf(true)
        private set
    var showWorkspaceIcons by mutableStateOf(true)
        private set
    var showWorkspaceLabels by mutableStateOf(true)
        private set
    var reduceMotion by mutableStateOf(false)
        private set

    fun initialize(context: Context) {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        compactLayout = p.getBoolean(COMPACT, false)
        showProcessingQueue = p.getBoolean(QUEUE, true)
        confirmDelete = p.getBoolean(CONFIRM_DELETE, true)
        keepScreenAwake = p.getBoolean(KEEP_AWAKE, false)
        startInClipper = p.getBoolean(START_CLIPPER, true)
        showWorkspaceIcons = p.getBoolean(NAV_ICONS, true)
        showWorkspaceLabels = p.getBoolean(NAV_LABELS, true)
        reduceMotion = p.getBoolean(REDUCE_MOTION, false)
    }

    fun set(context: Context, key: String, value: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(key, value).apply()
        when (key) {
            COMPACT -> compactLayout = value
            QUEUE -> showProcessingQueue = value
            CONFIRM_DELETE -> confirmDelete = value
            KEEP_AWAKE -> keepScreenAwake = value
            START_CLIPPER -> startInClipper = value
            NAV_ICONS -> showWorkspaceIcons = value
            NAV_LABELS -> showWorkspaceLabels = value
            REDUCE_MOTION -> reduceMotion = value
        }
    }

    const val COMPACT_KEY = COMPACT
    const val QUEUE_KEY = QUEUE
    const val CONFIRM_DELETE_KEY = CONFIRM_DELETE
    const val KEEP_AWAKE_KEY = KEEP_AWAKE
    const val START_CLIPPER_KEY = START_CLIPPER
    const val NAV_ICONS_KEY = NAV_ICONS
    const val NAV_LABELS_KEY = NAV_LABELS
    const val REDUCE_MOTION_KEY = REDUCE_MOTION
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppUiPreferences.initialize(this)

        // STEP 1: Mandatory App Check setup with launch intent before any UI or ViewModels
        configureAppCheck(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color(0xFF090B0D).toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color(0xFF090B0D).toArgb())
        )

        setContent {
            VelocityStudioTheme {
                SideEffect {
                    if (AppUiPreferences.keepScreenAwake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
                    AppNavigation()
                    VelocityLaunchOverlay()
                }
            }
        }
    }
}

private fun velocityHasInternet(context: Context): Boolean {
    return try {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } catch (_: Exception) { false }
}

@Composable
private fun VelocityLaunchOverlay() {
    var splashVisible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        // Keep launch brief and independent of cloud availability.
        delay(1500)
        splashVisible = false
    }
    val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "velocity_logo")
    val logoScale by pulse.animateFloat(
        0.97f, 1.03f,
        infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "logo_scale"
    )
    androidx.compose.animation.AnimatedVisibility(
        visible = splashVisible,
        enter = androidx.compose.animation.fadeIn(tween(250)),
        exit = androidx.compose.animation.fadeOut(tween(300))
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.White),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Column(
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(28.dp)
            ) {
                Box(
                    Modifier.height(112.dp).width(112.dp).scale(logoScale),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Text("V", color = Color(0xFF17181B), fontSize = 104.sp, fontWeight = FontWeight.Black)
                    Text(
                        "×",
                        color = Color(0xFFD92736),
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(top = 9.dp)
                    )
                }
                Text(
                    "VELOCITY",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color(0xFF17181B),
                    fontWeight = FontWeight.Black,
                    letterSpacing = 4.sp
                )
                Text(
                    if (com.example.BuildConfig.APPLICATION_ID.contains("velocitylite")) "LITE" else "X",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFF777980),
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 5.sp
                )
                LinearProgressIndicator(
                    color = Color(0xFF202124),
                    trackColor = Color(0xFFE9E9EB),
                    modifier = Modifier.padding(top = 12.dp).fillMaxWidth(0.42f).height(2.dp)
                )
            }
        }
    }
}

@Composable
private fun VelocityAiWorkspace() {
    Column(
        modifier = Modifier.fillMaxSize().background(ObsidianBg).padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        VelocityAssistantPanel(
            workspace = "Velocity AI",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun VelocityLiveUpdatesWorkspace() {
    var updates by remember { mutableStateOf<List<VelocityLiveUpdate>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        try {
            val payload = withContext(Dispatchers.IO) {
                val connection = (URL("https://dietherabellanossa5-star.github.io/velocity-studio/live-updates.json").openConnection() as HttpURLConnection)
                connection.connectTimeout = 8000
                connection.readTimeout = 8000
                connection.requestMethod = "GET"
                connection.setRequestProperty("Cache-Control", "no-cache")
                try {
                    if (connection.responseCode !in 200..299) throw IllegalStateException("Server returned ${connection.responseCode}")
                    connection.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    connection.disconnect()
                }
            }
            val items = JSONObject(payload).optJSONArray("updates") ?: JSONArray()
            updates = (0 until items.length()).mapNotNull { index ->
                val item = items.optJSONObject(index) ?: return@mapNotNull null
                VelocityLiveUpdate(
                    date = item.optString("date"),
                    status = item.optString("status"),
                    title = item.optString("title"),
                    description = item.optString("description")
                )
            }
            if (updates.isEmpty()) error = "No updates have been published yet."
        } catch (e: Exception) {
            error = "Couldn't load live updates. Check your connection and try again."
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp)) {
                Text("LIVE TEAM UPDATES", style = MaterialTheme.typography.headlineMedium, color = CrispWhite, fontWeight = FontWeight.Black)
                Text("What the Velocity team is building, fixing, and testing right now.", color = CoolMutedGray, style = MaterialTheme.typography.bodyMedium)
                Text("This feed syncs with the official website.", color = ElectricLightBlue, style = MaterialTheme.typography.labelSmall)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                TextButton(onClick = { refreshKey++ }, enabled = !loading) {
                    Text(if (loading) "Refreshing…" else "Refresh updates", color = ElectricLightBlue)
                }
            }
        }
        if (loading && updates.isEmpty()) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ElectricLightBlue) }
        }
        if (error != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = ElevatedSlate), border = BorderStroke(1.dp, CrispBorder), shape = RoundedCornerShape(16.dp)) {
                    Text(error.orEmpty(), color = CoolMutedGray, modifier = Modifier.padding(16.dp))
                }
            }
        }
        items(updates.size) { index ->
            val update = updates[index]
            Card(
                colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                border = BorderStroke(1.dp, CrispBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(7.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(update.status.uppercase(), color = ElectricLightBlue, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(update.date, color = CoolMutedGray, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(update.title, color = CrispWhite, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(update.description, color = CoolMutedGray, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private data class VelocityLiveUpdate(
    val date: String,
    val status: String,
    val title: String,
    val description: String
)

@Composable
private fun VelocitySettingsWorkspace() {
    val context = LocalContext.current
    var feedback by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = CrispWhite, fontWeight = FontWeight.Black)
                Text("Make your workspace work the way you do.", color = CoolMutedGray, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            SettingsGroup("WORKSPACE APPEARANCE", "Layout preferences") {
                SettingsToggle("Compact layout", "Tighter spacing and more content on screen.", AppUiPreferences.compactLayout, "settings_compact") { AppUiPreferences.set(context, AppUiPreferences.COMPACT_KEY, it) }
                HorizontalDivider(color = CrispBorder)
                SettingsToggle("Show processing queue", "Display the Auto Studio queue while creating videos.", AppUiPreferences.showProcessingQueue, "settings_queue") { AppUiPreferences.set(context, AppUiPreferences.QUEUE_KEY, it) }
            }
        }
        item {
            SettingsGroup("WORKFLOW", "Behavior and convenience") {
                SettingsToggle("Confirm before deleting", "Ask before permanently removing a saved clip or project.", AppUiPreferences.confirmDelete, "settings_confirm_delete") { AppUiPreferences.set(context, AppUiPreferences.CONFIRM_DELETE_KEY, it) }
                HorizontalDivider(color = CrispBorder)
                SettingsToggle("Keep screen awake", "Prevent your phone from sleeping while Velocity is open.", AppUiPreferences.keepScreenAwake, "settings_keep_awake") { AppUiPreferences.set(context, AppUiPreferences.KEEP_AWAKE_KEY, it) }
                HorizontalDivider(color = CrispBorder)
                SettingsToggle("Open Clipper on launch", "Start in the Clipper workspace whenever the app opens.", AppUiPreferences.startInClipper, "settings_start_clipper") { AppUiPreferences.set(context, AppUiPreferences.START_CLIPPER_KEY, it) }
                HorizontalDivider(color = CrispBorder)
                SettingsToggle("Show workspace icons", "Show or hide icons in the top workspace tabs.", AppUiPreferences.showWorkspaceIcons, "settings_nav_icons") { AppUiPreferences.set(context, AppUiPreferences.NAV_ICONS_KEY, it) }
                HorizontalDivider(color = CrispBorder)
                SettingsToggle("Show workspace labels", "Show or hide tab names to make the navigation more compact.", AppUiPreferences.showWorkspaceLabels, "settings_nav_labels") { AppUiPreferences.set(context, AppUiPreferences.NAV_LABELS_KEY, it) }
                HorizontalDivider(color = CrispBorder)
                SettingsToggle("Reduce animations", "Use simpler, faster workspace transitions.", AppUiPreferences.reduceMotion, "settings_reduce_motion") { AppUiPreferences.set(context, AppUiPreferences.REDUCE_MOTION_KEY, it) }
            }
        }
        item {
            SettingsGroup("ABOUT VELOCITY", "Your creator workspace") {
                Text("Velocity Studio", color = CrispWhite, fontWeight = FontWeight.Bold)
                Text("Clipping • Video automation • AI assistant • Project vault", color = CoolMutedGray, style = MaterialTheme.typography.bodySmall)
                Text("Your settings are saved on this device.", color = CoolMutedGray, style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            SettingsGroup("SEND FEEDBACK", "Report a bug or suggest an improvement") {
                OutlinedTextField(value = feedback, onValueChange = { feedback = it.take(2500) }, modifier = Modifier.fillMaxWidth(), minLines = 3, placeholder = { Text("Describe your feedback…") })
                Button(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "Velocity Studio feedback"); putExtra(Intent.EXTRA_TEXT, feedback.trim()) }
                    context.startActivity(Intent.createChooser(send, "Send Velocity feedback"))
                }, enabled = feedback.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = ElectricLightBlue, contentColor = ObsidianBg)) { Text("Share feedback", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = ElevatedSlate), border = BorderStroke(1.dp, CrispBorder), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
            Text(title, color = ElectricLightBlue, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            Text(subtitle, color = CoolMutedGray, style = MaterialTheme.typography.bodySmall)
            content()
        }
    }
}

@Composable
private fun SettingsToggle(title: String, description: String, checked: Boolean, tag: String, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)) {
            Text(title, color = CrispWhite, fontWeight = FontWeight.SemiBold)
            Text(description, color = CoolMutedGray, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var isGuestPreview by rememberSaveable { mutableStateOf(false) }
    var guestAuthPrompt by rememberSaveable { mutableStateOf<String?>(null) }

    val user = currentUser
    if (user == null && !isGuestPreview) {
        AuthScreen(
            onAuthSuccess = {
                isGuestPreview = false
                guestAuthPrompt = null
            },
            onPreviewAsGuest = {
                guestAuthPrompt = null
                isGuestPreview = true
            },
            bannerMessage = guestAuthPrompt
        )
    } else if (user == null) {
        // Guest Preview Mode: NO Firestore queries or VaultViewModel instantiated!
        BackHandler {
            isGuestPreview = false
        }
        GuestStudioShell(
            onRequireSignIn = { prompt ->
                guestAuthPrompt = prompt
                isGuestPreview = false
            }
        )
    } else {
        // Authenticated session keyed strictly by Firebase Auth UID
        key(user.uid) {
            AuthenticatedStudioShell(user = user)
        }
    }
}

@Composable
private fun GuestStudioShell(
    onRequireSignIn: (String) -> Unit
) {
    val context = LocalContext.current
    var activeWorkspace by rememberSaveable { mutableStateOf(if (AppUiPreferences.startInClipper) StudioWorkspace.CLIPPER else StudioWorkspace.AUTOMATION_STUDIO) }

    if (activeWorkspace != StudioWorkspace.CLIPPER) {
        BackHandler { activeWorkspace = StudioWorkspace.CLIPPER }
    }

    val clipperViewModel: ClipperViewModel = viewModel(
        key = "guest_clipper",
        factory = viewModelFactory {
            initializer { ClipperViewModel(currentUserId = null, vaultRepository = null) }
        }
    )
    val studioViewModel: StudioViewModel = viewModel(
        key = "guest_studio",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                StudioViewModel(
                    currentUserId = null,
                    vaultRepository = null,
                    ttsEngine = TtsVoiceoverEngine(app)
                )
            }
        }
    )

    StudioAdaptiveScaffold(
        activeWorkspace = activeWorkspace,
        onSelectWorkspace = { activeWorkspace = it },
        userName = null,
        userEmail = null,
        userPhotoUrl = null,
        isGuest = true,
        onSignInClick = {
            onRequireSignIn(context.getString(R.string.guest_gate_message))
        },
        onSignOutClick = {}
    ) {
        when (activeWorkspace) {
            StudioWorkspace.CLIPPER -> ClipperScreen(
                viewModel = clipperViewModel,
                isGuest = true,
                onRequireSignIn = onRequireSignIn
            )
            StudioWorkspace.UGC_AUTO_EDITOR -> ClipperScreen(
                viewModel = clipperViewModel,
                isGuest = true,
                onRequireSignIn = onRequireSignIn,
                ugcMode = true
            )
            StudioWorkspace.AUTOMATION_STUDIO -> StudioScreen(
                viewModel = studioViewModel,
                isGuest = true,
                onRequireSignIn = onRequireSignIn
            )
            StudioWorkspace.PROJECT_VAULT -> GuestVaultGateScreen(
                onSignInClick = {
                    onRequireSignIn(context.getString(R.string.guest_gate_message))
                }
            )
            StudioWorkspace.AI_ASSISTANT -> VelocityAiWorkspace()
            StudioWorkspace.SETTINGS -> VelocitySettingsWorkspace()
            StudioWorkspace.LIVE_UPDATES -> VelocityLiveUpdatesWorkspace()
            StudioWorkspace.LIVE_UPDATES -> VelocityLiveUpdatesWorkspace()
        }
    }
}

@Composable
private fun AuthenticatedStudioShell(user: FirebaseUser) {
    val uid = user.uid
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var activeWorkspace by rememberSaveable { mutableStateOf(StudioWorkspace.CLIPPER) }

    if (activeWorkspace != StudioWorkspace.CLIPPER) {
        BackHandler { activeWorkspace = StudioWorkspace.CLIPPER }
    }

    val vaultRepository = remember(uid) {
        val db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
        VaultRepository(db)
    }

    LaunchedEffect(uid) {
        vaultRepository.upsertUserProfile(
            displayName = user.displayName ?: "Velocity Creator",
            email = user.email.orEmpty(),
            avatarUrl = user.photoUrl?.toString()
        )
    }

    val clipperViewModel: ClipperViewModel = viewModel(
        key = "clipper_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                ClipperViewModel(currentUserId = uid, vaultRepository = VaultRepository(db))
            }
        }
    )

    val studioViewModel: StudioViewModel = viewModel(
        key = "studio_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                StudioViewModel(
                    currentUserId = uid,
                    vaultRepository = VaultRepository(db),
                    ttsEngine = TtsVoiceoverEngine(app)
                )
            }
        }
    )

    val vaultViewModel: VaultViewModel = viewModel(
        key = "vault_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                VaultViewModel(repository = VaultRepository(db), currentUserId = uid)
            }
        }
    )

    StudioAdaptiveScaffold(
        activeWorkspace = activeWorkspace,
        onSelectWorkspace = { activeWorkspace = it },
        userName = user.displayName,
        userEmail = user.email,
        userPhotoUrl = user.photoUrl?.toString(),
        isGuest = false,
        onSignInClick = {},
        onSignOutClick = {
            signOut(credentialManager = credentialManager, scope = lifecycleOwner.lifecycleScope)
        }
    ) {
        when (activeWorkspace) {
            StudioWorkspace.CLIPPER -> ClipperScreen(
                viewModel = clipperViewModel,
                isGuest = false,
                onRequireSignIn = {}
            )
            StudioWorkspace.UGC_AUTO_EDITOR -> ClipperScreen(
                viewModel = clipperViewModel,
                isGuest = false,
                onRequireSignIn = {},
                ugcMode = true
            )
            StudioWorkspace.AUTOMATION_STUDIO -> StudioScreen(
                viewModel = studioViewModel,
                isGuest = false,
                onRequireSignIn = {}
            )
            StudioWorkspace.PROJECT_VAULT -> VaultScreen(
                viewModel = vaultViewModel,
                onOpenClipInEditor = { savedClip ->
                    clipperViewModel.loadSavedClip(savedClip)
                    activeWorkspace = StudioWorkspace.CLIPPER
                },
                onOpenProjectInStudio = { savedProj ->
                    studioViewModel.loadProjectFromVault(savedProj)
                    activeWorkspace = StudioWorkspace.AUTOMATION_STUDIO
                }
            )
            StudioWorkspace.AI_ASSISTANT -> VelocityAiWorkspace()
            StudioWorkspace.SETTINGS -> VelocitySettingsWorkspace()
            StudioWorkspace.LIVE_UPDATES -> VelocityLiveUpdatesWorkspace()
        }
    }
}

@Composable
private fun StudioAdaptiveScaffold(
    activeWorkspace: StudioWorkspace,
    onSelectWorkspace: (StudioWorkspace) -> Unit,
    userName: String?,
    userEmail: String?,
    userPhotoUrl: String?,
    isGuest: Boolean,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    content: @Composable () -> Unit
) {
    var moreExpanded by rememberSaveable { mutableStateOf(false) }
    val primaryDestinations = listOf(
        StudioWorkspace.CLIPPER,
        StudioWorkspace.UGC_AUTO_EDITOR,
        StudioWorkspace.AUTOMATION_STUDIO,
        StudioWorkspace.PROJECT_VAULT
    )
    val destinationLabels = mapOf(
        StudioWorkspace.CLIPPER to "Clipper",
        StudioWorkspace.UGC_AUTO_EDITOR to "UGC Editor",
        StudioWorkspace.AUTOMATION_STUDIO to "Auto Studio",
        StudioWorkspace.PROJECT_VAULT to "Vault",
        StudioWorkspace.AI_ASSISTANT to "Velocity AI",
        StudioWorkspace.SETTINGS to "Settings",
        StudioWorkspace.LIVE_UPDATES to "Updates"
    )

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(Modifier.fillMaxWidth().background(ObsidianBg)) {
                VelocityTopBar(
                    workspaceTitle = when (activeWorkspace) {
                        StudioWorkspace.UGC_AUTO_EDITOR -> "UGC Auto Editor"
                        StudioWorkspace.AI_ASSISTANT -> "Velocity AI"
                        StudioWorkspace.SETTINGS -> "Settings"
                        StudioWorkspace.LIVE_UPDATES -> "Live Updates"
                        else -> stringResource(activeWorkspace.titleRes)
                    },
                    userName = userName,
                    userEmail = userEmail,
                    userPhotoUrl = userPhotoUrl,
                    isGuest = isGuest,
                    onSignInClick = onSignInClick,
                    onSignOutClick = onSignOutClick
                )
                HorizontalDivider(color = CrispBorder, thickness = 1.dp)
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF101113))
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                HorizontalDivider(color = CrispBorder, thickness = 1.dp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 7.dp),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    primaryDestinations.forEach { dest ->
                        val selected = activeWorkspace == dest
                        Surface(
                            onClick = { moreExpanded = false; onSelectWorkspace(dest) },
                            modifier = Modifier.weight(1f).height(58.dp)
                                .testTag("nav_tab_${dest.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) Color(0xFF302024) else Color.Transparent,
                            contentColor = if (selected) Color(0xFFFF5261) else CoolMutedGray
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(vertical = 6.dp),
                                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = null,
                                    modifier = Modifier.height(21.dp),
                                    tint = if (selected) Color(0xFFFF5261) else CoolMutedGray
                                )
                                Text(
                                    destinationLabels[dest].orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color(0xFFFF6672) else CoolMutedGray,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(0.82f), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Surface(
                            onClick = { moreExpanded = true },
                            modifier = Modifier.fillMaxWidth().height(58.dp)
                                .testTag("nav_more_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (activeWorkspace !in primaryDestinations) Color(0xFF302024) else Color.Transparent
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(vertical = 6.dp),
                                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreHoriz,
                                    contentDescription = "More workspaces",
                                    tint = if (activeWorkspace !in primaryDestinations) Color(0xFFFF5261) else CoolMutedGray,
                                    modifier = Modifier.height(21.dp)
                                )
                                Text(
                                    if (activeWorkspace !in primaryDestinations) destinationLabels[activeWorkspace].orEmpty() else "More",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activeWorkspace !in primaryDestinations) Color(0xFFFF6672) else CoolMutedGray,
                                    maxLines = 1
                                )
                            }
                        }
                        androidx.compose.material3.DropdownMenu(
                            expanded = moreExpanded,
                            onDismissRequest = { moreExpanded = false },
                            containerColor = ElevatedSlate
                        ) {
                            listOf(
                                StudioWorkspace.AI_ASSISTANT,
                                StudioWorkspace.LIVE_UPDATES,
                                StudioWorkspace.SETTINGS
                            ).forEach { dest ->
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(destinationLabels[dest].orEmpty(), color = CrispWhite) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (activeWorkspace == dest) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = null,
                                            tint = if (activeWorkspace == dest) Color(0xFFFF5261) else CoolMutedGray
                                        )
                                    },
                                    onClick = { moreExpanded = false; onSelectWorkspace(dest) },
                                    modifier = Modifier.testTag("nav_more_${dest.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            androidx.compose.animation.AnimatedContent(
                targetState = activeWorkspace,
                transitionSpec = {
                    (androidx.compose.animation.fadeIn(
                        animationSpec = androidx.compose.animation.core.tween(if (AppUiPreferences.reduceMotion) 0 else 180)
                    ) + androidx.compose.animation.slideInHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(if (AppUiPreferences.reduceMotion) 0 else 200),
                        initialOffsetX = { it / 24 }
                    )) togetherWith
                    androidx.compose.animation.fadeOut(
                        animationSpec = androidx.compose.animation.core.tween(if (AppUiPreferences.reduceMotion) 0 else 120)
                    )
                },
                label = "workspace_transition"
            ) { content() }
        }
    }
}
