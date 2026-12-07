package com.blankpages.trackify.domain

import com.blankpages.trackify.core.bridge.TrackifyRustBridge
import java.util.Locale
import org.json.JSONObject

data class LocationShareLabels(
    val recipient: String = "Recipient",
    val detail: String = "Detail/Landmark",
    val maps: String = "Maps",
    val footer: String = "by Trackify.",
)

object LocationShareText {
    fun build(
        customerName: String,
        landmarkNote: String,
        latitude: Double,
        longitude: Double,
        labels: LocationShareLabels = LocationShareLabels(),
    ): String {
        val rust = TrackifyRustBridge.evalValue(
            "location_share_text",
            JSONObject()
                .put("customerName", customerName)
                .put("landmarkNote", landmarkNote)
                .put("latitude", latitude)
                .put("longitude", longitude)
                .put("recipient", labels.recipient)
                .put("detail", labels.detail)
                .put("maps", labels.maps)
                .put("footer", labels.footer),
        )
        if (rust is String) return rust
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
