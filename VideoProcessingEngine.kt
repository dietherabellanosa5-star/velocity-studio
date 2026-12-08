package com.example.data.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.common.OverlaySettings
import androidx.media3.effect.Presentation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.model.CaptionStyle
import com.example.data.model.CaptionWord
import com.example.data.model.StudioProject
import com.example.data.model.VideoAspectRatio
import com.example.data.model.VisualStyle
import com.example.data.model.VoicePersona
import com.example.data.remote.PollinationsImageService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

private const val TAG = "VideoProcessingEngine"

class VideoProcessingEngine(
    private val imageService: PollinationsImageService = PollinationsImageService()
) {

    /**
     * Extracts the audio track from a local MP4/MOV video into a lightweight M4A file
     * for Groq Whisper or Gemini multimodal transcription.
     */
    suspend fun extractAudioTrack(context: Context, videoPath: String): Result<File> =
        withContext(Dispatchers.IO) {
            val extractor = MediaExtractor()
            var muxer: MediaMuxer? = null
            try {
                extractor.setDataSource(videoPath)
                var audioTrackIndex = -1
                var audioFormat: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        audioFormat = fmt
                        break
                    }
                }
                if (audioTrackIndex < 0 || audioFormat == null) {
                    return@withContext Result.failure(IllegalStateException("No audio track found in selected video."))
                }

                val outDir = File(context.cacheDir, "extracted_audio").apply { mkdirs() }
                val outFile = File(outDir, "audio_${System.currentTimeMillis()}.m4a")
                extractor.selectTrack(audioTrackIndex)
                muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val muxTrackIndex = muxer.addTrack(audioFormat)
                muxer.start()

                val buffer = ByteBuffer.allocate(512 * 1024)
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = extractor.sampleTime
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(muxTrackIndex, buffer, info)
                    extractor.advance()
                }
                muxer.stop()
                Result.success(outFile)
            } catch (e: Exception) {
                Log.e(TAG, "Audio extraction failed", e)
                Result.failure(e)
            } finally {
                try {
                    muxer?.release()
                } catch (_: Exception) {
                }
                try {
                    extractor.release()
                } catch (_: Exception) {
                }
            }
        }

    /**
     * Uses Jetpack Media3 Transformer to trim a real video clip, apply 9:16 vertical crop,
     * and burn in styled captions via OverlayEffect + BitmapOverlay.
     */
    @OptIn(UnstableApi::class)
    suspend fun exportClippedVideoMp4(
        context: Context,
        sourcePath: String,
        startMs: Long,
        endMs: Long,
        captionStyle: CaptionStyle,
        captionsEnabled: Boolean,
        words: List<CaptionWord>,
        outputName: String,
        onProgress: (Float) -> Unit
    ): Result<File> {
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = outputName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40).ifBlank { "clip" }
        val outFile = File(exportDir, "${safeName}_${System.currentTimeMillis()}.mp4")

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.fromFile(File(sourcePath)))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs.coerceAtLeast(0L))
                    .setEndPositionMs(endMs.coerceAtLeast(startMs + 1000L))
                    .build()
            )
            .build()

        val videoEffects = mutableListOf<Effect>(
            Presentation.createForAspectRatio(9f / 16f, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
        )

        if (captionsEnabled && words.isNotEmpty()) {
            val shiftedWords = words.map {
                CaptionWord(
                    text = it.text,
                    startMs = (it.startMs - startMs).coerceAtLeast(0L),
                    endMs = (it.endMs - startMs).coerceAtLeast(50L)
                )
            }
            val captionOverlay = TimedCaptionBitmapOverlay(
                words = shiftedWords,
                style = captionStyle,
                canvasWidth = 640,
                canvasHeight = 200
            )
            videoEffects.add(OverlayEffect(listOf(captionOverlay)))
        }

        val editedMediaItem = EditedMediaItem.Builder(mediaItem)
            .setEffects(Effects(emptyList(), videoEffects))
            .build()

        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val handler = Handler(Looper.getMainLooper())
                var completed = false

                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            completed = true
                            onProgress(1f)
                            if (cont.isActive) cont.resume(Result.success(outFile))
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            completed = true
                            Log.e(TAG, "Transformer export error", exportException)
                            if (cont.isActive) cont.resume(Result.failure(exportException))
                        }
                    })
                    .build()

                transformer.start(editedMediaItem, outFile.absolutePath)

                val progressJob = kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch {
                    val holder = ProgressHolder()
                    while (!completed && isActive) {
                        val state = transformer.getProgress(holder)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(holder.progress / 100f)
                        }
                        delay(150L)
                    }
                }

                cont.invokeOnCancellation {
                    progressJob.cancel()
                    handler.post { transformer.cancel() }
                }
            }
        }
    }

    /**
     * Renders a complete Automation Studio project to a playable MP4 using downloaded Pollinations.ai
     * scene artwork, smooth Ken Burns motion (or Story Card + Parkour Split-Screen), synced styled
     * captions, and synthesized Android TTS voiceover audio.
     */
    suspend fun renderStudioProjectToMp4(
        context: Context,
        project: StudioProject,
        ttsEngine: TtsVoiceoverEngine,
        onProgress: (Float, String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val aspectRatio = VideoAspectRatio.fromRaw(project.aspectRatio)
            val width = aspectRatio.width
            val height = aspectRatio.height
            val visualStyle = VisualStyle.fromRaw(project.visualStyle)
            val captionStyle = CaptionStyle.fromRaw(project.captionStyle)
            val persona = VoicePersona.fromRaw(project.voicePersona)

            if (project.scenes.isEmpty()) {
                throw IllegalStateException("This project has no scenes to render. Generate the storyboard again.")
            }
            val sceneCount = project.scenes.size
            val sceneBitmaps = mutableListOf<Bitmap>()
            val sceneWavFiles = mutableListOf<File?>()
            val sceneDurationsMs = mutableListOf<Long>()

            val workDir = File(context.cacheDir, "studio_render_${System.currentTimeMillis()}").apply {
                mkdirs()
            }

            // 1. Download scene images and synthesize real TTS voiceover audio per scene
            project.scenes.forEachIndexed { idx, scene ->
                onProgress(
                    (idx.toFloat() / sceneCount) * 0.40f,
                    "Preparing scene ${idx + 1}/$sceneCount artwork & narration..."
                )
                val imgRes = imageService.downloadSceneImage(context, scene.imageUrl, idx)
                val bmp = imgRes.getOrNull()?.let { file ->
                    decodeScaledBitmap(file, width, height)
                } ?: throw IllegalStateException(
                    "Scene ${idx + 1} artwork could not be loaded. Please retry generation before rendering."
                )
                sceneBitmaps.add(bmp)

                val wavFile = File(workDir, "voice_$idx.wav")
                val ttsRes = ttsEngine.synthesizeToWavFile(scene.narration, persona, wavFile)
                val validWav = ttsRes.getOrElse {
                    throw IllegalStateException("Voiceover for scene ${idx + 1} failed: ${it.localizedMessage ?: "Text-to-speech unavailable"}")
                }
                if (validWav.length() <= 44L) {
                    throw IllegalStateException("Voiceover for scene ${idx + 1} is empty. Check that a speech engine is installed and its English voice is downloaded.")
                }
                sceneWavFiles.add(validWav)

                val wavDurMs = readWavDurationMs(validWav).takeIf { it > 0L }
                    ?: throw IllegalStateException("Voiceover for scene ${idx + 1} has an invalid audio file.")
                val targetMs = maxOf(wavDurMs + 450L, scene.durationSec * 1000L, 3000L)
                sceneDurationsMs.add(targetMs)
            }

            // 2. Build merged PCM track (44.1kHz mono/stereo normalized to 22050Hz mono 16-bit for clean AAC)
            onProgress(0.45f, "Mixing narration, original backing beat & scene effects...")
            val targetSampleRate = 22050
            val mergedPcmStream = ByteArrayOutputStream()
            val sceneWords = mutableListOf<List<CaptionWord>>()
            var cursorMs = 0L

            project.scenes.forEachIndexed { idx, scene ->
                val durMs = sceneDurationsMs[idx]
                val wav = sceneWavFiles[idx]
                val pcmBytes = wav?.let { readWavPcmResampled(it, targetSampleRate, durMs) }
                    ?: throw IllegalStateException("Voiceover audio is missing for scene ${idx + 1}.")
                mergedPcmStream.write(pcmBytes)

                val tokens = scene.narration.split(Regex("\\s+")).filter { it.isNotBlank() }
                val step = if (tokens.isNotEmpty()) durMs / tokens.size else durMs
                val words = tokens.mapIndexed { wIdx, w ->
                    CaptionWord(
                        text = w,
                        startMs = cursorMs + wIdx * step,
                        endMs = cursorMs + (wIdx + 1) * step
                    )
                }
                sceneWords.add(words)
                cursorMs += durMs
            }

            val voicePcm = mergedPcmStream.toByteArray()
            val fullPcm = mixOriginalMusicAndSceneEffects(
                voicePcm = voicePcm,
                sampleRate = targetSampleRate,
                sceneDurationsMs = sceneDurationsMs
            )
            val totalDurationMs = cursorMs.coerceAtLeast(3000L)

            // 3. Encode Video + Audio into real MP4 via MediaCodec + MediaMuxer
            val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
            val safeTitle = project.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "studio" }
            val outMp4 = File(exportDir, "${safeTitle}_${System.currentTimeMillis()}.mp4")

            encodeSlideshowWithAudioToMp4(
                outFile = outMp4,
                width = width,
                height = height,
                visualStyle = visualStyle,
                captionStyle = captionStyle,
                scenes = project.scenes,
                sceneBitmaps = sceneBitmaps,
                sceneDurationsMs = sceneDurationsMs,
                sceneWords = sceneWords,
                pcmBytes = fullPcm,
                sampleRate = targetSampleRate,
                totalDurationMs = totalDurationMs
            ) { renderFraction ->
                onProgress(0.45f + renderFraction * 0.55f, "Encoding MP4 frames (${(renderFraction * 100).toInt()}%)...")
            }

            if (!outMp4.exists() || outMp4.length() < 16_384L) {
                throw IllegalStateException("The rendered MP4 is incomplete. Please try rendering again.")
            }
            sceneBitmaps.forEach { it.recycle() }
            workDir.deleteRecursively()
            onProgress(1f, "Render complete")
            Result.success(outMp4)
        } catch (e: Exception) {
            Log.e(TAG, "Studio MP4 render failed", e)
            Result.failure(e)
        }
    }


    /**
     * Mixes an original, locally synthesized upbeat backing track and short transition
     * whooshes under the narration. No copyrighted music or remote audio assets are used.
     * The narration remains dominant through gentle ducking and a soft limiter.
     */
    private fun mixOriginalMusicAndSceneEffects(
        voicePcm: ByteArray,
        sampleRate: Int,
        sceneDurationsMs: List<Long>
    ): ByteArray {
        if (voicePcm.size < 2 || sampleRate <= 0) return voicePcm
        val sampleCount = voicePcm.size / 2
        val voice = ByteBuffer.wrap(voicePcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val output = ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val bpm = 108.0
        val beatSamples = (sampleRate * 60.0 / bpm).toInt().coerceAtLeast(1)
        val barSamples = beatSamples * 4
        val roots = doubleArrayOf(110.0, 130.81, 146.83, 98.0)
        val transitionSamples = mutableListOf<Int>()
        var elapsedMs = 0L
        sceneDurationsMs.dropLast(1).forEach { duration ->
            elapsedMs += duration
            transitionSamples.add(((elapsedMs * sampleRate) / 1000L).toInt())
        }
        val twoPi = 2.0 * PI

        for (i in 0 until sampleCount) {
            val voiceSample = voice.get(i).toDouble()
            val beatPosition = i % beatSamples
            val beatNumber = i / beatSamples
            val barNumber = i / barSamples
            val root = roots[barNumber % roots.size]

            val pad = (
                sin(twoPi * root * i / sampleRate) * 0.34 +
                sin(twoPi * root * 1.25 * i / sampleRate) * 0.17 +
                sin(twoPi * root * 1.5 * i / sampleRate) * 0.12
            )
            val bassEnvelope = exp(-beatPosition.toDouble() / (sampleRate * 0.20))
            val bass = sin(twoPi * (root / 2.0) * beatPosition / sampleRate) * bassEnvelope * 0.72

            val beatInBar = beatNumber % 4
            val snarePhase = beatPosition.toDouble() / sampleRate
            val kick = if ((beatInBar == 0 || beatInBar == 2) && beatPosition < sampleRate * 0.16) {
                sin(twoPi * (48.0 + 70.0 * exp(-beatPosition.toDouble() / (sampleRate * 0.035))) *
                    beatPosition / sampleRate) *
                    exp(-beatPosition.toDouble() / (sampleRate * 0.075)) * 0.92
            } else 0.0
            val snare = if ((beatInBar == 1 || beatInBar == 3) && snarePhase < 0.13) {
                val noise = sin(i * 12.9898) * 0.55 + sin(i * 78.233) * 0.25
                noise * exp(-snarePhase / 0.045) * 0.42
            } else 0.0
            val eighthPosition = i % (beatSamples / 2).coerceAtLeast(1)
            val hat = if (eighthPosition < sampleRate * 0.018) {
                sin(i * 0.91) * exp(-eighthPosition.toDouble() / (sampleRate * 0.008)) * 0.10
            } else 0.0

            var effect = 0.0
            for (boundary in transitionSamples) {
                val offset = i - boundary
                if (offset in 0 until (sampleRate * 0.24).toInt()) {
                    val progress = offset.toDouble() / (sampleRate * 0.24)
                    val noise = sin(i * 19.19) * 0.55 + sin(i * 53.71) * 0.35
                    effect += noise * sin(PI * progress) * 0.22
                }
            }

            val music = pad * 0.28 + bass * 0.42 + kick + snare + hat
            val duck = if (abs(voiceSample) > 450.0) 0.105 else 0.17
            val mixed = voiceSample + music * 32767.0 * duck + effect * 32767.0
            val limited = mixed / (1.0 + abs(mixed) / 32767.0 * 0.32)
            output.put(i, limited.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
        }
        return ByteBuffer.allocate(sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN).apply {
            asShortBuffer().put(output)
        }.array()
    }

    private fun encodeSlideshowWithAudioToMp4(
        outFile: File,
        width: Int,
        height: Int,
        visualStyle: VisualStyle,
        captionStyle: CaptionStyle,
        scenes: List<com.example.data.model.StudioScene>,
        sceneBitmaps: List<Bitmap?>,
        sceneDurationsMs: List<Long>,
        sceneWords: List<List<CaptionWord>>,
        pcmBytes: ByteArray,
        sampleRate: Int,
        totalDurationMs: Long,
        onRenderProgress: (Float) -> Unit
    ) {
        val fps = 24
        val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, if (width > height) 4_000_000 else 3_200_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }
        val videoCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        videoCodec.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = videoCodec.createInputSurface()
        videoCodec.start()

        val audioFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val audioCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        audioCodec.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        audioCodec.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var videoTrackIndex = -1
        var audioTrackIndex = -1
        var muxerStarted = false

        data class PendingEncodedSample(
            val trackIndex: Int,
            val bytes: ByteArray,
            val info: MediaCodec.BufferInfo
        )
        val pendingSamples = mutableListOf<PendingEncodedSample>()

        fun writeOrQueueSample(trackIndex: Int, buffer: ByteBuffer, info: MediaCodec.BufferInfo) {
            val duplicate = buffer.duplicate()
            duplicate.position(info.offset)
            duplicate.limit(info.offset + info.size)
            if (muxerStarted) {
                muxer.writeSampleData(trackIndex, duplicate, info)
            } else {
                val bytes = ByteArray(info.size)
                duplicate.get(bytes)
                val copiedInfo = MediaCodec.BufferInfo().apply {
                    set(0, bytes.size, info.presentationTimeUs, info.flags)
                }
                pendingSamples.add(PendingEncodedSample(trackIndex, bytes, copiedInfo))
            }
        }

        val totalFrames = ((totalDurationMs * fps) / 1000L).toInt().coerceAtLeast(fps)
        val videoInfo = MediaCodec.BufferInfo()
        val audioInfo = MediaCodec.BufferInfo()

        fun tryStartMuxer() {
            if (!muxerStarted && videoTrackIndex >= 0 && audioTrackIndex >= 0) {
                muxer.start()
                muxerStarted = true
                // Preserve encoded samples produced while the second track format was pending.
                pendingSamples.sortedBy { it.info.presentationTimeUs }.forEach { sample ->
                    muxer.writeSampleData(
                        sample.trackIndex,
                        ByteBuffer.wrap(sample.bytes),
                        sample.info
                    )
                }
                pendingSamples.clear()
            }
        }

        fun drainVideo(endOfStream: Boolean) {
            if (endOfStream) videoCodec.signalEndOfInputStream()
            while (true) {
                val outIdx = videoCodec.dequeueOutputBuffer(videoInfo, if (endOfStream) 10_000L else 0L)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    videoTrackIndex = muxer.addTrack(videoCodec.outputFormat)
                    tryStartMuxer()
                } else if (outIdx >= 0) {
                    val buf = videoCodec.getOutputBuffer(outIdx)
                    if (buf != null && videoInfo.size > 0 && (videoInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        writeOrQueueSample(videoTrackIndex, buf, videoInfo)
                    }
                    videoCodec.releaseOutputBuffer(outIdx, false)
                    if ((videoInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }

        var pcmOffset = 0
        var audioInputDone = false
        var audioOutputDone = false

        fun pumpAudio(drainAll: Boolean) {
            while (!audioOutputDone) {
                if (!audioInputDone) {
                    val inIdx = audioCodec.dequeueInputBuffer(2000L)
                    if (inIdx >= 0) {
                        val inBuf = audioCodec.getInputBuffer(inIdx)!!
                        inBuf.clear()
                        if (pcmOffset >= pcmBytes.size) {
                            audioCodec.queueInputBuffer(
                                inIdx,
                                0,
                                0,
                                (pcmOffset / 2L) * 1_000_000L / sampleRate,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            audioInputDone = true
                        } else {
                            val chunk = min(inBuf.remaining(), pcmBytes.size - pcmOffset)
                            inBuf.put(pcmBytes, pcmOffset, chunk)
                            val ptsUs = (pcmOffset / 2L) * 1_000_000L / sampleRate
                            pcmOffset += chunk
                            audioCodec.queueInputBuffer(inIdx, 0, chunk, ptsUs, 0)
                        }
                    }
                }
                val outIdx = audioCodec.dequeueOutputBuffer(audioInfo, 2000L)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!drainAll) break
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    audioTrackIndex = muxer.addTrack(audioCodec.outputFormat)
                    tryStartMuxer()
                } else if (outIdx >= 0) {
                    val buf = audioCodec.getOutputBuffer(outIdx)
                    if (buf != null && audioInfo.size > 0 && (audioInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        writeOrQueueSample(audioTrackIndex, buf, audioInfo)
                    }
                    audioCodec.releaseOutputBuffer(outIdx, false)
                    if ((audioInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        audioOutputDone = true
                        break
                    }
                }
            }
        }

        // Prime audio format first so muxer starts reliably before video buffers queue up
        while (!muxerStarted && !audioOutputDone) {
            pumpAudio(false)
            drainVideo(false)
            if (audioTrackIndex >= 0 && videoTrackIndex < 0) break
        }

        // Precompute scene boundary timestamps
        val sceneStarts = mutableListOf<Long>()
        var acc = 0L
        sceneDurationsMs.forEach { d ->
            sceneStarts.add(acc)
            acc += d
        }

        for (frameIdx in 0 until totalFrames) {
            val timeMs = (frameIdx * 1000L) / fps
            var sceneIdx = 0
            for (i in sceneStarts.indices) {
                if (timeMs >= sceneStarts[i]) sceneIdx = i
            }
            val sceneStart = sceneStarts[sceneIdx]
            val sceneDur = sceneDurationsMs[sceneIdx].coerceAtLeast(1000L)
            val sceneProgress = ((timeMs - sceneStart).toFloat() / sceneDur).coerceIn(0f, 1f)

            val canvas = inputSurface.lockCanvas(null)
            try {
                drawStudioFrame(
                    canvas = canvas,
                    width = width,
                    height = height,
                    bitmap = sceneBitmaps.getOrNull(sceneIdx),
                    visualStyle = visualStyle,
                    captionStyle = captionStyle,
                    sceneTitle = scenes.getOrNull(sceneIdx)?.narration.orEmpty(),
                    words = sceneWords.getOrNull(sceneIdx).orEmpty(),
                    timeMs = timeMs,
                    sceneTimeMs = (timeMs - sceneStart).coerceAtLeast(0L),
                    sceneProgress = sceneProgress,
                    sceneIndex = sceneIdx
                )
            } finally {
                inputSurface.unlockCanvasAndPost(canvas)
            }

            drainVideo(false)
            pumpAudio(false)
            if (frameIdx % 6 == 0) {
                onRenderProgress(frameIdx.toFloat() / totalFrames)
            }
        }

        drainVideo(true)
        pumpAudio(true)

        try {
            if (muxerStarted) muxer.stop()
        } catch (_: Exception) {
        }
        muxer.release()
        videoCodec.stop()
        videoCodec.release()
        inputSurface.release()
        audioCodec.stop()
        audioCodec.release()
    }

    private fun drawStudioFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        bitmap: Bitmap?,
        visualStyle: VisualStyle,
        captionStyle: CaptionStyle,
        sceneTitle: String,
        words: List<CaptionWord>,
        timeMs: Long,
        sceneTimeMs: Long,
        sceneProgress: Float,
        sceneIndex: Int
    ) {
        canvas.drawColor(Color.parseColor("#090D14"))

        if (visualStyle == VisualStyle.STORY_SPLIT) {
            // Top half: Dark-blue/slate animated story card; Bottom half: Dynamic neon cyber-parkour runner motion
            val halfH = height / 2f
            if (bitmap != null) {
                drawKenBurnsBitmap(canvas, bitmap, RectF(0f, 0f, width.toFloat(), halfH), sceneProgress, sceneIndex)
            } else {
                val bgPaint = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, width.toFloat(), halfH,
                        Color.parseColor("#0B1628"), Color.parseColor("#111827"),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), halfH, bgPaint)
            }

            // Story card overlay on top half
            val cardRect = RectF(44f, 64f, width - 44f, halfH - 36f)
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CC111827") }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                color = Color.parseColor("#38BDF8")
            }
            canvas.drawRoundRect(cardRect, 28f, 28f, cardPaint)
            canvas.drawRoundRect(cardRect, 28f, 28f, borderPaint)

            // Bottom half: Dynamic procedural neon cyber-parkour tunnel motion
            drawParkourSplitMotion(canvas, RectF(0f, halfH, width.toFloat(), height.toFloat()), timeMs)
        } else {
            val fullRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
            if (bitmap != null) {
                drawKenBurnsBitmap(canvas, bitmap, fullRect, sceneProgress, sceneIndex)
            } else {
                val fallbackPaint = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, height.toFloat(),
                        Color.parseColor("#0F172A"), Color.parseColor("#090D14"),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(fullRect, fallbackPaint)
            }
            // Subtle bottom gradient vignette for caption legibility
            val vignette = Paint().apply {
                shader = LinearGradient(
                    0f, height * 0.55f, 0f, height.toFloat(),
                    Color.TRANSPARENT, Color.parseColor("#D9090D14"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, height * 0.55f, width.toFloat(), height.toFloat(), vignette)
        }

        // Draw active caption overlay
        drawStyledCaptionsOnCanvas(
            canvas = canvas,
            width = width,
            height = height,
            words = words,
            // CaptionWord timestamps are relative to the current scene, not the full video.
            timeMs = sceneTimeMs,
            style = captionStyle,
            fallbackText = sceneTitle
        )
    }

    private fun drawKenBurnsBitmap(
        canvas: Canvas,
        bmp: Bitmap,
        dest: RectF,
        progress: Float,
        sceneIndex: Int
    ) {
        canvas.save()
        canvas.clipRect(dest)
        // Stronger, eased camera travel makes each still-art scene visibly move.
        val eased = progress.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
        val direction = if (sceneIndex % 2 == 0) 1f else -1f
        val zoom = 1.0f + 0.22f * (if (sceneIndex % 2 == 0) eased else 1f - eased)
        val panX = direction * dest.width() * 0.055f * eased
        val panY = (if (sceneIndex % 3 == 0) -1f else 1f) *
            dest.height() * 0.022f * sin(progress * PI).toFloat()
        val scale = maxOf(dest.width() / bmp.width, dest.height() / bmp.height) * zoom
        val drawW = bmp.width * scale
        val drawH = bmp.height * scale
        val left = dest.centerX() - drawW / 2f + panX
        val top = dest.centerY() - drawH / 2f + panY
        canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
    }

    private fun drawParkourSplitMotion(canvas: Canvas, bounds: RectF, timeMs: Long) {
        canvas.save()
        canvas.clipRect(bounds)
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, bounds.top, 0f, bounds.bottom,
                Color.parseColor("#07111F"), Color.parseColor("#0F2942"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(bounds, bg)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            strokeWidth = 3f
            alpha = 140
        }
        val vpX = bounds.centerX()
        val vpY = bounds.top + 36f
        for (i in -6..6) {
            val endX = vpX + i * (bounds.width() / 5f)
            canvas.drawLine(vpX, vpY, endX, bounds.bottom, linePaint)
        }
        val phase = (timeMs % 700L) / 700f
        for (row in 0..7) {
            val t = ((row / 8f) + phase / 8f) % 1f
            val y = vpY + (t * t) * (bounds.height() - 36f)
            linePaint.alpha = (40 + t * 180).toInt().coerceIn(40, 220)
            canvas.drawLine(bounds.left, y, bounds.right, y, linePaint)
        }

        // Animated glowing runner orb hopping across perspective track
        val hop = kotlin.math.abs(sin(timeMs / 240.0)).toFloat()
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7DD3FC") }
        val cx = bounds.centerX() + cos(timeMs / 650.0).toFloat() * (bounds.width() * 0.14f)
        val cy = bounds.bottom - 110f - hop * 52f
        canvas.drawCircle(cx, cy, 24f, orbPaint)
        canvas.restore()
    }

    private fun decodeScaledBitmap(file: File, targetW: Int, targetH: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / sample > targetW * 2 || opts.outHeight / sample > targetH * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        } catch (_: Exception) {
            null
        }
    }

    private fun readWavDurationMs(wavFile: File): Long {
        return try {
            FileInputStream(wavFile).use { fis ->
                val header = ByteArray(44)
                if (fis.read(header) < 44) return 4000L
                val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
                val byteRate = bb.getInt(28).coerceAtLeast(16000)
                val dataBytes = (wavFile.length() - 44L).coerceAtLeast(0L)
                (dataBytes * 1000L) / byteRate
            }
        } catch (_: Exception) {
            4000L
        }
    }

    private fun readWavPcmResampled(wavFile: File, targetRate: Int, targetDurationMs: Long): ByteArray {
        require(targetRate >= 8000) { "Voiceover target sample rate is invalid." }
        val targetSamples = ((targetRate.toLong() * targetDurationMs.coerceAtLeast(1L)) / 1000L)
            .coerceIn(1L, Int.MAX_VALUE.toLong() / 2L).toInt()
        val out = ByteArray(targetSamples * 2)

        FileInputStream(wavFile).use { fis ->
            val header = ByteArray(44)
            var headerBytesRead = 0
            while (headerBytesRead < header.size) {
                val count = fis.read(header, headerBytesRead, header.size - headerBytesRead)
                if (count <= 0) throw IllegalStateException("Voiceover WAV header is incomplete.")
                headerBytesRead += count
            }

            val headerBuffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val audioFormat = headerBuffer.getShort(20).toInt() and 0xFFFF
            val channels = headerBuffer.getShort(22).toInt() and 0xFFFF
            val sourceRate = headerBuffer.getInt(24)
            val bitsPerSample = headerBuffer.getShort(34).toInt() and 0xFFFF
            if (audioFormat != 1 || bitsPerSample != 16 || channels !in 1..2 || sourceRate < 8000) {
                throw IllegalStateException(
                    "Voiceover WAV must be 16-bit PCM mono or stereo. Check the device speech engine."
                )
            }

            val raw = fis.readBytes()
            val bytesPerFrame = channels * 2
            val sourceFrames = raw.size / bytesPerFrame
            if (sourceFrames <= 0) {
                throw IllegalStateException("Voiceover WAV contains no audio samples.")
            }

            val sourceBuffer = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
            val outputBuffer = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            for (i in 0 until targetSamples) {
                val sourceIndex = ((i.toDouble() * sourceRate) / targetRate).toInt()
                val sample = if (sourceIndex < sourceFrames) {
                    var sum = 0
                    for (channel in 0 until channels) {
                        sum += sourceBuffer.getShort((sourceIndex * channels + channel) * 2).toInt()
                    }
                    (sum / channels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                } else {
                    0
                }
                outputBuffer.put(i, sample)
            }
        }
        return out
    }

    suspend fun saveVideoToGallery(context: Context, sourceMp4: File, title: String): Result<Uri> =
        withContext(Dispatchers.IO) {
            var insertedUri: Uri? = null
            try {
                if (!sourceMp4.isFile || sourceMp4.length() <= 0L) {
                    throw IllegalStateException("The exported MP4 is missing or empty.")
                }
                val safeTitle = title.replace(Regex("[^a-zA-Z0-9 _-]"), "").take(48).ifBlank { "Velocity_Export" }
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "${safeTitle}_${System.currentTimeMillis()}.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Velocity Studio")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Unable to create MediaStore video entry.")
                insertedUri = uri

                val output = resolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Android could not open the gallery output stream.")
                output.use { out ->
                    FileInputStream(sourceMp4).use { input -> input.copyTo(out) }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val publishValues = ContentValues().apply {
                        put(MediaStore.Video.Media.IS_PENDING, 0)
                    }
                    val updatedRows = resolver.update(uri, publishValues, null, null)
                    if (updatedRows <= 0) {
                        throw IllegalStateException("Android could not publish the exported video in the gallery.")
                    }
                }
                Result.success(uri)
            } catch (e: Exception) {
                insertedUri?.let { uri ->
                    try { context.contentResolver.delete(uri, null, null) }
                    catch (cleanupError: Exception) {
                        Log.w(TAG, "Failed to remove incomplete gallery entry", cleanupError)
                    }
                }
                Log.e(TAG, "Failed saving MP4 to gallery", e)
                Result.failure(e)
            }
        }

    fun getShareUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    companion object {
        fun drawStyledCaptionsOnCanvas(
            canvas: Canvas,
            width: Int,
            height: Int,
            words: List<CaptionWord>,
            timeMs: Long,
            style: CaptionStyle,
            fallbackText: String = "",
            drawBottomY: Float = height * 0.78f
        ) {
            val activeIdx = words.indexOfFirst { timeMs in it.startMs..it.endMs }
            val windowWords = if (words.isNotEmpty()) {
                val center = if (activeIdx >= 0) activeIdx else words.indexOfLast { it.endMs <= timeMs }.coerceAtLeast(0)
                val chunkStart = (center / 4) * 4
                words.subList(chunkStart, min(chunkStart + 4, words.size))
            } else if (fallbackText.isNotBlank()) {
                fallbackText.split(Regex("\\s+")).take(5).map { CaptionWord(it, 0L, 1000L) }
            } else {
                return
            }

            val textSizePx = (width * 0.055f).coerceIn(30f, 54f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = textSizePx
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setShadowLayer(8f, 0f, 4f, Color.BLACK)
            }

            val displayStrings = windowWords.map {
                if (style == CaptionStyle.VELOCITY_ICE || style == CaptionStyle.HORMOZI_PUNCH) {
                    it.text.uppercase()
                } else {
                    it.text
                }
            }
            val spaceW = paint.measureText(" ")
            val totalW = displayStrings.sumOf { paint.measureText(it).toDouble() }.toFloat() +
                spaceW * (displayStrings.size - 1).coerceAtLeast(0)

            val padX = 28f
            val padY = 18f
            val pillRect = RectF(
                (width - totalW) / 2f - padX,
                drawBottomY - textSizePx - padY,
                (width + totalW) / 2f + padX,
                drawBottomY + padY * 1.2f
            )

            if (style == CaptionStyle.FROSTED_GLASS) {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#BF0B1324") }
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                    color = Color.parseColor("#7DD3FC")
                }
                canvas.drawRoundRect(pillRect, 24f, 24f, bgPaint)
                canvas.drawRoundRect(pillRect, 24f, 24f, strokePaint)
            }

            var xCursor = (width - totalW) / 2f
            windowWords.forEachIndexed { idx, word ->
                val isSpoken = timeMs in word.startMs..word.endMs
                val label = displayStrings[idx]
                val w = paint.measureText(label)

                paint.color = when (style) {
                    CaptionStyle.VELOCITY_ICE ->
                        if (isSpoken) Color.parseColor("#38BDF8") else Color.parseColor("#F8FAFC")
                    CaptionStyle.HORMOZI_PUNCH ->
                        if (isSpoken) Color.parseColor("#FACC15") else Color.WHITE
                    CaptionStyle.FROSTED_GLASS ->
                        if (isSpoken) Color.parseColor("#7DD3FC") else Color.parseColor("#E2E8F0")
                    CaptionStyle.KARAOKE_BOUNCE, CaptionStyle.NEON_OUTLINE ->
                        if (isSpoken) Color.parseColor("#38BDF8") else Color.parseColor("#CBD5E1")
                    CaptionStyle.MINIMAL_CLEAN ->
                        if (isSpoken) Color.WHITE else Color.parseColor("#E2E8F0")
                    CaptionStyle.CREATOR_POP ->
                        if (isSpoken) Color.parseColor("#FF9B71") else Color.WHITE
                    CaptionStyle.COMIC_IMPACT ->
                        if (isSpoken) Color.parseColor("#FACC15") else Color.WHITE
                }

                if (style == CaptionStyle.KARAOKE_BOUNCE && isSpoken) {
                    canvas.save()
                    canvas.scale(1.16f, 1.16f, xCursor + w / 2f, drawBottomY - textSizePx / 2f)
                    canvas.drawText(label, xCursor, drawBottomY, paint)
                    canvas.restore()
                } else {
                    canvas.drawText(label, xCursor, drawBottomY, paint)
                }
                xCursor += w + spaceW
            }
        }
    }
}

@UnstableApi
private class TimedCaptionBitmapOverlay(
    private val words: List<CaptionWord>,
    private val style: CaptionStyle,
    private val canvasWidth: Int,
    private val canvasHeight: Int
) : BitmapOverlay() {

    private val bitmap = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap)
    private var lastBucketKey: Int = Int.MIN_VALUE

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val timeMs = presentationTimeUs / 1000L
        val activeIdx = words.indexOfFirst { timeMs in it.startMs..it.endMs }
        val bucketKey = if (activeIdx >= 0) activeIdx else -(timeMs / 250L).toInt()
        if (bucketKey != lastBucketKey) {
            lastBucketKey = bucketKey
            canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
            VideoProcessingEngine.drawStyledCaptionsOnCanvas(
                canvas = canvas,
                width = canvasWidth,
                height = canvasHeight,
                words = words,
                timeMs = timeMs,
                style = style,
                drawBottomY = canvasHeight * 0.65f
            )
        }
        return bitmap
    }

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings =
        StaticOverlaySettings.Builder()
            .setOverlayFrameAnchor(0f, -0.58f)
            .build()
}
