package com.example

import android.os.Bundle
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.FolderSpecial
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.ElectricLightBlue
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.IceBlue
import com.example.ui.theme.ObsidianBg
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
    )
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory App Check setup with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ElevatedSlate.toArgb())
        )

        setContent {
            VelocityStudioTheme {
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
        // Never hold the user at launch because cloud services or connectivity are unavailable.
        delay(1850)
        splashVisible = false
    }
    val orbit = androidx.compose.animation.core.rememberInfiniteTransition(label = "velocity_orbit")
    val rotation by orbit.animateFloat(0f, 360f, infiniteRepeatable(tween(7200, easing = LinearEasing)), label = "orbit_rotation")
    val pulse by orbit.animateFloat(0.94f, 1.06f, infiniteRepeatable(tween(1250), RepeatMode.Reverse), label = "logo_pulse")
    androidx.compose.animation.AnimatedVisibility(
        visible = splashVisible,
        enter = androidx.compose.animation.fadeIn(tween(360)) + androidx.compose.animation.slideInVertically(tween(420), initialOffsetY = { it / 18 }),
        exit = androidx.compose.animation.fadeOut(tween(420)) + androidx.compose.animation.slideOutVertically(tween(420), targetOffsetY = { -it / 16 })
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF050914), Color(0xFF10243A), Color(0xFF17142E), Color(0xFF070D18)))),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0x333DCBFF), Color.Transparent), radius = 620f)))
            Column(
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(13.dp),
                modifier = Modifier.padding(28.dp)
            ) {
                Box(Modifier.height(142.dp).width(142.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Box(Modifier.fillMaxSize().rotate(rotation).border(1.5.dp, Brush.sweepGradient(listOf(Color.Transparent, ElectricLightBlue, Color(0xFFB7FFD4), Color.Transparent)), CircleShape))
                    Box(
                        Modifier.height(94.dp).width(94.dp).scale(pulse).background(Brush.linearGradient(listOf(Color(0xFF65DCFF), Color(0xFFA99BFF), Color(0xFFB8FFD4))), CircleShape),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        Text("V", color = Color(0xFF07111B), fontSize = 52.sp, fontWeight = FontWeight.Black)
                    }
                }
                Text("VELOCITY", style = MaterialTheme.typography.headlineLarge, color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
                Text("STUDIO", style = MaterialTheme.typography.titleMedium, color = ElectricLightBlue, fontWeight = FontWeight.Bold, letterSpacing = 7.sp)
                Spacer(Modifier.height(5.dp))
                Text("YOUR CREATIVE WORKSPACE", style = MaterialTheme.typography.labelSmall, color = CoolMutedGray, letterSpacing = 2.sp)
                LinearProgressIndicator(color = ElectricLightBlue, trackColor = Color(0xFF26364A), modifier = Modifier.padding(top = 13.dp).fillMaxWidth(0.52f).height(3.dp))
                Text("Preparing your workspace…", style = MaterialTheme.typography.bodySmall, color = CoolMutedGray)
            }
        }
    }
}

@Composable
private fun VelocityAiWorkspace() {
    Column(modifier = androidx.compose.ui.Modifier.fillMaxSize().padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
        Text("VELOCITY AI", style = MaterialTheme.typography.headlineMedium, color = CrispWhite, fontWeight = FontWeight.Black)
        Text("Your dedicated creator assistant. Ask about ideas, hooks, captions, and your workflow.", color = CoolMutedGray)
        VelocityAssistantPanel(workspace = "Velocity AI")
    }
}

@Composable
private fun VelocitySettingsWorkspace() {
    val context = LocalContext.current
    var feedback by remember { mutableStateOf("") }
    Column(modifier = androidx.compose.ui.Modifier.fillMaxSize().padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp)) {
        Text("SETTINGS & FEEDBACK", style = MaterialTheme.typography.headlineMedium, color = CrispWhite, fontWeight = FontWeight.Black)
        Card(colors = CardDefaults.cardColors(containerColor = ElevatedSlate), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                Text("VELOCITY STUDIO", color = ElectricLightBlue, fontWeight = FontWeight.Bold)
                Text("Creator workspace • Android", color = CrispWhite)
                Text("An internet connection is required to enter the app. Keep the app updated from the official Velocity download page.", color = CoolMutedGray)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = ElevatedSlate), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                Text("SEND FEEDBACK", color = CrispWhite, fontWeight = FontWeight.Bold)
                Text("Tell the Velocity team about a bug or suggest an improvement.", color = CoolMutedGray)
                OutlinedTextField(value = feedback, onValueChange = { feedback = it.take(2500) }, modifier = Modifier.fillMaxWidth(), minLines = 4, placeholder = { Text("Describe your feedback…") })
                Button(onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "Velocity Studio feedback"); putExtra(Intent.EXTRA_TEXT, feedback.trim()) }
                    context.startActivity(Intent.createChooser(send, "Send Velocity feedback"))
                }, enabled = feedback.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = ElectricLightBlue, contentColor = ObsidianBg)) { Text("Share feedback", fontWeight = FontWeight.Bold) }
            }
        }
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
    var activeWorkspace by rememberSaveable { mutableStateOf(StudioWorkspace.CLIPPER) }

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
    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianBg)
            ) {
                VelocityTopBar(
                    workspaceTitle = when (activeWorkspace) {
                        StudioWorkspace.AI_ASSISTANT -> "Velocity AI"
                        StudioWorkspace.SETTINGS -> "Settings & Feedback"
                        else -> stringResource(activeWorkspace.titleRes)
                    },
                    userName = userName,
                    userEmail = userEmail,
                    userPhotoUrl = userPhotoUrl,
                    isGuest = isGuest,
                    onSignInClick = onSignInClick,
                    onSignOutClick = onSignOutClick
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ElevatedSlate)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(9.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    StudioWorkspace.entries.forEach { dest ->
                        val selected = dest == activeWorkspace
                        val tabScale by androidx.compose.animation.core.animateFloatAsState(if (selected) 1f else 0.975f, animationSpec = tween(180), label = "tab_scale_" + dest.name)
                        val tabContainer by androidx.compose.animation.animateColorAsState(if (selected) DeepCyanContainer else Color(0xFF172231), animationSpec = tween(220), label = "tab_color_" + dest.name)
                        val label = when (dest) {
                            StudioWorkspace.CLIPPER -> "Clipper"
                            StudioWorkspace.AUTOMATION_STUDIO -> "Auto Studio"
                            StudioWorkspace.PROJECT_VAULT -> "Project Vault"
                            StudioWorkspace.AI_ASSISTANT -> "Velocity AI"
                            StudioWorkspace.SETTINGS -> "Settings"
                        }
                        Surface(
                            onClick = { onSelectWorkspace(dest) },
                            modifier = Modifier.testTag("nav_tab_${dest.name.lowercase()}").graphicsLayer { scaleX = tabScale; scaleY = tabScale },
                            shape = RoundedCornerShape(14.dp),
                            color = tabContainer,
                            contentColor = if (selected) IceBlue else CoolMutedGray,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) ElectricLightBlue.copy(alpha = 0.8f) else CrispBorder
                            ),
                            tonalElevation = if (selected) 5.dp else 0.dp,
                            shadowElevation = if (selected) 3.dp else 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = null,
                                    tint = if (selected) ElectricLightBlue else CoolMutedGray,
                                    modifier = Modifier.height(18.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) CrispWhite else CoolMutedGray
                                )
                            }
                        }
                    }
                }
                androidx.compose.material3.HorizontalDivider(
                    color = CrispBorder.copy(alpha = 0.75f),
                    thickness = 1.dp
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            androidx.compose.animation.AnimatedContent(
                targetState = activeWorkspace,
                transitionSpec = {
                    (androidx.compose.animation.fadeIn(
                        animationSpec = androidx.compose.animation.core.tween(230)
                    ) + androidx.compose.animation.slideInHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(260),
                        initialOffsetX = { it / 14 }
                    )) togetherWith
                    (androidx.compose.animation.fadeOut(
                        animationSpec = androidx.compose.animation.core.tween(150)
                    ) + androidx.compose.animation.slideOutHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(190),
                        targetOffsetX = { -it / 20 }
                    ))
                },
                label = "workspace_transition"
            ) { content() }
        }
    }
}
