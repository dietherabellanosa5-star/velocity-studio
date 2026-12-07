package com.example.ui.studio

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.media.TtsVoiceoverEngine
import com.example.data.media.VideoProcessingEngine
import com.example.data.model.CaptionStyle
import com.example.data.model.CreationMode
import com.example.data.model.StudioProject
import com.example.data.model.StudioScene
import com.example.data.model.VideoAspectRatio
import com.example.data.model.VideoMetadata
import com.example.data.model.VisualStyle
import com.example.data.model.VoicePersona
import com.example.data.remote.AiEngineService
import com.example.data.remote.PollinationsImageService
import com.example.data.remote.VideoLinkExtractor
import com.example.data.repository.VaultRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "StudioViewModel"

data class StudioUiState(
    val mode: CreationMode = CreationMode.IDEA_TO_VIDEO,
    val promptInput: String = "",
    val referenceUrlInput: String = "",
    val referenceUrlError: String? = null,
    val referenceMetadata: VideoMetadata? = null,
    val aspectRatio: VideoAspectRatio = VideoAspectRatio.PORTRAIT_9_16,
    val targetDurationSec: Int = 60,
    val voicePersona: VoicePersona = VoicePersona.HYPE_HOST,
    val visualStyle: VisualStyle = VisualStyle.BLOCKY_3D,
    val captionStyle: CaptionStyle = CaptionStyle.VELOCITY_ICE,
    val isGeneratingScript: Boolean = false,
    val generationStepLabel: String = "",
    val activeProject: StudioProject? = null,
    val isSpeakingPreview: Boolean = false,
    val isRenderingMp4: Boolean = false,
    val renderProgress: Float = 0f,
    val renderStatusLabel: String = "",
    val exportedMp4Path: String? = null,
    val isPreviewPlaying: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class StudioViewModel(
    private val currentUserId: String?,
    private val vaultRepository: VaultRepository?,
    private val ttsEngine: TtsVoiceoverEngine,
    private val linkExtractor: VideoLinkExtractor = VideoLinkExtractor(),
    private val aiEngine: AiEngineService = AiEngineService(),
    private val imageService: PollinationsImageService = PollinationsImageService(),
    private val videoEngine: VideoProcessingEngine = VideoProcessingEngine()
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    fun setMode(mode: CreationMode) {
        _uiState.update { it.copy(mode = mode, errorMessage = null, referenceUrlError = null) }
    }

    fun onPromptChanged(value: String) {
        _uiState.update { it.copy(promptInput = value, errorMessage = null) }
    }

    fun onReferenceUrlChanged(value: String) {
        val trimmed = value.trim()
        val valid = if (trimmed.isEmpty()) true else linkExtractor.validatePlatformUrl(trimmed) != null
        _uiState.update {
            it.copy(
                referenceUrlInput = value,
                referenceUrlError = if (!valid && trimmed.length > 6) {
                    "Only YouTube, TikTok, and Instagram links are supported."
                } else {
                    null
                },
                errorMessage = null
            )
        }
    }

    fun setAspectRatio(ratio: VideoAspectRatio) {
        _uiState.update { state ->
            val updatedProject = state.activeProject?.let { proj ->
                val updatedScenes = proj.scenes.mapIndexed { idx, s ->
                    s.copy(
                        imageUrl = imageService.buildSceneImageUrl(
                            s.visualPrompt,
                            state.visualStyle,
                            ratio,
                            (proj.title + idx).hashCode()
                        )
                    )
                }
                proj.copy(aspectRatio = ratio.name, scenes = updatedScenes)
            }
            state.copy(aspectRatio = ratio, activeProject = updatedProject)
        }
    }

    fun setTargetDuration(seconds: Int) {
        _uiState.update { it.copy(targetDurationSec = seconds) }
    }

    fun setVoicePersona(persona: VoicePersona) {
        _uiState.update { state ->
            state.copy(
                voicePersona = persona,
                activeProject = state.activeProject?.copy(voicePersona = persona.name)
            )
        }
    }

    fun setVisualStyle(style: VisualStyle) {
        _uiState.update { state ->
            val updatedProject = state.activeProject?.let { proj ->
                val updatedScenes = proj.scenes.mapIndexed { idx, s ->
                    s.copy(
                        imageUrl = imageService.buildSceneImageUrl(
                            s.visualPrompt,
                            style,
                            state.aspectRatio,
                            (proj.title + idx).hashCode()
                        )
                    )
                }
                proj.copy(visualStyle = style.name, scenes = updatedScenes)
            }
            state.copy(visualStyle = style, activeProject = updatedProject)
        }
    }

    fun setCaptionStyle(style: CaptionStyle) {
        _uiState.update { state ->
            state.copy(
                captionStyle = style,
                activeProject = state.activeProject?.copy(captionStyle = style.name)
            )
        }
    }

    fun generateStoryboard(context: Context) {
        val state = _uiState.value
        val prompt = state.promptInput.trim()
        if (prompt.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter a story idea or remix scenario first.") }
            return
        }

        if (state.mode == CreationMode.REMIX_FROM_LINK) {
            val url = state.referenceUrlInput.trim()
            if (linkExtractor.validatePlatformUrl(url) == null) {
                _uiState.update {
                    it.copy(referenceUrlError = "Paste a valid YouTube, TikTok, or Instagram link to remix.")
                }
                return
            }
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingScript = true,
                    generationStepLabel = if (state.mode == CreationMode.REMIX_FROM_LINK) {
                        "Extracting reference video pacing & captions..."
                    } else {
                        "AI crafting storyboard scenes & art prompts..."
                    },
                    errorMessage = null,
                    statusMessage = null
                )
            }

            try {
                var refMeta: VideoMetadata? = null
                if (state.mode == CreationMode.REMIX_FROM_LINK) {
                    var extracted = linkExtractor.extractFromUrl(state.referenceUrlInput.trim()).getOrThrow()
                    if (!extracted.playableStreamUrl.isNullOrBlank() && extracted.wordTimestamps.isEmpty()) {
                        _uiState.update { it.copy(generationStepLabel = "Analyzing reference audio hook...") }
                        val cached = linkExtractor.downloadStreamToCache(context, extracted.playableStreamUrl!!)
                        if (cached != null) {
                            val audio = videoEngine.extractAudioTrack(context, cached.absolutePath).getOrNull()
                            if (audio != null) {
                                val words = aiEngine.transcribeAudioFile(audio, extracted.durationMs).getOrNull().orEmpty()
                                if (words.isNotEmpty()) {
                                    extracted = extracted.copy(
                                        wordTimestamps = words,
                                        captionTracksText = words.joinToString(" ") { it.text }
                                    )
                                }
                            }
                        }
                    }
                    refMeta = extracted
                    _uiState.update {
                        it.copy(
                            referenceMetadata = extracted,
                            generationStepLabel = "Rewriting original script with your new twist..."
                        )
                    }
                }

                val project = aiEngine.generateAutomationScript(
                    userId = currentUserId.orEmpty(),
                    mode = state.mode,
                    promptText = prompt,
                    referenceMetadata = refMeta,
                    aspectRatio = state.aspectRatio,
                    targetDurationSec = state.targetDurationSec,
                    voicePersona = state.voicePersona,
                    visualStyle = state.visualStyle,
                    captionStyle = state.captionStyle
                ).getOrThrow()

                _uiState.update {
                    it.copy(
                        isGeneratingScript = false,
                        generationStepLabel = "",
                        activeProject = project,
                        exportedMp4Path = null,
                        statusMessage = "Generated ${project.scenes.size} scenes in ${state.visualStyle.shortLabel} style."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Storyboard generation failed", e)
                _uiState.update {
                    it.copy(
                        isGeneratingScript = false,
                        generationStepLabel = "",
                        errorMessage = e.localizedMessage ?: "Failed to generate script."
                    )
                }
            }
        }
    }

    fun updateProjectTitle(title: String) {
        _uiState.update { state ->
            state.copy(activeProject = state.activeProject?.copy(title = title))
        }
    }

    fun updateScene(index: Int, narration: String, visualPrompt: String) {
        _uiState.update { state ->
            val proj = state.activeProject ?: return@update state
            val list = proj.scenes.toMutableList()
            if (index in list.indices) {
                val old = list[index]
                val newUrl = if (visualPrompt != old.visualPrompt) {
                    imageService.buildSceneImageUrl(
                        visualPrompt,
                        state.visualStyle,
                        state.aspectRatio,
                        (visualPrompt + System.currentTimeMillis()).hashCode()
                    )
                } else {
                    old.imageUrl
                }
                list[index] = old.copy(
                    narration = narration,
                    visualPrompt = visualPrompt,
                    imageUrl = newUrl
                )
            }
            state.copy(activeProject = proj.copy(scenes = list))
        }
    }

    fun previewSceneVoiceover(narration: String) {
        viewModelScope.launch {
            if (_uiState.value.isSpeakingPreview) {
                ttsEngine.stopPreview()
                _uiState.update { it.copy(isSpeakingPreview = false) }
                return@launch
            }
            _uiState.update { it.copy(isSpeakingPreview = true) }
            val res = ttsEngine.previewVoiceover(narration, _uiState.value.voicePersona)
            if (res.isFailure) {
                _uiState.update {
                    it.copy(
                        isSpeakingPreview = false,
                        errorMessage = res.exceptionOrNull()?.localizedMessage ?: "TTS preview unavailable."
                    )
                }
            }
        }
    }

    fun previewSelectedVoiceStyle() {
        previewSceneVoiceover("Here is a quick voice preview. This is how your selected narration style will sound in Velocity Studio.")
    }

    fun previewFullScriptVoiceover() {
        val proj = _uiState.value.activeProject ?: return
        val fullNarration = proj.scenes.joinToString(". ") { it.narration }
        previewSceneVoiceover(fullNarration)
    }

    fun saveProjectToVault() {
        val repo = vaultRepository ?: return
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingScript = true, generationStepLabel = "Saving project to Vault...") }
            repo.saveStudioProject(proj).fold(
                onSuccess = { newId ->
                    _uiState.update {
                        it.copy(
                            isGeneratingScript = false,
                            generationStepLabel = "",
                            activeProject = proj.copy(id = newId),
                            statusMessage = "Project saved to your Vault."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isGeneratingScript = false,
                            generationStepLabel = "",
                            errorMessage = err.localizedMessage ?: "Failed to save project."
                        )
                    }
                }
            )
        }
    }

    fun renderAndExportMp4(context: Context) {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRenderingMp4 = true,
                    renderProgress = 0.03f,
                    renderStatusLabel = "Starting MP4 render pipeline...",
                    errorMessage = null,
                    statusMessage = null
                )
            }

            val res = videoEngine.renderStudioProjectToMp4(
                context = context,
                project = proj,
                ttsEngine = ttsEngine
            ) { progress, label ->
                _uiState.update {
                    it.copy(renderProgress = progress, renderStatusLabel = label)
                }
            }

            res.fold(
                onSuccess = { mp4File ->
                    val galleryResult = videoEngine.saveVideoToGallery(context, mp4File, proj.title)
                    val updatedProj = proj.copy(exportedVideoPath = mp4File.absolutePath)
                    val vaultResult = vaultRepository?.saveStudioProject(updatedProj)
                    val savedId = vaultResult?.getOrNull() ?: proj.id
                    val destinations = buildList {
                        if (galleryResult.isSuccess) add("Movies/Velocity Studio")
                        if (vaultResult?.isSuccess == true) add("Project Vault")
                    }
                    val status = if (destinations.isNotEmpty()) {
                        "Video rendered and saved to ${destinations.joinToString(" & ")}."
                    } else {
                        "Video rendered successfully in app storage. Gallery: ${galleryResult.exceptionOrNull()?.localizedMessage ?: "not saved"}. Vault: ${vaultResult?.exceptionOrNull()?.localizedMessage ?: "sign in to save projects"}."
                    }
                    _uiState.update {
                        it.copy(
                            isRenderingMp4 = false,
                            renderProgress = 1f,
                            renderStatusLabel = "",
                            exportedMp4Path = mp4File.absolutePath,
                            isPreviewPlaying = true,
                            activeProject = updatedProj.copy(id = savedId),
                            statusMessage = status
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isRenderingMp4 = false,
                            renderStatusLabel = "",
                            errorMessage = err.localizedMessage ?: "Failed to render MP4."
                        )
                    }
                }
            )
        }
    }

    fun loadProjectFromVault(project: StudioProject) {
        _uiState.update {
            it.copy(
                mode = CreationMode.fromRaw(project.mode),
                promptInput = project.promptText,
                referenceUrlInput = project.referenceUrl.orEmpty(),
                aspectRatio = VideoAspectRatio.fromRaw(project.aspectRatio),
                targetDurationSec = project.targetDurationSec,
                voicePersona = VoicePersona.fromRaw(project.voicePersona),
                visualStyle = VisualStyle.fromRaw(project.visualStyle),
                captionStyle = CaptionStyle.fromRaw(project.captionStyle),
                activeProject = project,
                exportedMp4Path = project.exportedVideoPath,
                errorMessage = null,
                statusMessage = "Loaded project from Vault"
            )
        }
    }

    fun togglePreviewPlayback() {
        _uiState.update { it.copy(isPreviewPlaying = !it.isPreviewPlaying) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        ttsEngine.stopPreview()
    }
}
