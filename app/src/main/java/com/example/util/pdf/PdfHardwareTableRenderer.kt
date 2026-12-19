package com.example.util.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import com.example.data.model.HardwareItem
import com.example.util.InsuranceDossierSummary
import com.example.util.PdfInsuranceExportUtil

/**
 * Renders the paginated Hardware Inventory table and final combined wealth summary box
 * at the end of the A4 PDF Insurance Dossier.
 */
internal object PdfHardwareTableRenderer {

    /**
     * Draws all hardware pages starting at [startPageNumber] and returns the next page number.
     */
    fun renderHardwarePages(
        document: PdfDocument,
        summary: InsuranceDossierSummary,
        hardwarePages: Int,
        startPageNumber: Int,
        totalPages: Int,
        paints: PdfPaints
    ): Int {
        if (summary.hardwareItems.isEmpty() || hardwarePages <= 0) return startPageNumber

        var currentPageNumber = startPageNumber
        var hwIndex = 0

        for (hPage in 1..hardwarePages) {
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
                    "Inventaire matériel (Consoles, Manettes & Accessoires)"
                )
                PdfPageSpec.FIRST_PAGE_TABLE_START_Y
            } else {
                PdfPageLayoutHelper.drawContinuationHeader(canvas, summary, paints)
                val titleText = if (hPage == 1) {
                    "Inventaire matériel (Consoles, Manettes & Accessoires)"
                } else {
                    "Inventaire matériel (suite)"
                }
                canvas.drawText(
                    titleText,
                    PdfPageSpec.MARGIN_HORIZONTAL,
                    PdfPageSpec.NEXT_PAGE_TABLE_START_Y + 12f,
                    paints.sectionTitle
                )
                PdfPageSpec.NEXT_PAGE_TABLE_START_Y + PdfPageSpec.HW_SECTION_HEADER_OFFSET
            }

            drawHardwareTableHeader(canvas, tableTopY, paints)

            val rowsOnThisPage = if (currentPageNumber == 1) {
                PdfInsuranceExportUtil.HARDWARE_FIRST_PAGE_ROW_CAPACITY
            } else {
                PdfInsuranceExportUtil.HARDWARE_NEXT_PAGE_ROW_CAPACITY
            }
            var currentY = tableTopY + PdfPageSpec.TABLE_HEADER_HEIGHT
            var drawn = 0

            while (hwIndex < summary.hardwareItems.size && drawn < rowsOnThisPage) {
                drawHardwareRow(
                    canvas = canvas,
                    item = summary.hardwareItems[hwIndex],
                    rowTopY = currentY,
                    isAlternateRow = drawn % 2 == 1,
                    paints = paints
                )
                currentY += PdfPageSpec.HW_ROW_HEIGHT
                hwIndex++
                drawn++
            }

            canvas.drawLine(
                PdfPageSpec.MARGIN_HORIZONTAL,
                currentY,
                PdfPageSpec.PAGE_WIDTH - PdfPageSpec.MARGIN_HORIZONTAL,
                currentY,
                paints.borderLine
            )

            if (hwIndex >= summary.hardwareItems.size) {
                drawHardwareTotalsSummary(canvas, currentY + 10f, summary, paints)
            }

            PdfPageLayoutHelper.drawFooter(canvas, currentPageNumber, totalPages, paints)
            document.finishPage(page)
            currentPageNumber++
        }

        return currentPageNumber
    }

    private fun drawHardwareTableHeader(canvas: Canvas, topY: Float, paints: PdfPaints) {
        val rightEdge = PdfPageSpec.PAGE_WIDTH - PdfPageSpec.MARGIN_HORIZONTAL
        val headerRect = RectF(PdfPageSpec.MARGIN_HORIZONTAL, topY, rightEdge, topY + PdfPageSpec.TABLE_HEADER_HEIGHT)
        canvas.drawRect(headerRect, paints.tableHeaderBg)

        val baseline = topY + 15.5f
        var x = PdfPageSpec.MARGIN_HORIZONTAL
        canvas.drawText("Matériel / Catégorie / Plateforme", x + 6f, baseline, paints.tableHeaderText)
        x += PdfPageSpec.HW_COL_NAME_W
        canvas.drawText("Numéro de série", x + 5f, baseline, paints.tableHeaderText)
        x += PdfPageSpec.HW_COL_SERIAL_W
        canvas.drawText("Boîte / État", x + 5f, baseline, paints.tableHeaderText)
        x += PdfPageSpec.HW_COL_BOX_W
        canvas.drawText("Prix d'achat", x + PdfPageSpec.HW_COL_PURCHASE_W - 4f, baseline, paints.tableHeaderRightText)
        x += PdfPageSpec.HW_COL_PURCHASE_W
        canvas.drawText("Cote estimée", x + PdfPageSpec.HW_COL_ESTIMATED_W - 4f, baseline, paints.tableHeaderRightText)
    }

    private fun drawHardwareRow(
        canvas: Canvas,
        item: HardwareItem,
        rowTopY: Float,
        isAlternateRow: Boolean,
        paints: PdfPaints
    ) {
        val rightEdge = PdfPageSpec.PAGE_WIDTH - PdfPageSpec.MARGIN_HORIZONTAL
        val rowBottomY = rowTopY + PdfPageSpec.HW_ROW_HEIGHT

        if (isAlternateRow) {
            canvas.drawRect(PdfPageSpec.MARGIN_HORIZONTAL, rowTopY, rightEdge, rowBottomY, paints.altRowBg)
        }
        canvas.drawLine(PdfPageSpec.MARGIN_HORIZONTAL, rowTopY, rightEdge, rowTopY, paints.rowDivider)

        var x = PdfPageSpec.MARGIN_HORIZONTAL

        // Col 1: Name / Category / Platform / Variant / Mods
        val nameMaxW = PdfPageSpec.HW_COL_NAME_W - 12f
        val titleLine = if (item.isLimitedEdition && item.limitedEditionName.isNotBlank()) {
            "${item.name} (${item.limitedEditionName})"
        } else {
            item.name.ifBlank { "Matériel" }
        }
        canvas.drawText(
            PdfPageLayoutHelper.ellipsize(titleLine, paints.cellTitle, nameMaxW),
            x + 6f,
            rowTopY + 15f,
            paints.cellTitle
        )

        val metaLine = listOfNotNull(
            item.resolvedCategory.label,
            item.platform.ifBlank { null },
            item.variant.ifBlank { null }
        ).joinToString(" • ")
        canvas.drawText(
            PdfPageLayoutHelper.ellipsize(metaLine, paints.cellSubtitle, nameMaxW),
            x + 6f,
            rowTopY + 28f,
            paints.cellSubtitle
        )

        if (item.modifications.isNotBlank()) {
            canvas.drawText(
                PdfPageLayoutHelper.ellipsize("Mod : ${item.modifications}", paints.cellMicro, nameMaxW),
                x + 6f,
                rowTopY + 39f,
                paints.cellMicro
            )
        }
        x += PdfPageSpec.HW_COL_NAME_W

        // Col 2: Serial number & region
        val serialMaxW = PdfPageSpec.HW_COL_SERIAL_W - 10f
        canvas.drawText(
            PdfPageLayoutHelper.ellipsize(item.serialNumber.ifBlank { "—" }, paints.cellBodyBold, serialMaxW),
            x + 5f,
            rowTopY + 19f,
            paints.cellBodyBold
        )
        if (item.region.isNotBlank()) {
            canvas.drawText(
                PdfPageLayoutHelper.ellipsize(item.region, paints.cellSubtitle, serialMaxW),
                x + 5f,
                rowTopY + 32f,
                paints.cellSubtitle
            )
        }
        x += PdfPageSpec.HW_COL_SERIAL_W

        // Col 3: Box presence & condition
        val boxMaxW = PdfPageSpec.HW_COL_BOX_W - 10f
        val boxText = if (item.hasBox) "Boîte : Oui" else "Boîte : Non"
        canvas.drawText(
            PdfPageLayoutHelper.ellipsize(boxText, paints.cellBodyBold, boxMaxW),
            x + 5f,
            rowTopY + 19f,
            paints.cellBodyBold
        )
        canvas.drawText(
            PdfPageLayoutHelper.ellipsize(item.condition.ifBlank { "—" }, paints.cellSubtitle, boxMaxW),
            x + 5f,
            rowTopY + 32f,
            paints.cellSubtitle
        )
        x += PdfPageSpec.HW_COL_BOX_W

        // Col 4: Purchase price
        val purchaseText = item.purchasePrice?.takeIf { it > 0.0 }
            ?.let { PdfPageLayoutHelper.formatEuro(it) } ?: "—"
        canvas.drawText(purchaseText, x + PdfPageSpec.HW_COL_PURCHASE_W - 4f, rowTopY + 25f, paints.cellPriceRight)
        x += PdfPageSpec.HW_COL_PURCHASE_W

        // Col 5: Estimated value
        val estText = item.estimatedValue?.takeIf { it > 0.0 }
            ?.let { PdfPageLayoutHelper.formatEuro(it) } ?: "—"
        canvas.drawText(estText, x + PdfPageSpec.HW_COL_ESTIMATED_W - 4f, rowTopY + 25f, paints.cellValueRight)
    }

    private fun drawHardwareTotalsSummary(
        canvas: Canvas,
        topY: Float,
        summary: InsuranceDossierSummary,
        paints: PdfPaints
    ) {
        val rightEdge = PdfPageSpec.PAGE_WIDTH - PdfPageSpec.MARGIN_HORIZONTAL
        val rect = RectF(PdfPageSpec.MARGIN_HORIZONTAL, topY, rightEdge, topY + 42f)
        canvas.drawRoundRect(rect, 6f, 6f, paints.summaryCardBg)
        canvas.drawRoundRect(rect, 6f, 6f, paints.summaryCardBorder)

        canvas.drawText(
            "Sous-total Matériel (${summary.hardwareItems.size}) — Investi : ${PdfPageLayoutHelper.formatEuro(summary.hardwareInvested)}  •  Cote : ${PdfPageLayoutHelper.formatEuro(summary.hardwareEstimatedValue)}",
            PdfPageSpec.MARGIN_HORIZONTAL + 10f,
            topY + 16f,
            paints.cellBodyBold
        )
        canvas.drawText(
            "Total Global Patrimoine (Jeux + Matériel) — Investi : ${PdfPageLayoutHelper.formatEuro(summary.globalInvested)}  •  Valeur estimée : ${PdfPageLayoutHelper.formatEuro(summary.globalEstimatedValue)}",
            PdfPageSpec.MARGIN_HORIZONTAL + 10f,
            topY + 32f,
            paints.sectionTitle
        )
    }
}
