package com.blankpages.trackify.ui.theme

import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import com.blankpages.trackify.ui.theme.TrackifyColors

@Stable
class GlassState {
    var renderNode: Any? by mutableStateOf(null)
    var rootPosition: Offset by mutableStateOf(Offset.Zero)
    var isRecording: Boolean = false
}

val LocalGlassState = compositionLocalOf { GlassState() }

fun Modifier.glassRoot(state: GlassState): Modifier = this
    .onGloballyPositioned { state.rootPosition = it.positionInWindow() }
    .drawWithCache {
        val width = size.width.toInt()
        val height = size.height.toInt()
        val node: Any? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && width > 0 && height > 0) {
            (state.renderNode as? RenderNode ?: RenderNode("GlassRoot")).apply {
                setPosition(0, 0, width, height)
            }
        } else {
            null
        }
        state.renderNode = node
        onDrawWithContent {
            val drawContextCanvas = drawContext.canvas
            val rn = node as? RenderNode
            if (rn != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                drawContextCanvas.nativeCanvas.isHardwareAccelerated
            ) {
                // Always draw content to screen first so content never disappears.
                drawContent()

                // Best-effort record into RenderNode for BackdropBlur sampling.
                runCatching {
                    val recordingCanvas = rn.beginRecording()
                    val composeCanvas = ComposeCanvas(recordingCanvas)
                    drawContext.canvas = composeCanvas
                    state.isRecording = true
                    try {
                        drawContent()
                    } finally {
                        state.isRecording = false
                        drawContext.canvas = drawContextCanvas
                        rn.endRecording()
                    }
                }
            } else {
                drawContent()
            }
        }
    }

enum class BlurFade { NONE, TOP_DOWN, BOTTOM_UP }

@Composable
fun BackdropBlur(
    modifier: Modifier = Modifier,
    state: GlassState = LocalGlassState.current,
    blurRadius: Float = 32f,
    tint: Color? = null,
    fade: BlurFade = BlurFade.NONE,
) {
    var position by remember { mutableStateOf(Offset.Zero) }
    val resolvedTint = tint ?: if (isSystemInDarkTheme()) {
        TrackifyColors.Black.copy(alpha = 0.46f)
    } else {
        TrackifyColors.Inverse.copy(alpha = 0.34f)
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        Box(modifier = modifier.clipToBounds().background(resolvedTint))
        return
    }
    val fadeBrush = when (fade) {
        BlurFade.TOP_DOWN -> Brush.verticalGradient(listOf(TrackifyColors.Black, TrackifyColors.Transparent))
        BlurFade.BOTTOM_UP -> Brush.verticalGradient(listOf(TrackifyColors.Transparent, TrackifyColors.Black))
        BlurFade.NONE -> null
    }
    Box(
        modifier = modifier
            .clipToBounds()
            .onGloballyPositioned { position = it.positionInWindow() }
            .then(
                if (fadeBrush != null) {
                    Modifier.graphicsLayer {
                        compositingStrategy =
                            androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                    }
                        .drawWithCache {
                            onDrawWithContent {
                                drawContent()
                                drawRect(brush = fadeBrush, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                            }
                        }
                } else {
                    Modifier
                },
            ),
    ) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val r = blurRadius.coerceIn(0f, 120f)
                    if (r > 0.5f) {
                        renderEffect = android.graphics.RenderEffect
                            .createBlurEffect(r, r, Shader.TileMode.CLAMP)
                            .asComposeRenderEffect()
                    }
                    clip = true
                },
        ) {
            if (state.isRecording) return@Canvas
            val node = state.renderNode as? RenderNode ?: return@Canvas
            if (!node.hasDisplayList()) return@Canvas
            val relX = position.x - state.rootPosition.x
            val relY = position.y - state.rootPosition.y
            translate(left = -relX, top = -relY) {
                drawIntoCanvas { it.nativeCanvas.drawRenderNode(node) }
            }
            if (resolvedTint.alpha > 0f) {
                drawRect(color = resolvedTint, size = size)
            }
        }
    }
}

@Composable
fun GlassPillBackground(
    modifier: Modifier = Modifier,
    color: Color = TrackifyColors.Transparent,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.ui.graphics.RectangleShape,
    reducedTransparency: Boolean = false,
) {
    Box(modifier = modifier.clipToBounds().background(color, shape))
}
