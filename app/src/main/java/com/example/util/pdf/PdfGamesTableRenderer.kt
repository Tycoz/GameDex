package com.example.util.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import com.example.data.model.GameItem
import com.example.util.InsuranceDossierSummary
import com.example.util.PdfInsuranceExportUtil

/**
 * Renders the paginated Games valuation table section of the A4 PDF Insurance Dossier.
 */
internal object PdfGamesTableRenderer {

    /**
     * Draws all pages for [summary.games] starting at [startPageNumber] and returns
     * the next available page number.
     */
    fun renderGamePages(
        context: Context,
        document: PdfDocument,
        summary: InsuranceDossierSummary,
        gamePages: Int,
        startPageNumber: Int,
        totalPages: Int,
        paints: PdfPaints
    ): Int {
        var currentPageNumber = startPageNumber
        var gameIndex = 0

        for (gPage in 1..gamePages) {
            val pageInfo = PdfDocument.PageInfo.Builder(
                PdfPageSpec.PAGE_WIDTH,
                PdfPageSpec.PAGE_HEIGHT,
                currentPageNumber
            ).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val tableTopY = if (currentPageNumber == 1) {
                PdfPageLayoutHelper.drawFirstPageHeader(
                    canvas,
                    summary,
                    paints,
                    "Inventaire détaillé de la collection possédée"
                )
                PdfPageSpec.FIRST_PAGE_TABLE_START_Y
            } else {
                PdfPageLayoutHelper.drawContinuationHeader(canvas, summary, paints)
                PdfPageSpec.NEXT_PAGE_TABLE_START_Y
            }

            drawTableHeader(canvas, tableTopY, paints)

            val rowsOnThisPage = if (currentPageNumber == 1) {
                PdfInsuranceExportUtil.FIRST_PAGE_ROW_CAPACITY
            } else {
                PdfInsuranceExportUtil.NEXT_PAGE_ROW_CAPACITY
            }
            var currentY = tableTopY + PdfPageSpec.TABLE_HEADER_HEIGHT
            var drawn = 0

            while (gameIndex < summary.games.size && drawn < rowsOnThisPage) {
                drawGameRow(
                    context = context,
                    canvas = canvas,
                    game = summary.games[gameIndex],
                    rowTopY = currentY,
                    isAlternateRow = drawn % 2 == 1,
                    paints = paints
                )
                currentY += PdfPageSpec.ROW_HEIGHT
                gameIndex++
                drawn++
            }

            canvas.drawLine(
                PdfPageSpec.MARGIN_HORIZONTAL,
                currentY,
                PdfPageSpec.PAGE_WIDTH - PdfPageSpec.MARGIN_HORIZONTAL,
                currentY,
                paints.borderLine
            )

            PdfPageLayoutHelper.drawFooter(canvas, currentPageNumber, totalPages, paints)
            document.finishPage(page)
            currentPageNumber++
        }

        return currentPageNumber
    }

    private fun drawTableHeader(canvas: Canvas, topY: Float, paints: PdfPaints) {
        val rightEdge = PdfPageSpec.PAGE_WIDTH - PdfPageSpec.MARGIN_HORIZONTAL
        val headerRect = RectF(PdfPageSpec.MARGIN_HORIZONTAL, topY, rightEdge, topY + PdfPageSpec.TABLE_HEADER_HEIGHT)
        canvas.drawRect(headerRect, paints.tableHeaderBg)

        val baseline = topY + 15.5f
        var x = PdfPageSpec.MARGIN_HORIZONTAL
        canvas.drawText("Jaquette", x + 3f, baseline, paints.tableHeaderText)
        x += PdfPageSpec.COL_COVER_W
        canvas.drawText("Titre / Éditeur / Année", x + 6f, baseline, paints.tableHeaderText)
        x += PdfPageSpec.COL_TITLE_W
        canvas.drawText("Plateforme", x + 5f, baseline, paints.tableHeaderText)
        x += PdfPageSpec.COL_PLATFORM_W
        canvas.drawText("État / Complétude", x + 5f, baseline, paints.tableHeaderText)
        x += PdfPageSpec.COL_CONDITION_W
        canvas.drawText("Prix d'achat", x + PdfPageSpec.COL_PURCHASE_W - 4f, baseline, paints.tableHeaderRightText)
        x += PdfPageSpec.COL_PURCHASE_W
        canvas.drawText("Cote estimée", x + PdfPageSpec.COL_ESTIMATED_W - 4f, baseline, paints.tableHeaderRightText)
    }

    private fun drawGameRow(
        context: Context,
        canvas: Canvas,
        game: GameItem,
        rowTopY: Float,
        isAlternateRow: Boolean,
        paints: PdfPaints
    ) {
        val rightEdge = PdfPageSpec.PAGE_WIDTH - PdfPageSpec.MARGIN_HORIZONTAL
        val rowBottomY = rowTopY + PdfPageSpec.ROW_HEIGHT

        if (isAlternateRow) {
            canvas.drawRect(PdfPageSpec.MARGIN_HORIZONTAL, rowTopY, rightEdge, rowBottomY, paints.altRowBg)
        }
        canvas.drawLine(PdfPageSpec.MARGIN_HORIZONTAL, rowTopY, rightEdge, rowTopY, paints.rowDivider)

        var x = PdfPageSpec.MARGIN_HORIZONTAL

        // Column 1: Cover thumbnail or clean neutral placeholder
        val thumbLeft = x + (PdfPageSpec.COL_COVER_W - PdfPageSpec.THUMB_WIDTH_PT) / 2f
        val thumbTop = rowTopY + (PdfPageSpec.ROW_HEIGHT - PdfPageSpec.THUMB_HEIGHT_PT) / 2f
        val thumbRect = RectF(
            thumbLeft,
            thumbTop,
            thumbLeft + PdfPageSpec.THUMB_WIDTH_PT,
            thumbTop + PdfPageSpec.THUMB_HEIGHT_PT
        )
        PdfPageLayoutHelper.drawCoverThumbnail(context, canvas, game.coverUrl, thumbRect, paints)
        x += PdfPageSpec.COL_COVER_W

        // Column 2: Title / Publisher / Year / Barcode
        val titleMaxW = PdfPageSpec.COL_TITLE_W - 12f
        val titleText = PdfPageLayoutHelper.ellipsize(game.title.ifBlank { "Sans titre" }, paints.cellTitle, titleMaxW)
        canvas.drawText(titleText, x + 6f, rowTopY + 19f, paints.cellTitle)

        val metaParts = buildList {
            if (game.publisher.isNotBlank()) add(game.publisher.trim())
            if (game.releaseYear > 0) add(game.releaseYear.toString())
            if (game.region.isNotBlank()) add(game.region.trim())
        }
        val metaLine = if (metaParts.isNotEmpty()) metaParts.joinToString(" • ") else "Édition standard"
        canvas.drawText(
            PdfPageLayoutHelper.ellipsize(metaLine, paints.cellSubtitle, titleMaxW),
            x + 6f,
            rowTopY + 33f,
            paints.cellSubtitle
        )

        if (game.barcode.isNotBlank()) {
            canvas.drawText(
                PdfPageLayoutHelper.ellipsize("Réf. ${game.barcode.trim()}", paints.cellMicro, titleMaxW),
                x + 6f,
                rowTopY + 45f,
                paints.cellMicro
            )
        }
        x += PdfPageSpec.COL_TITLE_W

        // Column 3: Platform & Format
        val platformMaxW = PdfPageSpec.COL_PLATFORM_W - 10f
        canvas.drawText(
            PdfPageLayoutHelper.ellipsize(game.platform.ifBlank { "—" }, paints.cellBody, platformMaxW),
            x + 5f,
            rowTopY + 24f,
            paints.cellBody
        )
        if (game.format.isNotBlank()) {
            canvas.drawText(
                PdfPageLayoutHelper.ellipsize(game.format.trim(), paints.cellSubtitle, platformMaxW),
                x + 5f,
                rowTopY + 38f,
                paints.cellSubtitle
            )
        }
        x += PdfPageSpec.COL_PLATFORM_W

        // Column 4: Condition / Completeness
        val condMaxW = PdfPageSpec.COL_CONDITION_W - 10f
        canvas.drawText(
            PdfPageLayoutHelper.ellipsize(game.completeness.ifBlank { "—" }, paints.cellBodyBold, condMaxW),
            x + 5f,
            rowTopY + 24f,
            paints.cellBodyBold
        )
        val condDetail = listOf(game.boxCondition, game.mediaCondition)
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !it.equals("Sans boîte", ignoreCase = true) }
            ?: game.boxCondition.trim().ifBlank { "—" }
        canvas.drawText(
            PdfPageLayoutHelper.ellipsize(condDetail, paints.cellSubtitle, condMaxW),
            x + 5f,
            rowTopY + 38f,
            paints.cellSubtitle
        )
        x += PdfPageSpec.COL_CONDITION_W

        // Column 5: Purchase Price
        val purchaseText = if (game.purchasePrice > 0.0) PdfPageLayoutHelper.formatEuro(game.purchasePrice) else "—"
        canvas.drawText(purchaseText, x + PdfPageSpec.COL_PURCHASE_W - 4f, rowTopY + 29f, paints.cellPriceRight)
        x += PdfPageSpec.COL_PURCHASE_W

        // Column 6: Estimated Value
        val estimatedText = if (game.estimatedValue > 0.0) PdfPageLayoutHelper.formatEuro(game.estimatedValue) else "—"
        canvas.drawText(estimatedText, x + PdfPageSpec.COL_ESTIMATED_W - 4f, rowTopY + 29f, paints.cellValueRight)
    }
}
