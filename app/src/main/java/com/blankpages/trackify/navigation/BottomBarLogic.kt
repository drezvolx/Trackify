package com.blankpages.trackify.navigation

/**
 * Pure bottom-bar logic, kept out of Compose. No Android types.
 */
object BottomBarLogic {
    const val NAV_BAR_HEIGHT_DP = 64f
    const val PILL_WIDTH_DP = 52f
    const val PILL_HEIGHT_DP = 44f
    const val HORIZONTAL_PADDING_DP = 24f
    const val VERTICAL_PADDING_DP = 8f
    const val SELECTED_SPRING_DAMPING = 0.82f
    const val SELECTED_SPRING_STIFFNESS = 700f
    const val UNLIT_ICON_ALPHA = 0.7f

    /** Selected tab index inside `tabs`. */
    fun selectedIndex(currentTab: TrackifyTab, tabs: List<TrackifyTab>): Int = tabs.indexOf(currentTab).coerceAtLeast(0)

    /** Width of one equal slot. */
    fun slotWidthPx(totalWidthPx: Float, tabCount: Int): Float = if (totalWidthPx > 0f && tabCount > 0) {
        totalWidthPx / tabCount
    } else {
        0f
    }

    /** Left offset for the selected pill. */
    fun pillLeftPx(animatedIndex: Float, totalWidthPx: Float, tabCount: Int, pillWidthPx: Float): Float {
        val slotPx = slotWidthPx(totalWidthPx, tabCount)
        return (slotPx * (animatedIndex + 0.5f)) - (pillWidthPx * 0.5f)
    }

    /** Center pixel X for a tab slot. */
    fun slotCenterX(index: Int, totalWidthPx: Float, tabCount: Int): Float {
        val slotPx = slotWidthPx(totalWidthPx, tabCount)
        return (slotPx * index) + (slotPx * 0.5f)
    }
}
