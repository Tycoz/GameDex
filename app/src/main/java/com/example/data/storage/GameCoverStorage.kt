package com.example.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Manages persistent on-device storage for cropped video game cover images.
 * Files are kept in internal app storage (no runtime storage permission required)
 * and returned as local file URIs ("file:///data/user/0/.../game_covers/cover_xxx.jpg")
 * directly readable by Coil's AsyncImage and suitable for Firestore persistence.
 */
object GameCoverStorage {

    private const val TAG = "GameCoverStorage"
    private const val COVERS_DIR = "game_covers"
    private const val MAX_DECODE_SIDE = 1600
    private val SANITIZE_TITLE_REGEX = Regex("[^a-z0-9]")

    /**
     * Saves a cropped cover Bitmap to private internal storage.
     * @return Local file URI formatted as "file:///..." or empty string on failure.
     */
    fun saveCoverBitmap(context: Context, bitmap: Bitmap, title: String = ""): String {
        return try {
            val coversDir = File(context.filesDir, COVERS_DIR)
            if (!coversDir.exists()) {
                coversDir.mkdirs()
            }

            val sanitizedTitle = title.trim()
                .lowercase()
                .replace(SANITIZE_TITLE_REGEX, "_")
                .take(16)
                .ifBlank { "game" }

            val fileName = "cover_${sanitizedTitle}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}.jpg"
            val file = File(coversDir, fileName)

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }

            Log.d(TAG, "Saved cropped game cover to ${file.absolutePath} (${file.length()} bytes)")
            "file://${file.absolutePath}"
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save cropped cover bitmap", e)
            ""
        }
    }

    /**
     * Saves raw image bytes directly into private internal storage (`filesDir/game_covers/`)
     * without re-decoding or re-compressing the image. Used for lossless ZIP backup restoration.
     */
    fun saveCoverBytes(
        context: Context,
        bytes: ByteArray,
        title: String = "",
        extension: String = "jpg"
    ): String {
        if (bytes.isEmpty()) return ""
        return try {
            val coversDir = File(context.filesDir, COVERS_DIR).canonicalFile
            if (!coversDir.exists()) {
                coversDir.mkdirs()
            }

            val sanitizedTitle = title.trim()
                .lowercase()
                .replace(SANITIZE_TITLE_REGEX, "_")
                .take(16)
                .ifBlank { "game" }

            val safeExt = extension.lowercase()
                .filter { it.isLetterOrDigit() }
                .takeIf { it in setOf("jpg", "jpeg", "png", "webp") }
                ?: "jpg"

            val fileName = "cover_${sanitizedTitle}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$safeExt"
            val targetFile = File(coversDir, fileName).canonicalFile
            if (!targetFile.canonicalPath.startsWith(coversDir.canonicalPath + File.separator)) {
                return ""
            }

            FileOutputStream(targetFile).use { out ->
                out.write(bytes)
            }

            "file://${targetFile.absolutePath}"
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save raw cover bytes", e)
            ""
        }
    }

    /**
     * Returns true if the cover URL points to an existing local file inside app storage,
     * a content URI, or a valid remote http(s) URL. Returns false if blank or if a local file is missing/broken.
     */
    fun isCoverAccessible(context: Context, coverUrl: String): Boolean {
        val trimmed = coverUrl.trim()
        if (trimmed.isEmpty()) return false
        return when {
            trimmed.startsWith("file://") -> {
                runCatching {
                    val file = File(trimmed.removePrefix("file://")).canonicalFile
                    isInsideAppStorage(context, file) && file.isFile && file.length() > 0L
                }.getOrDefault(false)
            }
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> true
            trimmed.startsWith("content://") -> {
                runCatching {
                    context.contentResolver.openInputStream(trimmed.toUri())?.use { true } ?: false
                }.getOrDefault(false)
            }
            else -> {
                runCatching {
                    val file = File(trimmed).canonicalFile
                    isInsideAppStorage(context, file) && file.isFile && file.length() > 0L
                }.getOrDefault(false)
            }
        }
    }

    /**
     * Deletes a local cover file inside the app's game_covers directory if no longer needed.
     */
    fun deleteCoverFile(coverUrl: String): Boolean {
        return try {
            if (coverUrl.startsWith("file://")) {
                val path = coverUrl.removePrefix("file://")
                val file = File(path).canonicalFile
                if (file.parentFile?.name == COVERS_DIR && file.exists() && file.isFile) {
                    file.delete()
                } else false
            } else false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete cover file: $coverUrl", e)
            false
        }
    }

    /**
     * Loads a memory-bounded Bitmap (max 1600px on longest side) from an app-confined file://,
     * content://, or validated remote http(s):// URI.
     */
    fun loadBitmapFromCoverUrl(context: Context, coverUrl: String): Bitmap? {
        return try {
            when {
                coverUrl.startsWith("file://") -> {
                    val file = File(coverUrl.removePrefix("file://")).canonicalFile
                    if (!isInsideAppStorage(context, file) || !file.isFile) return null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.path, bounds)
                    val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DECODE_SIDE)
                    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    BitmapFactory.decodeFile(file.path, opts)
                }
                coverUrl.startsWith("content://") -> {
                    val uri = coverUrl.toUri()
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        BitmapFactory.decodeStream(input, null, bounds)
                    }
                    val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DECODE_SIDE)
                    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        BitmapFactory.decodeStream(input, null, opts)
                    }
                }
                coverUrl.startsWith("http://", ignoreCase = true) ||
                    coverUrl.startsWith("https://", ignoreCase = true) -> {
                    decodeRemoteBitmap(coverUrl)
                }
                else -> null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load bitmap from coverUrl: $coverUrl", e)
            null
        }
    }

    private fun isInsideAppStorage(context: Context, candidate: File): Boolean {
        val candidatePath = candidate.canonicalPath
        val filesBase = context.filesDir.canonicalPath + File.separator
        val cacheBase = context.cacheDir.canonicalPath + File.separator
        return candidatePath.startsWith(filesBase) || candidatePath.startsWith(cacheBase)
    }

    private fun isPublicRemoteUrl(url: URL): Boolean {
        val protocol = url.protocol.lowercase()
        if (protocol != "http" && protocol != "https") return false
        val host = url.host.lowercase().trim()
        if (host.isBlank() || host == "localhost" || host.endsWith(".local")) return false
        return try {
            val addresses = java.net.InetAddress.getAllByName(host)
            addresses.isNotEmpty() && addresses.none { addr ->
                addr.isAnyLocalAddress ||
                    addr.isLoopbackAddress ||
                    addr.isLinkLocalAddress ||
                    addr.isSiteLocalAddress ||
                    addr.isMulticastAddress
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun decodeRemoteBitmap(urlString: String): Bitmap? {
        var connection: HttpURLConnection? = null
        return try {
            var currentUrl = URL(urlString)
            var redirects = 0
            while (true) {
                if (!isPublicRemoteUrl(currentUrl)) return null
                connection?.disconnect()
                connection = (currentUrl.openConnection() as? HttpURLConnection)?.apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "GameDex/1.0 (Android)")
                } ?: return null

                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location") ?: return null
                    if (++redirects > 3) return null
                    currentUrl = URL(currentUrl, location)
                    continue
                }
                if (code !in 200..299) return null
                break
            }

            val contentType = connection?.contentType?.lowercase()
            if (contentType != null && !contentType.startsWith("image/") && !contentType.startsWith("application/octet-stream")) {
                return null
            }

            val maxBytes = 12 * 1024 * 1024
            val buffer = ByteArrayOutputStream()
            connection?.inputStream?.use { input ->
                val chunk = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return null
                    buffer.write(chunk, 0, read)
                }
            } ?: return null
            val bytes = buffer.toByteArray()
            if (bytes.isEmpty()) return null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DECODE_SIDE)
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode remote cover bitmap: $urlString", e)
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxSide: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sampleSize = 1
        while (width / sampleSize > maxSide || height / sampleSize > maxSide) {
            sampleSize *= 2
        }
        return sampleSize
    }
}
