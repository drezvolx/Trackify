package com.blankpages.trackify.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blankpages.trackify.R
import com.blankpages.trackify.ui.theme.TrackifyColors

/**
 * Persistent fixed header overlay (edge-to-edge aware).
 * - Fixed position, consistent typography (no size/position animation on scroll).
 * - Background becomes solid after scroll for readability; title stays the same.
 */
@Composable
fun TrackifyPersistentHeader(
    title: String,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val scrolled by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    val headerBg = if (scrolled) scheme.background.copy(alpha = 0.88f) else TrackifyColors.Transparent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .padding(top = statusTop + 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                TrackifyIconButton(onClick = onBack) {
                    Icon(
                        imageVector = TrackifyIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.action_back),
                        tint = scheme.onBackground,
                    )
                }
                Spacer(modifier = Modifier.width(TrackifySpacing.XSmall))
            }
            Text(
                text = title,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.0).sp,
                color = scheme.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            if (actions != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(TrackifySpacing.Small),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
        if (scrolled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(scheme.outlineVariant.copy(alpha = 0.5f)),
            )
        }
    }
}
