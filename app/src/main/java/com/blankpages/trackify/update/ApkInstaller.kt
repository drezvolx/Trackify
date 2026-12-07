package com.blankpages.trackify.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.blankpages.trackify.R
import java.io.File

object ApkInstaller {
    private const val PREFS = "trackify_update"
    private const val KEY_DOWNLOAD_ID = "apk_download_id"
    private const val KEY_APK_NAME = "apk_download_name"

    fun downloadAndInstall(context: Context, downloadUrl: String?, releaseUrl: String) {
        val targetUrl = downloadUrl?.takeIf { it.isNotBlank() } ?: releaseUrl
        if (!targetUrl.endsWith(".apk", ignoreCase = true)) {
            openExternalUrl(context, targetUrl)
            return
        }

        runCatching {
            val fileName = "Trackify-update-${System.currentTimeMillis()}.apk"
            val request = DownloadManager.Request(targetUrl.toUri()).apply {
                setTitle("Trackify Update")
                setDescription(context.getString(R.string.update_download_btn))
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
                setMimeType("application/vnd.android.package-archive")
                setAllowedOverMetered(true)
                setAllowedOverRoaming(false)
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val id = dm.enqueue(request)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(KEY_DOWNLOAD_ID, id)
                .putString(KEY_APK_NAME, fileName)
                .apply()
            Toast.makeText(context, context.getString(R.string.update_download_btn) + "...", Toast.LENGTH_SHORT).show()
        }.onFailure {
            openExternalUrl(context, targetUrl)
        }
    }

    fun handleDownloadComplete(context: Context, completedId: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val expected = prefs.getLong(KEY_DOWNLOAD_ID, -1L)
        if (expected == -1L || completedId != expected) return

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val query = DownloadManager.Query().setFilterById(completedId)
        val cursor = runCatching { dm.query(query) }.getOrNull() ?: return
        cursor.use {
            if (!it.moveToFirst()) return
            val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            if (status != DownloadManager.STATUS_SUCCESSFUL) return
            val localUri = it.getString(it.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
            val file = resolveDownloadedFile(localUri)
            if (file == null || !file.exists()) return
            prefs.edit().remove(KEY_DOWNLOAD_ID).remove(KEY_APK_NAME).apply()
            promptInstall(context, file)
        }
    }

    fun resumePendingInstall(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = prefs.getLong(KEY_DOWNLOAD_ID, -1L)
        if (id == -1L) return
        handleDownloadComplete(context, id)
    }

    private fun resolveDownloadedFile(localUri: String?): File? {
        if (localUri.isNullOrBlank()) return null
        val uri = Uri.parse(localUri)
        return when (uri.scheme) {
            "file" -> uri.path?.let(::File)
            else -> uri.path?.let(::File)
        }
    }

    private fun promptInstall(context: Context, file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canInstall = context.packageManager.canRequestPackageInstalls()
            if (!canInstall) {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = "package:${context.packageName}".toUri()
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
                Toast.makeText(
                    context,
                    "Izinkan instalasi dari aplikasi ini, lalu coba lagi.",
                    Toast.LENGTH_LONG,
                ).show()
                return
            }
        }

        val uri = FileProvider.getUriForFile(context, "com.blankpages.trackify.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, "Gagal membuka installer.", Toast.LENGTH_SHORT).show()
        }
    }
}
