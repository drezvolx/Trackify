package com.blankpages.trackify.update

/**
 * GitHub release version, e.g. `v1.0.0`, `1.1`, or `v2.0.0-beta`.
 *
 * Pre-release and build-metadata parts are intentionally ignored so the comparison
 * stays numeric and simple. The `/releases/latest` endpoint itself already does not
 * return drafts or pre-releases.
 */
data class ReleaseVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<ReleaseVersion> {
    override fun compareTo(other: ReleaseVersion): Int = compareValuesBy(
        this,
        other,
        { it.major },
        { it.minor },
        { it.patch },
    )

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        /** Returns `null` for tags that are not numeric versions. */
        fun parse(raw: String?): ReleaseVersion? {
            val core = raw?.trim()
                ?.removePrefix("v")
                ?.removePrefix("V")
                ?.substringBefore("-")
                ?.substringBefore("+")
                ?: return null
            val parts = core.split('.')
            if (parts.isEmpty() || parts.size > 3) return null
            val numbers = parts.map { it.toIntOrNull() ?: return null }
            if (numbers.any { it < 0 }) return null
            return ReleaseVersion(
                major = numbers[0],
                minor = numbers.getOrElse(1) { 0 },
                patch = numbers.getOrElse(2) { 0 },
            )
        }
    }
}
