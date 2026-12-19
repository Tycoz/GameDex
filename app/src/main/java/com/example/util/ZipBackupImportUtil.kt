package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.model.GameItem
import com.example.data.model.HardwareCategory
import com.example.data.model.HardwareItem
import com.example.data.storage.GameCoverStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.text.Normalizer
import java.util.Locale
import java.util.zip.ZipInputStream

enum class ZipRestoreDuplicateMode(val label: String, val subtitle: String) {
    MERGE_MISSING_COVERS(
        label = "Nouveaux jeux + restaurer jaquettes manquantes",
        subtitle = "Évite les doublons et répare uniquement les jaquettes absentes ou brisées sur vos jeux existants."
    ),
    IMPORT_ALL_AS_NEW(
        label = "Tout importer comme nouveaux jeux",
        subtitle = "Ajoute tous les jeux de l'archive comme de nouvelles fiches avec leurs jaquettes."
    )
}

class ZipSlipSecurityException(message: String) : SecurityException(message)

data class ZipBackupInspection(
    val fileName: String,
    val games: List<GameItem>,
    val gameCoverPaths: List<String>,
    val availableCoverEntries: Set<String>,
    val hardwareItems: List<HardwareItem> = emptyList(),
    val hardwarePhotoPaths: List<String> = emptyList(),
    val availableHardwareEntries: Set<String> = emptySet(),
    val matchedExistingCount: Int = 0,
    val missingCoverMatchesCount: Int = 0,
    val errorMessage: String? = null
) {
    val isValid: Boolean
        get() = errorMessage == null && (games.isNotEmpty() || hardwareItems.isNotEmpty())

    val detectedCoverCount: Int
        get() = availableCoverEntries.size + availableHardwareEntries.size
}

data class ZipRestoreSummary(
    val importedGames: Int,
    val restoredCovers: Int,
    val updatedExistingGames: Int,
    val importedHardware: Int = 0,
    val restoredHardwarePhotos: Int = 0
)

data class PreparedZipRestore(
    val newGamesToCreate: List<GameItem>,
    val existingGamesToUpdate: List<GameItem>,
    val newHardwareToCreate: List<HardwareItem> = emptyList(),
    val restoredCoversCount: Int,
    val restoredHardwarePhotosCount: Int = 0
)

/**
 * Native ZIP Backup Importer using `java.util.zip.ZipInputStream` on `Dispatchers.IO`.
 * Enforces strict Zip Slip protection, bounded extraction limits, duplicate detection (title + platform),
 * and direct extraction of cover images into private internal storage via `GameCoverStorage`.
 */
object ZipBackupImportUtil {

    private const val TAG = "ZipBackupImportUtil"
    private const val MAX_ENTRIES = 5000
    private const val MAX_CSV_BYTES = 10 * 1024 * 1024
    private const val MAX_IMAGE_BYTES = 15 * 1024 * 1024
    private const val MAX_TOTAL_BYTES = 250L * 1024L * 1024L
    private const val BUFFER_SIZE = 8 * 1024

    private val COMBINING_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val WINDOWS_DRIVE_REGEX = Regex("^[A-Za-z]:.*")

    /**
     * Validates a ZIP entry name against Zip Slip / path traversal attacks.
     * Rejects absolute paths, Windows drive paths, NUL bytes, and any `.` or `..` path segment.
     * Returns the clean normalized slash-separated relative path, or throws [ZipSlipSecurityException].
     */
    fun validateAndNormalizeZipEntryPath(rawEntryName: String): String {
        if (rawEntryName.isBlank() || rawEntryName.contains('\u0000')) {
            throw ZipSlipSecurityException("Nom d'entrée ZIP invalide.")
        }
        val unified = rawEntryName.replace('\\', '/')
        if (unified.startsWith("/") || WINDOWS_DRIVE_REGEX.matches(unified)) {
            throw ZipSlipSecurityException("Chemin absolu interdit dans l'archive ZIP : $rawEntryName")
        }
        val withoutTrailingSlash = unified.trimEnd('/')
        if (withoutTrailingSlash.isBlank()) {
            throw ZipSlipSecurityException("Entrée ZIP vide détectée.")
        }
        val segments = withoutTrailingSlash.split('/')
        for (segment in segments) {
            if (segment.isEmpty() || segment == "." || segment == "..") {
                throw ZipSlipSecurityException("Tentative de traversée de répertoire détectée (Zip Slip) : $rawEntryName")
            }
        }
        return segments.joinToString("/")
    }

    /**
     * Normalized duplicate-matching key based on title and platform (accent- and case-insensitive).
     */
    fun buildDuplicateKey(title: String, platform: String): String {
        return "${normalizeKeyPart(title)}|${normalizeKeyPart(platform)}"
    }

    /**
     * Inspects a ZIP backup stream (pure JVM-testable) to read `collection.csv` (and optional `hardware.csv`),
     * validate every entry against Zip Slip, list available images, and compute duplicate/missing-cover counts.
     */
    fun inspectBackupStream(
        inputStream: InputStream,
        fileName: String = "backup.zip",
        existingGames: List<GameItem> = emptyList(),
        isExistingCoverValid: (String) -> Boolean = { it.isNotBlank() }
    ): ZipBackupInspection {
        var collectionCsvText: String? = null
        var hardwareCsvText: String? = null
        val availableCovers = linkedSetOf<String>()
        val availableHardwarePhotos = linkedSetOf<String>()
        var entryCount = 0

        try {
            ZipInputStream(inputStream).use { zipIn ->
                while (true) {
                    val entry = zipIn.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ENTRIES) {
                        return ZipBackupInspection(
                            fileName = fileName,
                            games = emptyList(),
                            gameCoverPaths = emptyList(),
                            availableCoverEntries = emptySet(),
                            errorMessage = "Archive ZIP trop volumineuse (trop d'entrées)."
                        )
                    }
                    if (entry.isDirectory) {
                        // Still validate directory name for Zip Slip
                        validateAndNormalizeZipEntryPath(entry.name)
                        zipIn.closeEntry()
                        continue
                    }

                    val safePath = validateAndNormalizeZipEntryPath(entry.name)
                    when {
                        safePath.equals(ZipBackupExportUtil.COLLECTION_CSV_ENTRY, ignoreCase = true) -> {
                            val bytes = readBoundedBytes(zipIn, MAX_CSV_BYTES)
                            collectionCsvText = bytes.toString(Charsets.UTF_8)
                        }
                        safePath.equals(ZipBackupExportUtil.HARDWARE_CSV_ENTRY, ignoreCase = true) -> {
                            val bytes = readBoundedBytes(zipIn, MAX_CSV_BYTES)
                            hardwareCsvText = bytes.toString(Charsets.UTF_8)
                        }
                        safePath.startsWith(ZipBackupExportUtil.COVERS_DIR_PREFIX, ignoreCase = true) -> {
                            availableCovers.add(safePath)
                        }
                        safePath.startsWith(ZipBackupExportUtil.HARDWARE_DIR_PREFIX, ignoreCase = true) -> {
                            availableHardwarePhotos.add(safePath)
                        }
                    }
                    zipIn.closeEntry()
                }
            }
        } catch (sec: ZipSlipSecurityException) {
            return ZipBackupInspection(
                fileName = fileName,
                games = emptyList(),
                gameCoverPaths = emptyList(),
                availableCoverEntries = emptySet(),
                errorMessage = "Archive rejetée par sécurité : ${sec.message}"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to inspect ZIP archive", e)
            return ZipBackupInspection(
                fileName = fileName,
                games = emptyList(),
                gameCoverPaths = emptyList(),
                availableCoverEntries = emptySet(),
                errorMessage = "Impossible de lire l'archive ZIP : ${e.localizedMessage ?: "format invalide"}"
            )
        }

        if (collectionCsvText.isNullOrBlank() && hardwareCsvText.isNullOrBlank()) {
            return ZipBackupInspection(
                fileName = fileName,
                games = emptyList(),
                gameCoverPaths = emptyList(),
                availableCoverEntries = availableCovers,
                errorMessage = "Fichier collection.csv introuvable dans cette archive ZIP."
            )
        }

        val parsedGames = if (!collectionCsvText.isNullOrBlank()) {
            CsvImportUtil.parseCsvString(collectionCsvText!!, ZipBackupExportUtil.COLLECTION_CSV_ENTRY)
        } else {
            CsvParseResult(emptyList(), 0, 0, ',', ZipBackupExportUtil.COLLECTION_CSV_ENTRY)
        }

        val (parsedHardware, parsedHardwarePhotos) = if (!hardwareCsvText.isNullOrBlank()) {
            parseHardwareCsv(hardwareCsvText!!)
        } else {
            emptyList<HardwareItem>() to emptyList()
        }

        val existingByKey = existingGames.associateBy { buildDuplicateKey(it.title, it.platform) }
        val normalizedAvailableCovers = availableCovers.associateBy { it.lowercase(Locale.ROOT) }
        var matchedExisting = 0
        var missingCoverMatches = 0

        parsedGames.games.forEachIndexed { index, game ->
            val key = buildDuplicateKey(game.title, game.platform)
            val existing = existingByKey[key]
            if (existing != null) {
                matchedExisting++
                val archivePath = parsedGames.archiveCoverPaths.getOrNull(index).orEmpty()
                val hasArchiveCover = archivePath.isNotBlank() &&
                    normalizedAvailableCovers.containsKey(archivePath.replace('\\', '/').lowercase(Locale.ROOT))
                if (hasArchiveCover && !isExistingCoverValid(existing.coverUrl)) {
                    missingCoverMatches++
                }
            }
        }

        return ZipBackupInspection(
            fileName = fileName,
            games = parsedGames.games,
            gameCoverPaths = parsedGames.archiveCoverPaths,
            availableCoverEntries = availableCovers,
            hardwareItems = parsedHardware,
            hardwarePhotoPaths = parsedHardwarePhotos,
            availableHardwareEntries = availableHardwarePhotos,
            matchedExistingCount = matchedExisting,
            missingCoverMatchesCount = missingCoverMatches,
            errorMessage = if (parsedGames.games.isEmpty() && parsedHardware.isEmpty()) {
                parsedGames.errorMessages.firstOrNull() ?: "Aucun jeu trouvé dans collection.csv."
            } else null
        )
    }

    /**
     * Pure JVM-testable restoration engine. Reads needed image entries from [inputStream] safely,
     * saves each needed image via [saveImageBytes], and builds the exact lists of new games,
     * existing games whose missing/broken covers were restored, and new hardware items.
     */
    fun restoreFromStream(
        inputStream: InputStream,
        inspection: ZipBackupInspection,
        existingGames: List<GameItem>,
        duplicateMode: ZipRestoreDuplicateMode,
        existingHardware: List<HardwareItem> = emptyList(),
        isExistingCoverValid: (String) -> Boolean = { it.isNotBlank() },
        saveImageBytes: (bytes: ByteArray, title: String, extension: String) -> String,
        onProgress: (current: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): PreparedZipRestore {
        val existingByKey = existingGames.associateBy { buildDuplicateKey(it.title, it.platform) }
        val existingHwKeys = existingHardware.map {
            "${normalizeKeyPart(it.name)}|${normalizeKeyPart(it.platform)}|${normalizeKeyPart(it.serialNumber)}"
        }.toSet()

        // Determine which archive entries are actually needed so we never extract unused files
        val neededCoverEntries = mutableMapOf<String, MutableList<Pair<Int, String>>>() // lowerPath -> list of (gameIdx, title)
        val gameActions = mutableListOf<GameRestoreAction>()

        inspection.games.forEachIndexed { idx, importedGame ->
            val rawCoverPath = inspection.gameCoverPaths.getOrNull(idx).orEmpty().trim()
            val safeCoverPath = if (rawCoverPath.isNotBlank()) {
                runCatching { validateAndNormalizeZipEntryPath(rawCoverPath) }.getOrNull()
            } else null

            val existing = existingByKey[buildDuplicateKey(importedGame.title, importedGame.platform)]
            when {
                duplicateMode == ZipRestoreDuplicateMode.MERGE_MISSING_COVERS && existing != null -> {
                    val needsCoverRepair = !isExistingCoverValid(existing.coverUrl)
                    if (needsCoverRepair && safeCoverPath != null) {
                        val lower = safeCoverPath.lowercase(Locale.ROOT)
                        neededCoverEntries.getOrPut(lower) { mutableListOf() }.add(idx to existing.title)
                        gameActions.add(GameRestoreAction.UpdateExistingCover(existing, lower))
                    } else if (needsCoverRepair && importedGame.coverUrl.startsWith("http", ignoreCase = true)) {
                        gameActions.add(GameRestoreAction.UpdateExistingCoverDirectUrl(existing, importedGame.coverUrl))
                    }
                }
                else -> {
                    val lower = safeCoverPath?.lowercase(Locale.ROOT)
                    if (lower != null) {
                        neededCoverEntries.getOrPut(lower) { mutableListOf() }.add(idx to importedGame.title)
                    }
                    gameActions.add(GameRestoreAction.CreateNew(importedGame, lower))
                }
            }
        }

        // Hardware items (avoid obvious duplicates in MERGE mode)
        val hwActions = mutableListOf<Pair<HardwareItem, String?>>()
        val neededHwEntries = mutableMapOf<String, String>() // lowerPath -> name
        inspection.hardwareItems.forEachIndexed { idx, hw ->
            val hwKey = "${normalizeKeyPart(hw.name)}|${normalizeKeyPart(hw.platform)}|${normalizeKeyPart(hw.serialNumber)}"
            if (duplicateMode == ZipRestoreDuplicateMode.MERGE_MISSING_COVERS && existingHwKeys.contains(hwKey)) {
                return@forEachIndexed
            }
            val rawPhoto = inspection.hardwarePhotoPaths.getOrNull(idx).orEmpty().trim()
            val safePhoto = if (rawPhoto.isNotBlank()) {
                runCatching { validateAndNormalizeZipEntryPath(rawPhoto) }.getOrNull()
            } else null
            val lower = safePhoto?.lowercase(Locale.ROOT)
            if (lower != null) {
                neededHwEntries[lower] = hw.name
            }
            hwActions.add(hw to lower)
        }

        val totalImageExtractions = (neededCoverEntries.size + neededHwEntries.size).coerceAtLeast(1)
        var extractedSoFar = 0
        var totalBytesRead = 0L

        // Map of lowerArchivePath -> saved local file:// URI
        val savedCoverUriByPath = mutableMapOf<String, String>()
        val savedHwUriByPath = mutableMapOf<String, String>()

        if (neededCoverEntries.isNotEmpty() || neededHwEntries.isNotEmpty()) {
            ZipInputStream(inputStream).use { zipIn ->
                var entryCount = 0
                while (true) {
                    val entry = zipIn.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ENTRIES) break
                    if (entry.isDirectory) {
                        validateAndNormalizeZipEntryPath(entry.name)
                        zipIn.closeEntry()
                        continue
                    }

                    val safePath = validateAndNormalizeZipEntryPath(entry.name)
                    val lower = safePath.lowercase(Locale.ROOT)

                    val coverConsumers = neededCoverEntries[lower]
                    val hwConsumerName = neededHwEntries[lower]

                    if (coverConsumers != null || hwConsumerName != null) {
                        val bytes = readBoundedBytes(zipIn, MAX_IMAGE_BYTES)
                        totalBytesRead += bytes.size
                        if (totalBytesRead > MAX_TOTAL_BYTES) {
                            throw IllegalStateException("Taille maximale d'extraction dépassée.")
                        }
                        if (bytes.isNotEmpty()) {
                            val ext = safePath.substringAfterLast('.', "jpg")
                            if (coverConsumers != null) {
                                val labelTitle = coverConsumers.firstOrNull()?.second.orEmpty()
                                val savedUri = saveImageBytes(bytes, labelTitle, ext)
                                if (savedUri.isNotBlank()) {
                                    savedCoverUriByPath[lower] = savedUri
                                }
                                extractedSoFar++
                                onProgress(extractedSoFar, totalImageExtractions, labelTitle.ifBlank { "Jaquette" })
                            }
                            if (hwConsumerName != null) {
                                val savedUri = saveImageBytes(bytes, "hw_$hwConsumerName", ext)
                                if (savedUri.isNotBlank()) {
                                    savedHwUriByPath[lower] = savedUri
                                }
                                extractedSoFar++
                                onProgress(extractedSoFar, totalImageExtractions, hwConsumerName.ifBlank { "Matériel" })
                            }
                        }
                    }
                    zipIn.closeEntry()
                }
            }
        }

        val newGames = mutableListOf<GameItem>()
        val updatedExistingGames = mutableListOf<GameItem>()
        var restoredCoversCount = 0

        for (action in gameActions) {
            when (action) {
                is GameRestoreAction.CreateNew -> {
                    val restoredLocalUri = action.archiveCoverLowerPath?.let { savedCoverUriByPath[it] }
                    val finalCoverUrl = when {
                        !restoredLocalUri.isNullOrBlank() -> {
                            restoredCoversCount++
                            restoredLocalUri
                        }
                        action.game.coverUrl.startsWith("http", ignoreCase = true) -> action.game.coverUrl
                        else -> "" // Avoid importing dangling file:// paths from another device
                    }
                    newGames.add(action.game.copy(id = "", coverUrl = finalCoverUrl))
                }
                is GameRestoreAction.UpdateExistingCover -> {
                    val restoredLocalUri = savedCoverUriByPath[action.archiveCoverLowerPath]
                    if (!restoredLocalUri.isNullOrBlank()) {
                        restoredCoversCount++
                        updatedExistingGames.add(action.existingGame.copy(coverUrl = restoredLocalUri))
                    }
                }
                is GameRestoreAction.UpdateExistingCoverDirectUrl -> {
                    restoredCoversCount++
                    updatedExistingGames.add(action.existingGame.copy(coverUrl = action.remoteCoverUrl))
                }
            }
        }

        val newHardware = mutableListOf<HardwareItem>()
        var restoredHardwarePhotos = 0
        for ((hw, lowerPhotoPath) in hwActions) {
            val restoredLocalUri = lowerPhotoPath?.let { savedHwUriByPath[it] }
            val finalPhotoUri = when {
                !restoredLocalUri.isNullOrBlank() -> {
                    restoredHardwarePhotos++
                    restoredLocalUri
                }
                hw.photoUri.startsWith("http", ignoreCase = true) -> hw.photoUri
                else -> ""
            }
            newHardware.add(hw.copy(id = "", photoUri = finalPhotoUri))
        }

        return PreparedZipRestore(
            newGamesToCreate = newGames,
            existingGamesToUpdate = updatedExistingGames,
            newHardwareToCreate = newHardware,
            restoredCoversCount = restoredCoversCount,
            restoredHardwarePhotosCount = restoredHardwarePhotos
        )
    }

    /**
     * Inspects a user-picked ZIP backup Uri on Dispatchers.IO.
     */
    suspend fun inspectBackupUri(
        context: Context,
        uri: Uri,
        existingGames: List<GameItem>
    ): ZipBackupInspection = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val fileName = resolveDisplayName(appContext, uri) ?: "backup.zip"
        try {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                inspectBackupStream(
                    inputStream = stream,
                    fileName = fileName,
                    existingGames = existingGames,
                    isExistingCoverValid = { coverUrl ->
                        GameCoverStorage.isCoverAccessible(appContext, coverUrl)
                    }
                )
            } ?: ZipBackupInspection(
                fileName = fileName,
                games = emptyList(),
                gameCoverPaths = emptyList(),
                availableCoverEntries = emptySet(),
                errorMessage = "Impossible d'ouvrir le fichier ZIP sélectionné."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to inspect ZIP URI", e)
            ZipBackupInspection(
                fileName = fileName,
                games = emptyList(),
                gameCoverPaths = emptyList(),
                availableCoverEntries = emptySet(),
                errorMessage = "Erreur de lecture ZIP : ${e.localizedMessage}"
            )
        }
    }

    /**
     * Extracts required covers directly into `GameCoverStorage` on Dispatchers.IO and returns
     * the ready-to-persist games & hardware updates.
     */
    suspend fun prepareRestoreFromUri(
        context: Context,
        uri: Uri,
        inspection: ZipBackupInspection,
        existingGames: List<GameItem>,
        duplicateMode: ZipRestoreDuplicateMode,
        existingHardware: List<HardwareItem> = emptyList(),
        onProgress: (current: Int, total: Int, label: String) -> Unit = { _, _, _ -> }
    ): Result<PreparedZipRestore> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        try {
            val prepared = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                restoreFromStream(
                    inputStream = stream,
                    inspection = inspection,
                    existingGames = existingGames,
                    duplicateMode = duplicateMode,
                    existingHardware = existingHardware,
                    isExistingCoverValid = { coverUrl ->
                        GameCoverStorage.isCoverAccessible(appContext, coverUrl)
                    },
                    saveImageBytes = { bytes, title, ext ->
                        GameCoverStorage.saveCoverBytes(appContext, bytes, title, ext)
                    },
                    onProgress = onProgress
                )
            } ?: return@withContext Result.failure(IllegalStateException("Impossible d'ouvrir l'archive ZIP."))
            Result.success(prepared)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to prepare ZIP restore from URI", e)
            Result.failure(e)
        }
    }

    private fun parseHardwareCsv(csvContent: String): Pair<List<HardwareItem>, List<String>> {
        val clean = csvContent.removePrefix("\uFEFF")
        val delimiter = CsvImportUtil.detectDelimiter(clean)
        val records = CsvImportUtil.parseCsvRecords(clean, delimiter)
        if (records.size < 2) return emptyList<HardwareItem>() to emptyList()

        val headerIndex = records[0].mapIndexed { idx, raw -> normalizeKeyPart(raw) to idx }.toMap()
        val items = mutableListOf<HardwareItem>()
        val photoPaths = mutableListOf<String>()

        fun col(row: List<String>, vararg keys: String): String {
            for (k in keys) {
                val idx = headerIndex[k]
                if (idx != null) {
                    val v = row.getOrNull(idx)?.trim().orEmpty()
                    if (v.isNotEmpty()) return v
                }
            }
            return ""
        }

        fun parseBool(raw: String): Boolean {
            val norm = normalizeKeyPart(raw)
            return norm == "oui" || norm == "true" || norm == "1" || norm == "yes"
        }

        fun parseDoubleOrNull(raw: String): Double? {
            if (raw.isBlank()) return null
            return raw.replace("€", "").replace(" ", "").replace(",", ".").trim().toDoubleOrNull()
        }

        for (i in 1 until records.size) {
            val row = records[i]
            val name = col(row, "nom", "name")
            if (name.isBlank()) continue
            val item = HardwareItem(
                name = name,
                category = HardwareCategory.fromString(col(row, "categorie", "category")).name,
                platform = col(row, "plateforme", "platform"),
                variant = col(row, "variante", "variant"),
                isLimitedEdition = parseBool(col(row, "edition limitee", "limited edition")),
                limitedEditionName = col(row, "nom edition limitee", "limited edition name"),
                hasBox = parseBool(col(row, "boite", "box")),
                hasManual = parseBool(col(row, "notice", "manual")),
                hasOriginalCables = parseBool(col(row, "cables d origine", "cables dorigine", "original cables")),
                condition = col(row, "etat", "condition").ifBlank { "Très bon" },
                serialNumber = col(row, "numero de serie", "serial number"),
                modifications = col(row, "modifications", "mods"),
                region = col(row, "region").ifBlank { "PAL" },
                purchasePrice = parseDoubleOrNull(col(row, "prix d achat (€)", "prix d achat", "purchase price")),
                estimatedValue = parseDoubleOrNull(col(row, "cote estimee (€)", "cote estimee", "estimated value")),
                purchaseDate = col(row, "date d achat", "purchase date"),
                provenance = col(row, "provenance"),
                storageLocation = col(row, "emplacement", "storage location"),
                photoUri = col(row, "url photo", "photo uri"),
                notes = col(row, "notes")
            ).sanitizedForFirestore()
            items.add(item)
            photoPaths.add(col(row, "fichier photo", "photo file"))
        }

        return items to photoPaths
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("Entrée ZIP trop volumineuse (limite de ${maxBytes / (1024 * 1024)} Mo dépassée).")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun normalizeKeyPart(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return COMBINING_MARKS_REGEX.replace(decomposed, "")
            .lowercase(Locale.ROOT)
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) return cursor.getString(idx)
                    }
                }
            }
        }
        return uri.lastPathSegment
    }

    private sealed interface GameRestoreAction {
        data class CreateNew(val game: GameItem, val archiveCoverLowerPath: String?) : GameRestoreAction
        data class UpdateExistingCover(val existingGame: GameItem, val archiveCoverLowerPath: String) : GameRestoreAction
        data class UpdateExistingCoverDirectUrl(val existingGame: GameItem, val remoteCoverUrl: String) : GameRestoreAction
    }
}
