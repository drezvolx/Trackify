package com.blankpages.trackify.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Mochy-style `GlassState`. No backdrop capture; pure state for reduced transparency/fallback.
 */
class GlassState {
    var scrollOffset by mutableFloatStateOf(0f)
    var pureBlack by mutableStateOf(false)
    var reducedTransparency by mutableStateOf(false)
    var blurAvailable by mutableStateOf(true)
}

/**
 * `FrostedChromeGlass`. Light frosted glass + hairline + highlight. **Fallback no-blur**.
 * No heavy backdrop blur RenderNode; no hardcoded color. `reducedTransparency` -> opaque.
 */
@Composable
fun FrostedChromeGlass(
    modifier: Modifier = Modifier,
    state: GlassState = GlassState(),
    barColor: Color,
    lineColor: Color,
    highlightColor: Color,
    transparentColor: Color,
    shape: Shape = RectangleShape,
    scrim: Boolean = false,
    grain: Boolean = false,
    hairline: Boolean = true,
    blurRadius: androidx.compose.ui.unit.Dp = 12.dp,
    content: @Composable () -> Unit = {},
) {
    val opaque = state.reducedTransparency || !state.blurAvailable || state.pureBlack
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .blur(if (opaque) 0.dp else blurRadius)
            .background(if (opaque) barColor.copy(alpha = 1f) else barColor)
            .border(if (hairline) 1.dp else 0.dp, lineColor, shape)
            .drawWithContent {
                if (scrim) {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(
                                transparentColor,
                                barColor.copy(alpha = 0.5f),
                                barColor.copy(alpha = 0.9f),
                                barColor,
                            ),
                        ),
                    )
                }
                drawContent()
                drawLine(
                    color = highlightColor,
                    start = Offset(0f, 1f),
                    end = Offset(size.width, 1f),
                    strokeWidth = 1f,
                )
                // `grain` is intentionally a no-op; no grain asset, no heavy shader.
                @Suppress("UNUSED_EXPRESSION")
                grain
            },
    ) { content() }
}

/** `GlassPillBackground`. Light pill; fallback no-blur; no hardcoded color. */
@Composable
fun GlassPillBackground(
    modifier: Modifier = Modifier,
    color: Color,
    shape: Shape = RectangleShape,
    reducedTransparency: Boolean = false,
    blurAvailable: Boolean = true,
) {
    val resolved = if (reducedTransparency || !blurAvailable) color.copy(alpha = 1f) else color
    Box(
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .background(resolved, shape),
    )
}
