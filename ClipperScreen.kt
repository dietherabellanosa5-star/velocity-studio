package com.example.ui.clipper

import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.AppUiPreferences
import com.example.data.media.VideoProcessingEngine
import com.example.data.model.CaptionStyle
import com.example.data.model.CaptionWord
import com.example.data.model.SavedClip
import com.example.data.model.ViralMomentCandidate
import com.example.ui.components.CaptionPreviewOverlay
import com.example.ui.components.ExoPlayerPreview
import com.example.ui.components.ProcessingQueuePanel
import com.example.ui.theme.CoolMutedGray
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrispBorder
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepCyanContainer
import com.example.ui.theme.ElectricLightBlue
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IceBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceContainerHigh
import java.io.File
import java.util.Locale

// Shared clip analysis pipeline; UGC mode applies creator-specific editing instructions.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClipperScreen(
    viewModel: ClipperViewModel,
    isGuest: Boolean,
    onRequireSignIn: (String) -> Unit,
    modifier: Modifier = Modifier,
    ugcMode: Boolean = false
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val compactLayout = AppUiPreferences.compactLayout || LocalConfiguration.current.screenWidthDp < 380
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (isGuest) {
                onRequireSignIn(context.getString(R.string.guest_gate_message))
            } else {
                viewModel.importLocalVideo(context, uri)
            }
        }
    }
    val exportSourcePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (isGuest) {
                onRequireSignIn(context.getString(R.string.guest_gate_message))
            } else {
                viewModel.attachVideoAndExport(context, uri)
            }
        }
    }

    var editingWordIndex by remember { mutableStateOf<Int?>(null) }
    var editingWordText by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = if (compactLayout) 12.dp else 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial editing workspace header
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                    border = BorderStroke(1.dp, CrispBorder),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 19.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("VELOCITY / EDIT", style = MaterialTheme.typography.labelSmall, color = ElectricLightBlue, fontWeight = FontWeight.Bold)
                            Surface(color = SurfaceContainerHigh, shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, CrispBorder)) {
                                Text("02  ·  POST-PRODUCTION", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, color = CoolMutedGray)
                            }
                        }
                        Text(
                            text = if (ugcMode) "UGC Auto Editor" else stringResource(R.string.clipper_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrispWhite
                        )
                        Text(
                            text = if (ugcMode) {
                                "Turn product demos, testimonials and creator footage into polished short-form edits."
                            } else {
                                stringResource(R.string.clipper_subtitle)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolMutedGray
                        )
                    }
                }
            }

            if (ugcMode) item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                    border = BorderStroke(1.dp, CrispBorder),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("CHOOSE YOUR UGC EDIT", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                        Text(
                            "Choose the outcome you want. AI will look for the strongest moments and prepare a captioned cut.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolMutedGray
                        )
                        val ugcPresets = listOf(
                            "Motivational" to "Create a high-energy motivational UGC edit. Prioritize the strongest empowering lines, confident delivery, emotional lift, punchy hook, and a memorable closing statement.",
                            "Encouraging" to "Create an uplifting encouraging creator edit. Prioritize reassuring lines, positive energy, authentic emotion, clear pacing, and an inspiring final beat.",
                            "Product Demo" to "Create a persuasive but honest product-demo edit. Prioritize the product reveal, real use, clear benefits, proof shown on camera, and a concise call to action. Do not invent product claims.",
                            "Testimonial" to "Create an authentic customer testimonial edit. Prioritize the customer's problem, personal experience, specific results they actually state, and a natural recommendation.",
                            "Unboxing" to "Create an energetic unboxing edit. Prioritize the package reveal, first reactions, product details, close-up moments, and genuine excitement.",
                            "Problem → Solution" to "Create a clear problem-to-solution UGC edit. Establish the problem quickly, show the product or process solving it, and end with the practical takeaway.",
                            "Before & After" to "Create a before-and-after UGC edit. Prioritize clear comparison moments and only use changes that are actually visible or stated in the source.",
                            "Storytelling" to "Create a creator-style storytelling edit with a strong opening hook, natural pacing, expressive reactions, escalation, and a satisfying payoff."
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ugcPresets.forEach { (label, instruction) ->
                                val selected = state.clipPreference == instruction
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.onClipPreferenceChanged(instruction) },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepCyanContainer,
                                        selectedLabelColor = IceBlue,
                                        containerColor = SurfaceContainerHigh,
                                        labelColor = CoolMutedGray
                                    ),
                                    border = BorderStroke(1.dp, if (selected) ElectricLightBlue else CrispBorder)
                                )
                            }
                        }
                    }
                }
            }

            item {
                ProcessingQueuePanel(
                    title = if (ugcMode) "UGC EDITING QUEUE" else "CLIPPER PROCESSING QUEUE",
                    active = state.isProcessing || state.isExporting,
                    detail = if (state.isExporting) "Exporting your selected clip…" else state.pipelineStepLabel
                )
            }

            // Link Input & File Upload Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                    border = BorderStroke(1.dp, CrispBorder),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = ElectricLightBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (ugcMode) "Add your UGC video source" else "Paste a YouTube, TikTok, Instagram, or direct MP4/MOV link",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CrispWhite
                                )
                            }
                            if (state.detectedPlatform != null) {
                                Surface(
                                    color = ElectricLightBlue.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = state.detectedPlatform!!.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IceBlue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.urlInput,
                            onValueChange = viewModel::onUrlChanged,
                            placeholder = {
                                Text(
                                    text = "YouTube / TikTok / Reels URL or https://example.com/video.mp4",
                                    color = CoolMutedGray.copy(alpha = 0.6f)
                                )
                            },
                            singleLine = true,
                            isError = state.urlValidationError != null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricLightBlue,
                                unfocusedBorderColor = CrispBorder,
                                errorBorderColor = CrimsonError,
                                focusedTextColor = CrispWhite,
                                unfocusedTextColor = CrispWhite,
                                cursorColor = ElectricLightBlue
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clipper_url_input")
                        )

                        AnimatedVisibility(visible = state.urlValidationError != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = CrimsonError,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = state.urlValidationError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonError
                                )
                            }
                        }

                        // AI discovery preferences: this only changes clip analysis instructions.
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (ugcMode) "EDIT INSTRUCTIONS" else "AI CLIP GOAL", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                            Text(
                                if (ugcMode) "Fine-tune what the editor should prioritize in your footage."
                                else "Tell the AI what kind of moments to look for.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolMutedGray
                            )
                            val clipModes = if (ugcMode) emptyList() else listOf(
                                "Find the most hilarious moments",
                                "Find the most surprising reactions",
                                "Find the strongest hooks for short-form videos",
                                "Find the most useful educational highlights",
                                "Find the best gaming moments",
                                "Find the most engaging podcast moments",
                                "Create a TOP 5 funniest moments of [person]"
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                clipModes.forEach { mode ->
                                    FilterChip(
                                        selected = state.clipPreference == mode,
                                        onClick = { viewModel.onClipPreferenceChanged(mode) },
                                        label = { Text(mode, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = DeepCyanContainer,
                                            selectedLabelColor = IceBlue,
                                            containerColor = SurfaceContainerHigh,
                                            labelColor = CoolMutedGray
                                        )
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = state.clipPreference,
                                onValueChange = viewModel::onClipPreferenceChanged,
                                label = { Text(if (ugcMode) "Custom UGC edit instructions" else "Custom clipping instructions") },
                                placeholder = { Text(if (ugcMode) "Example: keep the natural creator tone, highlight the product demo, add clean punchy captions" else "Example: make a top 5 funniest clips of the guest") },
                                minLines = 2,
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricLightBlue,
                                    unfocusedBorderColor = CrispBorder,
                                    focusedTextColor = CrispWhite,
                                    unfocusedTextColor = CrispWhite,
                                    cursorColor = ElectricLightBlue
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    if (isGuest) {
                                        onRequireSignIn(context.getString(R.string.guest_gate_message))
                                    } else {
                                        viewModel.analyzePastedLink(context)
                                    }
                                },
                                enabled = !state.isProcessing && state.urlInput.isNotBlank() && state.urlValidationError == null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricLightBlue,
                                    contentColor = ObsidianBg
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("analyze_clip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Find Viral Clips",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    videoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                enabled = !state.isProcessing,
                                border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("upload_mp4_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.UploadFile,
                                    contentDescription = "Upload MP4/MOV",
                                    tint = IceBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "MP4 / MOV",
                                    color = IceBlue
                                )
                            }
                        }

                        if (state.isProcessing) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(
                                    color = ElectricLightBlue,
                                    trackColor = SurfaceContainerHigh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(999.dp))
                                )
                                Text(
                                    text = state.pipelineStepLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IceBlue
                                )
                            }
                        }
                    }
                }
            }

            // Status / Error Banner
            if (!state.errorMessage.isNullOrBlank() || !state.statusMessage.isNullOrBlank()) {
                item {
                    val isErr = !state.errorMessage.isNullOrBlank()
                    Surface(
                        color = if (isErr) CrimsonError.copy(alpha = 0.14f) else EmeraldSuccess.copy(alpha = 0.12f),
                        border = BorderStroke(
                            1.dp,
                            if (isErr) CrimsonError.copy(alpha = 0.5f) else EmeraldSuccess.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = state.errorMessage ?: state.statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isErr) CrimsonError else EmeraldSuccess,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::clearBanner) {
                                Text("Dismiss", color = CrispWhite)
                            }
                        }
                    }
                }
            }

            // Real Extracted Source Metadata Card
            if (state.metadata != null) {
                val meta = state.metadata!!
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                        border = BorderStroke(1.dp, CrispBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!meta.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = meta.thumbnailUrl,
                                    contentDescription = meta.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 96.dp, height = 60.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(width = 96.dp, height = 60.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCut,
                                        contentDescription = null,
                                        tint = ElectricLightBlue
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = meta.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CrispWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${meta.authorName} • ${meta.platform.label} • ${formatMs(meta.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolMutedGray
                                )
                            }
                        }
                    }
                }
            }

            // Viral Moments Horizontal Selector
            if (state.candidates.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Top AI-Detected Viral Moments",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.candidates, key = { it.id }) { candidate ->
                                val selected = state.activeClip?.title == candidate.title &&
                                    state.activeClip?.startMs == candidate.startMs
                                ViralCandidateCard(
                                    candidate = candidate,
                                    isSelected = selected,
                                    onClick = { viewModel.selectCandidate(candidate) }
                                )
                            }
                        }
                    }
                }
            }

            // Workable 9:16 Video Player + Live Caption Burn-in Preview + Timeline Editor
            if (state.activeClip != null) {
                val clip = state.activeClip!!
                val totalDuration = state.metadata?.durationMs?.coerceAtLeast(clip.endMs) ?: clip.endMs.coerceAtLeast(30_000L)
                val captionStyle = CaptionStyle.fromRaw(clip.captionStyle)
                val localPlayableSource = clip.localVideoPath?.takeIf { File(it).exists() }
                val exportedPlayableSource = clip.exportedVideoPath?.takeIf { File(it).exists() }
                val isExportedPreview = localPlayableSource == null && exportedPlayableSource != null
                val playableSource = localPlayableSource ?: exportedPlayableSource
                val previewStartMs = if (isExportedPreview) 0L else clip.startMs
                val previewEndMs = if (isExportedPreview) (clip.endMs - clip.startMs).coerceAtLeast(1000L) else clip.endMs
                val previewSeekMs = state.seekTriggerMs?.let {
                    if (isExportedPreview) (it - clip.startMs).coerceAtLeast(0L) else it
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                        border = BorderStroke(1.dp, CrispBorder),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // 9:16 Vertical Preview Frame
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 270.dp)
                                    .fillMaxWidth()
                                    .aspectRatio(9f / 16f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(ObsidianBg)
                                    .clickable(enabled = !playableSource.isNullOrBlank()) { viewModel.togglePlayback() },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!playableSource.isNullOrBlank()) {
                                    ExoPlayerPreview(
                                        mediaUriString = playableSource,
                                        clipStartMs = previewStartMs,
                                        clipEndMs = previewEndMs,
                                        isPlaying = state.isPlaying,
                                        seekTriggerMs = previewSeekMs,
                                        onPositionUpdate = { position ->
                                            viewModel.onPlaybackPositionUpdate(
                                                if (isExportedPreview) position + clip.startMs else position
                                            )
                                        },
                                        onPlayingChanged = viewModel::onPlayingChanged,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (clip.sourcePlatform.equals("YOUTUBE", ignoreCase = true)) {
                                    YouTubeEmbedPreview(
                                        videoUrl = clip.sourceUrl,
                                        clipStartMs = clip.startMs,
                                        clipEndMs = clip.endMs,
                                        isPlaying = state.isPlaying,
                                        seekTriggerMs = state.seekTriggerMs,
                                        onPositionUpdate = viewModel::onPlaybackPositionUpdate,
                                        onPlayingChanged = viewModel::onPlayingChanged,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    if (!clip.thumbnailUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = clip.thumbnailUrl,
                                            contentDescription = clip.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(20.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(ObsidianBg.copy(alpha = 0.88f))
                                            .padding(14.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.UploadFile,
                                            contentDescription = null,
                                            tint = ElectricLightBlue,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Text(
                                            "Import an MP4/MOV to preview",
                                            color = CrispWhite,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            "Link analysis found moments, but this source cannot be played or exported here.",
                                            color = CoolMutedGray,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }

                                // Live Caption Overlay
                                CaptionPreviewOverlay(
                                    words = clip.segments,
                                    currentPositionMs = state.playbackPositionMs,
                                    captionStyle = captionStyle,
                                    enabled = clip.captionsEnabled,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 36.dp, start = 12.dp, end = 12.dp)
                                )

                                // Center Play/Pause indicator when paused
                                if (!playableSource.isNullOrBlank() && !state.isPlaying) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(ObsidianBg.copy(alpha = 0.72f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Play Clip",
                                            tint = ElectricLightBlue,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }

                                // Virality Badge Overlay
                                Surface(
                                    color = ObsidianBg.copy(alpha = 0.8f),
                                    border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "Score ${clip.viralityScore}/100",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricLightBlue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Playback & Timeline Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = viewModel::togglePlayback,
                                    enabled = !playableSource.isNullOrBlank(),
                                    modifier = Modifier.testTag("clip_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Toggle Playback",
                                        tint = ElectricLightBlue
                                    )
                                }
                                Text(
                                    text = "${formatMs(state.playbackPositionMs)}  •  Trim ${formatMs(clip.startMs)} → ${formatMs(clip.endMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IceBlue
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.ClosedCaption,
                                        contentDescription = null,
                                        tint = CoolMutedGray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Switch(
                                        checked = clip.captionsEnabled,
                                        onCheckedChange = viewModel::toggleCaptions,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = ObsidianBg,
                                            checkedTrackColor = ElectricLightBlue
                                        ),
                                        modifier = Modifier.testTag("captions_toggle_switch")
                                    )
                                }
                            }

                            // Trim Range Slider
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Timeline Trim Handles",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CrispWhite
                                )
                                val maxRange = totalDuration.toFloat().coerceAtLeast(2000f)
                                val sliderRange = clip.startMs.toFloat().coerceIn(0f, maxRange - 1000f)..
                                    clip.endMs.toFloat().coerceIn(clip.startMs.toFloat() + 1000f, maxRange)
                                RangeSlider(
                                    value = sliderRange,
                                    onValueChange = { range ->
                                        viewModel.updateTrimRange(range.start.toLong(), range.endInclusive.toLong())
                                    },
                                    valueRange = 0f..maxRange,
                                    colors = SliderDefaults.colors(
                                        thumbColor = ElectricLightBlue,
                                        activeTrackColor = ElectricLightBlue,
                                        inactiveTrackColor = SurfaceContainerHigh
                                    ),
                                    modifier = Modifier.testTag("timeline_trim_slider")
                                )
                            }

                            // Selectable Caption Designs
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Caption Design Preset",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CrispWhite
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CaptionStyle.entries.forEach { preset ->
                                        val isSelected = preset == captionStyle
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.updateCaptionStyle(preset) },
                                            label = { Text(preset.displayName) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = DeepCyanContainer,
                                                selectedLabelColor = IceBlue,
                                                containerColor = SurfaceContainerHigh,
                                                labelColor = CoolMutedGray
                                            ),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) ElectricLightBlue else CrispBorder
                                            ),
                                            modifier = Modifier.testTag("caption_style_${preset.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            // Word-by-Word Editable Transcript
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        tint = ElectricLightBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Tap any word to edit or jump playhead",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CrispWhite
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    clip.segments.forEachIndexed { idx, word ->
                                        val isActive = state.playbackPositionMs in word.startMs..word.endMs
                                        Surface(
                                            onClick = {
                                                viewModel.seekTo(word.startMs)
                                                editingWordIndex = idx
                                                editingWordText = word.text
                                            },
                                            color = if (isActive) ElectricLightBlue.copy(alpha = 0.22f) else SurfaceContainerHigh,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isActive) ElectricLightBlue else CrispBorder
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = word.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isActive) IceBlue else CrispWhite,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (state.isExporting) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { state.exportProgress.coerceIn(0f, 1f) },
                                        color = ElectricLightBlue,
                                        trackColor = SurfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "Burning captions & encoding 9:16 MP4 (${(state.exportProgress * 100).toInt()}%)...",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IceBlue
                                    )
                                }
                            }

                            // If link analysis produced moments without a local source file,
                            // let the user attach their permitted MP4/MOV and export the same edit.
                            if (clip.localVideoPath.isNullOrBlank() || !File(clip.localVideoPath).exists()) {
                                OutlinedButton(
                                    onClick = {
                                        if (isGuest) {
                                            onRequireSignIn(context.getString(R.string.guest_gate_message))
                                        } else {
                                            exportSourcePicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        }
                                    },
                                    enabled = !state.isProcessing && !state.isExporting,
                                    border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("attach_source_video_export_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.UploadFile,
                                        contentDescription = null,
                                        tint = IceBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Attach MP4/MOV & Export", color = IceBlue, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            // Action Row: Save to Vault & Export MP4
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (isGuest) {
                                            onRequireSignIn(context.getString(R.string.guest_gate_message))
                                        } else {
                                            viewModel.saveClipToVault()
                                        }
                                    },
                                    enabled = !state.isProcessing && !state.isExporting,
                                    border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("save_clip_vault_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.BookmarkAdd,
                                        contentDescription = null,
                                        tint = IceBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Vault", color = IceBlue)
                                }

                                Button(
                                    onClick = {
                                        if (isGuest) {
                                            onRequireSignIn(context.getString(R.string.guest_gate_message))
                                        } else {
                                            viewModel.exportClipMp4(context)
                                        }
                                    },
                                    enabled = !state.isExporting && !state.isProcessing && !playableSource.isNullOrBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricLightBlue,
                                        contentColor = ObsidianBg
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("export_clip_mp4_button")
                                ) {
                                    if (state.isExporting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = ObsidianBg,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export MP4", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (!state.exportedFilePath.isNullOrBlank()) {
                                val outFile = File(state.exportedFilePath!!)
                                if (outFile.exists()) {
                                    OutlinedButton(
                                        onClick = {
                                            val shareUri = VideoProcessingEngine().getShareUri(context, outFile)
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "video/mp4"
                                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share Exported MP4"))
                                        },
                                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = null,
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share Exported MP4", color = EmeraldSuccess)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (!state.isProcessing) {
                // Empty state guide
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate.copy(alpha = 0.7f)),
                        border = BorderStroke(1.dp, CrispBorder),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCut,
                                contentDescription = null,
                                tint = ElectricLightBlue,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Ready to Extract Viral Hooks",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                            Text(
                                text = "Paste a YouTube, TikTok, Instagram, or direct MP4/MOV link—or upload a video—to score moments, transcribe speech, and export captions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolMutedGray
                            )
                        }
                    }
                }
            }
        }
    }

    if (editingWordIndex != null) {
        AlertDialog(
            onDismissRequest = { editingWordIndex = null },
            containerColor = ElevatedSlate,
            title = { Text("Edit Caption Word", color = CrispWhite) },
            text = {
                OutlinedTextField(
                    value = editingWordText,
                    onValueChange = { editingWordText = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricLightBlue,
                        unfocusedBorderColor = CrispBorder,
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCaptionWord(editingWordIndex!!, editingWordText)
                        editingWordIndex = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricLightBlue,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingWordIndex = null }) {
                    Text("Cancel", color = CoolMutedGray)
                }
            }
        )
    }
}

@Composable
private fun ViralCandidateCard(
    candidate: ViralMomentCandidate,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) DeepCyanContainer else ElevatedSlate
        ),
        border = BorderStroke(
            1.dp,
            if (isSelected) ElectricLightBlue else CrispBorder
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .width(235.dp)
            .testTag("viral_candidate_${candidate.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = ElectricLightBlue.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Virality ${candidate.viralityScore}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricLightBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${formatMs(candidate.startMs)}-${formatMs(candidate.endMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolMutedGray
                )
            }
            Text(
                text = candidate.title,
                style = MaterialTheme.typography.titleSmall,
                color = CrispWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = candidate.hookReason,
                style = MaterialTheme.typography.bodySmall,
                color = CoolMutedGray,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

/**
 * Plays a YouTube link through YouTube's official embedded player.
 * This is preview-only: an imported local MP4/MOV is still required for
 * physical trimming and export, because the embed does not expose a media file.
 */
@Composable
private fun YouTubeEmbedPreview(
    videoUrl: String,
    clipStartMs: Long,
    clipEndMs: Long,
    isPlaying: Boolean,
    seekTriggerMs: Long?,
    onPositionUpdate: (Long) -> Unit,
    onPlayingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val videoId = remember(videoUrl) { extractYouTubeVideoIdForEmbed(videoUrl) }
    val latestPosition by rememberUpdatedState(onPositionUpdate)
    val latestPlaying by rememberUpdatedState(onPlayingChanged)
    val webViewState = remember(videoId, clipStartMs, clipEndMs) { mutableStateOf<WebView?>(null) }

    if (videoId.isNullOrBlank()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("This YouTube link cannot be embedded. Import an MP4/MOV to preview and export.", color = CrispWhite)
        }
        return
    }

    key(videoId, clipStartMs, clipEndMs) {
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()
                    android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    addJavascriptInterface(
                        VelocityYouTubeBridge(
                            onPosition = { latestPosition(it) },
                            onPlaying = { latestPlaying(it) }
                        ),
                        "VelocityBridge"
                    )
                    val startSeconds = (clipStartMs / 1000L).coerceAtLeast(0L)
                    val endSeconds = (clipEndMs / 1000L).coerceAtLeast(startSeconds + 1L)
                    val html = """
                        <!doctype html><html><head>
                        <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1">
                        <style>html,body,#player{margin:0;width:100%;height:100%;background:#000;overflow:hidden}</style>
                        </head><body><div id="player"></div>
                        <script>
                          var player;
                          function onYouTubeIframeAPIReady(){
                            player=new YT.Player('player',{
                              width:'100%',height:'100%',videoId:'$videoId',
                              playerVars:{autoplay:0,controls:1,playsinline:1,rel:0,fs:0,start:$startSeconds,end:$endSeconds,origin:'https://www.youtube.com'},
                              events:{
                                onReady:function(){
                                  VelocityBridge.onReady();
                                  setInterval(function(){
                                    try{if(player&&player.getCurrentTime){VelocityBridge.onTime(player.getCurrentTime());}}catch(e){}
                                  },200);
                                },
                                onStateChange:function(e){VelocityBridge.onState(e.data);}
                              }
                            });
                          }
                          function velocityPlay(){if(player&&player.playVideo)player.playVideo();}
                          function velocityPause(){if(player&&player.pauseVideo)player.pauseVideo();}
                          function velocitySeek(ms){if(player&&player.seekTo)player.seekTo(ms/1000,true);}
                        </script>
                        <script src="https://www.youtube.com/iframe_api"></script>
                        </body></html>
                    """.trimIndent()
                    loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
                    webViewState.value = this
                }
            },
            update = { view -> webViewState.value = view },
            modifier = modifier
        )
        val webView = webViewState.value
        LaunchedEffect(webView, isPlaying) {
            if (webView != null) {
                webView.evaluateJavascript(if (isPlaying) "velocityPlay()" else "velocityPause()", null)
            }
        }
        LaunchedEffect(webView, seekTriggerMs) {
            if (webView != null && seekTriggerMs != null) {
                webView.evaluateJavascript("velocitySeek($seekTriggerMs)", null)
            }
        }
        DisposableEffect(webView) {
            onDispose {
                webView?.apply {
                    stopLoading()
                    loadUrl("about:blank")
                    removeJavascriptInterface("VelocityBridge")
                    destroy()
                }
            }
        }
    }
}

private class VelocityYouTubeBridge(
    private val onPosition: (Long) -> Unit,
    private val onPlaying: (Boolean) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        mainHandler.post { onPlaying(false) }
    }

    @JavascriptInterface
    fun onTime(seconds: Double) {
        val positionMs = (seconds * 1000.0).toLong().coerceAtLeast(0L)
        mainHandler.post { onPosition(positionMs) }
    }

    @JavascriptInterface
    fun onState(state: Int) {
        mainHandler.post { onPlaying(state == 1) }
    }
}

private fun extractYouTubeVideoIdForEmbed(rawUrl: String): String? {
    return try {
        val uri = Uri.parse(if (rawUrl.startsWith("http")) rawUrl else "https://$rawUrl")
        val host = uri.host.orEmpty().lowercase()
        val id = when {
            host == "youtu.be" -> uri.lastPathSegment
            host.endsWith("youtube.com") -> {
                uri.getQueryParameter("v")
                    ?: uri.pathSegments.let { segments ->
                        val marker = segments.indexOfFirst { it == "embed" || it == "shorts" || it == "live" }
                        if (marker >= 0) segments.getOrNull(marker + 1) else null
                    }
            }
            else -> null
        }
        id?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }
    } catch (_: Exception) {
        null
    }
}
