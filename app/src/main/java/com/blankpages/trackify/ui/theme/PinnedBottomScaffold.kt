package com.blankpages.trackify.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blankpages.trackify.ui.theme.TrackifyColors

/** Bottom inset (bar + nav) provided by [PinnedBottomScaffold]; screens read `.bottom`. */
val LocalPinnedBottomPadding = compositionLocalOf { PaddingValues() }

/**
 * Pinned bottom scaffold.
 *
 * Single [Scaffold], edge-to-edge content, full-width bottom bar, horizontal system-bar
 * insets, and measured bottom-bar height exposed through [contentPadding].
 * When no bottom bar is rendered (measured height = 0), bottom padding falls back to
 * navigation-bar inset + a small breathing space so edge-to-edge screens remain proportional.
 */
@Composable
fun PinnedBottomScaffold(
    modifier: Modifier = Modifier,
    containerColor: Color = TrackifyColors.Transparent,
    contentWindowInsets: WindowInsets = WindowInsets.statusBars,
    bottomBar: @Composable () -> Unit = {},
    bottomBarHeight: Dp = 0.dp,
    content: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    var measuredBottomBarHeight by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = containerColor,
        contentWindowInsets = contentWindowInsets,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                    .onSizeChanged { size ->
                        measuredBottomBarHeight = with(density) { size.height.toDp() }
                    },
            ) {
                bottomBar()
            }
        },
    ) { padding ->
        val effectiveBottom = when {
            measuredBottomBarHeight > 0.dp -> maxOf(measuredBottomBarHeight, bottomBarHeight)
            bottomBarHeight > 0.dp -> bottomBarHeight
            else -> navBottom + TrackifySpacing.Large
        }
        val mergedPadding = PaddingValues(
            start = padding.calculateStartPadding(layoutDirection),
            top = padding.calculateTopPadding(),
            end = padding.calculateEndPadding(layoutDirection),
            bottom = effectiveBottom,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TrackifyGradients.background())
                .padding(
                    start = padding.calculateStartPadding(layoutDirection),
                    top = 0.dp,
                    end = padding.calculateEndPadding(layoutDirection),
                ),
            contentAlignment = Alignment.TopStart,
        ) {
            CompositionLocalProvider(
                LocalPinnedBottomPadding provides mergedPadding,
            ) {
                content(mergedPadding)
            }
        }
    }
}
