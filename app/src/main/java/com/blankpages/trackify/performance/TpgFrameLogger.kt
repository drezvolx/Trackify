package com.blankpages.trackify.performance

import android.util.Log
import java.util.Locale

/**
 * Lightweight TPG observability: a single log line only when the frame grade changes.
 *
 * The governor listener is called only when a budget is published, so there is
 * no per-frame logging, no timer, and no extra work on the `Choreographer`
 * path. This class is intentionally in the app layer so `:core:performance`
 * stays pure JVM with no Android dependency.
 *
 * `Info` priority is used because some devices filter `Log.d` globally.
 */
class TpgFrameLogger(private val governor: TrackifyGovernor, private val log: (String) -> Unit = { Log.i(TAG, it) }) {
    private var lastGrade: FrameGrade = FrameGrade.SMOOTH
    private val listener: (AdaptiveBudget) -> Unit = { budget -> onBudget(budget) }

    /** Call after the governor is bound. Safe to call again. */
    fun attach() {
        lastGrade = governor.snapshot().frameHealth.grade
        governor.addListener(listener)
    }

    private fun onBudget(budget: AdaptiveBudget) {
        val health = governor.snapshot().frameHealth
        val previous = lastGrade
        lastGrade = health.grade
        if (previous == health.grade) return
        log(
            buildString {
                append("grade=").append(previous).append("->").append(health.grade)
                append(" score=").append(health.score)
                append(" jank=").append(String.format(Locale.US, "%.1f%%", health.jankRatio * 100f))
                append(" median=").append(String.format(Locale.US, "%.1fms", health.medianFrameMs))
                append(" samples=").append(health.samples)
                append(" budget(tier=").append(budget.tier)
                append(" queryWarnMs=").append(budget.queryWarnMs)
                append(" frameSampleEvery=").append(budget.frameSampleEvery)
                append(" deferDecode=").append(budget.deferDecodeWhileScrolling)
                append(" previewQuota=").append(budget.previewQuota)
                append(")")
            },
        )
    }

    private companion object {
        const val TAG = "TPG/Frame"
    }
}
