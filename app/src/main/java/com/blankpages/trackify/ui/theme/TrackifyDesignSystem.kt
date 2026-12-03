package com.blankpages.trackify.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Trackify Centralized Design System Tokens.
 *
 * Defines standardized spacing, corner radii, and top bar layouts for a modern,
 * minimalist, clean aesthetic without altering the 14-token monochrome color palette.
 */
object TrackifySpacing {
    val None: Dp = 0.dp
    val XSmall: Dp = 4.dp
    val Small: Dp = 8.dp
    val Medium: Dp = 12.dp
    val Large: Dp = 16.dp
    val XLarge: Dp = 24.dp
    val XXLarge: Dp = 32.dp
}

object TrackifyShapes {
    val Small: Shape = RoundedCornerShape(10.dp)
    val Medium: Shape = RoundedCornerShape(16.dp)
    val Large: Shape = RoundedCornerShape(24.dp)
    val Pill: Shape = RoundedCornerShape(99.dp)
}

/**
 * Standardized TopBar layout for all main screens.
 * Clean, minimal header with iOS-style large ScreenTitle and optional action icons.
 */
@Composable
fun TrackifyTopBar(title: String, modifier: Modifier = Modifier, actions: @Composable (RowScope.() -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScreenTitle(text = title)
        }
        if (actions != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(TrackifySpacing.Small),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}
