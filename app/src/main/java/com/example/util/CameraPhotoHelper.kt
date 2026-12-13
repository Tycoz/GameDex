package com.example.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Creates temporary FileProvider URIs for full-resolution camera photo capture
 * using ActivityResultContracts.TakePicture.
 */
object CameraPhotoHelper {
    private const val CAMERA_DIR_NAME = "camera_photos"
    private const val MAX_TEMP_AGE_MS = 60L * 60L * 1000L // 1 hour

    fun createTempPhotoUri(context: Context): Uri? {
        return try {
            val dir = File(context.cacheDir, CAMERA_DIR_NAME).apply {
                if (!exists()) mkdirs()
            }
            // Opportunistically clean stale temporary captures
            val cutoff = System.currentTimeMillis() - MAX_TEMP_AGE_MS
            dir.listFiles()?.forEach { file ->
                if (file.lastModified() < cutoff) {
                    runCatching { file.delete() }
                }
            }
            val photoFile = File(dir, "capture_${System.currentTimeMillis()}.jpg")
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
        } catch (_: Exception) {
            null
        }
    }
}
