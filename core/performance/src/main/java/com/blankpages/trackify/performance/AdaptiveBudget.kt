package com.blankpages.trackify.performance

import com.blankpages.trackify.domain.PerformanceTier

/**
 * Work budget used by TPG components. Numbers here do not change color,
 * icons, text, or the number of photos ultimately shown — only *when* heavy work
 * is done and how sensitive telemetry is to slow-query detection.
 */
data class AdaptiveBudget(
    val tier: PerformanceTier,
    val grade: FrameGrade,
    val previewQuota: Int,
    val queryWarnMs: Long,
    val frameSampleEvery: Int,
    val deferDecodeWhileScrolling: Boolean,
) {
    companion object {
        /** Used until [TrackifyGovernor.bind] receives the real device profile. */
        val INITIAL = AdaptiveBudget(
            tier = PerformanceTier.BALANCED,
            grade = FrameGrade.SMOOTH,
            previewQuota = 3,
            queryWarnMs = 20L,
            frameSampleEvery = 2,
            deferDecodeWhileScrolling = false,
        )
    }
}
