package com.example.data.media

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.VoicePersona
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

private const val TAG = "TtsVoiceoverEngine"

class TtsVoiceoverEngine(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private suspend fun ensureInitialized(): TextToSpeech? = withContext(Dispatchers.Main) {
        if (tts != null && isInitialized) return@withContext tts
        suspendCancellableCoroutine { cont ->
            var engine: TextToSpeech? = null
            engine = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    engine?.language = Locale.US
                    tts = engine
                    isInitialized = true
                    if (cont.isActive) cont.resume(engine)
                } else {
                    Log.e(TAG, "TTS initialization failed with status $status")
                    if (cont.isActive) cont.resume(null)
                }
            }
            cont.invokeOnCancellation {
                engine.stop()
            }
        }
    }

    suspend fun previewVoiceover(text: String, persona: VoicePersona): Result<Unit> {
        val engine = ensureInitialized()
            ?: return Result.failure(IllegalStateException("Device Text-to-Speech engine is unavailable."))
        return withContext(Dispatchers.Main) {
            try {
                engine.setPitch(persona.pitch)
                engine.setSpeechRate(persona.speechRate)
                val utteranceId = UUID.randomUUID().toString()
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), utteranceId)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    fun stopPreview() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    suspend fun synthesizeToWavFile(
        text: String,
        persona: VoicePersona,
        outFile: File
    ): Result<File> {
        val engine = ensureInitialized()
            ?: return Result.failure(IllegalStateException("Device Text-to-Speech engine is unavailable."))
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val utteranceId = "vel_${UUID.randomUUID()}"
                engine.setPitch(persona.pitch)
                engine.setSpeechRate(persona.speechRate)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) {
                        if (id == utteranceId && cont.isActive) {
                            if (outFile.exists() && outFile.length() > 44L) {
                                cont.resume(Result.success(outFile))
                            } else {
                                cont.resume(Result.failure(IllegalStateException("Synthesized WAV file is empty.")))
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId && cont.isActive) {
                            cont.resume(Result.failure(IllegalStateException("TTS synthesis failed.")))
                        }
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId && cont.isActive) {
                            cont.resume(Result.failure(IllegalStateException("TTS synthesis failed (code $errorCode).")))
                        }
                    }
                })
                outFile.parentFile?.mkdirs()
                val res = engine.synthesizeToFile(text, Bundle(), outFile, utteranceId)
                if (res != TextToSpeech.SUCCESS && cont.isActive) {
                    cont.resume(Result.failure(IllegalStateException("TTS synthesizeToFile returned error $res")))
                }
            }
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isInitialized = false
    }
}
