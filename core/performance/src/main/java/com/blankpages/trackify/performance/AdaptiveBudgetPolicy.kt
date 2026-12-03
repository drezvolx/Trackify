package com.blankpages.trackify.performance

import com.blankpages.trackify.domain.PerformanceConfig
import com.blankpages.trackify.domain.PerformanceTier

/**
 * Maps device profile (Phase 10) + frame health (TPG) to a budget.
 *
 * Two invariants maintained:
 * 1. `previewQuota` always equals the device configuration, so the number of
 *    photos shown never changes because of this publication.
 * 2. The worse the frames, the less work TPG itself does
 *    (`frameSampleEvery` rises) and the more sensitive slow-query thresholds are.
 */
object AdaptiveBudgetPolicy {

    fun budgetFor(config: PerformanceConfig, health: FrameHealth): AdaptiveBudget {
        val baseWarnMs = when (config.tier) {
            PerformanceTier.LOW -> 32L
            PerformanceTier.BALANCED -> 20L
            PerformanceTier.HIGH -> 12L
        }
        val warnScale = when (health.grade) {
            FrameGrade.SMOOTH -> 100L
            FrameGrade.STRAINED -> 85L
            FrameGrade.CRITICAL -> 70L
        }
        val sampleEvery = when (health.grade) {
            FrameGrade.SMOOTH -> 2
            FrameGrade.STRAINED -> 4
            FrameGrade.CRITICAL -> 8
        } + if (config.tier == PerformanceTier.LOW) 2 else 0

        return AdaptiveBudget(
            tier = config.tier,
            grade = health.grade,
            previewQuota = config.maxPreviewItems,
            queryWarnMs = (baseWarnMs * warnScale / 100L).coerceAtLeast(4L),
            frameSampleEvery = sampleEvery,
            deferDecodeWhileScrolling = health.grade != FrameGrade.SMOOTH,
        )
    }
}
