package com.blankpages.trackify.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch

/** `rememberNavPill`. */
@Stable
class NavPillState(initialIndex: Int) {
    val left = Animatable(initialIndex.toFloat())
    val right = Animatable(initialIndex.toFloat())
}

@Composable
fun rememberNavPill(selectedIndex: Int): NavPillState {
    val state = remember { NavPillState(selectedIndex) }
    val scope = rememberCoroutineScope()
    val target = selectedIndex.toFloat()
    LaunchedEffect(selectedIndex) {
        scope.launch { state.left.animateTo(target, tween(200)) }
        scope.launch { state.right.animateTo(target, tween(200)) }
    }
    return state
}

/** `navPillDrag`. Drag to pick a tab. */
fun Modifier.navPillDrag(pill: NavPillState, tabCount: Int, selectedIndex: Int, onPick: (Int) -> Unit): Modifier =
    composed {
        val scope = rememberCoroutineScope()
        pointerInput(tabCount, selectedIndex) {
            val slotWidth = if (tabCount > 0) size.width.toFloat() / tabCount else 0f
            var lastX = 0f
            detectDragGestures(
                onDragStart = { offset: Offset -> lastX = offset.x },
                onDrag = { change, _ -> lastX = change.position.x },
                onDragEnd = {
                    val picked = if (slotWidth > 0f) {
                        (lastX / slotWidth).toInt().coerceIn(0, (tabCount - 1).coerceAtLeast(0))
                    } else {
                        selectedIndex
                    }
                    onPick(picked)
                    scope.launch { pill.left.snapTo(picked.toFloat()) }
                    scope.launch { pill.right.snapTo(picked.toFloat()) }
                },
                onDragCancel = {},
            )
        }
    }

/** `press3D`. Light press scale + tilt; no hardcoded color. */
fun Modifier.press3D(maxTilt: Float = 4f, pressedScale: Float = 0.985f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, label = "press3D_scale")
    val tilt by animateFloatAsState(if (pressed) maxTilt else 0f, label = "press3D_tilt")
    graphicsLayer {
        scaleX = scale
        scaleY = scale
        rotationX = tilt
    }.pointerInput(Unit) {
        detectTapGestures(
            onPress = {
                pressed = true
                tryAwaitRelease()
                pressed = false
            },
        )
    }
}

/** `launchRise`. Ordered entrance; no hardcoded color. */
fun Modifier.launchRise(order: Int): Modifier = composed {
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(8f) }
    LaunchedEffect(order) {
        launch { alpha.animateTo(1f, tween(220 + order * 40)) }
        launch { offsetY.animateTo(0f, tween(220 + order * 40)) }
    }
    graphicsLayer {
        this.alpha = alpha.value
        translationY = offsetY.value
    }
}
