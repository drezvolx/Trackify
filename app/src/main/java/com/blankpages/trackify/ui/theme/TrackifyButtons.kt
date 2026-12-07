package com.blankpages.trackify.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** iOS-style pill button: filled `scheme.surfaceVariant`, no border, no shadow. */
@Composable
fun TrackifyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = TrackifyColors.Transparent,
    disabledContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        border = null,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = contentColor,
            disabledContentColor = disabledContentColor,
        ),
        contentPadding = contentPadding,
        content = buttonContent@{
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                this@buttonContent.content()
            }
        },
    )
}

/** Compact version for text actions in card rows and dialogs. */
@Composable
fun TrackifyTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = TrackifyColors.Transparent,
    disabledContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    content: @Composable RowScope.() -> Unit,
) {
    TrackifyButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        contentPadding = contentPadding,
        contentColor = contentColor,
        borderColor = borderColor,
        disabledContentColor = disabledContentColor,
        content = content,
    )
}

/**
 * Round icon button, borderless. `contentColor` is also provided via `LocalContentColor`.
 *
 * The visual circle stays whatever size the caller asks for (38.dp by default), but the
 * layout reserves a 48.dp touch target so small icons stay comfortably tappable.
 */
@Composable
fun TrackifyIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier.size(38.dp),
    enabled: Boolean = true,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = TrackifyColors.Transparent,
    content: @Composable BoxScope.() -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(TrackifyColors.Transparent)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}
