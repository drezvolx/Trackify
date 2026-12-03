package com.blankpages.trackify.ui.theme

import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** iOS-style swipe actions. `content` stays on top; no hardcoded color. */
@Composable
fun TrackifySwipeActions(
    onSwipeStartToEnd: (() -> Unit)? = null,
    onSwipeEndToStart: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onSwipeStartToEnd?.invoke()
                    false
                }

                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeEndToStart?.invoke()
                    false
                }

                SwipeToDismissBoxValue.Settled -> true
            }
        },
    )
    SwipeToDismissBox(state = state, modifier = modifier, backgroundContent = {}) { content() }
}
