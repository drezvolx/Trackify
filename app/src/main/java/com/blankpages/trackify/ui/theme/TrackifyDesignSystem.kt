package com.blankpages.trackify.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blankpages.trackify.R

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

    /** Screen edge padding shared by every tab. */
    val ScreenHorizontal: Dp = Large

    /** Gap between two top-level sections. */
    val SectionGap: Dp = XLarge

    /** Inner padding of a standard card. */
    val CardPadding: Dp = Large

    /** Gap between rows inside a grouped section. */
    val RowGap: Dp = Medium

    /** Max content width for wide/tablet screens to keep layouts proportional. */
    val MaxContentWidth: Dp = 840.dp
}

/**
 * Corner radii in dp. Keep every surface on these four values: cards, controls,
 * fields, and pills. Screens should compose them through [TrackifyShapes].
 */
object TrackifyRadii {
    val Card: Dp = 22.dp
    val Control: Dp = 12.dp
    val Field: Dp = 12.dp
    val Small: Dp = 8.dp
    val Sheet: Dp = 28.dp
    val Pill: Dp = 99.dp

    /** Minimum height for any tappable row, segment, or chip. */
    val MinTouchTarget: Dp = 48.dp
}

object TrackifyShapes {
    val Small: Shape = RoundedCornerShape(TrackifyRadii.Small)
    val Control: Shape = RoundedCornerShape(TrackifyRadii.Control)
    val Card: Shape = RoundedCornerShape(TrackifyRadii.Card)
    val Sheet: Shape = RoundedCornerShape(topStart = TrackifyRadii.Sheet, topEnd = TrackifyRadii.Sheet)
    val Pill: Shape = RoundedCornerShape(TrackifyRadii.Pill)

    // Legacy aliases kept so older call sites keep compiling.
    val Medium: Shape = RoundedCornerShape(16.dp)
    val Large: Shape = RoundedCornerShape(24.dp)
}

/**
 * Standardized TopBar layout for all main screens.
 * Clean, minimal header with iOS-style large ScreenTitle and optional action icons.
 *
 * [onBack] is only used by detail/secondary screens; main tabs leave it null so the
 * large title starts at the screen edge.
 */
@Composable
fun TrackifyTopBar(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable (RowScope.() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                TrackifyIconButton(onClick = onBack) {
                    Icon(
                        imageVector = TrackifyIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(TrackifySpacing.XSmall))
            }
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
