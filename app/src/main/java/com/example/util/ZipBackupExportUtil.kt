package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.data.model.GameItem
import com.example.data.model.HardwareItem
import com.example.data.network.NetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.URL
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ZipExportSummary(
    val exportedGames: Int,
    val exportedCovers: Int,
    val skippedCovers: Int,
    val exportedHardware: Int = 0,
    val exportedHardwarePhotos: Int = 0,
    val skippedHardwarePhotos: Int = 0
)

/**
 * Streaming payload for a single archive image entry (allows copying bytes directly into
 * ZipOutputStream with an 8 KB buffer without Bitmap decoding or full-file RAM buffering).
 */
class ZipImagePayload(
    val extension: String,
    val writeTo: (OutputStream) -> Boolean
)

/**
 * Native ZIP Backup Exporter using exclusively `java.util.zip.ZipOutputStream` / `ZipEntry`.
 * Packages `collection.csv` + `covers/` (and `hardware.csv` + `hardware/` when hardware exists)
 * with zero Bitmap decoding to prevent OutOfMemoryError on large collections.
 */
object ZipBackupExportUtil {

    private const val TAG = "ZipBackupExportUtil"
    const val COLLECTION_CSV_ENTRY = "collection.csv"
    const val HARDWARE_CSV_ENTRY = "hardware.csv"
    const val COVERS_DIR_PREFIX = "covers/"
    const val HARDWARE_DIR_PREFIX = "hardware/"

    private const val STREAM_BUFFER_SIZE = 8 * 1024
    private const val MAX_REMOTE_IMAGE_BYTES = 12L * 1024L * 1024L
    private const val REMOTE_TIMEOUT_SECONDS = 8L
    private const val MAX_REDIRECTS = 3

    private val COMBINING_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val NON_ALNUM_REGEX = Regex("[^A-Za-z0-9]+")
    private val MULTI_UNDERSCORE_REGEX = Regex("_+")

    private val HARDWARE_CSV_HEADERS = listOf(
        "Nom",
        "Catégorie",
        "Plateforme",
        "Variante",
        "Édition limitée",
        "Nom édition limitée",
        "Boîte",
        "Notice",
        "Câbles d'origine",
        "État",
        "Numéro de série",
        "Modifications",
        "Région",
        "Prix d'achat (€)",
        "Cote estimée (€)",
        "Date d'achat",
        "Provenance",
        "Emplacement",
        "URL Photo",
        "Notes",
        "Fichier photo"
    )

    private val remoteImageClient: OkHttpClient by lazy {
        NetworkClient.baseClient.newBuilder()
            .connectTimeout(REMOTE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(REMOTE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(REMOTE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    /**
     * Generates the default backup filename: `GameDex_Backup_YYYY-MM-DD.zip`.
     */
    fun generateDefaultFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val dateSuffix = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
        return "GameDex_Backup_$dateSuffix.zip"
    }

    /**
     * Builds a deterministic, collision-free, ASCII-safe image filename (`platform_title_shortId.ext`)
     * stripping accents, spaces, and special characters and registering it in [usedNames].
     */
    fun buildSafeImageFileName(
        platform: String,
        title: String,
        uniqueSeed: String,
        usedNames: MutableSet<String>,
        extension: String = "jpg"
    ): String {
        val safePlatform = sanitizeSegment(platform, maxLength = 24).ifBlank { "Autre" }
        val safeTitle = sanitizeSegment(title, maxLength = 42).ifBlank { "Item" }
        val shortId = sanitizeSegment(uniqueSeed, maxLength = 8)
            .ifBlank { Integer.toHexString(("$platform|$title").hashCode()).take(6) }
            .take(6)
        val safeExt = sanitizeExtension(extension)

        val base = "${safePlatform}_${safeTitle}_${shortId}"
        var candidate = "$base.$safeExt"
        var counter = 2
        while (!usedNames.add(candidate.lowercase(Locale.ROOT))) {
            candidate = "${base}_$counter.$safeExt"
            counter++
        }
        return candidate
    }

    /**
     * Pure JVM-testable ZIP backup writer. Streams each resolved image directly into [outputStream]
     * and generates `collection.csv` (and optional `hardware.csv`) with exact relative archive paths.
     */
    suspend fun writeBackupZipToStream(
        outputStream: OutputStream,
        games: List<GameItem>,
        delimiter: Char = ',',
        hardwareItems: List<HardwareItem> = emptyList(),
        resolveGameCover: suspend (GameItem) -> ZipImagePayload?,
        resolveHardwarePhoto: (suspend (HardwareItem) -> ZipImagePayload?)? = null,
        onProgress: (current: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): ZipExportSummary {
        val totalMediaSteps = games.size + hardwareItems.size
        var currentStep = 0

        val usedCoverNames = mutableSetOf<String>()
        val gameCoverPaths = mutableMapOf<Int, String>()
        var exportedCovers = 0
        var skippedCovers = 0

        val usedHwNames = mutableSetOf<String>()
        val hwPhotoPaths = mutableMapOf<Int, String>()
        var exportedHwPhotos = 0
        var skippedHwPhotos = 0

        ZipOutputStream(outputStream).use { zipOut ->
            // 1. Stream game cover images into covers/
            games.forEachIndexed { index, game ->
                currentStep++
                onProgress(currentStep, totalMediaSteps, game.title.ifBlank { "Jeu #$currentStep" })
                val payload = runCatching { resolveGameCover(game) }.getOrNull()
                if (payload != null) {
                    val seed = game.id.ifBlank { "g$index" }
                    val fileName = buildSafeImageFileName(
                        platform = game.platform,
                        title = game.title,
                        uniqueSeed = seed,
                        usedNames = usedCoverNames,
                        extension = payload.extension
                    )
                    val entryPath = "$COVERS_DIR_PREFIX$fileName"
                    val written = writeStreamingEntry(zipOut, entryPath, payload.writeTo)
                    if (written) {
                        gameCoverPaths[index] = entryPath
                        exportedCovers++
                    } else {
                        skippedCovers++
                    }
                } else {
                    skippedCovers++
                }
            }

            // 2. Write collection.csv with exact Fichier jaquette column
            val collectionCsv = CsvExportUtil.generateCsvWithArchiveCovers(
                games = games,
                delimiter = delimiter,
                archiveCoverPaths = gameCoverPaths
            )
            writeTextEntry(zipOut, COLLECTION_CSV_ENTRY, collectionCsv)

            // 3. Optional Hardware module export (hardware/ + hardware.csv)
            if (hardwareItems.isNotEmpty()) {
                hardwareItems.forEachIndexed { index, hw ->
                    currentStep++
                    onProgress(currentStep, totalMediaSteps, hw.name.ifBlank { "Matériel #$currentStep" })
                    val payload = resolveHardwarePhoto?.let { runCatching { it(hw) }.getOrNull() }
                    if (payload != null) {
                        val seed = hw.id.ifBlank { "hw$index" }
                        val fileName = buildSafeImageFileName(
                            platform = hw.platform.ifBlank { hw.resolvedCategory.label },
                            title = hw.name,
                            uniqueSeed = seed,
                            usedNames = usedHwNames,
                            extension = payload.extension
                        )
                        val entryPath = "$HARDWARE_DIR_PREFIX$fileName"
                        val written = writeStreamingEntry(zipOut, entryPath, payload.writeTo)
                        if (written) {
                            hwPhotoPaths[index] = entryPath
                            exportedHwPhotos++
                        } else {
                            skippedHwPhotos++
                        }
                    } else if (hw.photoUri.isNotBlank()) {
                        skippedHwPhotos++
                    }
                }

                val hardwareCsv = generateHardwareCsv(
                    items = hardwareItems,
                    delimiter = delimiter,
                    photoArchivePaths = hwPhotoPaths
                )
                writeTextEntry(zipOut, HARDWARE_CSV_ENTRY, hardwareCsv)
            }

            zipOut.finish()
        }

        return ZipExportSummary(
            exportedGames = games.size,
            exportedCovers = exportedCovers,
            skippedCovers = skippedCovers,
            exportedHardware = hardwareItems.size,
            exportedHardwarePhotos = exportedHwPhotos,
            skippedHardwarePhotos = skippedHwPhotos
        )
    }

    /**
     * Generates a hardware CSV (UTF-8 with BOM) for `hardware.csv` inside the backup ZIP.
     */
    fun generateHardwareCsv(
        items: List<HardwareItem>,
        delimiter: Char = ',',
        photoArchivePaths: Map<Int, String> = emptyMap()
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append(HARDWARE_CSV_HEADERS.joinToString(delimiter.toString()) { CsvExportUtil.escapeCell(it, delimiter) })
        sb.append("\r\n")

        items.forEachIndexed { index, item ->
            val row = listOf(
                item.name,
                item.resolvedCategory.label,
                item.platform,
                item.variant,
                if (item.isLimitedEdition) "Oui" else "Non",
                item.limitedEditionName,
                if (item.hasBox) "Oui" else "Non",
                if (item.hasManual) "Oui" else "Non",
                if (item.hasOriginalCables) "Oui" else "Non",
                item.condition,
                item.serialNumber,
                item.modifications,
                item.region,
                item.purchasePrice?.let { String.format(Locale.US, "%.2f", it) }.orEmpty(),
                item.estimatedValue?.let { String.format(Locale.US, "%.2f", it) }.orEmpty(),
                item.purchaseDate,
                item.provenance,
                item.storageLocation,
                item.photoUri,
                item.notes,
                photoArchivePaths[index].orEmpty()
            )
            sb.append(row.joinToString(delimiter.toString()) { CsvExportUtil.escapeCell(it, delimiter) })
            sb.append("\r\n")
        }
        return sb.toString()
    }

    /**
     * Exports the complete backup ZIP directly to a user-selected SAF Uri on Dispatchers.IO.
     */
    suspend fun exportBackupToUri(
        context: Context,
        uri: Uri,
        games: List<GameItem>,
        delimiter: Char = ',',
        includeRemoteCovers: Boolean = true,
        hardwareItems: List<HardwareItem> = emptyList(),
        onProgress: (current: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): ZipExportSummary? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        try {
            appContext.contentResolver.openOutputStream(uri)?.use { out ->
                writeBackupZipToStream(
                    outputStream = out,
                    games = games,
                    delimiter = delimiter,
                    hardwareItems = hardwareItems,
                    resolveGameCover = { game ->
                        resolveCoverPayload(appContext, game.coverUrl, includeRemoteCovers)
                    },
                    resolveHardwarePhoto = { hw ->
                        resolveCoverPayload(appContext, hw.photoUri, includeRemoteCovers)
                    },
                    onProgress = onProgress
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write ZIP backup to SAF Uri", e)
            null
        }
    }

    /**
     * Creates a shareable backup ZIP in `cacheDir/exports/` (after cleaning previous temp backup zips)
     * and returns its FileProvider Uri paired with the export summary.
     */
    suspend fun createCacheZipFile(
        context: Context,
        games: List<GameItem>,
        delimiter: Char = ',',
        includeRemoteCovers: Boolean = true,
        hardwareItems: List<HardwareItem> = emptyList(),
        onProgress: (current: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): Pair<Uri, ZipExportSummary>? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        try {
            val exportDir = File(appContext.cacheDir, "exports")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }
            cleanupOldCachedBackups(exportDir)

            val file = File(exportDir, generateDefaultFileName())
            val summary = FileOutputStream(file).use { out ->
                writeBackupZipToStream(
                    outputStream = out,
                    games = games,
                    delimiter = delimiter,
                    hardwareItems = hardwareItems,
                    resolveGameCover = { game ->
                        resolveCoverPayload(appContext, game.coverUrl, includeRemoteCovers)
                    },
                    resolveHardwarePhoto = { hw ->
                        resolveCoverPayload(appContext, hw.photoUri, includeRemoteCovers)
                    },
                    onProgress = onProgress
                )
            }
            val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            uri to summary
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create cached ZIP backup", e)
            null
        }
    }

    /**
     * Opens the Android Share Sheet to share the generated ZIP archive (Drive, e-mail, etc.).
     */
    fun shareZipFile(context: Context, fileUri: Uri): Boolean {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, "GameDex — Sauvegarde complète (.ZIP)")
            putExtra(Intent.EXTRA_TEXT, "Voici la sauvegarde complète GameDex (CSV + jaquettes) au format ZIP.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Partager la sauvegarde ZIP").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share ZIP backup", e)
            false
        }
    }

    fun cleanupOldCachedBackups(exportDir: File) {
        runCatching {
            exportDir.listFiles { f ->
                f.isFile && f.name.startsWith("GameDex_Backup_") && f.name.endsWith(".zip", ignoreCase = true)
            }?.forEach { staleFile ->
                staleFile.delete()
            }
        }
    }

    /**
     * Resolves a cover URL in cascade without Bitmap decoding:
     * 1. Local app-confined file (`file://` or internal path) or `content://`
     * 2. Coil disk cache snapshot for remote `http(s)://` URLs
     * 3. Direct OkHttp streaming download (8s timeout, public-host SSRF check) if [includeRemoteCovers] is true.
     */
    @OptIn(ExperimentalCoilApi::class)
    private fun resolveCoverPayload(
        context: Context,
        rawUrl: String,
        includeRemoteCovers: Boolean
    ): ZipImagePayload? {
        val url = rawUrl.trim()
        if (url.isEmpty()) return null

        return when {
            url.startsWith("file://") || url.startsWith("/") -> {
                val path = url.removePrefix("file://")
                val file = runCatching { File(path).canonicalFile }.getOrNull() ?: return null
                if (!isInsideAppStorage(context, file) || !file.isFile || file.length() <= 0L) return null
                val ext = inferExtensionFromPath(file.name)
                ZipImagePayload(extension = ext) { dest ->
                    runCatching {
                        FileInputStream(file).use { input -> copyBuffered(input, dest) }
                        true
                    }.getOrDefault(false)
                }
            }
            url.startsWith("content://") -> {
                val contentUri = url.toUri()
                val mime = runCatching { context.contentResolver.getType(contentUri) }.getOrNull()
                val ext = inferExtensionFromMime(mime) ?: "jpg"
                // Verify readable stream before committing a ZipEntry
                val readable = runCatching {
                    context.contentResolver.openInputStream(contentUri)?.use { true } ?: false
                }.getOrDefault(false)
                if (!readable) return null
                ZipImagePayload(extension = ext) { dest ->
                    runCatching {
                        context.contentResolver.openInputStream(contentUri)?.use { input ->
                            copyBuffered(input, dest)
                            true
                        } ?: false
                    }.getOrDefault(false)
                }
            }
            url.startsWith("http://", ignoreCase = true) ||
                url.startsWith("https://", ignoreCase = true) -> {
                // Step 2a: Try Coil on-disk cache first (works even offline!)
                val cachedSnapshot = runCatching {
                    Coil.imageLoader(context).diskCache?.openSnapshot(url)
                }.getOrNull()

                if (cachedSnapshot != null) {
                    val dataFile = cachedSnapshot.data.toFile()
                    if (dataFile.isFile && dataFile.length() > 0L) {
                        val ext = inferExtensionFromPath(url)
                        return ZipImagePayload(extension = ext) { dest ->
                            try {
                                cachedSnapshot.use { snap ->
                                    FileInputStream(snap.data.toFile()).use { input ->
                                        copyBuffered(input, dest)
                                    }
                                }
                                true
                            } catch (e: Exception) {
                                Log.w(TAG, "Failed reading Coil cache snapshot for $url: ${e.message}")
                                false
                            }
                        }
                    } else {
                        cachedSnapshot.close()
                    }
                }

                // Step 2b: Stream directly over network via OkHttp if enabled
                if (!includeRemoteCovers) return null
                openRemoteImagePayload(url)
            }
            else -> null
        }
    }

    private fun openRemoteImagePayload(initialUrl: String): ZipImagePayload? {
        try {
            var currentUrl = URL(initialUrl)
            var redirects = 0
            while (true) {
                if (!isPublicRemoteUrl(currentUrl)) return null
                val request = Request.Builder()
                    .url(currentUrl)
                    .header("User-Agent", "GameDex/1.0 (Android)")
                    .get()
                    .build()
                val response = remoteImageClient.newCall(request).execute()
                if (response.code in 300..399) {
                    val location = response.header("Location")
                    response.close()
                    if (location.isNullOrBlank() || ++redirects > MAX_REDIRECTS) return null
                    currentUrl = URL(currentUrl, location)
                    continue
                }
                if (!response.isSuccessful) {
                    response.close()
                    return null
                }
                val contentType = response.header("Content-Type")?.lowercase(Locale.ROOT)
                if (contentType != null &&
                    !contentType.startsWith("image/") &&
                    !contentType.startsWith("application/octet-stream")
                ) {
                    response.close()
                    return null
                }
                val contentLength = response.body?.contentLength() ?: -1L
                if (contentLength > MAX_REMOTE_IMAGE_BYTES) {
                    response.close()
                    return null
                }
                val ext = inferExtensionFromMime(contentType) ?: inferExtensionFromPath(currentUrl.path)
                return ZipImagePayload(extension = ext) { dest ->
                    response.use { res ->
                        val bodyStream = res.body?.byteStream() ?: return@use false
                        copyBufferedCapped(bodyStream, dest, MAX_REMOTE_IMAGE_BYTES)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Skipping remote cover $initialUrl: ${e.message}")
            return null
        }
    }

    private fun writeStreamingEntry(
        zipOut: ZipOutputStream,
        entryPath: String,
        writer: (OutputStream) -> Boolean
    ): Boolean {
        return try {
            zipOut.putNextEntry(ZipEntry(entryPath))
            val ok = writer(zipOut)
            zipOut.closeEntry()
            ok
        } catch (e: Exception) {
            Log.w(TAG, "Failed writing ZIP entry $entryPath: ${e.message}")
            runCatching { zipOut.closeEntry() }
            false
        }
    }

    private fun writeTextEntry(zipOut: ZipOutputStream, entryPath: String, content: String) {
        zipOut.putNextEntry(ZipEntry(entryPath))
        zipOut.write(content.toByteArray(Charsets.UTF_8))
        zipOut.closeEntry()
    }

    private fun copyBuffered(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(STREAM_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            output.write(buffer, 0, read)
        }
    }

    private fun copyBufferedCapped(input: InputStream, output: OutputStream, maxBytes: Long): Boolean {
        val buffer = ByteArray(STREAM_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return false
            output.write(buffer, 0, read)
        }
        return total > 0L
    }

    private fun sanitizeSegment(raw: String, maxLength: Int): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        val ascii = COMBINING_MARKS_REGEX.replace(decomposed, "")
        return NON_ALNUM_REGEX.replace(ascii, "_")
            .let { MULTI_UNDERSCORE_REGEX.replace(it, "_") }
            .trim('_')
            .take(maxLength)
            .trim('_')
    }

    private fun sanitizeExtension(ext: String): String {
        val clean = ext.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
        return when (clean) {
            "jpeg" -> "jpg"
            "jpg", "png", "webp" -> clean
            else -> "jpg"
        }
    }

    private fun inferExtensionFromPath(path: String): String {
        val cleanPath = path.substringBefore('?').substringBefore('#')
        val ext = cleanPath.substringAfterLast('.', "")
        return sanitizeExtension(ext)
    }

    private fun inferExtensionFromMime(mimeType: String?): String? {
        val clean = mimeType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT) ?: return null
        return when (clean) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/jpeg", "image/jpg" -> "jpg"
            else -> null
        }
    }

    private fun isInsideAppStorage(context: Context, candidate: File): Boolean {
        val candidatePath = candidate.canonicalPath
        val filesBase = context.filesDir.canonicalPath + File.separator
        val cacheBase = context.cacheDir.canonicalPath + File.separator
        return candidatePath.startsWith(filesBase) || candidatePath.startsWith(cacheBase)
    }

    private fun isPublicRemoteUrl(url: URL): Boolean {
        val protocol = url.protocol.lowercase(Locale.ROOT)
        if (protocol != "http" && protocol != "https") return false
        val host = url.host.lowercase(Locale.ROOT).trim()
        if (host.isBlank() || host == "localhost" || host.endsWith(".local")) return false
        return try {
            val addresses = InetAddress.getAllByName(host)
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
}
