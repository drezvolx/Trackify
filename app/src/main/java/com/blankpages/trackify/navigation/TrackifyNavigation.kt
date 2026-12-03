package com.blankpages.trackify.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.blankpages.trackify.R
import com.blankpages.trackify.ui.theme.TrackifyIcons

/** The four primary destinations. Labels resolve from resources so the bar follows the device locale. */
enum class TrackifyTab(@param:StringRes val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.tab_home, TrackifyIcons.Home),
    REKAP(R.string.tab_summary, TrackifyIcons.Table),
    LOKASI(R.string.tab_locations, TrackifyIcons.MapPin),
    CATATAN(R.string.tab_notes, TrackifyIcons.PageText),
    ;

    companion object {
        fun of(ordinal: Int): TrackifyTab = entries.getOrElse(ordinal) { HOME }
    }
}
