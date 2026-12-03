package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DebtChartPoint
import com.example.model.SimulatorUiState
import com.example.ui.theme.DebtViolet
import com.example.ui.theme.DebtVioletContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ReservesGold
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun DebtChartPanel(
    state: SimulatorUiState,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelReserveWidthPx = with(density) { 52.dp.toPx() }
    var canvasWidthPx by remember { mutableStateOf(0f) }
    var inspectedIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.debtChartPoints.size) {
        if (state.debtChartPoints.size <= 1) {
            inspectedIndex = null
        } else if (inspectedIndex != null && inspectedIndex!! >= state.debtChartPoints.size) {
            inspectedIndex = state.debtChartPoints.lastIndex
        }
    }

    val activePoint = inspectedIndex?.let { state.debtChartPoints.getOrNull(it) }

    fun selectAtX(xOffset: Float) {
        val points = state.debtChartPoints
        if (points.size <= 1 || canvasWidthPx <= 0f) return
        val plotWidth = (canvasWidthPx - labelReserveWidthPx).coerceAtLeast(10f)
        val ratio = (xOffset.coerceIn(0f, plotWidth)) / plotWidth
        inspectedIndex = (ratio * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("debt_chart_panel"),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = DebtViolet,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Deuda: Emisiones y Pagos",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                if (activePoint != null) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { inspectedIndex = null },
                        shape = RoundedCornerShape(999.dp),
                        color = DebtVioletContainer,
                        border = BorderStroke(1.dp, DebtViolet.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Ronda #${activePoint.step}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DebtViolet
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Volver a vista en vivo de deuda",
                                tint = DebtViolet,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = DebtVioletContainer,
                        border = BorderStroke(1.dp, DebtViolet.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "Stock: ${NumberFormatters.formatCurrency(state.totalDebt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DebtViolet,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TerminalObsidian)
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvasWidthPx = it.width.toFloat() }
                        .pointerInput(state.debtChartPoints.size) {
                            detectTapGestures { offset -> selectAtX(offset.x) }
                        }
                        .pointerInput(state.debtChartPoints.size) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                selectAtX(change.position.x)
                            }
                        }
                ) {
                    drawDebtBarLineChart(
                        points = state.debtChartPoints,
                        inspectedIndex = inspectedIndex,
                        textMeasurer = textMeasurer
                    )
                }

                if (state.debtChartPoints.size <= 1 && state.totalDebt <= 0.01) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(10.dp),
                        color = TerminalSurface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Text(
                            text = "Emite una Letra o Bono para ver emisiones, pagos y stock de deuda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else if (activePoint == null && state.debtChartPoints.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Toca las barras para inspeccionar",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = TextMuted
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DebtLegendBadge(
                    color = DebtViolet,
                    label = "Stock:",
                    value = NumberFormatters.formatCurrency(activePoint?.totalDebt ?: state.totalDebt)
                )
                DebtLegendBadge(
                    color = ReservesGold,
                    label = if (activePoint != null) "Emit:" else "Emit. Tot:",
                    value = NumberFormatters.formatCurrency(activePoint?.issuedAmount ?: state.totalDebtIssued)
                )
                DebtLegendBadge(
                    color = LossCrimson,
                    label = if (activePoint != null) "Pago:" else "Pagado:",
                    value = NumberFormatters.formatCurrency(activePoint?.paidAmount ?: state.totalDebtPaid)
                )
            }
        }
    }
}

@Composable
private fun DebtLegendBadge(
    color: Color,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
        Text(
            text = value,
            style = MonoSmallStyle.copy(fontSize = 11.sp),
            color = color
        )
    }
}

private fun DrawScope.drawDebtBarLineChart(
    points: List<DebtChartPoint>,
    inspectedIndex: Int?,
    textMeasurer: TextMeasurer
) {
    if (points.isEmpty()) return

    val labelReserveWidth = 52.dp.toPx()
    val chartWidth = (size.width - labelReserveWidth).coerceAtLeast(10f)
    val chartHeight = size.height

    val maxStock = points.maxOfOrNull { it.totalDebt } ?: 0.0
    val maxIssued = points.maxOfOrNull { it.issuedAmount } ?: 0.0
    val maxPaid = points.maxOfOrNull { it.paidAmount } ?: 0.0
    val rawMax = max(maxStock, max(maxIssued, maxPaid)).coerceAtLeast(20.0)
    val paddedMax = rawMax * 1.15

    fun mapY(value: Double): Float {
        val ratio = (value / paddedMax).toFloat().coerceIn(0f, 1f)
        return chartHeight - (ratio * chartHeight)
    }

    val axisTextStyle = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontSize = 10.sp,
        color = TextMuted
    )

    val gridSteps = 3
    for (i in 0..gridSteps) {
        val fraction = i.toFloat() / gridSteps.toFloat()
        val y = chartHeight * fraction
        val tickVal = paddedMax * (1f - fraction)
        drawLine(
            color = TerminalBorder.copy(alpha = 0.5f),
            start = Offset(0f, y),
            end = Offset(chartWidth, y),
            strokeWidth = 1.dp.toPx()
        )
        val measured = textMeasurer.measure(NumberFormatters.formatCurrency(tickVal), style = axisTextStyle)
        val labelY = (y - measured.size.height / 2f)
            .coerceIn(0f, (chartHeight - measured.size.height).coerceAtLeast(0f))
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(chartWidth + 6.dp.toPx(), labelY)
        )
    }

    val slotWidth = if (points.size <= 1) chartWidth * 0.25f else chartWidth / max(1, points.size - 1)
    val barWidth = (slotWidth * 0.34f).coerceIn(4.dp.toPx(), 14.dp.toPx())

    val lineCoords = mutableListOf<Offset>()
    points.forEachIndexed { index, pt ->
        val xCenter = if (points.size == 1) chartWidth * 0.1f else index * slotWidth

        if (pt.issuedAmount > 0.01) {
            val topY = mapY(pt.issuedAmount)
            val barLeft = (xCenter - barWidth * 0.55f).coerceAtLeast(0f)
            drawRoundRect(
                color = ReservesGold.copy(alpha = 0.85f),
                topLeft = Offset(barLeft, topY),
                size = Size(barWidth, (chartHeight - topY).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }

        if (pt.paidAmount > 0.01) {
            val topY = mapY(pt.paidAmount)
            val barLeft = (xCenter + barWidth * 0.05f).coerceAtMost(chartWidth - barWidth)
            drawRoundRect(
                color = LossCrimson.copy(alpha = 0.85f),
                topLeft = Offset(barLeft, topY),
                size = Size(barWidth, (chartHeight - topY).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }

        lineCoords.add(Offset(xCenter, mapY(pt.totalDebt)))
    }

    if (lineCoords.size >= 2) {
        val linePath = Path().apply {
            moveTo(lineCoords.first().x, lineCoords.first().y)
            for (i in 1 until lineCoords.size) {
                lineTo(lineCoords[i].x, lineCoords[i].y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(lineCoords.last().x, chartHeight)
            lineTo(lineCoords.first().x, chartHeight)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    DebtViolet.copy(alpha = 0.25f),
                    DebtViolet.copy(alpha = 0.0f)
                )
            )
        )
        drawPath(
            path = linePath,
            color = DebtViolet,
            style = Stroke(
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }

    val lastCoord = lineCoords.last()
    drawCircle(
        color = DebtViolet.copy(alpha = 0.25f),
        radius = 7.dp.toPx(),
        center = lastCoord
    )
    drawCircle(
        color = DebtViolet,
        radius = 3.5.dp.toPx(),
        center = lastCoord
    )

    if (inspectedIndex != null && inspectedIndex in lineCoords.indices && points.size > 1) {
        val focus = lineCoords[inspectedIndex]
        drawLine(
            color = TextPrimary.copy(alpha = 0.5f),
            start = Offset(focus.x, 0f),
            end = Offset(focus.x, chartHeight),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )
        drawCircle(
            color = TextPrimary,
            radius = 4.5.dp.toPx(),
            center = focus
        )
        drawCircle(
            color = DebtViolet,
            radius = 2.5.dp.toPx(),
            center = focus
        )
    }
}
