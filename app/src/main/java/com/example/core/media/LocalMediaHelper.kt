package com.example.core.media

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object LocalMediaHelper {

    private const val MEDIA_DIR = "mions_media"

    fun isVideoRef(mediaRef: String, mediaType: String = ""): Boolean {
        if (mediaType.equals("VIDEO", ignoreCase = true)) return true
        val lower = mediaRef.lowercase()
        return lower.endsWith(".mp4") ||
            lower.endsWith(".webm") ||
            lower.endsWith(".mov") ||
            lower.endsWith(".mkv") ||
            lower.endsWith(".3gp") ||
            lower.contains("/video/")
    }

    /**
     * Copies a photo or video selected via the zero-permission Android Photo Picker
     * into app-private storage so the URI never loses read permission across restarts.
     */
    suspend fun persistPickedMedia(
        context: Context,
        uri: Uri,
        isVideo: Boolean,
        prefix: String = "media"
    ): String? = withContext(Dispatchers.IO) {
        try {
            val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
            val detectedVideo = isVideo || mimeType.startsWith("video/")
            val ext = when {
                detectedVideo && mimeType.contains("webm") -> "webm"
                detectedVideo && mimeType.contains("quicktime") -> "mov"
                detectedVideo -> "mp4"
                mimeType.contains("png") -> "png"
                mimeType.contains("webp") -> "webp"
                else -> "jpg"
            }

            val dir = File(context.applicationContext.filesDir, MEDIA_DIR)
            if (!dir.exists()) dir.mkdirs()

            val target = File(dir, "${prefix}_${UUID.randomUUID().toString().take(12)}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            if (target.length() <= 0L) {
                target.delete()
                return@withContext null
            }
            Uri.fromFile(target).toString()
        } catch (_: Exception) {
            // Fallback to original URI string if copy fails (e.g. virtual provider)
            uri.toString().take(500)
        }
    }
}
