package com.example.util.pdf

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint

/**
 * Shared A4 layout geometry constants and pre-allocated Android Paint / TextPaint styles
 * for the native PDF insurance dossier renderer.
 */
internal object PdfPageSpec {
    // Standard A4 dimensions in PostScript points (72 dpi)
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842

    const val MARGIN_HORIZONTAL = 32f
    const val MARGIN_TOP = 30f
    const val FOOTER_Y = 816f
    const val CONTENT_BOTTOM_LIMIT = 794f

    const val TABLE_HEADER_HEIGHT = 24f
    const val ROW_HEIGHT = 54f
    const val THUMB_WIDTH_PT = 34f
    const val THUMB_HEIGHT_PT = 44f
    const val THUMB_DECODE_MAX_W = 84
    const val THUMB_DECODE_MAX_H = 112

    // Games table column widths sum to 531f (PAGE_WIDTH - 2 * MARGIN_HORIZONTAL)
    const val COL_COVER_W = 44f
    const val COL_TITLE_W = 195f
    const val COL_PLATFORM_W = 86f
    const val COL_CONDITION_W = 90f
    const val COL_PURCHASE_W = 58f
    const val COL_ESTIMATED_W = 58f

    // Hardware table column widths sum to 531f (PAGE_WIDTH - 2 * MARGIN_HORIZONTAL)
    const val HW_ROW_HEIGHT = 44f
    const val HW_COL_NAME_W = 210f
    const val HW_COL_SERIAL_W = 125f
    const val HW_COL_BOX_W = 80f
    const val HW_COL_PURCHASE_W = 58f
    const val HW_COL_ESTIMATED_W = 58f
    const val HW_SECTION_HEADER_OFFSET = 20f
    const val HW_SUMMARY_BLOCK_HEIGHT = 56f

    // Pagination vertical start positions
    const val FIRST_PAGE_TABLE_START_Y = 194f
    const val NEXT_PAGE_TABLE_START_Y = 58f
}

internal class PdfPaints {
    private val slateDark = Color.rgb(24, 30, 44)
    private val slateMuted = Color.rgb(100, 110, 128)
    private val brandIndigo = Color.rgb(92, 82, 249)
    private val emerald = Color.rgb(12, 152, 108)
    private val crimson = Color.rgb(198, 40, 40)

    val brandAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = brandIndigo
        style = Paint.Style.FILL
    }

    val docTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateDark
        textSize = 14f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val docSubtitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateMuted
        textSize = 9.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    val continuationHeader = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateMuted
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val sectionTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateDark
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val summaryCardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(247, 248, 252)
        style = Paint.Style.FILL
    }

    val summaryCardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(220, 224, 235)
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
    }

    val kpiLabel = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateMuted
        textSize = 7.4f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val kpiPrimary = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = brandIndigo
        textSize = 14f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val kpiNeutral = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateDark
        textSize = 13f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val kpiEmerald = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = emerald
        textSize = 13f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val kpiNegative = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = crimson
        textSize = 13f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateDark
        style = Paint.Style.FILL
    }

    val tableHeaderText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 8.4f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val tableHeaderRightText = TextPaint(tableHeaderText).apply {
        textAlign = Paint.Align.RIGHT
    }

    val altRowBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(249, 250, 252)
        style = Paint.Style.FILL
    }

    val rowDivider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(228, 232, 240)
        strokeWidth = 0.6f
    }

    val borderLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(206, 212, 224)
        strokeWidth = 0.8f
    }

    val cellTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateDark
        textSize = 9.3f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val cellBody = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateDark
        textSize = 8.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    val cellBodyBold = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateDark
        textSize = 8.4f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val cellSubtitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateMuted
        textSize = 7.8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    val cellMicro = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(132, 142, 158)
        textSize = 7.0f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    val cellPriceRight = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateDark
        textSize = 8.4f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    val cellValueRight = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = emerald
        textSize = 8.7f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    val placeholderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(238, 241, 247)
        style = Paint.Style.FILL
    }

    val thumbBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(208, 214, 226)
        style = Paint.Style.STROKE
        strokeWidth = 0.6f
    }

    val placeholderText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(155, 163, 178)
        textSize = 9f
        textAlign = Paint.Align.CENTER
    }

    val footerLeft = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateMuted
        textSize = 7.6f
    }

    val footerRight = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = slateMuted
        textSize = 7.8f
        textAlign = Paint.Align.RIGHT
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
}
