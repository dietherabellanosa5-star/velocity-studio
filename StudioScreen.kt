package com.example.ui.studio

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.AppUiPreferences
import com.example.data.media.VideoProcessingEngine
import com.example.data.model.CaptionStyle
import com.example.data.model.CreationMode
import com.example.data.model.StudioScene
import com.example.data.model.VideoAspectRatio
import com.example.data.model.VisualStyle
import com.example.data.model.VoicePersona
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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import kotlin.math.cos
import kotlin.math.sin
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    viewModel: StudioViewModel,
    isGuest: Boolean,
    onRequireSignIn: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val compactLayout = AppUiPreferences.compactLayout || LocalConfiguration.current.screenWidthDp < 380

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
            // Editorial workspace header
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7F7)),
                    border = BorderStroke(1.dp, Color(0xFFF0DCDD)),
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
                            Text("VELOCITY / CREATE", style = MaterialTheme.typography.labelSmall, color = ElectricLightBlue, fontWeight = FontWeight.Bold)
                            Surface(color = SurfaceContainerHigh, shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, CrispBorder)) {
                                Text("01  ·  GENERATION", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, color = CoolMutedGray)
                            }
                        }
                        Text(
                            text = stringResource(R.string.studio_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrispWhite
                        )
                        Text(
                            text = stringResource(R.string.studio_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolMutedGray
                        )
                    }
                }
            }

            if (AppUiPreferences.showProcessingQueue) item {
                ProcessingQueuePanel(
                    title = "AUTO STUDIO PROCESSING QUEUE",
                    active = state.isGeneratingScript || state.isRenderingMp4,
                    detail = if (state.isRenderingMp4) state.renderStatusLabel else state.generationStepLabel
                )
            }

            // Step 1: Creation Mode & Prompt/Link Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                    border = BorderStroke(1.dp, CrispBorder),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            CreationMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = state.mode == mode,
                                    onClick = { viewModel.setMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = CreationMode.entries.size
                                    ),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = DeepCyanContainer,
                                        activeContentColor = IceBlue,
                                        inactiveContainerColor = SurfaceContainerHigh,
                                        inactiveContentColor = CoolMutedGray
                                    ),
                                    modifier = Modifier.testTag("studio_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = mode.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = state.mode == CreationMode.REMIX_FROM_LINK) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Link,
                                        contentDescription = null,
                                        tint = ElectricLightBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Reference Video Link (YouTube, TikTok, Instagram)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CrispWhite
                                    )
                                }
                                OutlinedTextField(
                                    value = state.referenceUrlInput,
                                    onValueChange = viewModel::onReferenceUrlChanged,
                                    placeholder = {
                                        Text(
                                            "https://youtube.com/shorts/... or TikTok/Reel link",
                                            color = CoolMutedGray.copy(alpha = 0.6f)
                                        )
                                    },
                                    singleLine = true,
                                    isError = state.referenceUrlError != null,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ElectricLightBlue,
                                        unfocusedBorderColor = CrispBorder,
                                        errorBorderColor = CrimsonError,
                                        focusedTextColor = CrispWhite,
                                        unfocusedTextColor = CrispWhite
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("studio_reference_url_input")
                                )
                                if (state.referenceUrlError != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = CrimsonError,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = state.referenceUrlError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CrimsonError
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (state.mode == CreationMode.IDEA_TO_VIDEO) {
                                    "Video Idea or Story Prompt"
                                } else {
                                    "Twist / New Scenario Prompt"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = CrispWhite
                            )
                            OutlinedTextField(
                                value = state.promptInput,
                                onValueChange = viewModel::onPromptChanged,
                                placeholder = {
                                    Text(
                                        text = if (state.mode == CreationMode.IDEA_TO_VIDEO) {
                                            "e.g. A crazy story about a weird neighbor at 3 AM"
                                        } else {
                                            "e.g. Keep the same suspense pacing, but change to a haunted night shift at a convenience store"
                                        },
                                        color = CoolMutedGray.copy(alpha = 0.6f)
                                    )
                                },
                                minLines = 3,
                                maxLines = 5,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricLightBlue,
                                    unfocusedBorderColor = CrispBorder,
                                    focusedTextColor = CrispWhite,
                                    unfocusedTextColor = CrispWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("studio_prompt_input")
                            )
                        }

                        // Format & Length Row
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VideoAspectRatio.entries.forEach { ratio ->
                                val selected = state.aspectRatio == ratio
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.setAspectRatio(ratio) },
                                    label = { Text(ratio.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepCyanContainer,
                                        selectedLabelColor = IceBlue,
                                        containerColor = SurfaceContainerHigh,
                                        labelColor = CoolMutedGray
                                    ),
                                    border = BorderStroke(1.dp, if (selected) ElectricLightBlue else CrispBorder)
                                )
                            }
                            listOf(30 to "30s", 60 to "60s", 180 to "3 mins").forEach { (sec, label) ->
                                val selected = state.targetDurationSec == sec
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.setTargetDuration(sec) },
                                    label = { Text(label) },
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

                        // Expressive Voice Style Picker
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = ElectricLightBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Expressive Voice Style",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CrispWhite
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VoicePersona.entries.forEach { persona ->
                                    val selected = state.voicePersona == persona
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.setVoicePersona(persona) },
                                        label = { Text(persona.label) },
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
                            OutlinedButton(
                                onClick = viewModel::previewSelectedVoiceStyle,
                                border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = IceBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.isSpeakingPreview) "Stop voice preview" else "Preview selected voice",
                                    color = IceBlue
                                )
                            }
                        }

                        // Visual style is revealed only after the creator taps Continue.
                        var showVisualStyleWheel by remember { mutableStateOf(false) }
                        Button(
                            onClick = { showVisualStyleWheel = true },
                            enabled = state.promptInput.isNotBlank() && !state.isGeneratingScript && !state.isRenderingMp4,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SurfaceContainerHigh,
                                contentColor = IceBlue
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text(if (showVisualStyleWheel) "Style selection opened" else "Continue to style selection")
                        }

                        AnimatedVisibility(visible = showVisualStyleWheel) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "STYLE PREVIEW",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CrispWhite
                                )
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = SurfaceContainerHigh),
                                    border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(state.visualStyle.title, color = IceBlue, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            state.visualStyle.promptDirective,
                                            color = CoolMutedGray,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            "Preview description updates with your selected animation style.",
                                            color = CoolMutedGray,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                Text("ANIMATION STYLE WHEEL", color = CrispWhite, style = MaterialTheme.typography.labelLarge)
                                VisualStyleWheel(
                                    selected = state.visualStyle,
                                    onSelect = viewModel::setVisualStyle
                                )
                                Text("EXISTING CLASSIC STYLES", color = CrispWhite, style = MaterialTheme.typography.labelLarge)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(
                                        VisualStyle.entries.filter { it !in animationReferenceStyles },
                                        key = { it.name }
                                    ) { classic ->
                                        FilterChip(
                                            selected = state.visualStyle == classic,
                                            onClick = { viewModel.setVisualStyle(classic) },
                                            label = { Text(classic.shortLabel) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = DeepCyanContainer,
                                                selectedLabelColor = IceBlue,
                                                containerColor = SurfaceContainerHigh,
                                                labelColor = CoolMutedGray
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (isGuest) {
                                    onRequireSignIn(context.getString(R.string.guest_gate_message))
                                } else {
                                    viewModel.generateStoryboard(context)
                                }
                            },
                            enabled = !state.isGeneratingScript && !state.isRenderingMp4,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricLightBlue,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("generate_studio_script_button")
                        ) {
                            if (state.isGeneratingScript) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = ObsidianBg,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(state.generationStepLabel.ifBlank { "Generating..." }, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.mode == CreationMode.IDEA_TO_VIDEO) {
                                        "Generate Storyboard & Visuals"
                                    } else {
                                        "Remix Video Into New Script"
                                    },
                                    fontWeight = FontWeight.Bold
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

            // Step 3: Generated Storyboard, Scene Script Editor & MP4 Export
            if (state.activeProject != null) {
                val project = state.activeProject!!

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
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Storyboard & Script Editor",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrispWhite
                                )
                                OutlinedButton(
                                    onClick = viewModel::previewFullScriptVoiceover,
                                    border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VolumeUp,
                                        contentDescription = "Preview Voiceover",
                                        tint = IceBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (state.isSpeakingPreview) "Stop Voice" else "Preview Voiceover",
                                        color = IceBlue,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = project.title,
                                onValueChange = viewModel::updateProjectTitle,
                                label = { Text("Video Title", color = CoolMutedGray) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricLightBlue,
                                    unfocusedBorderColor = CrispBorder,
                                    focusedTextColor = CrispWhite,
                                    unfocusedTextColor = CrispWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Burned-In Caption Style",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrispWhite
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CaptionStyle.entries.forEach { preset ->
                                    val selected = state.captionStyle == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.setCaptionStyle(preset) },
                                        label = { Text(preset.displayName) },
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

                // Individual Scene Cards
                itemsIndexed(project.scenes) { idx, scene ->
                    StudioSceneCard(
                        index = idx,
                        scene = scene,
                        aspectRatio = state.aspectRatio,
                        onSceneEdited = { narration, prompt ->
                            viewModel.updateScene(idx, narration, prompt)
                        },
                        onSpeakScene = { viewModel.previewSceneVoiceover(scene.narration) }
                    )
                }

                // Render & Export Card + Rendered MP4 Player
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
                        border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (state.isRenderingMp4) {
                                LinearProgressIndicator(
                                    progress = { state.renderProgress.coerceIn(0f, 1f) },
                                    color = ElectricLightBlue,
                                    trackColor = SurfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = state.renderStatusLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IceBlue
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (isGuest) {
                                            onRequireSignIn(context.getString(R.string.guest_gate_message))
                                        } else {
                                            viewModel.saveProjectToVault()
                                        }
                                    },
                                    enabled = !state.isRenderingMp4 && !state.isGeneratingScript,
                                    border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("save_studio_project_button")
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
                                            viewModel.renderAndExportMp4(context)
                                        }
                                    },
                                    enabled = !state.isRenderingMp4 && !state.isGeneratingScript,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricLightBlue,
                                        contentColor = ObsidianBg
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("render_studio_mp4_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Render MP4", fontWeight = FontWeight.Bold)
                                }
                            }

                            if (!state.exportedMp4Path.isNullOrBlank() && File(state.exportedMp4Path!!).exists()) {
                                val outFile = File(state.exportedMp4Path!!)
                                val ratioFloat = if (state.aspectRatio == VideoAspectRatio.PORTRAIT_9_16) 9f / 16f else 16f / 9f

                                Box(
                                    modifier = Modifier
                                        .widthIn(max = if (state.aspectRatio == VideoAspectRatio.PORTRAIT_9_16) 260.dp else 560.dp)
                                        .fillMaxWidth()
                                        .aspectRatio(ratioFloat)
                                        .align(Alignment.CenterHorizontally)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(ObsidianBg)
                                ) {
                                    ExoPlayerPreview(
                                        mediaUriString = outFile.absolutePath,
                                        clipStartMs = 0L,
                                        clipEndMs = 0L,
                                        isPlaying = state.isPreviewPlaying,
                                        seekTriggerMs = null,
                                        onPositionUpdate = {},
                                        onPlayingChanged = {},
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    IconButton(
                                        onClick = viewModel::togglePreviewPlayback,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .background(ObsidianBg.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                                    ) {
                                        Icon(
                                            imageVector = if (state.isPreviewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = "Play Rendered Video",
                                            tint = ElectricLightBlue
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        val shareUri = VideoProcessingEngine().getShareUri(context, outFile)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, shareUri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Rendered Video"))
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
                                    Text("Share Rendered MP4", color = EmeraldSuccess)
                                }
                            }
                        }
                    }
                }
            } else if (!state.isGeneratingScript) {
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
                                imageVector = Icons.Filled.MovieCreation,
                                contentDescription = null,
                                tint = ElectricLightBlue,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Automate Your Next Viral Upload",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                            Text(
                                text = "Start from a prompt or paste a YouTube/TikTok/Instagram link to remix its winning structure into a brand-new animated video with free Pollinations visuals and neural voiceover.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolMutedGray
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSceneCard(
    index: Int,
    scene: StudioScene,
    aspectRatio: VideoAspectRatio,
    onSceneEdited: (String, String) -> Unit,
    onSpeakScene: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
        border = BorderStroke(1.dp, CrispBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = ElectricLightBlue.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Scene ${index + 1} • ${scene.durationSec}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = IceBlue,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onSpeakScene) {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = "Speak Scene ${index + 1}",
                        tint = ElectricLightBlue
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AsyncImage(
                    model = scene.imageUrl,
                    contentDescription = "Scene ${index + 1} artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(if (aspectRatio == VideoAspectRatio.PORTRAIT_9_16) 86.dp else 128.dp)
                        .aspectRatio(if (aspectRatio == VideoAspectRatio.PORTRAIT_9_16) 9f / 16f else 16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceContainerHigh)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = scene.narration,
                        onValueChange = { onSceneEdited(it, scene.visualPrompt) },
                        label = { Text("Voiceover Script", color = CoolMutedGray) },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricLightBlue,
                            unfocusedBorderColor = CrispBorder,
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = scene.visualPrompt,
                        onValueChange = { onSceneEdited(scene.narration, it) },
                        label = { Text("Visual Art Prompt", color = CoolMutedGray) },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricLightBlue,
                            unfocusedBorderColor = CrispBorder,
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private val animationReferenceStyles = listOf(
    VisualStyle.LOW_POLY_3D,
    VisualStyle.TOON_PUPPETS,
    VisualStyle.BATTLE_3D,
    VisualStyle.STICK_FIGURES,
    VisualStyle.FLAT_GLOW,
    VisualStyle.HD_2D_PIXEL,
    VisualStyle.THREE_D_MAP,
    VisualStyle.GLOSSY_SPACE,
    VisualStyle.SKETCHBOOK
)

@Composable
private fun VisualStyleWheel(
    selected: VisualStyle,
    onSelect: (VisualStyle) -> Unit
) {
    var targetRotation by remember { mutableFloatStateOf(0f) }
    val rotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 220f),
        label = "visual_style_wheel_rotation"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(352.dp)
            .clip(RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    targetRotation = (targetRotation + dragAmount.x * 0.75f) % 360f
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val itemWidth = 82.dp
        val itemHeight = 44.dp
        val radius = minOf(maxWidth / 2f - itemWidth / 2f - 5.dp, maxHeight / 2f - itemHeight / 2f - 5.dp)
            .coerceAtLeast(0.dp)

        animationReferenceStyles.forEachIndexed { index, style ->
            val angle = Math.toRadians((360.0 * index / animationReferenceStyles.size) - 90.0 + rotation)
            val x = (cos(angle) * radius.value).dp
            val y = (sin(angle) * radius.value).dp
            Card(
                onClick = { onSelect(style) },
                modifier = Modifier
                    .offset(x = x, y = y)
                    .width(itemWidth)
                    .height(itemHeight),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected == style) DeepCyanContainer else ElevatedSlate
                ),
                border = BorderStroke(
                    if (selected == style) 1.5.dp else 1.dp,
                    if (selected == style) ElectricLightBlue else CrispBorder
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        style.shortLabel,
                        color = if (selected == style) IceBlue else CrispWhite,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.size(82.dp),
            shape = CircleShape,
            color = DeepCyanContainer,
            border = BorderStroke(1.5.dp, ElectricLightBlue.copy(alpha = 0.8f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = IceBlue, modifier = Modifier.size(22.dp))
                    Text("SPIN", color = IceBlue, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

