package com.blankpages.trackify.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Small presentational primitives shared by every screen.
 *
 * These own layout and token usage only. They never calculate income, progress, or
 * period splits; callers pass the already-computed values in.
 */

/** One value with its label, used in summary rows and stat grids. */
@Composable
fun TrackifyStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = Arrangement.spacedBy(TrackifySpacing.XSmall),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            maxLines = 2,
        )
        if (!caption.isNullOrBlank()) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

/**
 * Thin progress bar. [progress] is a fraction in `0f..1f`; values outside are clamped,
 * so callers never need to decide between a percentage and a fraction here.
 */
@Composable
fun TrackifyProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    fillColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val safeProgress = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(safeProgress)
                .clip(CircleShape)
                .background(fillColor),
        )
    }
}

/** Presentation model for one half of a pay period. Values are already formatted. */
data class TrackifySplitPeriod(
    val label: String,
    val value: String,
    val caption: String? = null,
    val progress: Float? = null,
)

/**
 * Pay-period split card. Purely visual: the p1/p2 amounts and optional progress come
 * from the caller, so wage and split formulas stay untouched where they live today.
 */
@Composable
fun TrackifyPayPeriodSplit(
    first: TrackifySplitPeriod,
    second: TrackifySplitPeriod,
    modifier: Modifier = Modifier,
    title: String? = null,
    footnote: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    TrackifyCard(modifier = modifier) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
            )
            Spacer(modifier = Modifier.height(TrackifySpacing.Medium))
        }
        Column(verticalArrangement = Arrangement.spacedBy(TrackifySpacing.Medium)) {
            TrackifySplitPeriodRow(first)
            TrackifySplitPeriodRow(second)
        }
        if (!footnote.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(TrackifySpacing.Medium))
            Text(
                text = footnote,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrackifySplitPeriodRow(period: TrackifySplitPeriod) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(TrackifySpacing.XSmall)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = period.label,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            Text(
                text = period.value,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurface,
            )
        }
        if (period.progress != null) {
            TrackifyProgressBar(progress = period.progress, height = 4.dp)
        }
        if (!period.caption.isNullOrBlank()) {
            Text(
                text = period.caption,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

/** Horizontally scrolling, single-select chip row used by Rekap, Locations, and Notes. */
@Composable
fun TrackifyFilterChipRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = TrackifySpacing.ScreenHorizontal),
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(TrackifySpacing.Small),
    ) {
        itemsIndexed(options) { index, label ->
            TrackifyFilterChip(
                label = label,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
            )
        }
    }
}

/** Single filter chip. Selected state is high-contrast ink; unselected is a raised pill. */
@Composable
fun TrackifyFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 36.dp),
        shape = TrackifyShapes.Pill,
        color = if (selected) scheme.onSurface else scheme.surfaceVariant,
        contentColor = if (selected) scheme.surface else scheme.onSurfaceVariant,
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

/** Centered empty state with an optional icon and one action. */
@Composable
fun TrackifyEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    icon: (@Composable () -> Unit)? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TrackifySpacing.XLarge, vertical = TrackifySpacing.XXLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TrackifySpacing.Medium),
    ) {
        if (icon != null) {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) { icon() }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (!body.isNullOrBlank()) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            TrackifyButton(onClick = onAction) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * Confirmation dialog wrapper. [destructive] only changes the confirm label color; the
 * actual data operation is still whatever [onConfirm] does.
 */
@Composable
fun TrackifyConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    TrackifyDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface) },
        text = { Text(text = message, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) },
        confirmButton = {
            TrackifyTextButton(
                onClick = onConfirm,
                contentColor = if (destructive) scheme.error else scheme.onSurface,
            ) {
                Text(text = confirmLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TrackifyTextButton(onClick = onDismiss) {
                Text(text = dismissLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

/** iOS sheet header: cancel on the left, centered title, save on the right. */
@Composable
fun TrackifySheetHeader(
    title: String,
    cancelLabel: String,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    confirmEnabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TrackifySpacing.Small, vertical = TrackifySpacing.XSmall),
    ) {
        TrackifyTextButton(
            onClick = onCancel,
            modifier = Modifier.align(Alignment.CenterStart),
            contentColor = scheme.onSurfaceVariant,
        ) {
            Text(text = cancelLabel, style = MaterialTheme.typography.labelLarge)
        }
        Text(
            text = title,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 88.dp),
            style = MaterialTheme.typography.titleSmall,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        TrackifyTextButton(
            onClick = onConfirm,
            modifier = Modifier.align(Alignment.CenterEnd),
            enabled = confirmEnabled,
        ) {
            Text(text = confirmLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Horizontal hairline used between rows inside a grouped section. */
@Composable
fun TrackifyDivider(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color),
    )
}

/** Small spacing helper so callers do not invent one-off gaps. */
@Composable
fun TrackifySpacer(height: Dp) {
    Spacer(modifier = Modifier.height(height))
}

/** Fixed width spacing helper for inline groups. */
@Composable
fun TrackifyHSpacer(width: Dp) {
    Spacer(modifier = Modifier.width(width))
}

/** SwiftUI-like progress ring / circular progress indicator. [progress] is 0f..1f. */
@Composable
fun TrackifyProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    strokeWidth: Dp = 8.dp,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
    progressColor: Color = MaterialTheme.colorScheme.onSurface,
    label: (@Composable () -> Unit)? = null,
) {
    val safe = progress.coerceIn(0f, 1f)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke,
            )
            if (safe > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = 360f * safe,
                    useCenter = false,
                    style = stroke,
                )
            }
        }
        if (label != null) {
            Box(contentAlignment = Alignment.Center) { label() }
        }
    }
}

@Composable
fun TrackifyScreenLayout(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    verticalArrangement: androidx.compose.foundation.layout.Arrangement.Vertical = Arrangement.spacedBy(TrackifySpacing.SectionGap),
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = TrackifySpacing.MaxContentWidth),
            contentPadding = contentPadding,
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }
}
