package com.blankpages.trackify.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import com.blankpages.trackify.R

/**
 * Compose color facade for tokens in `res/values/colors.xml`.
 *
 * Contract: `colors.xml` is the single source of color. UI Kotlin files must not
 * call `Color(...)`, `Color.Black`, `Color.White`, `Color.Transparent`, or
 * `colorResource(...)` directly; everything goes through this object. The 14-token
 * neutral palette is mapped to semantic tokens in XML, so palette changes are in one place.
 */
object TrackifyColors {
    val Transparent: Color
        @Composable get() = colorResource(R.color.trackify_transparent)

    val Black: Color
        @Composable get() = colorResource(R.color.neutral_black)

    val DarkBackground: Color
        @Composable get() = colorResource(R.color.trackify_background_dark)

    val DarkBackgroundEnd: Color
        @Composable get() = colorResource(R.color.trackify_background_dark_end)

    val DarkSurface: Color
        @Composable get() = colorResource(R.color.trackify_surface_dark)

    val DarkRaised: Color
        @Composable get() = colorResource(R.color.trackify_raised_dark)

    val DarkLine: Color
        @Composable get() = colorResource(R.color.trackify_line_dark)

    val DarkInk: Color
        @Composable get() = colorResource(R.color.trackify_ink_dark)

    val DarkMute: Color
        @Composable get() = colorResource(R.color.trackify_mute_dark)

    val DarkSegment: Color
        @Composable get() = colorResource(R.color.trackify_segment_dark)

    val LightBackground: Color
        @Composable get() = colorResource(R.color.trackify_background_light)

    val LightSurface: Color
        @Composable get() = colorResource(R.color.trackify_surface_light)

    val LightRaised: Color
        @Composable get() = colorResource(R.color.trackify_raised_light)

    val LightLine: Color
        @Composable get() = colorResource(R.color.trackify_line_light)

    val LightInk: Color
        @Composable get() = colorResource(R.color.trackify_ink_light)

    val LightMute: Color
        @Composable get() = colorResource(R.color.trackify_mute_light)

    val LightSegment: Color
        @Composable get() = colorResource(R.color.trackify_segment_light)

    val HeroLightStart: Color
        @Composable get() = colorResource(R.color.trackify_hero_light_start)

    val HeroLightMid: Color
        @Composable get() = colorResource(R.color.trackify_hero_light_mid)

    val HeroLightEnd: Color
        @Composable get() = colorResource(R.color.trackify_hero_light_end)

    val HeroDarkStart: Color
        @Composable get() = colorResource(R.color.trackify_hero_dark_start)

    val HeroDarkMid: Color
        @Composable get() = colorResource(R.color.trackify_hero_dark_mid)

    val HeroDarkEnd: Color
        @Composable get() = colorResource(R.color.trackify_hero_dark_end)

    val Inverse: Color
        @Composable get() = colorResource(R.color.trackify_inverse)

    val InverseMute: Color
        @Composable get() = colorResource(R.color.trackify_inverse_mute)

    val InverseTrack: Color
        @Composable get() = colorResource(R.color.trackify_inverse_track)

    val InverseLine: Color
        @Composable get() = colorResource(R.color.trackify_inverse_line)

    val GlassDark: Color
        @Composable get() = colorResource(R.color.trackify_glass_dark)

    val GlassLight: Color
        @Composable get() = colorResource(R.color.trackify_glass_light)

    val GlassLineDark: Color
        @Composable get() = colorResource(R.color.trackify_glass_line_dark)

    val GlassLineLight: Color
        @Composable get() = colorResource(R.color.trackify_glass_line_light)

    val GlassHighlightDark: Color
        @Composable get() = colorResource(R.color.trackify_glass_highlight_dark)

    val GlassHighlightLight: Color
        @Composable get() = colorResource(R.color.trackify_glass_highlight_light)

    val GlassSelectedDark: Color
        @Composable get() = colorResource(R.color.trackify_glass_selected_dark)

    val GlassSelectedLight: Color
        @Composable get() = colorResource(R.color.trackify_glass_selected_light)

    val Shadow: Color
        @Composable get() = colorResource(R.color.trackify_shadow)

    /**
     * Opaque mask for icon paths. The RGB never shows because `Icon` replaces it with
     * `tint`, but the path needs alpha 1 for the tint to have an area to cover.
     */
    val IconMask: Color = Color.White
}
