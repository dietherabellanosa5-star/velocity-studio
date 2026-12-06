package com.example.data.remote

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.model.CaptionWord
import com.example.data.model.SourcePlatform
import com.example.data.model.VideoMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG = "VideoLinkExtractor"

class VideoLinkExtractor(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    /**
     * Strictly accepts ONLY YouTube (videos, Shorts, live), TikTok, and Instagram (Reels/Videos).
     */
    fun validatePlatformUrl(rawUrl: String): SourcePlatform? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val host = try {
            URI(normalized).host?.lowercase()?.removePrefix("www.") ?: return null
        } catch (_: Exception) {
            return null
        }
        val path = try {
            URI(normalized).path?.lowercase().orEmpty()
        } catch (_: Exception) {
            ""
        }

        return when {
            host == "youtu.be" ||
                host == "youtube.com" ||
                host == "m.youtube.com" ||
                host == "music.youtube.com" -> SourcePlatform.YOUTUBE

            host == "tiktok.com" ||
                host == "m.tiktok.com" ||
                host == "vm.tiktok.com" ||
                host == "vt.tiktok.com" -> SourcePlatform.TIKTOK

            (host == "instagram.com" || host == "instagr.am") &&
                (path.startsWith("/reel/") || path.startsWith("/reels/") || path.startsWith("/p/") || path.startsWith("/tv/")) ->
                SourcePlatform.INSTAGRAM

            else -> null
        }
    }

    suspend fun extractFromUrl(rawUrl: String): Result<VideoMetadata> = withContext(Dispatchers.IO) {
        val platform = validatePlatformUrl(rawUrl)
            ?: return@withContext Result.failure(
                IllegalArgumentException(
                    "Unsupported URL. Only YouTube, TikTok, and Instagram links are supported."
                )
            )
        val normalizedUrl = if (rawUrl.trim().startsWith("http")) rawUrl.trim() else "https://${rawUrl.trim()}"

        try {
            when (platform) {
                SourcePlatform.YOUTUBE -> extractYouTube(normalizedUrl)
                SourcePlatform.TIKTOK -> extractTikTok(normalizedUrl)
                SourcePlatform.INSTAGRAM -> extractInstagram(normalizedUrl)
                SourcePlatform.LOCAL_UPLOAD -> Result.failure(IllegalArgumentException("Use file picker for local videos."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed extracting metadata from $normalizedUrl", e)
            Result.failure(e)
        }
    }

    private fun extractYouTube(url: String): Result<VideoMetadata> {
        val encoded = URLEncoder.encode(url, "UTF-8")
        val oembedReq = Request.Builder()
            .url("https://www.youtube.com/oembed?url=$encoded&format=json")
            .header("User-Agent", "Mozilla/5.0 (Android 15; Mobile) AppleWebKit/537.36")
            .build()

        var title = ""
        var author = ""
        var thumb: String? = null

        client.newCall(oembedReq).execute().use { resp ->
            if (resp.isSuccessful) {
                val body = resp.body?.string().orEmpty()
                if (body.isNotBlank()) {
                    val json = JSONObject(body)
                    title = json.optString("title", "")
                    author = json.optString("author_name", "")
                    thumb = json.optString("thumbnail_url", "").ifBlank { null }
                }
            }
        }

        val pageReq = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36")
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()

        var durationMs = 60_000L
        var captionWords = emptyList<CaptionWord>()
        var captionText: String? = null
        var directStreamUrl: String? = null

        client.newCall(pageReq).execute().use { resp ->
            if (resp.isSuccessful) {
                val html = resp.body?.string().orEmpty()
                if (title.isBlank()) {
                    title = extractMetaContent(html, "og:title") ?: "YouTube Video"
                }
                if (thumb.isNullOrBlank()) {
                    thumb = extractMetaContent(html, "og:image")
                }

                // Extract duration from ytInitialPlayerResponse
                val lengthMatch = Regex("\"lengthSeconds\"\\s*:\\s*\"(\\d+)\"").find(html)
                val lengthSec = lengthMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
                if (lengthSec != null && lengthSec > 0) {
                    durationMs = lengthSec * 1000L
                }

                // Extract direct non-ciphered stream URL if exposed
                val streamMatch = Regex("\"url\"\\s*:\\s*\"(https://[^\"\\\\]+googlevideo\\.com/videoplayback[^\"]+)\"").find(html)
                directStreamUrl = streamMatch?.groupValues?.getOrNull(1)
                    ?.replace("\\u0026", "&")

                // Extract real YouTube captionTracks URL
                val captionUrlMatch = Regex("\"baseUrl\"\\s*:\\s*\"(https://www\\.youtube\\.com/api/timedtext[^\"]+)\"").find(html)
                val captionUrl = captionUrlMatch?.groupValues?.getOrNull(1)
                    ?.replace("\\u0026", "&")
                if (!captionUrl.isNullOrBlank()) {
                    val json3Url = if (captionUrl.contains("fmt=")) captionUrl else "$captionUrl&fmt=json3"
                    captionWords = fetchYouTubeTimedText(json3Url)
                    if (captionWords.isNotEmpty()) {
                        captionText = captionWords.joinToString(" ") { it.text }
                    }
                }
            }
        }

        if (title.isBlank()) {
            return Result.failure(IllegalStateException("Could not fetch YouTube video metadata. Check the link and network connection."))
        }

        return Result.success(
            VideoMetadata(
                platform = SourcePlatform.YOUTUBE,
                url = url,
                title = title,
                authorName = author.ifBlank { "YouTube Creator" },
                thumbnailUrl = thumb,
                durationMs = durationMs,
                playableStreamUrl = directStreamUrl,
                localVideoPath = null,
                captionTracksText = captionText,
                wordTimestamps = captionWords
            )
        )
    }

    private fun fetchYouTubeTimedText(json3Url: String): List<CaptionWord> {
        return try {
            val req = Request.Builder()
                .url(json3Url)
                .header("User-Agent", "Mozilla/5.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank() || !body.trimStart().startsWith("{")) return emptyList()
                val json = JSONObject(body)
                val events = json.optJSONArray("events") ?: return emptyList()
                val words = mutableListOf<CaptionWord>()
                for (i in 0 until events.length()) {
                    val ev = events.optJSONObject(i) ?: continue
                    val eventStart = ev.optLong("tStartMs", 0L)
                    val eventDur = ev.optLong("dDurationMs", 2000L).coerceAtLeast(300L)
                    val segs = ev.optJSONArray("segs") ?: continue
                    for (j in 0 until segs.length()) {
                        val seg = segs.optJSONObject(j) ?: continue
                        val rawText = seg.optString("utf8", "").replace("\n", " ").trim()
                        if (rawText.isBlank()) continue
                        val offset = seg.optLong("tOffsetMs", 0L)
                        val splitWords = rawText.split(Regex("\\s+")).filter { it.isNotBlank() }
                        val wordSlice = (eventDur / splitWords.size.coerceAtLeast(1)).coerceAtLeast(150L)
                        splitWords.forEachIndexed { idx, w ->
                            val start = eventStart + offset + idx * wordSlice
                            words.add(
                                CaptionWord(
                                    text = w,
                                    startMs = start,
                                    endMs = start + wordSlice
                                )
                            )
                        }
                    }
                }
                words
            }
        } catch (e: Exception) {
            Log.w(TAG, "Timedtext parse skipped: ${e.message}")
            emptyList()
        }
    }

    private fun extractTikTok(url: String): Result<VideoMetadata> {
        val encoded = URLEncoder.encode(url, "UTF-8")
        val oembedReq = Request.Builder()
            .url("https://www.tiktok.com/oembed?url=$encoded")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36")
            .build()

        var title = ""
        var author = ""
        var thumb: String? = null

        client.newCall(oembedReq).execute().use { resp ->
            if (resp.isSuccessful) {
                val body = resp.body?.string().orEmpty()
                if (body.isNotBlank()) {
                    val json = JSONObject(body)
                    title = json.optString("title", "")
                    author = json.optString("author_name", "")
                    thumb = json.optString("thumbnail_url", "").ifBlank { null }
                }
            }
        }

        if (title.isBlank()) {
            val pageReq = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36")
                .build()
            client.newCall(pageReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val html = resp.body?.string().orEmpty()
                    title = extractMetaContent(html, "og:title")
                        ?: extractMetaContent(html, "og:description")
                        ?: "TikTok Video"
                    if (thumb.isNullOrBlank()) thumb = extractMetaContent(html, "og:image")
                }
            }
        }

        if (title.isBlank()) {
            return Result.failure(IllegalStateException("Could not load TikTok link metadata. You can also import the video directly as MP4/MOV."))
        }

        return Result.success(
            VideoMetadata(
                platform = SourcePlatform.TIKTOK,
                url = url,
                title = title,
                authorName = author.ifBlank { "TikTok Creator" },
                thumbnailUrl = thumb,
                durationMs = 45_000L,
                playableStreamUrl = null,
                localVideoPath = null,
                captionTracksText = null,
                wordTimestamps = emptyList()
            )
        )
    }

    private fun extractInstagram(url: String): Result<VideoMetadata> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36")
            .build()
        var title = ""
        var thumb: String? = null
        var videoUrl: String? = null

        client.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) {
                val html = resp.body?.string().orEmpty()
                title = extractMetaContent(html, "og:title")
                    ?: extractMetaContent(html, "og:description")
                    ?: ""
                thumb = extractMetaContent(html, "og:image")
                videoUrl = extractMetaContent(html, "og:video")
            }
        }

        val fallbackTitle = title.ifBlank {
            "Instagram Reel (${url.substringAfter("instagram.com/").take(32)})"
        }

        return Result.success(
            VideoMetadata(
                platform = SourcePlatform.INSTAGRAM,
                url = url,
                title = fallbackTitle,
                authorName = "Instagram Creator",
                thumbnailUrl = thumb,
                durationMs = 45_000L,
                playableStreamUrl = videoUrl,
                localVideoPath = null,
                captionTracksText = null,
                wordTimestamps = emptyList()
            )
        )
    }

    suspend fun importLocalVideo(context: Context, uri: Uri): Result<VideoMetadata> =
        withContext(Dispatchers.IO) {
            try {
                val displayName = resolveFileName(context, uri) ?: "Imported_Video.mp4"
                val workDir = File(context.cacheDir, "imported_videos").apply { mkdirs() }
                val destFile = File(workDir, "src_${System.currentTimeMillis()}.mp4")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected video file."))

                val retriever = MediaMetadataRetriever()
                var durationMs = 15_000L
                try {
                    retriever.setDataSource(destFile.absolutePath)
                    durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()
                        ?.coerceAtLeast(1000L)
                        ?: 15_000L
                } finally {
                    retriever.release()
                }

                Result.success(
                    VideoMetadata(
                        platform = SourcePlatform.LOCAL_UPLOAD,
                        url = displayName,
                        title = displayName.substringBeforeLast('.'),
                        authorName = "Local Upload",
                        thumbnailUrl = null,
                        durationMs = durationMs,
                        playableStreamUrl = null,
                        localVideoPath = destFile.absolutePath,
                        captionTracksText = null,
                        wordTimestamps = emptyList()
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed importing local video", e)
                Result.failure(e)
            }
        }

    suspend fun downloadStreamToCache(context: Context, streamUrl: String): File? =
        withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder()
                    .url(streamUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val body = resp.body ?: return@withContext null
                    val dir = File(context.cacheDir, "downloaded_streams").apply { mkdirs() }
                    val file = File(dir, "stream_${System.currentTimeMillis()}.mp4")
                    body.byteStream().use { input ->
                        FileOutputStream(file).use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (file.length() > 10_000L) file else null
                }
            } catch (e: Exception) {
                Log.w(TAG, "Stream download unavailable: ${e.message}")
                null
            }
        }

    private fun resolveFileName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }

    private fun extractMetaContent(html: String, property: String): String? {
        val pattern1 = Regex(
            "<meta[^>]+(?:property|name)=[\"']$property[\"'][^>]+content=[\"']([^\"']+)[\"']",
            RegexOption.IGNORE_CASE
        )
        val pattern2 = Regex(
            "<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+(?:property|name)=[\"']$property[\"']",
            RegexOption.IGNORE_CASE
        )
        return (pattern1.find(html)?.groupValues?.getOrNull(1)
            ?: pattern2.find(html)?.groupValues?.getOrNull(1))
            ?.replace("&amp;", "&")
            ?.replace("&#39;", "'")
            ?.replace("&quot;", "\"")
            ?.trim()
            ?.ifBlank { null }
    }
}
