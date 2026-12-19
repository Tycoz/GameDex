package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.example.data.model.GameItem
import com.example.data.model.HardwareItem
import com.example.util.pdf.PdfGamesTableRenderer
import com.example.util.pdf.PdfHardwareTableRenderer
import com.example.util.pdf.PdfPageSpec
import com.example.util.pdf.PdfPaints
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToLong

data class InsuranceDossierSummary(
    val scopeLabel: String,
    val generatedAtMillis: Long,
    val totalGames: Int,
    val totalInvested: Double,
    val totalEstimatedValue: Double,
    val netGain: Double,
    val games: List<GameItem>,
    val hardwareItems: List<HardwareItem> = emptyList(),
    val hardwareInvested: Double = 0.0,
    val hardwareEstimatedValue: Double = 0.0,
    val globalInvested: Double = totalInvested,
    val globalEstimatedValue: Double = totalEstimatedValue,
    val globalNetGain: Double = netGain
)

/**
 * Public facade for generating a clean, multi-page A4 PDF Insurance Valuation Dossier
 * using native Android `android.graphics.pdf.PdfDocument` (zero external libraries).
 * Delegates page layout and table rendering to `com.example.util.pdf.*`.
 */
object PdfInsuranceExportUtil {

    private const val TAG = "PdfInsuranceExportUtil"

    const val PAGE_WIDTH = PdfPageSpec.PAGE_WIDTH
    const val PAGE_HEIGHT = PdfPageSpec.PAGE_HEIGHT

    val FIRST_PAGE_ROW_CAPACITY: Int =
        ((PdfPageSpec.CONTENT_BOTTOM_LIMIT - (PdfPageSpec.FIRST_PAGE_TABLE_START_Y + PdfPageSpec.TABLE_HEADER_HEIGHT)) / PdfPageSpec.ROW_HEIGHT)
            .toInt().coerceAtLeast(1)

    val NEXT_PAGE_ROW_CAPACITY: Int =
        ((PdfPageSpec.CONTENT_BOTTOM_LIMIT - (PdfPageSpec.NEXT_PAGE_TABLE_START_Y + PdfPageSpec.TABLE_HEADER_HEIGHT)) / PdfPageSpec.ROW_HEIGHT)
            .toInt().coerceAtLeast(1)

    val HARDWARE_FIRST_PAGE_ROW_CAPACITY: Int =
        ((PdfPageSpec.CONTENT_BOTTOM_LIMIT - PdfPageSpec.HW_SUMMARY_BLOCK_HEIGHT - (PdfPageSpec.FIRST_PAGE_TABLE_START_Y + PdfPageSpec.TABLE_HEADER_HEIGHT)) / PdfPageSpec.HW_ROW_HEIGHT)
            .toInt().coerceAtLeast(1)

    val HARDWARE_NEXT_PAGE_ROW_CAPACITY: Int =
        ((PdfPageSpec.CONTENT_BOTTOM_LIMIT - PdfPageSpec.HW_SUMMARY_BLOCK_HEIGHT - (PdfPageSpec.NEXT_PAGE_TABLE_START_Y + PdfPageSpec.HW_SECTION_HEADER_OFFSET + PdfPageSpec.TABLE_HEADER_HEIGHT)) / PdfPageSpec.HW_ROW_HEIGHT)
            .toInt().coerceAtLeast(1)

    /**
     * Pure, JVM-testable preparation of actively owned games, optional hardware inventory,
     * and financial summary for the PDF insurance dossier.
     * Strictly excludes Wishlist and Sold games and optionally filters by platform.
     */
    fun prepareInsuranceDossier(
        allGames: List<GameItem>,
        selectedPlatform: String = "Toutes",
        generatedAtMillis: Long = System.currentTimeMillis(),
        hardwareItems: List<HardwareItem> = emptyList(),
        includeHardware: Boolean = false
    ): InsuranceDossierSummary {
        val cleanPlatform = selectedPlatform.trim()
        val hasPlatformFilter = cleanPlatform.isNotEmpty() && !cleanPlatform.equals("Toutes", ignoreCase = true)

        val ownedGames = allGames
            .filter { game ->
                game.isActiveCollectionGame && (!hasPlatformFilter || game.platform.equals(cleanPlatform, ignoreCase = true))
            }
            .sortedWith(
                compareBy<GameItem, String>(String.CASE_INSENSITIVE_ORDER) { it.platform }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )

        val includedHardware = if (includeHardware) {
            hardwareItems
                .filter { hw ->
                    !hasPlatformFilter || hw.platform.equals(cleanPlatform, ignoreCase = true)
                }
                .sortedWith(
                    compareBy<HardwareItem> { it.resolvedCategory.ordinal }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.platform.ifBlank { "zzz" } }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                )
        } else {
            emptyList()
        }

        val totalInvested = round2(ownedGames.sumOf { sanitizeAmount(it.purchasePrice) })
        val totalEstimated = round2(ownedGames.sumOf { sanitizeAmount(it.estimatedValue) })
        val netGain = round2(totalEstimated - totalInvested)

        val hardwareInvested = round2(includedHardware.sumOf { sanitizeAmount(it.purchasePrice ?: 0.0) })
        val hardwareEstimated = round2(includedHardware.sumOf { sanitizeAmount(it.estimatedValue ?: 0.0) })
        val globalInvested = round2(totalInvested + hardwareInvested)
        val globalEstimated = round2(totalEstimated + hardwareEstimated)
        val globalNetGain = round2(globalEstimated - globalInvested)

        val scopeLabel = if (hasPlatformFilter) "Console : $cleanPlatform" else "Toutes consoles"

        return InsuranceDossierSummary(
            scopeLabel = scopeLabel,
            generatedAtMillis = generatedAtMillis,
            totalGames = ownedGames.size,
            totalInvested = totalInvested,
            totalEstimatedValue = totalEstimated,
            netGain = netGain,
            games = ownedGames,
            hardwareItems = includedHardware,
            hardwareInvested = hardwareInvested,
            hardwareEstimatedValue = hardwareEstimated,
            globalInvested = globalInvested,
            globalEstimatedValue = globalEstimated,
            globalNetGain = globalNetGain
        )
    }

    /**
     * Computes exact page count so "Page X / Y" can be rendered consistently on every page.
     */
    fun calculateTotalPages(
        gameCount: Int,
        firstPageCapacity: Int = FIRST_PAGE_ROW_CAPACITY,
        nextPageCapacity: Int = NEXT_PAGE_ROW_CAPACITY
    ): Int {
        if (gameCount <= firstPageCapacity) return 1
        val remaining = gameCount - firstPageCapacity
        return 1 + ceil(remaining.toDouble() / nextPageCapacity.coerceAtLeast(1)).toInt()
    }

    fun calculateHardwarePages(
        hardwareCount: Int,
        startsOnFirstDocumentPage: Boolean = false
    ): Int {
        if (hardwareCount <= 0) return 0
        val firstCap = if (startsOnFirstDocumentPage) HARDWARE_FIRST_PAGE_ROW_CAPACITY else HARDWARE_NEXT_PAGE_ROW_CAPACITY
        if (hardwareCount <= firstCap) return 1
        val remaining = hardwareCount - firstCap
        return 1 + ceil(remaining.toDouble() / HARDWARE_NEXT_PAGE_ROW_CAPACITY.coerceAtLeast(1)).toInt()
    }

    /**
     * Generates the default SAF filename: `GameDex_Dossier_Assurance_YYYY-MM-DD.pdf`.
     */
    fun generateDefaultFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val dateSuffix = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
        return "GameDex_Dossier_Assurance_$dateSuffix.pdf"
    }

    /**
     * Generates the A4 PDF insurance dossier and writes it directly to a user-selected SAF Uri on Dispatchers.IO.
     */
    suspend fun writePdfToUri(
        context: Context,
        uri: Uri,
        allGames: List<GameItem>,
        selectedPlatform: String = "Toutes",
        hardwareItems: List<HardwareItem> = emptyList(),
        includeHardware: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val summary = prepareInsuranceDossier(
                allGames = allGames,
                selectedPlatform = selectedPlatform,
                hardwareItems = hardwareItems,
                includeHardware = includeHardware
            )
            if (summary.games.isEmpty() && summary.hardwareItems.isEmpty()) return@withContext false
            context.contentResolver.openOutputStream(uri)?.use { output ->
                renderDossierPdf(context.applicationContext, summary, output)
                true
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write PDF dossier to Uri", e)
            false
        }
    }

    /**
     * Generates a temporary PDF file in `cacheDir/exports/` and returns a shareable FileProvider Uri.
     */
    suspend fun createCachePdfFile(
        context: Context,
        allGames: List<GameItem>,
        selectedPlatform: String = "Toutes",
        hardwareItems: List<HardwareItem> = emptyList(),
        includeHardware: Boolean = false
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            val appContext = context.applicationContext
            val summary = prepareInsuranceDossier(
                allGames = allGames,
                selectedPlatform = selectedPlatform,
                hardwareItems = hardwareItems,
                includeHardware = includeHardware
            )
            if (summary.games.isEmpty() && summary.hardwareItems.isEmpty()) return@withContext null

            val exportDir = File(appContext.cacheDir, "exports")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }
            val file = File(exportDir, generateDefaultFileName(summary.generatedAtMillis))
            FileOutputStream(file).use { out ->
                renderDossierPdf(appContext, summary, out)
            }
            FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create cached PDF dossier", e)
            null
        }
    }

    /**
     * Opens the Android Share Sheet to share the generated PDF dossier.
     */
    fun sharePdfFile(context: Context, fileUri: Uri): Boolean {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, "GameDex — Dossier d'inventaire et de valorisation (Assurance)")
            putExtra(Intent.EXTRA_TEXT, "Voici le dossier PDF d'inventaire et de valorisation de ma collection de jeux vidéo généré par GameDex.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Partager le dossier d'assurance (PDF)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share PDF dossier", e)
            false
        }
    }

    private fun renderDossierPdf(
        context: Context,
        summary: InsuranceDossierSummary,
        outputStream: OutputStream
    ) {
        val document = PdfDocument()
        try {
            val gamePages = if (summary.games.isEmpty()) 0 else calculateTotalPages(summary.games.size)
            val hardwarePages = calculateHardwarePages(
                hardwareCount = summary.hardwareItems.size,
                startsOnFirstDocumentPage = gamePages == 0
            )
            val totalPages = (gamePages + hardwarePages).coerceAtLeast(1)
            val paints = PdfPaints()

            var nextPageNumber = 1
            if (gamePages > 0) {
                nextPageNumber = PdfGamesTableRenderer.renderGamePages(
                    context = context,
                    document = document,
                    summary = summary,
                    gamePages = gamePages,
                    startPageNumber = nextPageNumber,
                    totalPages = totalPages,
                    paints = paints
                )
            }

            if (hardwarePages > 0) {
                PdfHardwareTableRenderer.renderHardwarePages(
                    document = document,
                    summary = summary,
                    hardwarePages = hardwarePages,
                    startPageNumber = nextPageNumber,
                    totalPages = totalPages,
                    paints = paints
                )
            }

            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    private fun sanitizeAmount(value: Double): Double {
        return if (value.isFinite() && value > 0.0) value else 0.0
    }

    private fun round2(value: Double): Double {
        return (value * 100.0).roundToLong() / 100.0
    }
}
