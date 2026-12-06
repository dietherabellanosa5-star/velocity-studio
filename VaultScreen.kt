package com.example.ui.vault

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.AppUiPreferences
import com.example.data.media.VideoProcessingEngine
import com.example.data.model.CaptionStyle
import com.example.data.model.SavedClip
import com.example.data.model.SourcePlatform
import com.example.data.model.StudioProject
import com.example.data.model.UiState
import com.example.data.model.VisualStyle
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

@Composable
fun GuestVaultGateScreen(
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = ElevatedSlate),
            border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = ElectricLightBlue,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "Private Project Vault",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrispWhite
                )
                Text(
                    text = stringResource(R.string.guest_gate_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoolMutedGray
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onSignInClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricLightBlue,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("vault_guest_sign_in_button")
                ) {
                    Text(
                        text = stringResource(R.string.continue_with_google),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun VaultScreen(
    viewModel: VaultViewModel,
    onOpenClipInEditor: (SavedClip) -> Unit,
    onOpenProjectInStudio: (StudioProject) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipsState by viewModel.clipsState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val actionMsg by viewModel.actionMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val compactLayout = AppUiPreferences.compactLayout || LocalConfiguration.current.screenWidthDp < 380

    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingDeleteLabel by remember { mutableStateOf("") }

    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete permanently?") },
            text = { Text("Are you sure you want to delete $pendingDeleteLabel? This cannot be undone.") },
            confirmButton = { TextButton(onClick = { pendingDelete?.invoke(); pendingDelete = null }) { Text("Delete", color = CrimsonError) } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.vault_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrispWhite
                    )
                    Text(
                        text = stringResource(R.string.vault_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolMutedGray
                    )
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Clipped Shorts", "Automation Videos").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = DeepCyanContainer,
                                activeContentColor = IceBlue,
                                inactiveContainerColor = SurfaceContainerHigh,
                                inactiveContentColor = CoolMutedGray
                            ),
                            modifier = Modifier.testTag("vault_tab_$idx")
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            if (!actionMsg.isNullOrBlank()) {
                item {
                    Surface(
                        color = ElectricLightBlue.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = actionMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = IceBlue,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::clearMessage) {
                                Text("OK", color = CrispWhite)
                            }
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                when (val state = clipsState) {
                    UiState.Loading -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ElectricLightBlue)
                        }
                    }
                    is UiState.Error -> item {
                        VaultErrorCard(message = state.message)
                    }
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            item {
                                VaultEmptyCard(
                                    title = "No Saved Clips Yet",
                                    subtitle = "Extract viral hooks in the AI Video Clipper and tap Save Vault or Export MP4."
                                )
                            }
                        } else {
                            items(state.data, key = { it.id }) { clip ->
                                VaultClipCard(
                                    clip = clip,
                                    onOpen = { onOpenClipInEditor(clip) },
                                    onShare = { file ->
                                        val uri = VideoProcessingEngine().getShareUri(context, file)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Clip MP4"))
                                    },
                                    onDelete = { if (AppUiPreferences.confirmDelete) { pendingDelete = { viewModel.deleteClip(clip.id) }; pendingDeleteLabel = "this saved clip" } else viewModel.deleteClip(clip.id) }
                                )
                            }
                        }
                    }
                }
            } else {
                when (val state = projectsState) {
                    UiState.Loading -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ElectricLightBlue)
                        }
                    }
                    is UiState.Error -> item {
                        VaultErrorCard(message = state.message)
                    }
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            item {
                                VaultEmptyCard(
                                    title = "No Automation Videos Yet",
                                    subtitle = "Create an Idea-to-Video or Link Remix in the YouTube Automation Studio."
                                )
                            }
                        } else {
                            items(state.data, key = { it.id }) { project ->
                                VaultProjectCard(
                                    project = project,
                                    onOpen = { onOpenProjectInStudio(project) },
                                    onShare = { file ->
                                        val uri = VideoProcessingEngine().getShareUri(context, file)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Studio Video"))
                                    },
                                    onDelete = { if (AppUiPreferences.confirmDelete) { pendingDelete = { viewModel.deleteProject(project.id) }; pendingDeleteLabel = "this project" } else viewModel.deleteProject(project.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultClipCard(
    clip: SavedClip,
    onOpen: () -> Unit,
    onShare: (File) -> Unit,
    onDelete: () -> Unit
) {
    val exportedFile = clip.exportedVideoPath?.let { File(it) }?.takeIf { it.exists() }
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!clip.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = clip.thumbnailUrl,
                        contentDescription = clip.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 84.dp, height = 58.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 84.dp, height = 58.dp)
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
                        text = clip.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = CrispWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${SourcePlatform.fromRaw(clip.sourcePlatform).label} • Score ${clip.viralityScore}/100 • ${CaptionStyle.fromRaw(clip.captionStyle).displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolMutedGray
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete Clip",
                        tint = CrimsonError
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpen,
                    border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = null,
                        tint = IceBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Editor", color = IceBlue)
                }

                if (exportedFile != null) {
                    Button(
                        onClick = { onShare(exportedFile) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSuccess,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share MP4", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultProjectCard(
    project: StudioProject,
    onOpen: () -> Unit,
    onShare: (File) -> Unit,
    onDelete: () -> Unit
) {
    val exportedFile = project.exportedVideoPath?.let { File(it) }?.takeIf { it.exists() }
    val thumbUrl = project.scenes.firstOrNull()?.imageUrl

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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!thumbUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = thumbUrl,
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 84.dp, height = 58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceContainerHigh)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 84.dp, height = 58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MovieCreation,
                            contentDescription = null,
                            tint = ElectricLightBlue
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = CrispWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${VisualStyle.fromRaw(project.visualStyle).shortLabel} • ${project.scenes.size} scenes • ${project.targetDurationSec}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolMutedGray
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete Project",
                        tint = CrimsonError
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpen,
                    border = BorderStroke(1.dp, ElectricLightBlue.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = null,
                        tint = IceBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Studio", color = IceBlue)
                }

                if (exportedFile != null) {
                    Button(
                        onClick = { onShare(exportedFile) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSuccess,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share MP4", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultEmptyCard(title: String, subtitle: String) {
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.FolderSpecial,
                contentDescription = null,
                tint = ElectricLightBlue,
                modifier = Modifier.size(38.dp)
            )
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = CoolMutedGray)
        }
    }
}

@Composable
private fun VaultErrorCard(message: String) {
    Surface(
        color = CrimsonError.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = CrimsonError,
            modifier = Modifier.padding(16.dp)
        )
    }
}
