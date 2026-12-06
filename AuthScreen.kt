package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.R
import kotlinx.coroutines.delay
import com.example.ui.components.VelocityAcademyBadge
import com.example.ui.theme.CoolMutedGray
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrispBorder
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricLightBlue
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.GlowBlue
import com.example.ui.theme.IceBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceContainerHigh

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onPreviewAsGuest: () -> Unit,
    bannerMessage: String? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var attemptedAutoSignIn by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!attemptedAutoSignIn) {
            attemptedAutoSignIn = true
            delay(450L)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = lifecycleOwner.lifecycleScope
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(GlowBlue, ObsidianBg),
                    radius = 900f
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            VelocityAcademyBadge()

            Spacer(modifier = Modifier.height(24.dp))

            // Minimal Velocity V with its small red X signature.
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .border(BorderStroke(1.dp, CrispBorder), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "V",
                    color = Color(0xFF17181B),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "×",
                    color = Color(0xFFD92736),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Velocity Studio",
                style = MaterialTheme.typography.displaySmall,
                color = CrispWhite,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.studio_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = CoolMutedGray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Feature highlights
            Card(
                colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                border = BorderStroke(1.dp, CrispBorder),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AuthFeatureRow(
                        icon = Icons.Filled.ContentCut,
                        title = "AI Video Clipper",
                        subtitle = "YouTube, TikTok & Instagram hook scoring + 9:16 crop"
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.ClosedCaption,
                        title = "Kinetic Caption Burn-In",
                        subtitle = "Velocity Ice, Hormozi Punch, Frosted Glass & Karaoke MP4 export"
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.AutoAwesome,
                        title = "YouTube Automation Studio",
                        subtitle = "Idea-to-Video & Link Remix with free Pollinations art + voiceover"
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.Lock,
                        title = "Private Project Vault",
                        subtitle = "All clips, scripts, and exports isolated per Google account"
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (!bannerMessage.isNullOrBlank()) {
                Surface(
                    color = ElectricLightBlue.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = bannerMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IceBlue,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    color = CrimsonError.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrimsonError,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            GoogleSignInButton(
                onAuthSuccess = {
                    errorMessage = null
                    onAuthSuccess()
                },
                onAuthError = { msg -> errorMessage = msg }
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onPreviewAsGuest,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CrispBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("guest_preview_button")
            ) {
                Text(
                    text = stringResource(R.string.preview_as_guest),
                    style = MaterialTheme.typography.labelLarge,
                    color = CoolMutedGray,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(ElectricLightBlue.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ElectricLightBlue,
                modifier = Modifier.size(20.dp)
            )
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = CrispWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CoolMutedGray
            )
        }
    }
}
