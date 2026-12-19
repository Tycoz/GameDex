package com.example.util.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.RectF
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import android.util.Log
import androidx.core.net.toUri
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.util.InsuranceDossierSummary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Shared A4 page header/footer drawing, text formatting, and memory-safe cover thumbnail
 * decoding (always downsampled and recycled immediately after drawing).
 */
internal object PdfPageLayoutHelper {

    private const val TAG = "PdfPageLayoutHelper"

    fun drawFirstPageHeader(
        canvas: Canvas,
        summary: InsuranceDossierSummary,
        paints: PdfPaints,
        sectionHeading: String
    ) {
        val rightEdge = PdfPageSpec.PAGE_WIDTH - PdfPageSpec.MARGIN_HORIZONTAL

        canvas.drawRect(
            PdfPageSpec.MARGIN_HORIZONTAL,
            PdfPageSpec.MARGIN_TOP,
            rightEdge,
            PdfPageSpec.MARGIN_TOP + 4f,
            paints.brandAccent
        )

        canvas.drawText(
            "GameDex — Dossier d'inventaire et de valorisation (Assurance)",
            PdfPageSpec.MARGIN_HORIZONTAL,
            PdfPageSpec.MARGIN_TOP + 24f,
            paints.docTitle
        )

        val formattedDate = SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE)
            .format(Date(summary.generatedAtMillis))
        canvas.drawText(
            "Généré le $formattedDate  •  Périmètre : ${summary.scopeLabel}",
            PdfPageSpec.MARGIN_HORIZONTAL,
            PdfPageSpec.MARGIN_TOP + 40f,
            paints.docSubtitle
        )

        val cardTop = PdfPageSpec.MARGIN_TOP + 54f
        val cardBottom = cardTop + 82f
        val cardRect = RectF(PdfPageSpec.MARGIN_HORIZONTAL, cardTop, rightEdge, cardBottom)
        canvas.drawRoundRect(cardRect, 8f, 8f, paints.summaryCardBg)
        canvas.drawRoundRect(cardRect, 8f, 8f, paints.summaryCardBorder)

        val cardWidth = rightEdge - PdfPageSpec.MARGIN_HORIZONTAL
        val colW = cardWidth / 4f

        val hasHardware = summary.hardwareItems.isNotEmpty()
        val itemsLabel = if (hasHardware) "BIENS INVENTORIÉS" else "JEUX INVENTORIÉS"
        val itemsValue = if (hasHardware) {
            "${summary.totalGames} j. + ${summary.hardwareItems.size} mat."
        } else {
            "${summary.totalGames}"
        }
        val displayedInvested = if (hasHardware) summary.globalInvested else summary.totalInvested
        val displayedEstimated = if (hasHardware) summary.globalEstimatedValue else summary.totalEstimatedValue
        val displayedGain = if (hasHardware) summary.globalNetGain else summary.netGain

        val kpiItems = listOf(
            Triple(itemsLabel, itemsValue, paints.kpiPrimary),
            Triple("TOTAL INVESTI", formatEuro(displayedInvested), paints.kpiNeutral),
            Triple("VALEUR ESTIMÉE", formatEuro(displayedEstimated), paints.kpiEmerald),
            Triple(
                "PLUS-VALUE ESTIMÉE",
                formatSignedEuro(displayedGain),
                if (displayedGain >= 0.0) paints.kpiEmerald else paints.kpiNegative
            )
        )

        kpiItems.forEachIndexed { idx, (label, value, valuePaint) ->
            val colLeft = PdfPageSpec.MARGIN_HORIZONTAL + idx * colW
            if (idx > 0) {
                canvas.drawLine(colLeft, cardTop + 14f, colLeft, cardBottom - 14f, paints.borderLine)
            }
            val textX = colLeft + 12f
            canvas.drawText(label, textX, cardTop + 28f, paints.kpiLabel)
            canvas.drawText(value, textX, cardTop + 56f, valuePaint)
        }

        canvas.drawText(
            sectionHeading,
            PdfPageSpec.MARGIN_HORIZONTAL,
            cardBottom + 20f,
            paints.sectionTitle
        )
    }

    fun drawContinuationHeader(
        canvas: Canvas,
        summary: InsuranceDossierSummary,
        paints: PdfPaints
    ) {
        val rightEdge = PdfPageSpec.PAGE_WIDTH - PdfPageSpec.MARGIN_HORIZONTAL
        canvas.drawText(
            "GameDex — Dossier d'assurance (${summary.scopeLabel})",
            PdfPageSpec.MARGIN_HORIZONTAL,
            PdfPageSpec.MARGIN_TOP + 10f,
            paints.continuationHeader
        )
        canvas.drawLine(
            PdfPageSpec.MARGIN_HORIZONTAL,
            PdfPageSpec.MARGIN_TOP + 18f,
            rightEdge,
            PdfPageSpec.MARGIN_TOP + 18f,
            paints.borderLine
        )
    }

    fun drawFooter(
        canvas: Canvas,
        pageNumber: Int,
        totalPages: Int,
        paints: PdfPaints
    ) {
        val rightEdge = PdfPageSpec.PAGE_WIDTH - PdfPageSpec.MARGIN_HORIZONTAL
        canvas.drawLine(
            PdfPageSpec.MARGIN_HORIZONTAL,
            PdfPageSpec.FOOTER_Y - 12f,
            rightEdge,
            PdfPageSpec.FOOTER_Y - 12f,
            paints.rowDivider
        )
        canvas.drawText(
            "Inventaire personnel — Valeurs estimatives à titre indicatif",
            PdfPageSpec.MARGIN_HORIZONTAL,
            PdfPageSpec.FOOTER_Y,
            paints.footerLeft
        )
        canvas.drawText(
            "Page $pageNumber / $totalPages — Généré par GameDex",
            rightEdge,
            PdfPageSpec.FOOTER_Y,
            paints.footerRight
        )
    }

    fun drawCoverThumbnail(
        context: Context,
        canvas: Canvas,
        coverUrl: String,
        destRect: RectF,
        paints: PdfPaints
    ) {
        val bitmap = if (coverUrl.isNotBlank()) {
            loadLightweightThumbnail(context, coverUrl)
        } else null

        if (bitmap != null) {
            try {
                val bmpRatio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
                val boxRatio = destRect.width() / destRect.height()
                val drawRect = if (bmpRatio > boxRatio) {
                    val h = destRect.width() / bmpRatio
                    val top = destRect.top + (destRect.height() - h) / 2f
                    RectF(destRect.left, top, destRect.right, top + h)
                } else {
                    val w = destRect.height() * bmpRatio
                    val left = destRect.left + (destRect.width() - w) / 2f
                    RectF(left, destRect.top, left + w, destRect.bottom)
                }
                canvas.drawBitmap(bitmap, null, drawRect, paints.bitmapPaint)
                canvas.drawRect(drawRect, paints.thumbBorder)
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        } else {
            canvas.drawRoundRect(destRect, 3f, 3f, paints.placeholderBg)
            canvas.drawRoundRect(destRect, 3f, 3f, paints.thumbBorder)
            canvas.drawText(
                "—",
                destRect.centerX(),
                destRect.centerY() + 3f,
                paints.placeholderText
            )
        }
    }

    fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String {
        return TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    fun formatEuro(value: Double): String {
        return String.format(Locale.FRANCE, "%.2f €", value)
    }

    fun formatSignedEuro(value: Double): String {
        val prefix = if (value >= 0.0) "+" else ""
        return String.format(Locale.FRANCE, "%s%.2f €", prefix, value)
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun loadLightweightThumbnail(context: Context, coverUrl: String): Bitmap? {
        return try {
            val decoded: Bitmap? = when {
                coverUrl.startsWith("file://") -> {
                    val file = File(coverUrl.removePrefix("file://")).canonicalFile
                    if (isInsideAppStorage(context, file) && file.isFile) {
                        decodeSampledFile(file.path)
                    } else null
                }
                coverUrl.startsWith("content://") -> {
                    decodeSampledContentUri(context, coverUrl.toUri())
                }
                coverUrl.startsWith("http://", ignoreCase = true) ||
                    coverUrl.startsWith("https://", ignoreCase = true) -> {
                    val diskCache = runCatching { Coil.imageLoader(context).diskCache }.getOrNull()
                    diskCache?.openSnapshot(coverUrl)?.use { snapshot ->
                        decodeSampledFile(snapshot.data.toFile().path)
                    }
                }
                else -> null
            }

            if (decoded == null) return null
            downscaleBitmapSafely(decoded)
        } catch (e: Exception) {
            Log.w(TAG, "Skipping cover thumbnail for $coverUrl: ${e.message}")
            null
        }
    }

    private fun decodeSampledFile(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                PdfPageSpec.THUMB_DECODE_MAX_W,
                PdfPageSpec.THUMB_DECODE_MAX_H
            )
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeFile(path, opts)
    }

    private fun decodeSampledContentUri(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                PdfPageSpec.THUMB_DECODE_MAX_W,
                PdfPageSpec.THUMB_DECODE_MAX_H
            )
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        }
    }

    private fun downscaleBitmapSafely(source: Bitmap): Bitmap {
        if (source.width <= PdfPageSpec.THUMB_DECODE_MAX_W && source.height <= PdfPageSpec.THUMB_DECODE_MAX_H) {
            return source
        }
        val scale = minOf(
            PdfPageSpec.THUMB_DECODE_MAX_W.toFloat() / source.width.toFloat(),
            PdfPageSpec.THUMB_DECODE_MAX_H.toFloat() / source.height.toFloat()
        )
        val targetW = (source.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        if (scaled !== source && !source.isRecycled) {
            source.recycle()
        }
        return scaled
    }

    private fun computeInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= reqWidth && height / (sample * 2) >= reqHeight) {
            sample *= 2
        }
        return max(1, sample)
    }

    private fun isInsideAppStorage(context: Context, candidate: File): Boolean {
        val candidatePath = candidate.canonicalPath
        val filesBase = context.filesDir.canonicalPath + File.separator
        val cacheBase = context.cacheDir.canonicalPath + File.separator
        return candidatePath.startsWith(filesBase) || candidatePath.startsWith(cacheBase)
    }
}
