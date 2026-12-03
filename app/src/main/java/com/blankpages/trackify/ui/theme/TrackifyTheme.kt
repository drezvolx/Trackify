package com.blankpages.trackify.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Carries the system night-mode choice to the gradient tokens without persisting it. */
val LocalTrackifyDarkTheme = compositionLocalOf { false }

/** Single app theme: neutral 14-token palette and monochrome gradients, set in Inter. */
@Composable
fun TrackifyTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalTrackifyDarkTheme provides darkTheme,
        LocalTextStyle provides MaterialTheme.typography.bodyMedium.copy(fontFamily = InterFamily),
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) mockupDarkColorScheme() else mockupLightColorScheme(),
            typography = MockupTypography,
            content = content,
        )
    }
}

/**
 * The one screen-title style.
 *
 * iOS large-title proportions: 32.sp, bold, tight tracking, no supporting copy.
 * Every tab header must call this so the five screens cannot drift apart.
 */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.0).sp,
        color = MaterialTheme.colorScheme.onBackground,
    )
}
