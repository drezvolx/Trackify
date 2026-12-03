package com.blankpages.trackify.performance

/**
 * Frame health assessment, not a JankStats replacement. Frame signals are used here
 * only to choose a work budget, so three levels are enough and stable.
 */
enum class FrameGrade {
    SMOOTH,
    STRAINED,
    CRITICAL,
}

/**
 * Summary of [FrameHealthTracker] results without mutable objects inside,
 * so it is safe to share across threads and use as a Compose state key.
 */
data class FrameHealth(
    val grade: FrameGrade = FrameGrade.SMOOTH,
    val score: Int = 100,
    val jankRatio: Float = 0f,
    val medianFrameMs: Float = 16.7f,
    val samples: Int = 0,
) {
    companion object {
        val INITIAL = FrameHealth()
    }
}
