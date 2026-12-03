package com.blankpages.trackify.data.performance

import android.content.Context
import com.blankpages.trackify.performance.TrackifyGovernor

/**
 * TPG hook for the Android runtime. [TrackifyGovernor] stays pure JVM;
 * this object only bridges the Phase 10 device profile to the governor.
 */
object PerformanceRuntime {
    val governor: TrackifyGovernor = TrackifyGovernor()

    /** Safe to call from MainActivity or during database creation. */
    fun bind(context: Context) {
        governor.bind(DevicePerformance.config(context))
    }
}
