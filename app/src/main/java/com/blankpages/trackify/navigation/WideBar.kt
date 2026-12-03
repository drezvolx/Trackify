package com.blankpages.trackify.navigation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.blankpages.trackify.ui.theme.TrackifyColors

/** Mochy-style `WideBar`. Full-width variant of `FrostedBottomBar` for tablet. */
@Composable
fun WideBar(
    currentTab: TrackifyTab,
    onSelectTab: (TrackifyTab) -> Unit,
    modifier: Modifier = Modifier,
    slimNav: Boolean = false,
    onReselect: ((TrackifyTab) -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val height = if (slimNav) 56.dp else 64.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackifyTab.entries.forEach { tab ->
            val selected = tab == currentTab
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { if (selected) onReselect?.invoke(tab) else onSelectTab(tab) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = stringResource(tab.labelRes),
                    tint = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp).padding(4.dp),
                )
            }
        }
    }
}
