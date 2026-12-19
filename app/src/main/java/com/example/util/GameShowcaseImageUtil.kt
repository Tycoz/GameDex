package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.data.model.EditionType
import com.example.data.model.GameItem
import com.example.data.network.NetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class ShowcaseOptions(
    val showEstimatedValue: Boolean = false,
    val showNewArrivalBanner: Boolean = false
)

/**
 * Generates a high-resolution 1080 x 1350 px (4:5 portrait) PNG "Showcase" card for a single game
 * using native Android Graphics (`Bitmap` + `Canvas`), with zero external dependencies.
 */
object GameShowcaseImageUtil {

    private const val TAG = "GameShowcaseImageUtil"
    const val IMAGE_WIDTH = 1080
    const val IMAGE_HEIGHT = 1350
    private const val EXPORT_SUBDIR = "exports"
    private const val SHOWCASE_FILE_PREFIX = "GameDex_Showcase_"
    private const val MAX_COVER_DOWNLOAD_BYTES = 8 * 1024 * 1024 // 8 MB safety cap
    private const val MAX_COVER_DECODE_DIM = 900

    /**
     * Renders the 1080x1350 showcase card into an ARGB_8888 [Bitmap] on [Dispatchers.IO].
     * Caller owns the returned Bitmap when displayed in UI.
     */
    suspend fun renderShowcaseBitmap(
        context: Context,
        game: GameItem,
        options: ShowcaseOptions = ShowcaseOptions()
    ): Bitmap = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val coverBitmap = if (game.coverUrl.isNotBlank()) {
            loadCoverBitmap(appContext, game.coverUrl)
        } else {
            null
        }
        try {
            renderShowcaseBitmapInternal(game, coverBitmap, options)
        } finally {
            if (coverBitmap != null && !coverBitmap.isRecycled) {
                coverBitmap.recycle()
            }
        }
    }

    /**
     * Generates a temporary PNG in `cacheDir/exports/`, cleans up previous showcase PNGs,
     * and returns a [FileProvider] content URI ready for sharing.
     */
    suspend fun createShareablePngUri(
        context: Context,
        game: GameItem,
        options: ShowcaseOptions = ShowcaseOptions()
    ): Uri? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        var bitmap: Bitmap? = null
        try {
            val exportDir = File(appContext.cacheDir, EXPORT_SUBDIR)
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }
            cleanupPreviousShowcaseFiles(exportDir)

            bitmap = renderShowcaseBitmap(appContext, game, options)
            val safeSlug = sanitizeFileSlug(game.title)
            val fileName = "${SHOWCASE_FILE_PREFIX}${safeSlug}_${System.currentTimeMillis()}.png"
            val outFile = File(exportDir, fileName)

            FileOutputStream(outFile).use { stream ->
                val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                if (!ok) return@withContext null
            }

            FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                outFile
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create showcase PNG file", e)
            null
        } finally {
            if (bitmap != null && !bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    /**
     * Launches the Android Share Sheet for the generated PNG URI.
     */
    fun shareShowcaseImage(
        context: Context,
        imageUri: Uri,
        gameTitle: String
    ): Boolean {
        val cleanTitle = gameTitle.trim().ifBlank { "Ma fiche jeu" }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_SUBJECT, "GameDex — $cleanTitle")
            putExtra(Intent.EXTRA_TEXT, "$cleanTitle — partagé depuis GameDex")
            clipData = ClipData.newRawUri("GameDex Showcase", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Partager la fiche « $cleanTitle »").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share showcase PNG", e)
            false
        }
    }

    internal fun cleanupPreviousShowcaseFiles(exportDir: File) {
        exportDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith(SHOWCASE_FILE_PREFIX) && file.name.endsWith(".png", ignoreCase = true)) {
                runCatching { file.delete() }
            }
        }
    }

    internal fun resolvePlatformAccentInt(platform: String): Int {
        val lower = platform.lowercase()
        return when {
            lower.contains("nintendo") || lower.contains("nes") || lower.contains("snes") ||
                lower.contains("switch") || lower.contains("famicom") -> 0xFFE52521.toInt()
            lower.contains("playstation") || lower.contains("ps1") || lower.contains("ps2") ||
                lower.contains("ps3") || lower.contains("ps4") || lower.contains("ps5") ||
                lower.contains("psp") || lower.contains("vita") -> 0xFF0055D4.toInt()
            lower.contains("xbox") -> 0xFF107C10.toInt()
            lower.contains("sega") || lower.contains("mega drive") || lower.contains("dreamcast") ||
                lower.contains("saturn") || lower.contains("game gear") || lower.contains("master system") -> 0xFF0089CF.toInt()
            lower.contains("atari") || lower.contains("lynx") || lower.contains("jaguar") -> 0xFFE04030.toInt()
            lower.contains("neo-geo") || lower.contains("snk") -> 0xFFD97706.toInt()
            lower.contains("pc-engine") || lower.contains("nec") || lower.contains("turbografx") -> 0xFF0D9488.toInt()
            lower.contains("amiga") || lower.contains("commodore") -> 0xFF7C3AED.toInt()
            lower.contains("game boy") -> 0xFF8B5CF6.toInt()
            lower.contains("pc") -> 0xFFF97316.toInt()
            else -> 0xFF6366F1.toInt()
        }
    }

    private fun renderShowcaseBitmapInternal(
        game: GameItem,
        coverBitmap: Bitmap?,
        options: ShowcaseOptions
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(IMAGE_WIDTH, IMAGE_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val accentColor = resolvePlatformAccentInt(game.platform)

        // 1. Rich dark gradient background tinted subtly by platform accent
        val topTint = blendColors(0xFF0B0E18.toInt(), accentColor, 0.24f)
        val midTint = blendColors(0xFF101524.toInt(), accentColor, 0.12f)
        val bottomTint = 0xFF090C14.toInt()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f,
                IMAGE_WIDTH.toFloat(), IMAGE_HEIGHT.toFloat(),
                intArrayOf(topTint, midTint, bottomTint),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, IMAGE_WIDTH.toFloat(), IMAGE_HEIGHT.toFloat(), bgPaint)

        // Atmospheric radial glow behind cover art
        val glowCenterY = if (options.showNewArrivalBanner) 520f else 480f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                IMAGE_WIDTH / 2f,
                glowCenterY,
                560f,
                intArrayOf(
                    withAlpha(accentColor, 115),
                    withAlpha(accentColor, 38),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(IMAGE_WIDTH / 2f, glowCenterY, 560f, glowPaint)

        // Subtle gallery inner frame border
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = withAlpha(Color.WHITE, 26)
        }
        canvas.drawRoundRect(
            RectF(36f, 36f, IMAGE_WIDTH - 36f, IMAGE_HEIGHT - 36f),
            36f,
            36f,
            framePaint
        )

        // 2. Optional "NOUVEL ARRIVAGE" banner at top
        if (options.showNewArrivalBanner) {
            drawNewArrivalBanner(canvas)
        }

        // 3. Centered Cover Art with soft shadow & rounded corners
        val coverAreaTop = if (options.showNewArrivalBanner) 168f else 112f
        val coverMaxHeight = if (options.showNewArrivalBanner) 625f else 680f
        val coverMaxWidth = 540f
        val coverRect = computeCoverRect(
            coverBitmap = coverBitmap,
            centerX = IMAGE_WIDTH / 2f,
            areaTop = coverAreaTop,
            maxWidth = coverMaxWidth,
            maxHeight = coverMaxHeight
        )
        drawCoverWithShadow(canvas, coverBitmap, coverRect, accentColor, game.title)

        // 4. Metadata section below cover
        var cursorY = coverRect.bottom + 54f

        // Platform + Completeness/Edition + Year badges row
        cursorY = drawBadgesRow(canvas, game, accentColor, cursorY)

        // Game Title (up to 2 centered lines)
        cursorY += 26f
        val titleText = game.title.trim().ifBlank { "Jeu sans titre" }
        cursorY = drawCenteredTitle(canvas, titleText, cursorY)

        // Subtitle metadata (Publisher • Region • Format)
        val subtitleParts = buildList {
            if (game.publisher.isNotBlank()) add(game.publisher.trim())
            if (game.region.isNotBlank()) add(game.region.trim())
            if (game.format.isNotBlank()) add(game.format.trim())
        }
        if (subtitleParts.isNotEmpty()) {
            cursorY += 18f
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(0xFFE2E8F0.toInt(), 185)
                textSize = 27f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            val subLine = TextUtils.ellipsize(
                subtitleParts.joinToString("  •  "),
                subPaint,
                IMAGE_WIDTH - 140f,
                TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(subLine, IMAGE_WIDTH / 2f, cursorY + 26f, subPaint)
            cursorY += 42f
        }

        // Optional Estimated Valuation badge (off by default for privacy)
        if (options.showEstimatedValue && game.estimatedValue.isFinite() && game.estimatedValue > 0.0) {
            cursorY += 26f
            drawEstimatedValuePill(canvas, game.estimatedValue, cursorY)
        }

        // 5. Subtle GameDex footer watermark
        drawFooterWatermark(canvas, accentColor)

        return bitmap
    }

    private fun drawNewArrivalBanner(canvas: Canvas) {
        val label = "★  NOUVEL ARRIVAGE"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
        }
        val textW = textPaint.measureText(label)
        val pillW = textW + 64f
        val pillH = 56f
        val left = (IMAGE_WIDTH - pillW) / 2f
        val top = 76f
        val rect = RectF(left, top, left + pillW, top + pillH)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                0xFFFBBF24.toInt(), 0xFFF59E0B.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, bgPaint)

        val fm = textPaint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label, rect.centerX(), baseline, textPaint)
    }

    private fun computeCoverRect(
        coverBitmap: Bitmap?,
        centerX: Float,
        areaTop: Float,
        maxWidth: Float,
        maxHeight: Float
    ): RectF {
        val targetW: Float
        val targetH: Float
        if (coverBitmap != null && coverBitmap.width > 0 && coverBitmap.height > 0) {
            val ratio = coverBitmap.width.toFloat() / coverBitmap.height.toFloat()
            val maxRatio = maxWidth / maxHeight
            if (ratio > maxRatio) {
                targetW = maxWidth
                targetH = (maxWidth / ratio).coerceAtLeast(240f)
            } else {
                targetH = maxHeight
                targetW = (maxHeight * ratio).coerceAtLeast(240f)
            }
        } else {
            targetW = 460f
            targetH = 610f
        }
        val left = centerX - targetW / 2f
        val top = areaTop + (maxHeight - targetH) / 2f
        return RectF(left, top, left + targetW, top + targetH)
    }

    private fun drawCoverWithShadow(
        canvas: Canvas,
        coverBitmap: Bitmap?,
        rect: RectF,
        accentColor: Int,
        title: String
    ) {
        val cornerRadius = 28f

        // Layered soft shadow underneath
        for (layer in 4 downTo 1) {
            val spread = layer * 10f
            val shadowRect = RectF(
                rect.left - spread * 0.45f,
                rect.top + layer * 8f,
                rect.right + spread * 0.45f,
                rect.bottom + layer * 12f
            )
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(Color.BLACK, (32 - layer * 5).coerceAtLeast(8))
            }
            canvas.drawRoundRect(shadowRect, cornerRadius + spread * 0.3f, cornerRadius + spread * 0.3f, shadowPaint)
        }

        // Clipped cover artwork or dark glass placeholder
        val saveCount = canvas.save()
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)

        if (coverBitmap != null && !coverBitmap.isRecycled) {
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(coverBitmap, null, rect, bmpPaint)
        } else {
            val placeholderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    blendColors(0xFF1A2035.toInt(), accentColor, 0.32f),
                    0xFF0F1322.toInt(),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, placeholderBg)

            val monogram = title.trim().take(2).uppercase().ifBlank { "GD" }
            val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(Color.WHITE, 210)
                textSize = 112f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val fm = monoPaint.fontMetrics
            canvas.drawText(monogram, rect.centerX(), rect.centerY() - (fm.ascent + fm.descent) / 2f, monoPaint)
        }

        canvas.restoreToCount(saveCount)

        // Subtle crisp rim highlight around cover
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = withAlpha(Color.WHITE, 64)
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, rimPaint)
    }

    private data class BadgeSpec(
        val text: String,
        val bgColor: Int,
        val borderColor: Int,
        val textColor: Int
    )

    private fun drawBadgesRow(
        canvas: Canvas,
        game: GameItem,
        accentColor: Int,
        topY: Float
    ): Float {
        val badges = mutableListOf<BadgeSpec>()

        val platformLabel = game.platform.trim().ifBlank { "Collection" }
        badges += BadgeSpec(
            text = platformLabel,
            bgColor = withAlpha(accentColor, 62),
            borderColor = withAlpha(accentColor, 190),
            textColor = Color.WHITE
        )

        val compLabel = buildString {
            val base = game.completeness.trim().ifBlank { "CIB" }
            append(base)
            val edition = game.resolvedEditionType
            if (edition != EditionType.STANDARD) {
                append(" • ")
                append(edition.label)
            }
        }
        badges += BadgeSpec(
            text = compLabel,
            bgColor = withAlpha(0xFF10B981.toInt(), 45),
            borderColor = withAlpha(0xFF34D399.toInt(), 150),
            textColor = 0xFFA7F3D0.toInt()
        )

        if (game.releaseYear > 1950) {
            badges += BadgeSpec(
                text = game.releaseYear.toString(),
                bgColor = withAlpha(Color.WHITE, 22),
                borderColor = withAlpha(Color.WHITE, 75),
                textColor = 0xFFE2E8F0.toInt()
            )
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 25f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val pillH = 50f
        val horizontalPad = 24f
        val gap = 14f
        val maxRowW = IMAGE_WIDTH - 112f

        val measuredWidths = badges.map { (textPaint.measureText(it.text) + horizontalPad * 2f).coerceAtMost(maxRowW) }
        val totalW = measuredWidths.sum() + gap * (badges.size - 1).coerceAtLeast(0)

        // Draw centered single row (or wrap onto 2nd row if wide platform + edition names exceed maxRowW)
        if (totalW <= maxRowW) {
            var x = (IMAGE_WIDTH - totalW) / 2f
            badges.forEachIndexed { idx, spec ->
                val w = measuredWidths[idx]
                drawPill(canvas, RectF(x, topY, x + w, topY + pillH), spec, textPaint)
                x += w + gap
            }
            return topY + pillH
        } else {
            // Row 1: platform alone centered; Row 2: remaining badges centered
            val firstW = measuredWidths[0]
            val firstLeft = (IMAGE_WIDTH - firstW) / 2f
            drawPill(canvas, RectF(firstLeft, topY, firstLeft + firstW, topY + pillH), badges[0], textPaint)

            val restBadges = badges.drop(1)
            val restWidths = measuredWidths.drop(1)
            val restTotal = restWidths.sum() + gap * (restBadges.size - 1).coerceAtLeast(0)
            var x = (IMAGE_WIDTH - restTotal) / 2f
            val row2Y = topY + pillH + 12f
            restBadges.forEachIndexed { idx, spec ->
                val w = restWidths[idx]
                drawPill(canvas, RectF(x, row2Y, x + w, row2Y + pillH), spec, textPaint)
                x += w + gap
            }
            return row2Y + pillH
        }
    }

    private fun drawPill(canvas: Canvas, rect: RectF, spec: BadgeSpec, textPaint: Paint) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = spec.bgColor
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = spec.borderColor
        }
        val radius = rect.height() / 2f
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        canvas.drawRoundRect(rect, radius, radius, strokePaint)

        textPaint.color = spec.textColor
        val fm = textPaint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(spec.text, rect.centerX(), baseline, textPaint)
    }

    private fun drawCenteredTitle(canvas: Canvas, title: String, topY: Float): Float {
        val maxWidth = IMAGE_WIDTH - 140
        val fontSize = when {
            title.length <= 24 -> 54f
            title.length <= 42 -> 46f
            else -> 40f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = fontSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val layout = StaticLayout.Builder
            .obtain(title, 0, title.length, titlePaint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setLineSpacing(4f, 1.0f)
            .build()

        canvas.save()
        canvas.translate((IMAGE_WIDTH - maxWidth) / 2f, topY)
        layout.draw(canvas)
        canvas.restore()
        return topY + layout.height.toFloat()
    }

    private fun drawEstimatedValuePill(canvas: Canvas, estimatedValue: Double, topY: Float) {
        val text = "Cote estimée  •  ${CurrencyFormatUtil.formatEuro(estimatedValue)}"
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF6EE7B7.toInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val pillW = paint.measureText(text) + 64f
        val pillH = 56f
        val left = (IMAGE_WIDTH - pillW) / 2f
        val rect = RectF(left, topY, left + pillW, topY + pillH)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(0xFF10B981.toInt(), 42)
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = withAlpha(0xFF10B981.toInt(), 160)
        }
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, bg)
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, stroke)

        val fm = paint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, rect.centerX(), baseline, paint)
    }

    private fun drawFooterWatermark(canvas: Canvas, accentColor: Int) {
        val dividerY = IMAGE_HEIGHT - 104f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 1.5f
            color = withAlpha(Color.WHITE, 30)
        }
        canvas.drawLine(140f, dividerY, IMAGE_WIDTH - 140f, dividerY, dividerPaint)

        val brandText = "GameDex"
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(Color.WHITE, 190)
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
        }
        val textW = brandPaint.measureText(brandText)
        val centerY = IMAGE_HEIGHT - 64f
        val dotX = IMAGE_WIDTH / 2f - textW / 2f - 18f
        canvas.drawCircle(dotX, centerY - 8f, 6f, dotPaint)
        canvas.drawText(brandText, IMAGE_WIDTH / 2f + 8f, centerY, brandPaint)
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun loadCoverBitmap(context: Context, coverUrl: String): Bitmap? {
        return try {
            val trimmed = coverUrl.trim()
            when {
                trimmed.startsWith("file://") -> {
                    val file = File(trimmed.removePrefix("file://")).canonicalFile
                    if (isInsideAppStorage(context, file) && file.isFile) {
                        decodeSampledFile(file.path)
                    } else null
                }
                trimmed.startsWith("content://") -> {
                    decodeSampledContentUri(context, trimmed.toUri())
                }
                trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true) -> {
                    // Check Coil disk cache first for instant offline rendering
                    val cached = runCatching {
                        Coil.imageLoader(context).diskCache?.openSnapshot(trimmed)?.use { snapshot ->
                            decodeSampledFile(snapshot.data.toFile().path)
                        }
                    }.getOrNull()
                    cached ?: downloadSampledBitmap(trimmed)
                }
                else -> null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to decode cover for showcase: ${e.message}")
            null
        }
    }

    private fun downloadSampledBitmap(url: String): Bitmap? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "GameDex/1.0")
            .build()
        return NetworkClient.baseClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body ?: return null
            val contentLength = body.contentLength()
            if (contentLength > MAX_COVER_DOWNLOAD_BYTES) return null
            val bytes = body.byteStream().use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_COVER_DOWNLOAD_BYTES) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
            if (bytes.isEmpty()) return null
            decodeSampledBytes(bytes)
        }
    }

    private fun decodeSampledBytes(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_COVER_DECODE_DIM, MAX_COVER_DECODE_DIM)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun decodeSampledFile(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_COVER_DECODE_DIM, MAX_COVER_DECODE_DIM)
            inPreferredConfig = Bitmap.Config.ARGB_8888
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
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_COVER_DECODE_DIM, MAX_COVER_DECODE_DIM)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, opts)
        }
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

    private fun sanitizeFileSlug(title: String): String {
        val cleaned = title.trim()
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(36)
        return cleaned.ifBlank { "Jeu" }
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun blendColors(base: Int, overlay: Int, ratio: Float): Int {
        val clamped = ratio.coerceIn(0f, 1f)
        val inv = 1f - clamped
        val r = (Color.red(base) * inv + Color.red(overlay) * clamped).roundToInt()
        val g = (Color.green(base) * inv + Color.green(overlay) * clamped).roundToInt()
        val b = (Color.blue(base) * inv + Color.blue(overlay) * clamped).roundToInt()
        return Color.rgb(r, g, b)
    }
}
