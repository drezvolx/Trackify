package com.blankpages.trackify.data.performance

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.blankpages.trackify.domain.PerformanceConfig
import com.blankpages.trackify.domain.PerformancePolicy
import com.blankpages.trackify.domain.PerformanceTier

/**
 * Device profile is computed once when the app first touches it.
 * Result is cached because `ActivityManager` and `Runtime.maxMemory()` do not change
 * while the process is alive, and reading them repeatedly in photo lists is expensive.
 */
object DevicePerformance {
    @Volatile
    private var cached: PerformanceConfig? = null

    fun config(context: Context): PerformanceConfig {
        cached?.let { return it }
        return synchronized(this) {
            cached ?: detect(context).also { cached = it }
        }
    }

    internal fun detect(context: Context): PerformanceConfig {
        val lowRam = (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)
            ?.isLowRamDevice == true
        val maxMemoryMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L)
        val tier = when {
            lowRam || maxMemoryMb < 128L -> PerformanceTier.LOW
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O || maxMemoryMb < 256L -> PerformanceTier.BALANCED
            else -> PerformanceTier.HIGH
        }
        return PerformancePolicy.configFor(tier)
    }
}
