package com.blankpages.trackify.update

import android.app.DownloadManager
import android.content.Context
import android.os.Environment
import android.widget.Toast
import com.blankpages.trackify.R

import androidx.core.net.toUri

object ApkInstaller {
    fun downloadAndInstall(context: Context, downloadUrl: String?, releaseUrl: String) {
        val targetUrl = downloadUrl?.takeIf { it.isNotBlank() } ?: releaseUrl
        if (!targetUrl.endsWith(".apk", ignoreCase = true)) {
            openExternalUrl(context, targetUrl)
            return
        }

        runCatching {
            val request = DownloadManager.Request(targetUrl.toUri()).apply {
                setTitle("Trackify Update")
                setDescription("Downloading APK release...")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    "Trackify-Update-${System.currentTimeMillis()}.apk",
                )
                setMimeType("application/vnd.android.package-archive")
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            Toast.makeText(
                context,
                context.getString(R.string.update_download_btn) + "...",
                Toast.LENGTH_LONG,
            ).show()
        }.onFailure {
            openExternalUrl(context, targetUrl)
        }
    }
}
