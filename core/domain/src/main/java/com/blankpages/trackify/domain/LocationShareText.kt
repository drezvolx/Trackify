package com.blankpages.trackify.domain

import java.util.Locale

/** Labels for the shared location text. Kept separate so the domain stays Android-free. */
data class LocationShareLabels(
    val recipient: String = "Recipient",
    val detail: String = "Detail/Landmark",
    val maps: String = "Maps",
    val footer: String = "by Trackify.",
)

/** Shared location text. Pure JVM so the layout can be tested without Android. */
object LocationShareText {
    /**
     * Final layout:
     * ```
     * Recipient : ...
     * Detail/Landmark : ...
     * Maps : ...
     * by Trackify.
     * ```
     */
    fun build(
        customerName: String,
        landmarkNote: String,
        latitude: Double,
        longitude: Double,
        labels: LocationShareLabels = LocationShareLabels(),
    ): String {
        val mapsUrl = String.format(
            Locale.US,
            "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f",
            latitude,
            longitude,
        )
        return listOf(
            "${labels.recipient} : ${customerName.trim()}",
            "${labels.detail} : ${landmarkNote.trim()}",
            "${labels.maps} : $mapsUrl",
            labels.footer,
        ).joinToString("\n")
    }
}
