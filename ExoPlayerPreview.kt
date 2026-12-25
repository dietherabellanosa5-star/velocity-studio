package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.view.TextureView
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.ui.theme.CoolMutedGray
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File

@OptIn(UnstableApi::class)
@Composable
fun ExoPlayerPreview(
    mediaUriString: String?,
    clipStartMs: Long,
    clipEndMs: Long,
    isPlaying: Boolean,
    seekTriggerMs: Long?,
    onPositionUpdate: (Long) -> Unit,
    onPlayingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentOnPos by rememberUpdatedState(onPositionUpdate)
    val currentOnPlaying by rememberUpdatedState(onPlayingChanged)

    if (mediaUriString.isNullOrBlank()) {
        Box(
            modifier = modifier.background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No playable video stream attached",
                color = CoolMutedGray
            )
        }
        return
    }

    val exoPlayer = remember(mediaUriString, clipStartMs, clipEndMs) {
        ExoPlayer.Builder(context).build().apply {
            val uri = if (mediaUriString.startsWith("http") || mediaUriString.startsWith("content://") || mediaUriString.startsWith("file://")) {
                Uri.parse(mediaUriString)
            } else {
                Uri.fromFile(File(mediaUriString))
            }
            val builder = MediaItem.Builder().setUri(uri)
            if (clipEndMs > clipStartMs && clipEndMs > 0L) {
                builder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clipStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clipEndMs)
                        .build()
                )
            }
            setMediaItem(builder.build())
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
        }
    }

    LaunchedEffect(isPlaying, exoPlayer) {
        exoPlayer.playWhenReady = isPlaying
    }

    LaunchedEffect(seekTriggerMs, exoPlayer) {
        if (seekTriggerMs != null) {
            val relativePos = (seekTriggerMs - clipStartMs).coerceAtLeast(0L)
            exoPlayer.seekTo(relativePos)
        }
    }

    LaunchedEffect(exoPlayer) {
        while (isActive) {
            currentOnPos(clipStartMs + exoPlayer.currentPosition)
            delay(80L)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                currentOnPlaying(playing)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                // TextureView composites correctly inside Compose clipping and caption overlays.
                // SurfaceView can punch through Compose layers and appear as a black preview.
                setVideoTextureView(TextureView(ctx))
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        },
        update = { playerView ->
            playerView.player = exoPlayer
        },
        modifier = modifier.fillMaxSize()
    )
}
