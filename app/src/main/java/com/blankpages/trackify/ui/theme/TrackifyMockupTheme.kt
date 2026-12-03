package com.blankpages.trackify.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.blankpages.trackify.R

/**
 * Complete monochrome color scheme.
 *
 * Every slot is filled with `TrackifyColors` tokens from the 14-token neutral palette
 * so no Material3 defaults (error red, tertiary purple, scrim black) leak into the UI.
 */
@Composable
fun mockupDarkColorScheme(): ColorScheme = darkColorScheme(
    primary = TrackifyColors.DarkInk,
    onPrimary = TrackifyColors.DarkBackground,
    primaryContainer = TrackifyColors.DarkRaised,
    onPrimaryContainer = TrackifyColors.DarkInk,
    inversePrimary = TrackifyColors.DarkSegment,
    secondary = TrackifyColors.DarkSegment,
    onSecondary = TrackifyColors.DarkInk,
    secondaryContainer = TrackifyColors.DarkRaised,
    onSecondaryContainer = TrackifyColors.DarkInk,
    tertiary = TrackifyColors.DarkMute,
    onTertiary = TrackifyColors.DarkBackground,
    tertiaryContainer = TrackifyColors.DarkRaised,
    onTertiaryContainer = TrackifyColors.DarkInk,
    background = TrackifyColors.DarkBackground,
    onBackground = TrackifyColors.DarkInk,
    surface = TrackifyColors.DarkSurface,
    onSurface = TrackifyColors.DarkInk,
    surfaceVariant = TrackifyColors.DarkRaised,
    onSurfaceVariant = TrackifyColors.DarkMute,
    surfaceTint = TrackifyColors.DarkSurface,
    inverseSurface = TrackifyColors.DarkInk,
    inverseOnSurface = TrackifyColors.DarkBackground,
    error = TrackifyColors.DarkInk,
    onError = TrackifyColors.DarkBackground,
    errorContainer = TrackifyColors.DarkRaised,
    onErrorContainer = TrackifyColors.DarkInk,
    outline = TrackifyColors.DarkSegment,
    outlineVariant = TrackifyColors.DarkLine,
    scrim = TrackifyColors.DarkBackground,
    surfaceDim = TrackifyColors.DarkBackground,
    surfaceBright = TrackifyColors.DarkRaised,
    surfaceContainerLowest = TrackifyColors.DarkBackground,
    surfaceContainerLow = TrackifyColors.DarkSurface,
    surfaceContainer = TrackifyColors.DarkSurface,
    surfaceContainerHigh = TrackifyColors.DarkRaised,
    surfaceContainerHighest = TrackifyColors.DarkRaised,
)

/** Light counterpart to [mockupDarkColorScheme] with the same tokens. */
@Composable
fun mockupLightColorScheme(): ColorScheme = lightColorScheme(
    primary = TrackifyColors.LightInk,
    onPrimary = TrackifyColors.LightSurface,
    primaryContainer = TrackifyColors.LightRaised,
    onPrimaryContainer = TrackifyColors.LightInk,
    inversePrimary = TrackifyColors.LightMute,
    secondary = TrackifyColors.LightSegment,
    onSecondary = TrackifyColors.LightInk,
    secondaryContainer = TrackifyColors.LightRaised,
    onSecondaryContainer = TrackifyColors.LightInk,
    tertiary = TrackifyColors.LightMute,
    onTertiary = TrackifyColors.LightSurface,
    tertiaryContainer = TrackifyColors.LightRaised,
    onTertiaryContainer = TrackifyColors.LightInk,
    background = TrackifyColors.LightBackground,
    onBackground = TrackifyColors.LightInk,
    surface = TrackifyColors.LightSurface,
    onSurface = TrackifyColors.LightInk,
    surfaceVariant = TrackifyColors.LightRaised,
    onSurfaceVariant = TrackifyColors.LightMute,
    surfaceTint = TrackifyColors.LightSurface,
    inverseSurface = TrackifyColors.LightInk,
    inverseOnSurface = TrackifyColors.LightSurface,
    error = TrackifyColors.LightInk,
    onError = TrackifyColors.LightSurface,
    errorContainer = TrackifyColors.LightRaised,
    onErrorContainer = TrackifyColors.LightInk,
    outline = TrackifyColors.LightSegment,
    outlineVariant = TrackifyColors.LightLine,
    scrim = TrackifyColors.LightInk,
    surfaceDim = TrackifyColors.LightRaised,
    surfaceBright = TrackifyColors.LightSurface,
    surfaceContainerLowest = TrackifyColors.LightSurface,
    surfaceContainerLow = TrackifyColors.LightSurface,
    surfaceContainer = TrackifyColors.LightSurface,
    surfaceContainerHigh = TrackifyColors.LightRaised,
    surfaceContainerHighest = TrackifyColors.LightRaised,
)

/**
 * Inter is the only typeface in the app.
 *
 * The five static cuts keep the same file for every weight a screen asks for, so a
 * stray `FontWeight.ExtraBold` never falls back to a platform font.
 */
val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

/** Numeric style: Inter ships tabular figures, which keeps counters from dancing. */
val TabularFigures: TextStyle
    @Composable get() = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")

private fun TextStyle.inter(): TextStyle = copy(fontFamily = InterFamily, fontFeatureSettings = "tnum")

private val base = Typography()

/**
 * Typography scale tuned to an iOS-like reading rhythm: tight display tracking,
 * generous line height for body copy, and tabular numerals everywhere.
 */
val MockupTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 56.sp,
        lineHeight = 58.sp,
        letterSpacing = (-2.2).sp,
    ).inter(),
    displayMedium = base.displayMedium.inter(),
    displaySmall = base.displaySmall.inter(),
    headlineLarge = base.headlineLarge.inter(),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.9).sp,
    ).inter(),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.45).sp,
    ).inter(),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.4).sp,
    ).inter(),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
    ).inter(),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    ).inter(),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp).inter(),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp).inter(),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp).inter(),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.15).sp,
    ).inter(),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.5.sp, lineHeight = 16.sp).inter(),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp).inter(),
)
