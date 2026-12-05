package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CaptionStyle
import com.example.data.model.CaptionWord
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricLightBlue
import com.example.ui.theme.FrostedGlassBg
import com.example.ui.theme.HormoziYellow
import com.example.ui.theme.IceBlue
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.min

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaptionPreviewOverlay(
    words: List<CaptionWord>,
    currentPositionMs: Long,
    captionStyle: CaptionStyle,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled || words.isEmpty()) return

    val activeIdx = words.indexOfFirst { currentPositionMs in it.startMs..it.endMs }
    val centerIdx = if (activeIdx >= 0) {
        activeIdx
    } else {
        words.indexOfLast { it.endMs <= currentPositionMs }.coerceAtLeast(0)
    }
    val chunkStart = (centerIdx / 4) * 4
    val visibleWords = words.subList(chunkStart, min(chunkStart + 4, words.size))

    val content: @Composable () -> Unit = {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            visibleWords.forEachIndexed { idx, word ->
                val isSpoken = (chunkStart + idx) == activeIdx
                val scale by animateFloatAsState(
                    targetValue = if (isSpoken && captionStyle == CaptionStyle.KARAOKE_BOUNCE) 1.18f else 1.0f,
                    animationSpec = spring(),
                    label = "caption_bounce"
                )
                val displayWord = when (captionStyle) {
                    CaptionStyle.VELOCITY_ICE, CaptionStyle.HORMOZI_PUNCH, CaptionStyle.NEON_OUTLINE, CaptionStyle.COMIC_IMPACT -> word.text.uppercase()
                    else -> word.text
                }
                val color = when (captionStyle) {
                    CaptionStyle.VELOCITY_ICE -> if (isSpoken) ElectricLightBlue else CrispWhite
                    CaptionStyle.HORMOZI_PUNCH -> if (isSpoken) HormoziYellow else Color.White
                    CaptionStyle.FROSTED_GLASS -> if (isSpoken) IceBlue else Color(0xFFE2E8F0)
                    CaptionStyle.KARAOKE_BOUNCE, CaptionStyle.NEON_OUTLINE -> if (isSpoken) ElectricLightBlue else Color(0xFFCBD5E1)
                    CaptionStyle.MINIMAL_CLEAN -> if (isSpoken) Color.White else Color(0xFFE2E8F0)
                    CaptionStyle.CREATOR_POP -> if (isSpoken) Color(0xFFFF9B71) else Color.White
                    CaptionStyle.COMIC_IMPACT -> if (isSpoken) HormoziYellow else Color.White
                }

                Text(
                    text = displayWord,
                    color = color,
                    style = TextStyle(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        shadow = Shadow(
                            color = if (isSpoken && captionStyle == CaptionStyle.VELOCITY_ICE) {
                                ElectricLightBlue.copy(alpha = 0.7f)
                            } else if (captionStyle == CaptionStyle.NEON_OUTLINE) {
                                ElectricLightBlue.copy(alpha = 0.8f)
                            } else {
                                Color.Black.copy(alpha = 0.9f)
                            },
                            offset = Offset(0f, 3f),
                            blurRadius = if (isSpoken) 10f else 6f
                        )
                    ),
                    modifier = Modifier.scale(scale)
                )
            }
        }
    }

    if (captionStyle == CaptionStyle.FROSTED_GLASS) {
        Surface(
            color = FrostedGlassBg,
            border = BorderStroke(1.dp, IceBlue.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(16.dp),
            modifier = modifier
        ) {
            BoxWrapper(content)
        }
    } else {
        androidx.compose.foundation.layout.Box(
            modifier = modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun BoxWrapper(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
