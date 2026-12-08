package com.example.ui.clipper

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.media.VideoProcessingEngine
import com.example.data.model.CaptionStyle
import com.example.data.model.CaptionWord
import com.example.data.model.SavedClip
import com.example.data.model.SourcePlatform
import com.example.data.model.VideoMetadata
import com.example.data.model.ViralMomentCandidate
import com.example.data.remote.AiEngineService
import com.example.data.remote.VideoLinkExtractor
import com.example.data.repository.VaultRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "ClipperViewModel"

data class ClipperUiState(
    val urlInput: String = "",
    val clipPreference: String = "Find the most hilarious moments",
    val detectedPlatform: SourcePlatform? = null,
    val urlValidationError: String? = null,
    val isProcessing: Boolean = false,
    val pipelineStepLabel: String = "",
    val metadata: VideoMetadata? = null,
    val candidates: List<ViralMomentCandidate> = emptyList(),
    val activeClip: SavedClip? = null,
    val isPlaying: Boolean = false,
    val playbackPositionMs: Long = 0L,
    val seekTriggerMs: Long? = null,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    val exportedFilePath: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class ClipperViewModel(
    private val currentUserId: String?,
    private val vaultRepository: VaultRepository?,
    private val linkExtractor: VideoLinkExtractor = VideoLinkExtractor(),
    private val aiEngine: AiEngineService = AiEngineService(),
    private val videoEngine: VideoProcessingEngine = VideoProcessingEngine()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClipperUiState())
    val uiState: StateFlow<ClipperUiState> = _uiState.asStateFlow()

    fun onClipPreferenceChanged(value: String) {
        _uiState.update { it.copy(clipPreference = value.take(500)) }
    }

    fun onUrlChanged(value: String) {
        val trimmed = value.trim()
        val platform = if (trimmed.isNotEmpty()) linkExtractor.validatePlatformUrl(trimmed) else null
        val err = if (trimmed.length > 6 && platform == null) {
            "Unsupported URL. Only YouTube, TikTok, and Instagram links are accepted."
        } else {
            null
        }
        _uiState.update {
            it.copy(
                urlInput = value,
                detectedPlatform = platform,
                urlValidationError = err,
                errorMessage = null
            )
        }
    }

    fun analyzePastedLink(context: Context) {
        val rawUrl = _uiState.value.urlInput.trim()
        val platform = linkExtractor.validatePlatformUrl(rawUrl)
        if (platform == null) {
            _uiState.update {
                it.copy(
                    urlValidationError = "Only YouTube (videos, Shorts, live), TikTok, and Instagram Reels/Video links are supported."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    pipelineStepLabel = "Fetching ${platform.label} metadata & caption tracks...",
                    errorMessage = null,
                    statusMessage = null
                )
            }
            try {
                val metaRes = linkExtractor.extractFromUrl(rawUrl)
                var meta = metaRes.getOrElse { throw it }

                // If a direct stream URL is available, download & extract audio for Whisper/Gemini STT
                if (!meta.playableStreamUrl.isNullOrBlank()) {
                    _uiState.update { it.copy(pipelineStepLabel = "Downloading stream & extracting audio...") }
                    val cachedFile = linkExtractor.downloadStreamToCache(context, meta.playableStreamUrl!!)
                    if (cachedFile != null) {
                        meta = meta.copy(
                            localVideoPath = cachedFile.absolutePath,
                            durationMs = linkExtractor.readLocalVideoDurationMs(cachedFile)
                        )
                        if (meta.wordTimestamps.isEmpty()) {
                            _uiState.update { it.copy(pipelineStepLabel = "Transcribing spoken words with AI...") }
                            val audioFile = videoEngine.extractAudioTrack(context, cachedFile.absolutePath).getOrNull()
                            if (audioFile != null) {
                                val words = aiEngine.transcribeAudioFile(audioFile, meta.durationMs).getOrNull().orEmpty()
                                if (words.isNotEmpty()) {
                                    meta = meta.copy(
                                        wordTimestamps = words,
                                        captionTracksText = words.joinToString(" ") { w -> w.text }
                                    )
                                }
                            }
                        }
                    }
                }

                _uiState.update { it.copy(pipelineStepLabel = "AI scoring top viral hook moments...") }
                val candidates = aiEngine.detectViralMoments(meta, _uiState.value.clipPreference).getOrThrow()
                if (candidates.isEmpty()) {
                    throw IllegalStateException("No usable clip moments were returned. Try a different video or preference.")
                }
                val first = candidates.first()
                val initialClip = candidateToSavedClip(first, meta)

                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        pipelineStepLabel = "",
                        metadata = meta,
                        candidates = candidates,
                        activeClip = initialClip,
                        playbackPositionMs = initialClip.startMs,
                        isPlaying = !meta.localVideoPath.isNullOrBlank() && File(meta.localVideoPath).exists(),
                        statusMessage = if (meta.localVideoPath.isNullOrBlank() || !File(meta.localVideoPath).exists()) {
                            if (meta.platform == SourcePlatform.YOUTUBE) {
                                if (meta.wordTimestamps.isEmpty()) {
                                    "YouTube preview is ready. No source captions were found; attach an MP4/MOV to generate captions and export."
                                } else {
                                    "YouTube preview and ${candidates.size} clip moments are ready. Attach an MP4/MOV to edit and export."
                                }
                            } else {
                                "Analysis is ready. Attach an MP4/MOV to preview, generate captions, and export."
                            }
                        } else {
                            "Found ${candidates.size} viral moments ready for editing."
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Link analysis failed", e)
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        pipelineStepLabel = "",
                        errorMessage = e.localizedMessage ?: "Failed to process video link."
                    )
                }
            }
        }
    }

    fun importLocalVideo(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    pipelineStepLabel = "Importing video & reading tracks...",
                    errorMessage = null,
                    statusMessage = null
                )
            }
            try {
                var meta = linkExtractor.importLocalVideo(context, uri).getOrThrow()
                val localPath = meta.localVideoPath
                    ?: throw IllegalStateException("Local video path missing.")

                _uiState.update { it.copy(pipelineStepLabel = "Extracting audio & running AI speech-to-text...") }
                val audioRes = videoEngine.extractAudioTrack(context, localPath)
                val audioFile = audioRes.getOrNull()
                if (audioFile != null) {
                    val wordsRes = aiEngine.transcribeAudioFile(audioFile, meta.durationMs)
                    val words = wordsRes.getOrNull().orEmpty()
                    if (words.isNotEmpty()) {
                        meta = meta.copy(
                            wordTimestamps = words,
                            captionTracksText = words.joinToString(" ") { w -> w.text }
                        )
                    }
                }

                _uiState.update { it.copy(pipelineStepLabel = "Detecting top viral moments & scoring hooks...") }
                val candidates = aiEngine.detectViralMoments(meta, _uiState.value.clipPreference).getOrThrow()
                if (candidates.isEmpty()) {
                    throw IllegalStateException("No usable clip moments were returned. Try a different video or preference.")
                }
                val first = candidates.first()
                val initialClip = candidateToSavedClip(first, meta)

                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        pipelineStepLabel = "",
                        metadata = meta,
                        candidates = candidates,
                        activeClip = initialClip,
                        playbackPositionMs = initialClip.startMs,
                        isPlaying = true,
                        statusMessage = "Clipped ${candidates.size} viral segments from your video."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Local video import failed", e)
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        pipelineStepLabel = "",
                        errorMessage = e.localizedMessage ?: "Failed to analyze local video."
                    )
                }
            }
        }
    }

    private fun candidateToSavedClip(candidate: ViralMomentCandidate, meta: VideoMetadata): SavedClip =
        SavedClip(
            userId = currentUserId.orEmpty(),
            title = candidate.title,
            sourcePlatform = meta.platform.name,
            sourceUrl = meta.url,
            thumbnailUrl = meta.thumbnailUrl,
            localVideoPath = meta.localVideoPath,
            viralityScore = candidate.viralityScore,
            hookReason = candidate.hookReason,
            captionStyle = CaptionStyle.VELOCITY_ICE.name,
            captionsEnabled = true,
            startMs = candidate.startMs,
            endMs = candidate.endMs,
            segments = candidate.words
        )

    fun selectCandidate(candidate: ViralMomentCandidate) {
        val meta = _uiState.value.metadata ?: return
        val existingStyle = _uiState.value.activeClip?.captionStyle ?: CaptionStyle.VELOCITY_ICE.name
        val existingEnabled = _uiState.value.activeClip?.captionsEnabled ?: true
        val clip = candidateToSavedClip(candidate, meta).copy(
            captionStyle = existingStyle,
            captionsEnabled = existingEnabled
        )
        _uiState.update {
            it.copy(
                activeClip = clip,
                playbackPositionMs = clip.startMs,
                seekTriggerMs = clip.startMs,
                exportedFilePath = null
            )
        }
    }

    fun loadSavedClip(clip: SavedClip) {
        _uiState.update {
            it.copy(
                activeClip = clip,
                playbackPositionMs = clip.startMs,
                seekTriggerMs = clip.startMs,
                exportedFilePath = clip.exportedVideoPath,
                errorMessage = null,
                statusMessage = "Loaded clip from Project Vault"
            )
        }
    }

    fun togglePlayback() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun onPlaybackPositionUpdate(posMs: Long) {
        _uiState.update { it.copy(playbackPositionMs = posMs) }
    }

    fun onPlayingChanged(playing: Boolean) {
        _uiState.update { it.copy(isPlaying = playing) }
    }

    fun seekTo(ms: Long) {
        _uiState.update { it.copy(seekTriggerMs = ms, playbackPositionMs = ms) }
    }

    fun updateCaptionStyle(style: CaptionStyle) {
        _uiState.update { state ->
            state.copy(activeClip = state.activeClip?.copy(captionStyle = style.name))
        }
    }

    fun toggleCaptions(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(activeClip = state.activeClip?.copy(captionsEnabled = enabled))
        }
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = endMs.coerceAtLeast(safeStart + 1000L)
        _uiState.update { state ->
            state.copy(
                activeClip = state.activeClip?.copy(startMs = safeStart, endMs = safeEnd),
                seekTriggerMs = safeStart,
                playbackPositionMs = safeStart
            )
        }
    }

    fun updateCaptionWord(index: Int, newText: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty()) return
        _uiState.update { state ->
            val clip = state.activeClip ?: return@update state
            val mutable = clip.segments.toMutableList()
            if (index in mutable.indices) {
                mutable[index] = mutable[index].copy(text = cleaned)
            }
            state.copy(activeClip = clip.copy(segments = mutable))
        }
    }

    fun updateClipTitle(title: String) {
        _uiState.update { state ->
            state.copy(activeClip = state.activeClip?.copy(title = title))
        }
    }

    fun saveClipToVault() {
        val repo = vaultRepository ?: return
        val clip = _uiState.value.activeClip ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, pipelineStepLabel = "Saving clip to Project Vault...") }
            val res = repo.saveClip(clip)
            res.fold(
                onSuccess = { newId ->
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            pipelineStepLabel = "",
                            activeClip = clip.copy(id = newId),
                            statusMessage = "Clip saved to your Project Vault."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            pipelineStepLabel = "",
                            errorMessage = err.localizedMessage ?: "Failed to save clip."
                        )
                    }
                }
            )
        }
    }

    /**
     * Attaches a local source to the already-selected clip without rerunning AI analysis.
     * Existing trim points, title, caption style, caption words, and caption edits are preserved.
     */
    fun attachVideoAndExport(context: Context, uri: Uri) {
        val selectedClip = _uiState.value.activeClip ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    pipelineStepLabel = "Attaching source video...",
                    errorMessage = null,
                    statusMessage = null
                )
            }
            try {
                val meta = linkExtractor.importLocalVideo(context, uri).getOrThrow()
                val localPath = meta.localVideoPath
                    ?: throw IllegalStateException("Local video path missing.")
                val duration = meta.durationMs.coerceAtLeast(1000L)
                val safeStart = selectedClip.startMs.coerceIn(0L, (duration - 1000L).coerceAtLeast(0L))
                val safeEnd = selectedClip.endMs.coerceIn(safeStart + 1000L, duration.coerceAtLeast(safeStart + 1000L))

                var captionWords = selectedClip.segments
                if (selectedClip.captionsEnabled && captionWords.isEmpty()) {
                    _uiState.update { it.copy(pipelineStepLabel = "Generating captions from the attached MP4/MOV...") }
                    val audioFile = videoEngine.extractAudioTrack(context, localPath).getOrNull()
                    if (audioFile != null) {
                        captionWords = aiEngine.transcribeAudioFile(audioFile, duration).getOrNull().orEmpty()
                    }
                }
                val clipCaptionWords = captionWords.filter {
                    it.startMs <= safeEnd && it.endMs >= safeStart
                }

                val attachedClip = selectedClip.copy(
                    sourcePlatform = meta.platform.name,
                    sourceUrl = meta.url,
                    thumbnailUrl = meta.thumbnailUrl,
                    localVideoPath = localPath,
                    exportedVideoPath = null,
                    startMs = safeStart,
                    endMs = safeEnd,
                    segments = clipCaptionWords
                )

                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        pipelineStepLabel = "",
                        metadata = meta,
                        activeClip = attachedClip,
                        isPlaying = true,
                        playbackPositionMs = safeStart,
                        seekTriggerMs = safeStart,
                        exportedFilePath = null,
                        statusMessage = if (attachedClip.captionsEnabled && attachedClip.segments.isEmpty()) {
                            "Source video attached. No transcript was available, so export will have no burned-in captions."
                        } else {
                            "Source video attached. Exporting your selected clip..."
                        }
                    )
                }
                exportClipMp4(context)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Attaching source for clip export failed", e)
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        pipelineStepLabel = "",
                        errorMessage = e.localizedMessage ?: "Could not attach the selected video."
                    )
                }
            }
        }
    }

    fun exportClipMp4(context: Context) {
        val clip = _uiState.value.activeClip ?: return
        val localSource = clip.localVideoPath
        if (localSource.isNullOrBlank() || !File(localSource).exists()) {
            _uiState.update {
                it.copy(
                    errorMessage = null,
                    statusMessage = "Analysis is ready. To preview and export, import an MP4/MOV copy that you own or have permission to use."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExporting = true,
                    exportProgress = 0.05f,
                    errorMessage = null,
                    statusMessage = "Rendering 9:16 vertical MP4 with burned-in captions..."
                )
            }
            val result = videoEngine.exportClippedVideoMp4(
                context = context,
                sourcePath = localSource,
                startMs = clip.startMs,
                endMs = clip.endMs,
                captionStyle = CaptionStyle.fromRaw(clip.captionStyle),
                captionsEnabled = clip.captionsEnabled,
                words = clip.segments,
                outputName = clip.title
            ) { progress ->
                _uiState.update { it.copy(exportProgress = progress) }
            }

            result.fold(
                onSuccess = { mp4File ->
                    val galleryResult = videoEngine.saveVideoToGallery(context, mp4File, clip.title)
                    val updatedClip = clip.copy(exportedVideoPath = mp4File.absolutePath)
                    val vaultResult = vaultRepository?.saveClip(updatedClip)
                    val savedId = vaultResult?.getOrNull() ?: clip.id
                    val destinations = buildList {
                        if (galleryResult.isSuccess) add("Movies/Velocity Studio")
                        if (vaultResult?.isSuccess == true) add("Project Vault")
                    }
                    val status = if (destinations.isNotEmpty()) {
                        "MP4 exported and saved to ${destinations.joinToString(" & ")}."
                    } else {
                        "MP4 exported to app storage. Gallery: ${galleryResult.exceptionOrNull()?.localizedMessage ?: "not saved"}. Vault: ${vaultResult?.exceptionOrNull()?.localizedMessage ?: "sign in to save clips"}."
                    }
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            exportProgress = 1f,
                            exportedFilePath = mp4File.absolutePath,
                            activeClip = updatedClip.copy(id = savedId),
                            statusMessage = status
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            errorMessage = err.localizedMessage ?: "MP4 export failed."
                        )
                    }
                }
            )
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
