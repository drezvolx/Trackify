package com.blankpages.trackify.domain

/**
 * Device capability tier. Pure domain value — not Android-dependent,
 * so it can be tested without an emulator.
 */
enum class PerformanceTier {
    LOW,
    BALANCED,
    HIGH,
}

/**
 * All numbers used by performance components. One object for photo, GPS, and preview
 * so no constants are scattered in the UI.
 */
data class PerformanceConfig(
    val tier: PerformanceTier,
    val maxPhotoDimension: Int,
    val photoQuality: Int,
    val maxPreviewDimension: Int,
    val gpsIntervalMillis: Long,
    val gpsMinDistanceMeters: Float,
    val maxPreviewItems: Int,
)

/**
 * Rules mapping [PerformanceTier] → [PerformanceConfig] and photo sample rounding.
 * Keeps no state; safe to use from any thread.
 */
object PerformancePolicy {
    fun configFor(tier: PerformanceTier): PerformanceConfig = when (tier) {
        PerformanceTier.LOW ->
            PerformanceConfig(
                tier = tier,
                maxPhotoDimension = 1024,
                photoQuality = 70,
                maxPreviewDimension = 640,
                gpsIntervalMillis = 10_000L,
                gpsMinDistanceMeters = 25f,
                maxPreviewItems = 20,
            )

        PerformanceTier.BALANCED ->
            PerformanceConfig(
                tier = tier,
                maxPhotoDimension = 1600,
                photoQuality = 78,
                maxPreviewDimension = 960,
                gpsIntervalMillis = 5_000L,
                gpsMinDistanceMeters = 10f,
                maxPreviewItems = 40,
            )

        PerformanceTier.HIGH ->
            PerformanceConfig(
                tier = tier,
                maxPhotoDimension = 2048,
                photoQuality = 85,
                maxPreviewDimension = 1280,
                gpsIntervalMillis = 5_000L,
                gpsMinDistanceMeters = 10f,
                maxPreviewItems = 60,
            )
    }

    /** Largest power of two that keeps the longest side ≤ [maxDimension]. */
    fun sampleSize(srcWidth: Int, srcHeight: Int, maxDimension: Int): Int {
        val longest = maxOf(srcWidth, srcHeight)
        if (longest <= 0 || maxDimension <= 0) return 1
        var sample = 1
        while (longest / sample > maxDimension) sample *= 2
        return sample.coerceAtLeast(1)
    }
}
