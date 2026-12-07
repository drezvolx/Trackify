package com.blankpages.trackify.update

import com.blankpages.trackify.core.bridge.TrackifyRustBridge
import org.json.JSONObject

/** Latest release data used by the update dialog. No automatic install. */
data class ReleaseInfo(
    val tag: String,
    val name: String,
    val url: String,
    val downloadUrl: String? = null,
    val body: String = "",
) {
    val version: ReleaseVersion?
        get() = ReleaseVersion.parse(tag)

    /** Compares the release tag with the installed version from PackageManager. */
    fun isNewerThan(installedVersion: String?): Boolean {
        val installed = installedVersion?.trim().orEmpty()
        if (installed.isEmpty()) return false
        val rust = TrackifyRustBridge.evalValue(
            "release_is_newer",
            JSONObject().put("latest", tag).put("installed", installed),
        )
        if (rust is Boolean) return rust
        val remote = version ?: return false
        val local = ReleaseVersion.parse(installedVersion) ?: return false
        return remote > local
    }
}

/** Pure parser for the `GET /repos/drezvolx/Trackify/releases/latest` payload. */
object ReleaseInfoParser {
    fun parse(body: String): ReleaseInfo? {
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) return null

        val tag = json.optString("tag_name").trim()
        val url = json.optString("html_url").trim()
        if (tag.isEmpty() || url.isEmpty()) return null

        val name = json.optString("name").trim().ifEmpty { tag }
        val releaseBody = json.optString("body").trim()
        val assets = json.optJSONArray("assets")
        var downloadUrl: String? = null
        if (assets != null) {
            var fallback: String? = null
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val assetName = asset.optString("name").trim()
                val candidate = asset.optString("browser_download_url").trim()
                if (candidate.isEmpty() || !assetName.endsWith(".apk", ignoreCase = true)) continue
                if (fallback == null) fallback = candidate
                val lower = assetName.lowercase()
                if ("release" in lower && "debug" !in lower) {
                    downloadUrl = candidate
                    break
                }
            }
            if (downloadUrl == null) downloadUrl = fallback
        }
        return ReleaseInfo(tag = tag, name = name, url = url, downloadUrl = downloadUrl, body = releaseBody)
    }
}
