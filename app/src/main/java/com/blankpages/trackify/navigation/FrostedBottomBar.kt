package com.blankpages.trackify.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.blankpages.trackify.ui.theme.GlassPillBackground
import com.blankpages.trackify.ui.theme.LocalTrackifyDarkTheme
import com.blankpages.trackify.ui.theme.TrackifyColors
import kotlin.math.roundToInt

/**
 * Mochy-style edge-to-edge frosted bottom bar.
 *
 * Logic (slot math, spring, insets) comes from [BottomBarLogic]; this composable only renders.
 * Full-width outer, capsule inset inside, `navigationBarsPadding`, `systemBars.horizontal`,
 * `Role.Tab`, no text label, no hardcoded color, no heavy backdrop blur.
 */
@Composable
fun FrostedBottomBar(
    currentTab: TrackifyTab,
    onSelectTab: (TrackifyTab) -> Unit,
    hideAppChrome: Boolean = false,
    slimNav: Boolean = false,
    reducedMotion: Boolean = false,
    reducedTransparency: Boolean = false,
    onReselect: ((TrackifyTab) -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalTrackifyDarkTheme.current
    val density = LocalDensity.current

    val tabs = TrackifyTab.entries
    val barHeight = (if (slimNav) 56.dp else BottomBarLogic.NAV_BAR_HEIGHT_DP.dp)
    val pillWidth = BottomBarLogic.PILL_WIDTH_DP.dp
    val pillHeight = BottomBarLogic.PILL_HEIGHT_DP.dp
    val shape = RoundedCornerShape(barHeight / 2)

    val animatedIndex by animateFloatAsState(
        targetValue = BottomBarLogic.selectedIndex(currentTab, tabs).toFloat(),
        animationSpec = if (reducedMotion) {
            spring(dampingRatio = 1f, stiffness = 1000f)
        } else {
            spring(
                dampingRatio = BottomBarLogic.SELECTED_SPRING_DAMPING,
                stiffness = BottomBarLogic.SELECTED_SPRING_STIFFNESS,
            )
        },
        label = "tab_index",
    )

    val barColor = if (isDark) TrackifyColors.GlassDark else TrackifyColors.GlassLight
    val lineColor = if (isDark) TrackifyColors.GlassLineDark else TrackifyColors.GlassLineLight
    val highlightColor = if (isDark) TrackifyColors.GlassHighlightDark else TrackifyColors.GlassHighlightLight
    val selectedColor = if (isDark) TrackifyColors.GlassSelectedDark else TrackifyColors.GlassSelectedLight
    val selectedIconColor = scheme.onSurface
    val idleIconColor = scheme.onSurfaceVariant
    val shadowColor = TrackifyColors.Shadow
    val resolvedBarColor = if (reducedTransparency) barColor.copy(alpha = 1f) else barColor
    val pill = rememberNavPill(BottomBarLogic.selectedIndex(currentTab, tabs))

    val pillWidthPx = remember(density, pillWidth) { with(density) { pillWidth.toPx() } }
    val pillTopPx = remember(density, barHeight, pillHeight) {
        with(density) { ((barHeight - pillHeight) / 2).toPx() }
    }
    val hairlinePx = remember(density) { with(density) { 1.dp.toPx() } }

    var barSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .launchRise(order = 3)
            .press3D()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                alpha = if (hideAppChrome) 0f else 1f
                translationY = if (hideAppChrome) size.height else 0f
            }
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
            .navigationBarsPadding()
            .padding(
                horizontal = BottomBarLogic.HORIZONTAL_PADDING_DP.dp,
                vertical = BottomBarLogic.VERTICAL_PADDING_DP.dp,
            )
            .height(barHeight)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                clip = false,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(shape)
            .background(resolvedBarColor)
            .border(1.dp, lineColor, shape)
            .drawBehind {
                drawLine(
                    color = highlightColor,
                    start = Offset(20.dp.toPx(), hairlinePx * 1.5f),
                    end = Offset(size.width - 20.dp.toPx(), hairlinePx * 1.5f),
                    strokeWidth = hairlinePx,
                )
            }
            .onSizeChanged { barSize = it }
            .navPillDrag(
                pill = pill,
                tabCount = tabs.size,
                selectedIndex = BottomBarLogic.selectedIndex(currentTab, tabs),
                onPick = { index -> tabs.getOrNull(index)?.let(onSelectTab) },
            ),
    ) {
        Box(
            modifier = Modifier
                .offset {
                    val leftPx = BottomBarLogic.pillLeftPx(
                        animatedIndex = animatedIndex,
                        totalWidthPx = barSize.width.toFloat(),
                        tabCount = tabs.size,
                        pillWidthPx = pillWidthPx,
                    )
                    IntOffset(x = leftPx.roundToInt(), y = pillTopPx.roundToInt())
                }
                .size(width = pillWidth, height = pillHeight),
        ) {
            GlassPillBackground(
                modifier = Modifier.fillMaxSize(),
                color = selectedColor,
                shape = RoundedCornerShape(pillHeight / 2),
                reducedTransparency = reducedTransparency,
            )
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == currentTab
                val interactionSource = remember { MutableInteractionSource() }
                val tint by animateColorAsState(
                    targetValue = if (isSelected) selectedIconColor else idleIconColor,
                    label = "tab_tint",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .selectable(
                            selected = isSelected,
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (isSelected) onReselect?.invoke(tab) else onSelectTab(tab)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = stringResource(tab.labelRes),
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}
