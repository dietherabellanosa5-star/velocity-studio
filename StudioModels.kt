package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SourcePlatform(val label: String) {
    YOUTUBE("YouTube"),
    TIKTOK("TikTok"),
    INSTAGRAM("Instagram"),
    LOCAL_UPLOAD("Device Video"),
    DIRECT_LINK("Direct Video Link");
    DIRECT_LINK("Direct Video Link");

    companion object {
        fun fromRaw(raw: String?): SourcePlatform =
            entries.firstOrNull { it.name == raw } ?: YOUTUBE
    }
}

enum class CaptionStyle(
    val displayName: String,
    val description: String
) {
    VELOCITY_ICE(
        "Velocity Ice",
        "Bold uppercase sans-serif with glowing #38BDF8 active word highlight"
    ),
    HORMOZI_PUNCH(
        "Hormozi Punch",
        "High-impact kinetic text with vibrant yellow/white active word pop"
    ),
    FROSTED_GLASS(
        "Frosted Glass",
        "Minimalist crisp text inside a translucent dark-blue glass pill"
    ),
    KARAOKE_BOUNCE(
        "Karaoke Bounce",
        "Dynamic scale-up bounce animation synced to each spoken word"
    ),
    MINIMAL_CLEAN(
        "Minimal Clean",
        "Clean sentence-case captions with restrained white typography"
    ),
    CREATOR_POP(
        "Creator Pop",
        "Bold mixed-case captions with a warm active-word accent"
    ),
    NEON_OUTLINE(
        "Neon Outline",
        "High-contrast captions with a cool neon active-word glow"
    ),
    COMIC_IMPACT(
        "Comic Impact",
        "Punchy uppercase captions with energetic yellow emphasis"
    );

    companion object {
        fun fromRaw(raw: String?): CaptionStyle =
            entries.firstOrNull { it.name == raw } ?: VELOCITY_ICE
    }
}

enum class CreationMode(val label: String) {
    IDEA_TO_VIDEO("Start From Idea"),
    REMIX_FROM_LINK("Remix From Video Link");

    companion object {
        fun fromRaw(raw: String?): CreationMode =
            entries.firstOrNull { it.name == raw } ?: IDEA_TO_VIDEO
    }
}

enum class VideoAspectRatio(
    val label: String,
    val width: Int,
    val height: Int
) {
    PORTRAIT_9_16("9:16 Shorts", 720, 1280),
    LANDSCAPE_16_9("16:9 Long-form", 1280, 720);

    companion object {
        fun fromRaw(raw: String?): VideoAspectRatio =
            entries.firstOrNull { it.name == raw } ?: PORTRAIT_9_16
    }
}

enum class VoicePersona(
    val label: String,
    val pitch: Float,
    val speechRate: Float,
    val description: String
) {
    HYPE_HOST("Hype Host", 1.16f, 1.18f, "High-energy creator narration with a punchy pace"),
    DEEP_CINEMA("Deep Cinema", 0.78f, 0.90f, "Low, deliberate delivery for dramatic edits"),
    STORYTELLER("Warm Storyteller", 0.98f, 0.94f, "Natural, warm pacing for narrated stories"),
    PLAYFUL_CHARACTER("Playful Character", 1.24f, 1.10f, "Bright, animated delivery with extra energy"),
    CALM_EXPLAINER("Calm Explainer", 0.94f, 0.88f, "Relaxed and clear educational narration"),
    SUSPENSE("Suspense", 0.84f, 0.82f, "Slower delivery for mystery and tension"),
    NEWS_HOST("News Host", 1.02f, 1.02f, "Confident, crisp presenter-style narration"),
    PODCAST("Casual Podcast", 1.04f, 0.96f, "Easygoing conversational delivery"),
    RAPID_SHORTS("Rapid Shorts", 1.12f, 1.26f, "Fast, lively delivery for short-form clips");

    companion object {
        fun fromRaw(raw: String?): VoicePersona = when (raw) {
            "ENERGETIC_MALE" -> HYPE_HOST
            "DEEP_STORYTELLER" -> DEEP_CINEMA
            "CASUAL_GENZ" -> PODCAST
            "CINEMATIC_TRAILER", "MYSTERY_SUSPENSE" -> SUSPENSE
            "WARM_FRIENDLY" -> STORYTELLER
            "BRIGHT_EXPRESSIVE" -> PLAYFUL_CHARACTER
            "DOCUMENTARY" -> CALM_EXPLAINER
            "PUNCHY_SHORTS" -> RAPID_SHORTS
            else -> entries.firstOrNull { it.name == raw } ?: HYPE_HOST
        }
    }
}

enum class VisualStyle(
    val title: String,
    val shortLabel: String,
    val promptDirective: String
) {
    BLOCKY_3D(
        "Blocky 3D / Roblox-Style",
        "Blocky 3D",
        "vibrant 3D blocky avatar characters, suburban neighborhood houses and streets, expressive comedic reaction pose, stylized low-poly 3D game render, crisp lighting"
    ),
    STICKMAN_2D(
        "2D Stickman Animation",
        "2D Stickman",
        "clean minimalist 2D vector hand-drawn stickman character with expressive pose and props on textured dark slate background, bold crisp lines"
    ),
    STORY_SPLIT(
        "Story Card + Gameplay Split",
        "Story Split",
        "sleek dark slate-blue glowing story card aesthetic with dramatic cinematic neon tunnel parkour background, high contrast digital art"
    ),
    DARK_ANIME(
        "Dark Anime / Graphic Novel",
        "Dark Anime",
        "high-contrast cel-shaded dark anime frame, dramatic electric cyan rim lighting, intense graphic novel shadow ink, cinematic composition"
    ),
    STYLIZED_3D(
        "3D Stylized Cinema",
        "3D Cinema",
        "smooth stylized 3D animated cinema still, expressive original character design, cinematic lighting, volumetric atmosphere, rich depth of field"
    ),
    CINEMATIC_AI_STORY(
        "Cinematic AI Storytelling",
        "AI Story",
        "polished cinematic short-form story frame, dramatic film lighting, strong foreground subject, expressive original characters, intentional camera angle, rich environmental detail, coherent color grade, subtle depth of field"
    ),
    REALISTIC_FILM(
        "Photorealistic Film",
        "Realistic Film",
        "photorealistic live-action film still, natural material and skin textures, believable environments, dramatic but realistic lighting, cinematic lens composition, documentary-level detail"
    ),
    ILLUSTRATED_STORY(
        "Illustrated Storybook",
        "Storybook",
        "beautiful hand-painted 2D story illustration, expressive original characters, painterly textures, layered backgrounds, warm cinematic color palette, carefully composed narrative frame"
    ),
    COMIC_MOTION(
        "Comic Book Motion",
        "Comic Motion",
        "dynamic graphic-novel illustration, bold clean ink lines, expressive original characters, selective halftone texture, dramatic perspective, energetic action composition, rich limited color palette"
    ),
    CLAY_STOP_MOTION(
        "Clay Stop-Motion",
        "Clay Motion",
        "tactile handcrafted clay stop-motion animation still, original sculpted characters, visible clay texture, miniature practical sets, soft studio lighting, charming cinematic composition"
    ),
    PAPER_CUTOUT(
        "Paper-Cut Animation",
        "Paper Cutout",
        "layered paper-cut animation artwork, handcrafted paper textures, dimensional cutout characters, layered diorama scenery, soft directional shadows, playful cinematic composition"
    ),
    NARRATED_ANIMATED_STORY(
        "Narrated Animated Story",
        "Animated Story",
        "polished original animated short-film frame for narrated social storytelling, expressive stylized 2D-and-3D hybrid characters with consistent recognizable designs, clear silhouettes and readable facial expressions, richly layered cinematic environments, purposeful staging, dynamic perspective, dramatic but coherent lighting, story-driven color palette, handcrafted animation-film finish; create a distinct storyboard keyframe, not a generic static slideshow image"
    ),
    LOW_POLY_3D(
        "3D Low-Poly",
        "Low-Poly",
        "stylized low-poly 3D animated scene, faceted geometric characters and environments, deliberate readable silhouettes, soft cinematic lighting, cohesive color palette"
    ),
    TOON_PUPPETS(
        "Toon Puppets",
        "Toon Puppets",
        "expressive cartoon puppet characters with articulated toy-like proportions, tactile materials, exaggerated squash-and-stretch poses, playful staged animation"
    ),
    BATTLE_3D(
        "Battle 3D",
        "Battle 3D",
        "dynamic stylized 3D action scene, original non-realistic characters, energetic movement, dramatic camera framing, cinematic effects and clear readable action"
    ),
    STICK_FIGURES(
        "Stick Figures",
        "Stick Figures",
        "minimalist expressive stick-figure animation, clean bold linework, simple props, clear pose-to-pose movement, uncluttered backgrounds and comedic timing"
    ),
    FLAT_GLOW(
        "Flat Glow",
        "Flat Glow",
        "clean flat 2D motion-graphics style, crisp geometric shapes, luminous edge glow, smooth transitions, restrained gradients and high contrast"
    ),
    HD_2D_PIXEL(
        "HD-2D Pixel",
        "HD-2D Pixel",
        "high-definition 2D pixel-art animation, detailed pixel clusters, layered parallax scenery, expressive sprite poses, polished retro game atmosphere"
    ),
    THREE_D_MAP(
        "3D Map",
        "3D Map",
        "stylized three-dimensional map animation, miniature terrain and buildings, clear route and location storytelling, smooth aerial camera movement, polished cartographic detail"
    ),
    GLOSSY_SPACE(
        "Glossy Space",
        "Glossy Space",
        "glossy futuristic space animation, reflective surfaces, luminous planets and orbital elements, deep-space gradients, smooth cinematic camera motion"
    ),
    SKETCHBOOK(
        "Sketchbook",
        "Sketchbook",
        "hand-drawn sketchbook animation, expressive pencil and ink lines, visible paper grain, rough evolving strokes, frame-by-frame illustration feel"
    );

    companion object {
        fun fromRaw(raw: String?): VisualStyle =
            entries.firstOrNull { it.name == raw } ?: BLOCKY_3D
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val avatarUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "displayName" to displayName.ifBlank { "Velocity Creator" }.take(100),
            "email" to email.take(200),
            "avatarUrl" to avatarUrl?.take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CaptionWord(
    val text: String = "",
    val startMs: Long = 0L,
    val endMs: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "text" to text.take(80),
        "startMs" to startMs.coerceAtLeast(0L),
        "endMs" to endMs.coerceAtLeast(startMs + 50L)
    )
}

@Keep
@IgnoreExtraProperties
data class SavedClip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourcePlatform: String = SourcePlatform.YOUTUBE.name,
    val sourceUrl: String = "",
    val thumbnailUrl: String? = null,
    val localVideoPath: String? = null,
    val exportedVideoPath: String? = null,
    val viralityScore: Int = 85,
    val hookReason: String = "",
    val captionStyle: String = CaptionStyle.VELOCITY_ICE.name,
    val captionsEnabled: Boolean = true,
    val startMs: Long = 0L,
    val endMs: Long = 15000L,
    val segments: List<CaptionWord> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = endMs.coerceAtLeast(safeStart + 500L)
        return mapOf(
            "userId" to uid,
            "title" to title.ifBlank { "Untitled Viral Clip" }.take(160),
            "sourcePlatform" to SourcePlatform.fromRaw(sourcePlatform).name,
            "sourceUrl" to sourceUrl.take(1000),
            "thumbnailUrl" to thumbnailUrl?.take(1000),
            "localVideoPath" to localVideoPath?.take(500),
            "exportedVideoPath" to exportedVideoPath?.take(500),
            "viralityScore" to viralityScore.coerceIn(1, 100),
            "hookReason" to hookReason.take(500),
            "captionStyle" to CaptionStyle.fromRaw(captionStyle).name,
            "captionsEnabled" to captionsEnabled,
            "startMs" to safeStart,
            "endMs" to safeEnd,
            "segments" to segments.take(250).map { it.toMap() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }
}

@Keep
@IgnoreExtraProperties
data class StudioScene(
    val narration: String = "",
    val visualPrompt: String = "",
    val imageUrl: String = "",
    val durationSec: Long = 5L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "narration" to narration.take(600),
        "visualPrompt" to visualPrompt.take(600),
        "imageUrl" to imageUrl.take(1000),
        "durationSec" to durationSec.coerceIn(2L, 60L)
    )
}

@Keep
@IgnoreExtraProperties
data class StudioProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = CreationMode.IDEA_TO_VIDEO.name,
    val promptText: String = "",
    val referenceUrl: String? = null,
    val aspectRatio: String = VideoAspectRatio.PORTRAIT_9_16.name,
    val targetDurationSec: Int = 60,
    val voicePersona: String = VoicePersona.HYPE_HOST.name,
    val visualStyle: String = VisualStyle.BLOCKY_3D.name,
    val captionStyle: String = CaptionStyle.VELOCITY_ICE.name,
    val scenes: List<StudioScene> = emptyList(),
    val exportedVideoPath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> =
        mapOf(
            "userId" to uid,
            "title" to title.ifBlank { "Untitled Studio Video" }.take(160),
            "mode" to CreationMode.fromRaw(mode).name,
            "promptText" to promptText.ifBlank { "Viral story" }.take(2000),
            "referenceUrl" to referenceUrl?.take(1000),
            "aspectRatio" to VideoAspectRatio.fromRaw(aspectRatio).name,
            "targetDurationSec" to targetDurationSec.coerceIn(15, 300),
            "voicePersona" to VoicePersona.fromRaw(voicePersona).name,
            "visualStyle" to VisualStyle.fromRaw(visualStyle).name,
            "captionStyle" to CaptionStyle.fromRaw(captionStyle).name,
            "scenes" to scenes.take(24).map { it.toMap() },
            "exportedVideoPath" to exportedVideoPath?.take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
}

data class VideoMetadata(
    val platform: SourcePlatform,
    val url: String,
    val title: String,
    val authorName: String,
    val thumbnailUrl: String?,
    val durationMs: Long,
    val playableStreamUrl: String?,
    val localVideoPath: String?,
    val captionTracksText: String?,
    val wordTimestamps: List<CaptionWord>
)

data class ViralMomentCandidate(
    val id: String,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val viralityScore: Int,
    val hookReason: String,
    val words: List<CaptionWord>
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
