package com.blankpages.trackify.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/**
 * Standard Trackify Bento Card.
 *
 * Sleek Bento Grid card: rounded 22.dp, `scheme.surface`, subtle 1.dp border stroke, 16.dp content
 * padding. `onLongClick` is optional, used to enter selection mode.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun TrackifyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    borderColor: Color = TrackifyColors.Transparent,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val activeBorder = if (borderColor !=
        TrackifyColors.Transparent
    ) {
        borderColor
    } else {
        scheme.outlineVariant.copy(alpha = 0.5f)
    }
    val baseModifier = modifier.fillMaxWidth()
    val cardModifier = if (onLongClick != null) {
        baseModifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick,
        )
    } else {
        baseModifier
    }

    val cardContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }

    if (onClick != null && onLongClick == null) {
        Surface(
            onClick = onClick,
            shape = TrackifyShapes.Card,
            color = scheme.surface,
            border = BorderStroke(1.dp, activeBorder),
            modifier = cardModifier,
            content = cardContent,
        )
    } else {
        Surface(
            shape = TrackifyShapes.Card,
            color = scheme.surface,
            border = BorderStroke(1.dp, activeBorder),
            modifier = cardModifier,
            content = cardContent,
        )
    }
}

/** iOS-style grouped section header. Title with an optional trailing action. */
@Composable
fun TrackifySection(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(TrackifySpacing.Small)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            action?.invoke()
        }
        content()
    }
}

/** iOS-style row with an optional leading slot, subtitle, and trailing content. */
@Composable
fun TrackifyRow(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.combinedClickable(onClick = onClick, onLongClick = null) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Box(
                modifier = Modifier.padding(end = TrackifySpacing.Medium),
                contentAlignment = Alignment.Center,
            ) {
                leading()
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun TrackifyChevron(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = "\u203A",
        modifier = modifier,
        color = scheme.onSurfaceVariant,
        style = MaterialTheme.typography.titleMedium,
    )
}

/** iOS-style segmented control. `options` are already localized. */
@Composable
fun TrackifySegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(TrackifyRadii.Control))
            .background(scheme.surfaceVariant)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(TrackifyRadii.Small))
                    .background(if (selected) scheme.surface else TrackifyColors.Transparent)
                    .combinedClickable(onClick = { onSelect(index) }, onLongClick = null)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Compact numeric stepper. `onChange` receives the new value. */
@Composable
fun TrackifyStepper(
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 0,
    max: Int = Int.MAX_VALUE,
    step: Int = 1,
) {
    val scheme = MaterialTheme.colorScheme
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "\u2212",
            modifier = Modifier.combinedClickable(onClick = {
                onChange((value - step).coerceIn(min, max))
            }, onLongClick = null).padding(8.dp),
            color = scheme.onSurface,
        )
        Text(
            text = value.toString(),
            modifier = Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurface,
        )
        Text(
            text = "+",
            modifier = Modifier.combinedClickable(onClick = {
                onChange((value + step).coerceIn(min, max))
            }, onLongClick = null).padding(8.dp),
            color = scheme.onSurface,
        )
    }
}

/**
 * Standard Trackify dialog.
 *
 * Uses the same tokens as [TrackifyCard] so dialog color is not different from
 * cards on screen. Material3 defaults to surfaceContainer, so here it is forced
 * to `scheme.surface` with elevation 0.
 */
@Composable
fun TrackifyDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    shape: Shape = TrackifyShapes.Card,
    properties: DialogProperties = DialogProperties(),
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { ProvideTextStyle(MaterialTheme.typography.titleMedium) { title() } },
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        shape = shape,
        containerColor = scheme.surface,
        titleContentColor = scheme.onSurface,
        textContentColor = scheme.onSurfaceVariant,
        tonalElevation = 0.dp,
        properties = properties,
    )
}

/**
 * Standard Trackify field colors.
 *
 * Uses `outlineVariant` for focused and unfocused borders so all fields follow
 * the card/dialog tokens, not the Material3 default that uses `outline`.
 * Color parameters can be overridden for a custom background (e.g. hero Home) so
 * text, label, placeholder, cursor, selection, and border remain readable.
 */
@Composable
fun trackifyFieldColors(
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    secondaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = contentColor,
    unfocusedTextColor = contentColor,
    disabledTextColor = contentColor.copy(alpha = 0.6f),
    focusedLabelColor = secondaryColor,
    unfocusedLabelColor = secondaryColor,
    focusedPlaceholderColor = secondaryColor,
    unfocusedPlaceholderColor = secondaryColor,
    cursorColor = contentColor,
    selectionColors = TextSelectionColors(
        handleColor = contentColor,
        backgroundColor = contentColor.copy(alpha = 0.4f),
    ),
    focusedBorderColor = borderColor,
    unfocusedBorderColor = borderColor,
    disabledBorderColor = borderColor.copy(alpha = 0.6f),
)

/** iOS-style snackbar. */
@Composable
fun TrackifySnackbar(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = scheme.inverseSurface,
        tonalElevation = 0.dp,
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                color = scheme.inverseOnSurface,
                style = MaterialTheme.typography.bodySmall,
            )
            if (actionLabel != null && onAction != null) {
                Text(
                    text = actionLabel,
                    modifier = Modifier.combinedClickable(
                        onClick = onAction,
                        onLongClick = null,
                    ).padding(start = 12.dp),
                    color = scheme.inverseOnSurface,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/** Switch. */
@Composable
fun TrackifySwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.material3.Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier)
}

/** Toggle. */
@Composable
fun TrackifyToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) =
    TrackifySwitch(checked, onCheckedChange, modifier)

/** Slider. */
@Composable
fun TrackifySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    androidx.compose.material3.Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        valueRange = valueRange,
    )
}

/** Picker. options already localized. */
@Composable
fun TrackifyPicker(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) =
    TrackifySegmentedControl(options = options, selectedIndex = selectedIndex, onSelect = onSelect, modifier = modifier)

/** Stepper. */
@Composable
fun TrackifyStepperNumber(
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 0,
    max: Int = Int.MAX_VALUE,
    step: Int = 1,
) = TrackifyStepper(value = value, onChange = onChange, modifier = modifier, min = min, max = max, step = step)

/** .searchable. */
@Composable
fun TrackifySearchable(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    content: @Composable (String) -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        androidx.compose.material3.OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(placeholder) },
        )
        content(query)
    }
}
