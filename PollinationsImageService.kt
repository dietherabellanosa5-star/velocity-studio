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
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Pollinations returned HTTP ${resp.code}")
                    )
                }
                val bytes = resp.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Empty image response"))
                if (bytes.size < 1024) {
                    return@withContext Result.failure(IllegalStateException("Image payload too small"))
                }
                FileOutputStream(outFile).use { it.write(bytes) }
                Result.success(outFile)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed downloading Pollinations image", e)
            Result.failure(e)
        }
    }
}
