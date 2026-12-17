package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.model.VideoAspectRatio
import com.example.data.model.VisualStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private const val TAG = "PollinationsImage"
private const val MIN_IMAGE_INTERVAL_MS = 46_000L
private val rateLimitLock = Any()
@Volatile private var lastImageRequestAt = 0L

class PollinationsImageService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()
) {
    fun buildSceneImageUrl(
        visualPrompt: String,
        visualStyle: VisualStyle,
        aspectRatio: VideoAspectRatio,
        seed: Int
    ): String {
        val fullPrompt = "${visualPrompt.trim()}, ${visualStyle.promptDirective}, no text overlay, no watermark"
        val encoded = URLEncoder.encode(fullPrompt, "UTF-8").replace("+", "%20")
        val width = if (aspectRatio == VideoAspectRatio.PORTRAIT_9_16) 720 else 1280
        val height = if (aspectRatio == VideoAspectRatio.PORTRAIT_9_16) 1280 else 720
        val safeSeed = abs(seed) % 999_999
        return "https://image.pollinations.ai/prompt/$encoded?width=$width&height=$height&nologo=true&seed=$safeSeed"
    }

    suspend fun downloadSceneImage(
        context: Context,
        imageUrl: String,
        sceneIndex: Int
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "pollinations_scenes").apply { mkdirs() }
            val outFile = File(dir, "scene_${sceneIndex}_${abs(imageUrl.hashCode())}.jpg")
            if (outFile.exists() && outFile.length() > 4096L) {
                return@withContext Result.success(outFile)
            }
            val req = Request.Builder()
                .url(imageUrl)
                .header("User-Agent", "VelocityStudio-Android/1.0")
                .build()
            var lastError: Exception? = null
            repeat(3) { attempt ->
                // Free classic image generation is rate-limited per IP. Stagger
                // requests so multi-scene renders do not fail on the first HTTP 429.
                val waitMs = synchronized(rateLimitLock) {
                    val now = System.currentTimeMillis()
                    val wait = (MIN_IMAGE_INTERVAL_MS - (now - lastImageRequestAt)).coerceAtLeast(0L)
                    lastImageRequestAt = now + wait
                    wait
                }
                if (waitMs > 0L) Thread.sleep(waitMs)
                try {
                    client.newCall(req).execute().use { resp ->
                        if (resp.code == 429 || resp.code in 500..599) {
                            lastError = IllegalStateException("Pollinations temporarily limited or unavailable (HTTP " + resp.code + ").")
                            if (attempt < 2) Thread.sleep(MIN_IMAGE_INTERVAL_MS)
                            return@use
                        }
                        if (!resp.isSuccessful) throw IllegalStateException("Pollinations returned HTTP " + resp.code)
                        val contentType = resp.header("Content-Type").orEmpty().lowercase()
                        if (!contentType.startsWith("image/")) throw IllegalStateException("Pollinations returned a non-image response.")
                        val bytes = resp.body?.bytes() ?: throw IllegalStateException("Empty image response")
                        if (bytes.size < 1024) throw IllegalStateException("Image payload too small")
                        FileOutputStream(outFile).use { it.write(bytes) }
                        return@withContext Result.success(outFile)
                    }
                } catch (e: Exception) {
                    lastError = e
                    if (attempt == 2 || (e.message.orEmpty().contains("HTTP 4") && !e.message.orEmpty().contains("429"))) {
                        return@withContext Result.failure(e)
                    }
                }
            }
            Result.failure(lastError ?: IllegalStateException("Pollinations image generation failed."))
        } catch (e: Exception) {
            Log.e(TAG, "Failed downloading Pollinations image", e)
            Result.failure(e)
        }
    }
}
