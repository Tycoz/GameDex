package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CollectionValuationSnapshot
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint
import com.example.util.CurrencyFormatUtil
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/**
 * Native Jetpack Compose Canvas chart displaying the monthly evolution of the user's
 * owned collection valuation (Estimated Value vs Total Invested).
 */
@Composable
fun ValuationHistoryChart(
    snapshots: List<CollectionValuationSnapshot>,
    modifier: Modifier = Modifier
) {
    val orderedSnapshots = remember(snapshots) {
        snapshots
            .filter { it.monthKey.isNotBlank() }
            .sortedBy { it.monthKey }
            .takeLast(12)
    }

    val firstPoint = orderedSnapshots.firstOrNull()
    val lastPoint = orderedSnapshots.lastOrNull()
    val hasTrend = orderedSnapshots.size >= 2 && firstPoint != null && lastPoint != null
    val deltaEur = if (hasTrend) lastPoint!!.totalEstimatedValue - firstPoint!!.totalEstimatedValue else 0.0
    val deltaPercent = if (hasTrend && firstPoint!!.totalEstimatedValue > 0.0) {
        (deltaEur / firstPoint.totalEstimatedValue) * 100.0
    } else {
        null
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("valuation_history_chart_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BrandPrimary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ShowChart,
                            contentDescription = null,
                            tint = BrandPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Évolution patrimoniale",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val periodSubtitle = when {
                            orderedSnapshots.size >= 2 -> {
                                val startLabel = CollectionValuationSnapshot.formatFrenchMonthLabel(firstPoint!!.monthKey)
                                val endLabel = CollectionValuationSnapshot.formatFrenchMonthLabel(lastPoint!!.monthKey)
                                "$startLabel → $endLabel (${orderedSnapshots.size} mois)"
                            }
                            orderedSnapshots.size == 1 -> {
                                "Point de départ : ${CollectionValuationSnapshot.formatFrenchMonthLabel(firstPoint!!.monthKey)}"
                            }
                            else -> "Historique mensuel automatique"
                        }
                        Text(
                            text = periodSubtitle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (hasTrend) {
                    val isPositive = deltaEur >= 0.0
                    val trendColor = if (isPositive) EmeraldMint else MaterialTheme.colorScheme.error
                    val deltaEurText = CurrencyFormatUtil.formatSignedEuro(deltaEur)
                    val deltaPctText = deltaPercent?.let {
                        String.format(Locale.FRANCE, " (%s%.1f %%)", if (it >= 0) "+" else "", it)
                    }.orEmpty()

                    Surface(
                        color = trendColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("valuation_history_delta_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPositive) {
                                    Icons.AutoMirrored.Filled.TrendingUp
                                } else {
                                    Icons.AutoMirrored.Filled.TrendingDown
                                },
                                contentDescription = null,
                                tint = trendColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$deltaEurText$deltaPctText",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = trendColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Legend Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(
                    label = "Valeur estimée",
                    color = BrandPrimary,
                    dashed = false
                )
                LegendItem(
                    label = "Total investi",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    dashed = true
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            when {
                orderedSnapshots.isEmpty() -> {
                    EmptyValuationHistoryState()
                }
                orderedSnapshots.size == 1 -> {
                    SinglePointValuationState(snapshot = orderedSnapshots.first())
                }
                else -> {
                    MultiPointValuationCanvas(
                        snapshots = orderedSnapshots,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .testTag("valuation_history_canvas")
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendItem(
    label: String,
    color: Color,
    dashed: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(width = 20.dp, height = 10.dp)) {
            val cy = size.height / 2f
            drawLine(
                color = color,
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = if (dashed) {
                    PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()), 0f)
                } else null
            )
            if (!dashed) {
                drawCircle(
                    color = color,
                    radius = 3.dp.toPx(),
                    center = Offset(size.width / 2f, cy)
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyValuationHistoryState() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("valuation_history_empty_state")
    ) {
        Text(
            text = "Ajoutez au moins un jeu à votre collection pour démarrer automatiquement le suivi mensuel de sa valorisation.",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun SinglePointValuationState(snapshot: CollectionValuationSnapshot) {
    val monthLabel = CollectionValuationSnapshot.formatFrenchMonthLabel(snapshot.monthKey)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val investedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("valuation_history_single_point_state")
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = BrandPrimary.copy(alpha = 0.08f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Référence • $monthLabel",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandPrimary
                        )
                        Text(
                            text = "${snapshot.gameCount} jeu${if (snapshot.gameCount > 1) "x" else ""} possédé${if (snapshot.gameCount > 1) "s" else ""}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Estimée",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatUtil.formatEuro(snapshot.totalEstimatedValue),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Investi",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyFormatUtil.formatEuro(snapshot.totalInvested),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Visual single-point reference preview bar
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    val midY = size.height * 0.5f
                    val startX = 12.dp.toPx()
                    val endX = size.width - 12.dp.toPx()
                    drawLine(
                        color = gridColor,
                        start = Offset(startX, midY),
                        end = Offset(endX, midY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()), 0f)
                    )
                    // Current month anchor marker on the left
                    drawCircle(
                        color = BrandPrimary.copy(alpha = 0.22f),
                        radius = 10.dp.toPx(),
                        center = Offset(startX + 10.dp.toPx(), midY)
                    )
                    drawCircle(
                        color = BrandPrimary,
                        radius = 5.5.dp.toPx(),
                        center = Offset(startX + 10.dp.toPx(), midY)
                    )
                    drawCircle(
                        color = surfaceColor,
                        radius = 2.5.dp.toPx(),
                        center = Offset(startX + 10.dp.toPx(), midY)
                    )
                    // Subtle future point indicator on the right
                    drawCircle(
                        color = investedColor.copy(alpha = 0.35f),
                        radius = 4.dp.toPx(),
                        center = Offset(endX - 10.dp.toPx(), midY),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Point de référence enregistré pour $monthLabel. La courbe d'évolution se tracera automatiquement dès le mois prochain.",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MultiPointValuationCanvas(
    snapshots: List<CollectionValuationSnapshot>,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val primaryLineColor = BrandPrimary
    val investedLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
    val axisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    val labelStyle = remember(axisLabelColor) {
        TextStyle(
            color = axisLabelColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }

    val yAxisScale = remember(snapshots) {
        computeNiceYAxisScale(snapshots)
    }

    val monthLabels = remember(snapshots) {
        snapshots.map { CollectionValuationSnapshot.formatFrenchMonthLabel(it.monthKey) }
    }

    Canvas(modifier = modifier) {
        val minVal = yAxisScale.minValue
        val maxVal = yAxisScale.maxValue
        val range = (maxVal - minVal).coerceAtLeast(1.0)

        val measuredYLabels = (0..yAxisScale.tickCount).map { i ->
            val tickValue = minVal + (range * i / yAxisScale.tickCount)
            tickValue to textMeasurer.measure(formatAxisEuro(tickValue), style = labelStyle)
        }
        val maxLabelWidth = measuredYLabels.maxOfOrNull { it.second.size.width }?.toFloat() ?: 0f

        val leftPadding = max(56.dp.toPx(), maxLabelWidth + 10.dp.toPx())
        val rightPadding = 14.dp.toPx()
        val topPadding = 12.dp.toPx()
        val bottomPadding = 28.dp.toPx()

        val chartWidth = (size.width - leftPadding - rightPadding).coerceAtLeast(1f)
        val chartHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(1f)
        val chartBottom = topPadding + chartHeight

        fun yForValue(value: Double): Float {
            val fraction = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
            return chartBottom - (fraction * chartHeight)
        }

        val count = snapshots.size
        fun xForIndex(index: Int): Float {
            return if (count <= 1) {
                leftPadding + chartWidth / 2f
            } else {
                leftPadding + (index.toFloat() / (count - 1).toFloat()) * chartWidth
            }
        }

        // 1. Horizontal grid lines & euro Y-axis labels
        val gridDash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f)
        measuredYLabels.forEachIndexed { i, (tickValue, measured) ->
            val y = yForValue(tickValue)
            drawLine(
                color = gridColor,
                start = Offset(leftPadding, y),
                end = Offset(leftPadding + chartWidth, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = if (i == 0) null else gridDash
            )

            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = (leftPadding - measured.size.width - 8.dp.toPx()).coerceAtLeast(0f),
                    y = y - measured.size.height / 2f
                )
            )
        }

        // 2. Compute screen coordinates for both series
        val estimatedPoints = snapshots.mapIndexed { idx, snap ->
            Offset(xForIndex(idx), yForValue(snap.totalEstimatedValue))
        }
        val investedPoints = snapshots.mapIndexed { idx, snap ->
            Offset(xForIndex(idx), yForValue(snap.totalInvested))
        }

        // 3. Area fill under Estimated Value curve
        val fillPath = Path().apply {
            moveTo(estimatedPoints.first().x, chartBottom)
            estimatedPoints.forEach { pt -> lineTo(pt.x, pt.y) }
            lineTo(estimatedPoints.last().x, chartBottom)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    primaryLineColor.copy(alpha = 0.24f),
                    primaryLineColor.copy(alpha = 0.02f)
                ),
                startY = topPadding,
                endY = chartBottom
            )
        )

        // 4. Dashed Invested Value curve
        val investedPath = Path().apply {
            moveTo(investedPoints.first().x, investedPoints.first().y)
            for (i in 1 until investedPoints.size) {
                lineTo(investedPoints[i].x, investedPoints[i].y)
            }
        }
        drawPath(
            path = investedPath,
            color = investedLineColor,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
            )
        )

        // 5. Solid Estimated Value curve
        val estimatedPath = Path().apply {
            moveTo(estimatedPoints.first().x, estimatedPoints.first().y)
            for (i in 1 until estimatedPoints.size) {
                lineTo(estimatedPoints[i].x, estimatedPoints[i].y)
            }
        }
        drawPath(
            path = estimatedPath,
            color = primaryLineColor,
            style = Stroke(
                width = 2.75.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // 6. Data points (dots) on Estimated Value curve
        val outerRadius = 4.dp.toPx()
        val innerRadius = 2.dp.toPx()
        estimatedPoints.forEach { pt ->
            drawCircle(
                color = primaryLineColor,
                radius = outerRadius,
                center = pt
            )
            drawCircle(
                color = surfaceColor,
                radius = innerRadius,
                center = pt
            )
        }

        // 7. X-axis French short month labels (thinned if needed to prevent overlap)
        val maxVisibleLabels = 5
        val step = if (count <= maxVisibleLabels) 1 else ceil((count - 1).toDouble() / (maxVisibleLabels - 1)).toInt()
        val indicesToDraw = buildSet {
            var idx = 0
            while (idx < count) {
                add(idx)
                idx += step
            }
            add(count - 1)
        }

        indicesToDraw.forEach { idx ->
            val label = monthLabels[idx]
            val measured = textMeasurer.measure(label, style = labelStyle)
            val rawX = xForIndex(idx) - measured.size.width / 2f
            val clampedX = rawX.coerceIn(
                minimumValue = leftPadding - 4.dp.toPx(),
                maximumValue = (size.width - measured.size.width - 2.dp.toPx()).coerceAtLeast(0f)
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = clampedX,
                    y = chartBottom + 8.dp.toPx()
                )
            )
        }
    }
}

private data class YAxisScale(
    val minValue: Double,
    val maxValue: Double,
    val tickCount: Int
)

private fun computeNiceYAxisScale(snapshots: List<CollectionValuationSnapshot>): YAxisScale {
    val allValues = snapshots.flatMap { listOf(it.totalEstimatedValue, it.totalInvested) }
    val rawMin = allValues.minOrNull() ?: 0.0
    val rawMax = allValues.maxOrNull() ?: 100.0

    val lowerBound = if (rawMin <= 0.0) 0.0 else floor((rawMin * 0.85) / 10.0) * 10.0
    val paddedMax = if (abs(rawMax - lowerBound) < 10.0) lowerBound + 100.0 else rawMax * 1.12
    val rawStep = max((paddedMax - lowerBound) / 4.0, 1.0)
    val niceStep = niceCeilingStep(rawStep)
    val niceMin = floor(lowerBound / niceStep) * niceStep
    val niceMax = ceil(paddedMax / niceStep) * niceStep
    val finalMax = if (niceMax <= niceMin) niceMin + niceStep * 4.0 else niceMax

    return YAxisScale(
        minValue = niceMin.coerceAtLeast(0.0),
        maxValue = finalMax,
        tickCount = 4
    )
}

private fun niceCeilingStep(rawStep: Double): Double {
    val magnitude = Math.pow(10.0, floor(kotlin.math.log10(rawStep.coerceAtLeast(1.0))))
    val normalized = rawStep / magnitude
    val factor = when {
        normalized <= 1.0 -> 1.0
        normalized <= 2.0 -> 2.0
        normalized <= 2.5 -> 2.5
        normalized <= 5.0 -> 5.0
        else -> 10.0
    }
    return factor * magnitude
}

private fun formatAxisEuro(value: Double): String {
    return CurrencyFormatUtil.formatEuroWhole(value)
}
