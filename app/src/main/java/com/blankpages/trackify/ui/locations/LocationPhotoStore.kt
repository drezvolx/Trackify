package com.blankpages.trackify.ui.locations

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.blankpages.trackify.domain.PerformanceConfig
import com.blankpages.trackify.domain.PerformancePolicy
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Location photo storage: camera shots go to the gallery; a stable copy is kept in app storage. */
object LocationPhotoStore {
    /**
     * Cache previews across scroll. Without it, every time a card leaves and re-enters
     * composition the bitmap is re-decoded on the IO thread and low-end memory fills up quickly.
     */
    private val previewCache = object :
        LinkedHashMap<String, ImageBitmap>(CACHE_INITIAL_CAPACITY, CACHE_LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean =
            size > CACHE_MAX_ENTRIES
    }

    @Synchronized
    fun cached(path: String): ImageBitmap? = previewCache[path]

    @Synchronized
    private fun cache(path: String, bitmap: ImageBitmap) {
        previewCache[path] = bitmap
    }

    /**
     * The MediaStore row is intentionally not marked pending: an external camera app must be able
     * to write JPEG to this URI using the permission granted by `TakePicture`. Marking it pending
     * restricts writing to this app only and makes vendor cameras crash when tapping done.
     */
    fun createGalleryImageUri(context: Context): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Trackify_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Trackify")
            }
        }
        return runCatching {
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        }.getOrNull()
    }

    /**
     * The photo is read once as bytes (JPEG is already compressed), then decoded twice:
     * once just for size, then with [PerformancePolicy.sampleSize] per the device profile.
     * This avoids a full bitmap in memory on low-RAM devices.
     */
    suspend fun persist(
        context: Context,
        source: Uri,
        config: PerformanceConfig,
        directory: String = "location_photos",
        prefix: String = "loc_",
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(source)?.use { it.readBytes() }
                ?: return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            val sample = PerformancePolicy.sampleSize(
                bounds.outWidth,
                bounds.outHeight,
                config.maxPhotoDimension,
            )
            val bitmap = BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample },
            ) ?: return@runCatching null
            val dir = File(context.filesDir, directory).apply { mkdirs() }
            val file = File(dir, "${prefix}${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, config.photoQuality, output)
            }
            file.absolutePath
        }.getOrNull()
    }

    fun load(path: String, config: PerformanceConfig): ImageBitmap? {
        if (path.isBlank()) return null
        cached(path)?.let { return it }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val sample = PerformancePolicy.sampleSize(
                bounds.outWidth,
                bounds.outHeight,
                config.maxPreviewDimension,
            )
            BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )?.asImageBitmap()
        }.getOrNull()?.also { cache(path, it) }
    }

    fun delete(path: String?) {
        if (path.isNullOrBlank()) return
        synchronized(this) { previewCache.remove(path) }
        runCatching { File(path).delete() }
    }

    @Synchronized
    fun clearMemoryCache() {
        previewCache.clear()
    }

    @Synchronized
    fun cachedCount(): Int = previewCache.size

    suspend fun prefetch(paths: List<String>, config: PerformanceConfig) = withContext(Dispatchers.IO) {
        paths.asSequence()
            .filter { it.isNotBlank() && cached(it) == null }
            .take(CACHE_MAX_ENTRIES)
            .forEach { load(it, config) }
    }

    fun getStorageSize(context: Context): String {
        val dirs = listOf(
            File(context.filesDir, "location_photos"),
            File(context.filesDir, "note_photos"),
        )
        val bytes = dirs.filter { it.exists() }
            .sumOf { dir -> dir.walkTopDown().filter { it.isFile }.sumOf { it.length() } }
        val kb = bytes / 1024
        return if (kb > 1024) "%.1f MB".format(kb / 1024.0) else "$kb KB"
    }

    fun cleanUnusedPhotos(context: Context, activePhotoPaths: Set<String>): Int {
        val dirs = listOf(
            File(context.filesDir, "location_photos"),
            File(context.filesDir, "note_photos"),
        )
        var deletedCount = 0
        dirs.filter { it.exists() }.forEach { dir ->
            dir.listFiles()?.filter { it.isFile }?.forEach { file ->
                if (file.absolutePath !in activePhotoPaths) {
                    if (file.delete()) {
                        deletedCount++
                    }
                }
            }
        }
        clearMemoryCache()
        return deletedCount
    }

    private const val CACHE_INITIAL_CAPACITY = 16
    private const val CACHE_MAX_ENTRIES = 24
    private const val CACHE_LOAD_FACTOR = 0.75f
}
