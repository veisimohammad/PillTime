package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Copies user-selected medicine photos and custom audio files into private internal app storage
 * so they remain available offline even if the original file is moved or permissions expire.
 */
object MediaStorage {
    private const val PHOTOS_DIR = "photos"
    private const val SOUNDS_DIR = "sounds"

    fun photosDir(context: Context): File = File(context.filesDir, PHOTOS_DIR).apply { mkdirs() }
    fun soundsDir(context: Context): File = File(context.filesDir, SOUNDS_DIR).apply { mkdirs() }

    /**
     * Copies and downscales a picked photo to a crisp JPEG inside filesDir/photos/.
     */
    fun copyPhoto(context: Context, uri: Uri): String? {
        return runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            val maxDim = 960
            var sample = 1
            while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return null
            val dest = File(photosDir(context), "med_${UUID.randomUUID()}.jpg")
            FileOutputStream(dest).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            bitmap.recycle()
            dest.absolutePath
        }.getOrNull()
    }

    /**
     * Copies a chosen audio file into filesDir/sounds/ and returns (absolutePath, displayName).
     */
    fun copySound(context: Context, uri: Uri): Pair<String, String>? {
        return runCatching {
            val rawName = queryDisplayName(context, uri) ?: "custom_sound.mp3"
            val ext = rawName.substringAfterLast('.', "mp3").lowercase()
                .takeIf { it.matches(Regex("[a-z0-9]{2,5}")) } ?: "mp3"
            val dest = File(soundsDir(context), "snd_${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            dest.absolutePath to rawName.substringBeforeLast('.').ifBlank { "فایل صوتی دلخواه" }
        }.getOrNull()
    }

    fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    /** Deletes only old internal media files that are no longer referenced by a medicine. */
    fun deleteUnused(context: Context, usedPaths: List<String?>) {
        val used = usedPaths.filterNotNull().map { File(it).name }.toSet()
        val cutoff = System.currentTimeMillis() - 24 * 3_600_000L
        (photosDir(context).listFiles()?.toList().orEmpty() + soundsDir(context).listFiles()?.toList().orEmpty())
            .filter { it.isFile && it.name !in used && it.lastModified() < cutoff }
            .forEach { it.delete() }
    }

    fun deleteFileIfInternal(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.canonicalPath.startsWith(context.filesDir.canonicalPath) && file.exists()) {
                file.delete()
            }
        }
    }
}
