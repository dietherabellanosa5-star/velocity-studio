package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import com.example.ui.studio.StudioScreen
import com.example.ui.studio.StudioViewModel
import com.example.ui.theme.CoolMutedGray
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

@Composable
private fun VelocityLaunchOverlay() {
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1150)
        visible = false
    }
    androidx.compose.animation.AnimatedVisibility(visible = visible) {
        Box(
            modifier = androidx.compose.ui.Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(Color(0xFF070B13), Color(0xFF10243A), Color(0xFF07111F))
                    )
                ),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Column(
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp),
                modifier = androidx.compose.ui.Modifier.padding(28.dp)
            ) {
                Text("VELOCITY", style = MaterialTheme.typography.headlineLarge, color = Color.White, fontWeight = FontWeight.Black)
                Text("STUDIO", style = MaterialTheme.typography.titleLarge, color = ElectricLightBlue, fontWeight = FontWeight.Bold)
                Text("Your content. Your momentum.", style = MaterialTheme.typography.bodySmall, color = CoolMutedGray)
                LinearProgressIndicator(
                    color = ElectricLightBlue,
                    trackColor = Color(0xFF26364A),
                    modifier = androidx.compose.ui.Modifier.fillMaxWidth(0.58f).height(4.dp)
                )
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
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                VelocityTopBar(
                    workspaceTitle = stringResource(activeWorkspace.titleRes),
                    userName = userName,
                    userEmail = userEmail,
                    userPhotoUrl = userPhotoUrl,
                    isGuest = isGuest,
                    onSignInClick = onSignInClick,
                    onSignOutClick = onSignOutClick
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ElevatedSlate,
                        contentColor = IceBlue,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        StudioWorkspace.entries.forEach { dest ->
                            val selected = dest == activeWorkspace
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectWorkspace(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.navLabelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.navLabelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricLightBlue,
                                    selectedTextColor = IceBlue,
                                    indicatorColor = DeepCyanContainer,
                                    unselectedIconColor = CoolMutedGray,
                                    unselectedTextColor = CoolMutedGray
                                ),
                                modifier = Modifier.testTag("nav_bar_${dest.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (useRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = ElevatedSlate,
                        contentColor = IceBlue,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        StudioWorkspace.entries.forEach { dest ->
                            val selected = dest == activeWorkspace
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectWorkspace(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.navLabelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.navLabelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricLightBlue,
                                    selectedTextColor = IceBlue,
                                    indicatorColor = DeepCyanContainer,
                                    unselectedIconColor = CoolMutedGray,
                                    unselectedTextColor = CoolMutedGray
                                ),
                                modifier = Modifier.testTag("nav_rail_${dest.name.lowercase()}")
                            )
                        }
                    }
                    VerticalDivider(color = CrispBorder, thickness = 1.dp)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        content()
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    content()
                }
            }
        }
    }
}
