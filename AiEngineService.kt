package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.CaptionStyle
import com.example.data.model.CaptionWord
import com.example.data.model.CreationMode
import com.example.data.model.StudioProject
import com.example.data.model.StudioScene
import com.example.data.model.VideoAspectRatio
import com.example.data.model.VideoMetadata
import com.example.data.model.ViralMomentCandidate
import com.example.data.model.VisualStyle
import com.example.data.model.VoicePersona
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

private const val TAG = "AiEngineService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiEngineService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build(),
    private val imageService: PollinationsImageService = PollinationsImageService()
) {
    private val hasGroqKey: Boolean
        get() {
            val k = BuildConfig.GROQ_API_KEY
            return k.isNotBlank() && k != "MY_GROQ_API_KEY"
        }

    // Schemas for Firebase AI Logic structured JSON output
    private val viralMomentsSchema = Schema.obj(
        properties = mapOf(
            "clips" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Punchy short-form title"),
                        "startMs" to Schema.integer("Start timestamp in milliseconds"),
                        "endMs" to Schema.integer("End timestamp in milliseconds"),
                        "viralityScore" to Schema.integer("Retention score from 1 to 100"),
                        "hookReason" to Schema.string("Why this hook retains viewers")
                    )
                ),
                description = "Top 3 to 5 viral clip candidates"
            )
        )
    )

    private val transcriptionSchema = Schema.obj(
        properties = mapOf(
            "words" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string("Spoken word"),
                        "startMs" to Schema.integer("Word start in ms"),
                        "endMs" to Schema.integer("Word end in ms")
                    )
                ),
                description = "Chronological word-level transcript timestamps"
            )
        )
    )

    private val studioScriptSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Catchy YouTube video title"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "narration" to Schema.string("Spoken voiceover line for this scene"),
                        "visualPrompt" to Schema.string("Detailed scene description for image generation"),
                        "durationSec" to Schema.integer("Scene duration in seconds (3 to 12)")
                    )
                ),
                description = "Ordered storyboard scenes"
            )
        )
    )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 8192
    ): GenerativeModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryViralModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, viralMomentsSchema)
    }
    private val fallbackViralModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, viralMomentsSchema)
    }

    private val primaryTranscriptModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, transcriptionSchema)
    }
    private val fallbackTranscriptModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, transcriptionSchema)
    }

    private val primaryStudioModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, studioScriptSchema)
    }
    private val fallbackStudioModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, studioScriptSchema)
    }

    /** Conversational creator assistant for practical short-form strategy and workflow help. */
    suspend fun askCreatorAssistant(question: String, contextLabel: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = "gemini-3.5-flash-lite"
                )
                val prompt = """
                    You are Velocity AI, a concise, practical assistant built into Velocity Studio.
                    Help creators with YouTube, TikTok, and Instagram short-form clipping, hooks,
                    pacing, captions, titles, storyboards, content planning, and workflow troubleshooting.
                    Give actionable, honest advice. Never claim to have edited, uploaded, or processed
                    a video unless the app explicitly reports that action. Ask for missing details only
                    when needed. Keep the answer focused and easy to follow.
                    Current workspace: $contextLabel
                    Creator message: ${question.take(1800)}
                """.trimIndent()
                val response = model.generateContent(prompt)
                val answer = response.text?.trim().orEmpty()
                if (answer.isBlank()) Result.failure(IllegalStateException("Velocity AI returned an empty answer."))
                else Result.success(answer)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Velocity AI assistant request failed", e)
                Result.failure(e)
            }
        }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Transcribes an extracted audio file using Groq Whisper (if GROQ_API_KEY is configured)
     * or keyless Firebase AI Logic multimodal Gemini audio understanding.
     */
    suspend fun transcribeAudioFile(audioFile: File, durationMs: Long): Result<List<CaptionWord>> =
        withContext(Dispatchers.IO) {
            if (hasGroqKey) {
                val groqRes = transcribeWithGroqWhisper(audioFile)
                if (groqRes.isSuccess) return@withContext groqRes
                Log.w(TAG, "Groq Whisper failed, falling back to Firebase AI Logic: ${groqRes.exceptionOrNull()?.message}")
            }

            // Keyless Firebase AI Logic multimodal audio transcription
            try {
                val bytes = audioFile.readBytes()
                if (bytes.size > 18 * 1024 * 1024) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Audio exceeds 18MB inline multimodal limit. Trim a shorter clip or set GROQ_API_KEY.")
                    )
                }
                val prompt = content {
                    inlineData(bytes, "audio/mp4")
                    text(
                        "Transcribe every spoken word in this audio accurately with millisecond startMs and endMs timestamps " +
                            "(total duration ~${durationMs}ms). Return JSON matching the schema."
                    )
                }
                val jsonText = runWithFallback(primaryTranscriptModel, fallbackTranscriptModel) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        sb.append(chunk.text.orEmpty())
                    }
                    sb.toString()
                }
                val json = JSONObject(jsonText)
                val wordsArr = json.optJSONArray("words") ?: JSONArray()
                val words = mutableListOf<CaptionWord>()
                for (i in 0 until wordsArr.length()) {
                    val obj = wordsArr.optJSONObject(i) ?: continue
                    val wordText = obj.optString("text", "").trim()
                    if (wordText.isBlank()) continue
                    val s = obj.optLong("startMs", 0L).coerceIn(0L, durationMs)
                    val e = obj.optLong("endMs", s + 300L).coerceIn(s + 80L, durationMs.coerceAtLeast(s + 100L))
                    words.add(CaptionWord(text = wordText, startMs = s, endMs = e))
                }
                Result.success(words)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Multimodal audio transcription failed", e)
                Result.failure(e)
            }
        }

    private fun transcribeWithGroqWhisper(audioFile: File): Result<List<CaptionWord>> {
        return try {
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("model", "whisper-large-v3-turbo")
                .addFormDataPart("response_format", "verbose_json")
                .addFormDataPart("timestamp_granularities[]", "word")
                .addFormDataPart(
                    "file",
                    audioFile.name,
                    audioFile.asRequestBody("audio/mp4".toMediaType())
                )
                .build()

            val request = Request.Builder()
                .url("https://api.groq.com/openai/v1/audio/transcriptions")
                .addHeader("Authorization", "Bearer ${BuildConfig.GROQ_API_KEY}")
                .post(requestBody)
                .build()

            httpClient.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException("Groq Whisper HTTP ${resp.code}: $body"))
                }
                val json = JSONObject(body)
                val wordsArr = json.optJSONArray("words")
                val result = mutableListOf<CaptionWord>()
                if (wordsArr != null) {
                    for (i in 0 until wordsArr.length()) {
                        val w = wordsArr.optJSONObject(i) ?: continue
                        val text = w.optString("word", "").trim()
                        if (text.isBlank()) continue
                        val startMs = (w.optDouble("start", 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                        val endMs = (w.optDouble("end", 0.0) * 1000.0).toLong().coerceAtLeast(startMs + 80L)
                        result.add(CaptionWord(text = text, startMs = startMs, endMs = endMs))
                    }
                } else {
                    val plainText = json.optString("text", "").trim()
                    if (plainText.isNotBlank()) {
                        plainText.split(Regex("\\s+")).forEachIndexed { idx, token ->
                            result.add(CaptionWord(token, idx * 350L, (idx + 1) * 350L))
                        }
                    }
                }
                Result.success(result)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Analyzes real video metadata + real transcript/captions to detect top 3-5 viral moments.
     */
    suspend fun detectViralMoments(
        metadata: VideoMetadata,
        creatorPreference: String = "Find the strongest viral moments"
    ): Result<List<ViralMomentCandidate>> =
        withContext(Dispatchers.IO) {
            val words = metadata.wordTimestamps
            val transcriptBlock = if (words.isNotEmpty()) {
                words.take(400).joinToString(" ") { "[${it.startMs}ms] ${it.text}" }
            } else {
                metadata.captionTracksText ?: "Title: ${metadata.title} by ${metadata.authorName}. Duration: ${metadata.durationMs}ms."
            }

            val promptText = """
                You are a viral short-form video retention strategist.
                Analyze this real video metadata and transcript, and identify the top 3 to 5 clip moments.
                CREATOR'S CLIP GOAL (prioritize this while staying faithful to the actual transcript):
                ${creatorPreference.take(500)}
                Platform: ${metadata.platform.label}
                Title: ${metadata.title}
                Creator: ${metadata.authorName}
                Total Duration (ms): ${metadata.durationMs}
                Transcript with timestamps:
                $transcriptBlock

                Rules:
                - Every startMs and endMs MUST stay inside 0..${metadata.durationMs}.
                - Each clip should be between 8000ms and 60000ms (or up to total duration if shorter).
                - Assign realistic viralityScore (65..99) and concise hookReason explaining the psychological hook.
            """.trimIndent()

            if (hasGroqKey) {
                val groqRes = runGroqChatJson(
                    systemPrompt = "Return valid JSON: {\"clips\":[{\"title\":string,\"startMs\":number,\"endMs\":number,\"viralityScore\":number,\"hookReason\":string}]}",
                    userPrompt = promptText
                )
                if (groqRes.isSuccess) {
                    val parsed = parseViralMoments(groqRes.getOrThrow(), metadata)
                    if (parsed.isNotEmpty()) return@withContext Result.success(parsed)
                }
            }

            try {
                val jsonText = runWithFallback(primaryViralModel, fallbackViralModel) { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(promptText).collect { chunk ->
                        sb.append(chunk.text.orEmpty())
                    }
                    sb.toString()
                }
                val parsed = parseViralMoments(jsonText, metadata)
                if (parsed.isEmpty()) {
                    Result.failure(IllegalStateException("AI did not return any viral clip candidates."))
                } else {
                    Result.success(parsed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Viral moment detection failed", e)
                Result.failure(e)
            }
        }

    private fun parseViralMoments(
        jsonString: String,
        metadata: VideoMetadata
    ): List<ViralMomentCandidate> {
        val json = JSONObject(jsonString)
        val arr = json.optJSONArray("clips") ?: return emptyList()
        val maxDur = metadata.durationMs.coerceAtLeast(5000L)
        val out = mutableListOf<ViralMomentCandidate>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val rawStart = obj.optLong("startMs", 0L).coerceIn(0L, (maxDur - 2000L).coerceAtLeast(0L))
            val rawEnd = obj.optLong("endMs", (rawStart + 15_000L).coerceAtMost(maxDur))
                .coerceIn(rawStart + 1000L, maxDur)
            val clipWords = metadata.wordTimestamps.filter { it.startMs in rawStart..rawEnd }
            val fallbackWords = if (clipWords.isNotEmpty()) {
                clipWords
            } else {
                val titleTokens = obj.optString("title", metadata.title)
                    .split(Regex("\\s+"))
                    .filter { it.isNotBlank() }
                val step = ((rawEnd - rawStart) / titleTokens.size.coerceAtLeast(1)).coerceIn(220L, 650L)
                titleTokens.mapIndexed { idx, w ->
                    CaptionWord(
                        text = w,
                        startMs = rawStart + idx * step,
                        endMs = (rawStart + (idx + 1) * step).coerceAtMost(rawEnd)
                    )
                }
            }
            out.add(
                ViralMomentCandidate(
                    id = "clip_${i + 1}",
                    title = obj.optString("title", "Viral Moment #${i + 1}").take(120),
                    startMs = rawStart,
                    endMs = rawEnd,
                    viralityScore = obj.optInt("viralityScore", 84).coerceIn(1, 100),
                    hookReason = obj.optString("hookReason", "Strong opening curiosity loop"),
                    words = fallbackWords
                )
            )
        }
        return out
    }

    /**
     * Generates an original scene-by-scene script for YouTube Automation Studio
     * (either Mode A: Idea-to-Video or Mode B: Remix from real reference video metadata/transcript).
     */
    suspend fun generateAutomationScript(
        userId: String,
        mode: CreationMode,
        promptText: String,
        referenceMetadata: VideoMetadata?,
        aspectRatio: VideoAspectRatio,
        targetDurationSec: Int,
        voicePersona: VoicePersona,
        visualStyle: VisualStyle,
        captionStyle: CaptionStyle
    ): Result<StudioProject> = withContext(Dispatchers.IO) {
        val sceneCount = when {
            targetDurationSec <= 35 -> 5
            targetDurationSec <= 75 -> 7
            else -> 10
        }

        val referenceContext = if (mode == CreationMode.REMIX_FROM_LINK && referenceMetadata != null) {
            val refTranscript = referenceMetadata.wordTimestamps
                .take(250)
                .joinToString(" ") { it.text }
                .ifBlank { referenceMetadata.captionTracksText.orEmpty() }
            """
            Reference Inspiration Video:
            - Platform: ${referenceMetadata.platform.label}
            - Original Title: ${referenceMetadata.title}
            - Creator: ${referenceMetadata.authorName}
            - Reference Transcript / Hook Sample: ${refTranscript.take(1600)}
            Instruction: Analyze the hook pacing, curiosity gap, and beat structure of that reference video, then write a 100% ORIGINAL, non-copyrighted script applying the user's new twist/scenario below.
            """.trimIndent()
        } else {
            "Mode: Original Idea-to-Video from scratch."
        }

        val fullPrompt = """
            You are an elite YouTube Automation scriptwriter and visual director.
            $referenceContext

            User Prompt / Twist Scenario: $promptText
            Target Video Format: ${aspectRatio.label}
            Target Total Duration: $targetDurationSec seconds
            Voice Persona: ${voicePersona.label} (${voicePersona.description})
            Visual Art Engine: ${visualStyle.title}
            Required Scene Count: $sceneCount scenes

            Write an engaging, high-retention script split into $sceneCount scenes.
            CREATIVE ENERGY: Make the default result feel lively, confident, exciting, colorful, modern, and emotionally engaging — never gloomy, lifeless, washed-out, or like a slow slideshow. Match the energy to the topic, but use an upbeat, purposeful visual rhythm unless the user explicitly requests a quiet or serious mood.
            OPENING HOOK: The first scene must grab attention immediately with a bold visual event, surprising reveal, strong human reaction, compelling product moment, or instantly understandable action. Do not open with a static portrait or empty establishing shot.
            VISUAL DIRECTION: Use rich but coherent color, clear subject separation, expressive poses and faces, purposeful lighting, strong composition, and varied camera framing. Favor vivid accent colors, clean highlights, contrast, and polished creator-video art direction over muddy gray/brown palettes.
            CONTINUITY: Keep a clear visual identity across the entire video: recurring characters must retain the same appearance, clothing, age range, and defining features; locations and color palette should remain coherent unless the story changes them.
            Treat the storyboard as consecutive keyframes from one continuous short film, not a set of unrelated posters. Make each scene visually distinct while preserving character identity, clothing, location layout, and lighting continuity.
            ACTION: Every scene must show a clear, readable action in progress: movement, reaction, interaction with an object, a transformation, a reveal, or a visible result. Avoid static standing poses, repeated compositions, title-card layouts, generic portraits, and scenes where nothing changes.
            PACING: Build a mini-story with a hook, escalation, satisfying payoff, and clean ending. Change the visual beat every scene; alternate wide shots, medium action, close reactions, dynamic low/high angles, detail shots, and reveal shots. Use purposeful camera movement cues (push-in, tracking, orbit, whip-pan, parallax) in the description when suitable. Do not repeat the same framing back-to-back.
            CREATOR-STYLE FINISH: For motivational, educational, product, and UGC-style videos, use energetic creator pacing, strong visual proof, expressive reactions, bold but tasteful caption-safe composition, and moments that give an editor clear opportunities for beat cuts and sound effects. Do not add fake claims or invented product features.
            For each scene provide:
            - narration: original, natural, confident spoken sentence(s) with a strong opening hook, short breath-friendly phrases, varied sentence rhythm, and a satisfying progression; avoid flat, repetitive, or overly gloomy delivery
            - visualPrompt: a detailed image-generation prompt tailored to "${visualStyle.title}" and its art direction; repeat key character appearance details when characters recur; describe the exact visible action, expressive pose/reaction, camera angle or movement, vivid lighting, setting, color palette, and emotional beat; compose for the requested aspect ratio; do NOT include text, subtitles, logos, or watermarks
            - durationSec: integer seconds per scene summing near $targetDurationSec
        """.trimIndent()

        try {
            val jsonText = if (hasGroqKey) {
                val groqRes = runGroqChatJson(
                    systemPrompt = "Return valid JSON: {\"title\":string,\"scenes\":[{\"narration\":string,\"visualPrompt\":string,\"durationSec\":number}]}",
                    userPrompt = fullPrompt
                )
                if (groqRes.isSuccess) groqRes.getOrThrow() else null
            } else {
                null
            } ?: runWithFallback(primaryStudioModel, fallbackStudioModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(fullPrompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }

            val json = JSONObject(jsonText)
            val title = json.optString("title", promptText.take(60)).ifBlank { "Untitled Studio Video" }
            val scenesArr = json.optJSONArray("scenes") ?: JSONArray()
            val scenes = mutableListOf<StudioScene>()
            val baseSeed = (title + promptText).hashCode()

            for (i in 0 until scenesArr.length()) {
                val obj = scenesArr.optJSONObject(i) ?: continue
                val narration = obj.optString("narration", "").trim()
                val visualPrompt = obj.optString("visualPrompt", "").trim()
                if (narration.isBlank() || visualPrompt.isBlank()) continue
                val dur = obj.optLong("durationSec", 6L).coerceIn(3L, 25L)
                val imgUrl = imageService.buildSceneImageUrl(
                    visualPrompt = visualPrompt,
                    visualStyle = visualStyle,
                    aspectRatio = aspectRatio,
                    seed = baseSeed + i * 73
                )
                scenes.add(
                    StudioScene(
                        narration = narration,
                        visualPrompt = visualPrompt,
                        imageUrl = imgUrl,
                        durationSec = dur
                    )
                )
            }

            if (scenes.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("AI returned an empty storyboard."))
            }

            Result.success(
                StudioProject(
                    userId = userId,
                    title = title.take(160),
                    mode = mode.name,
                    promptText = promptText.take(2000),
                    referenceUrl = referenceMetadata?.url,
                    aspectRatio = aspectRatio.name,
                    targetDurationSec = targetDurationSec,
                    voicePersona = voicePersona.name,
                    visualStyle = visualStyle.name,
                    captionStyle = captionStyle.name,
                    scenes = scenes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Studio script generation failed", e)
            Result.failure(e)
        }
    }

    private fun runGroqChatJson(systemPrompt: String, userPrompt: String): Result<String> {
        return try {
            val payload = JSONObject().apply {
                put("model", "llama-3.3-70b-versatile")
                put("response_format", JSONObject().put("type", "json_object"))
                put(
                    "messages",
                    JSONArray().apply {
                        put(JSONObject().put("role", "system").put("content", systemPrompt))
                        put(JSONObject().put("role", "user").put("content", userPrompt))
                    }
                )
                put("temperature", 0.7)
            }

            val req = Request.Builder()
                .url("https://api.groq.com/openai/v1/chat/completions")
                .addHeader("Authorization", "Bearer ${BuildConfig.GROQ_API_KEY}")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException("Groq Chat HTTP ${resp.code}: $body"))
                }
                val root = JSONObject(body)
                val content = root.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                Result.success(content)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
