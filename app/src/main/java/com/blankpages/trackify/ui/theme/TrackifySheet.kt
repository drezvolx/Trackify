package com.blankpages.trackify.ui.theme

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** `ModalBottomSheet`. iOS-style sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackifySheet(onDismissRequest: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
    ) { content() }
}

/** Action sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackifyActionSheet(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit = {},
    actions: List<Pair<String, () -> Unit>>,
) {
    TrackifySheet(onDismissRequest = onDismissRequest) {
        title()
        actions.forEach { (label, onClick) ->
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = onClick, onLongClick = null)
                    .padding(16.dp),
            ) { androidx.compose.material3.Text(label) }
        }
    }
}

/** Popover. */
@Composable
fun TrackifyPopover(expanded: Boolean, onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest) { content() }
}

/** PullToRefreshBox. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackifyPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        content = { content() },
    )
}
