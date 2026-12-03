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
import androidx.compose.material.icons.automirrored.rounded.ShowChart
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
import androidx.compose.ui.geometry.Offset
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
import com.example.model.SimulatorUiState
import com.example.model.SwapChartPoint
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.ExchangeCyanContainer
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
fun SwapChartPanel(
    state: SimulatorUiState,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelReserveWidthPx = with(density) { 52.dp.toPx() }
    var canvasWidthPx by remember { mutableStateOf(0f) }
    var inspectedIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.swapChartPoints.size) {
        if (state.swapChartPoints.size <= 1) {
            inspectedIndex = null
        } else if (inspectedIndex != null && inspectedIndex!! >= state.swapChartPoints.size) {
            inspectedIndex = state.swapChartPoints.lastIndex
        }
    }

    val activePoint = inspectedIndex?.let { state.swapChartPoints.getOrNull(it) }

    fun selectAtX(xOffset: Float) {
        val points = state.swapChartPoints
        if (points.size <= 1 || canvasWidthPx <= 0f) return
        val plotWidth = (canvasWidthPx - labelReserveWidthPx).coerceAtLeast(10f)
        val ratio = (xOffset.coerceIn(0f, plotWidth)) / plotWidth
        inspectedIndex = (ratio * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("swap_chart_panel"),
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
                        imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                        contentDescription = null,
                        tint = ExchangeCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Swaps: Sacados y Apagados",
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
                        color = ExchangeCyanContainer,
                        border = BorderStroke(1.dp, ExchangeCyan.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Ronda #${activePoint.step}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ExchangeCyan
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Volver a vista en vivo de swaps",
                                tint = ExchangeCyan,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ExchangeCyanContainer,
                        border = BorderStroke(1.dp, ExchangeCyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "Temp: +${NumberFormatters.formatCurrency(state.activeSwapReservesUsd)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ExchangeCyan,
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
                        .pointerInput(state.swapChartPoints.size) {
                            detectTapGestures { offset -> selectAtX(offset.x) }
                        }
                        .pointerInput(state.swapChartPoints.size) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                selectAtX(change.position.x)
                            }
                        }
                ) {
                    drawSwapDualLineChart(
                        points = state.swapChartPoints,
                        inspectedIndex = inspectedIndex,
                        textMeasurer = textMeasurer
                    )
                }

                if (state.swapChartPoints.size <= 1 && state.totalSwapActivatedUsd <= 0.01) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(10.dp),
                        color = TerminalSurface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Text(
                            text = "Activa un Swap manual o automático para ver los montos sacados y apagados.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else if (activePoint == null && state.swapChartPoints.size > 1) {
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
                            text = "Toca o desliza para inspeccionar",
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
                SwapLegendBadge(
                    color = ExchangeCyan,
                    label = if (activePoint != null) "Sacado:" else "Sacados:",
                    value = NumberFormatters.formatCurrency(
                        activePoint?.activatedUsd ?: state.totalSwapActivatedUsd
                    )
                )
                SwapLegendBadge(
                    color = LossCrimson,
                    label = if (activePoint != null) "Apagado:" else "Apagados:",
                    value = NumberFormatters.formatCurrency(
                        activePoint?.paidOffUsd ?: state.totalSwapPaidOffUsd
                    )
                )
                SwapLegendBadge(
                    color = ReservesGold,
                    label = "Activo:",
                    value = NumberFormatters.formatCurrency(
                        activePoint?.activeSwapBalanceUsd ?: state.activeSwapReservesUsd
                    )
                )
            }
        }
    }
}

@Composable
private fun SwapLegendBadge(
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

private fun DrawScope.drawSwapDualLineChart(
    points: List<SwapChartPoint>,
    inspectedIndex: Int?,
    textMeasurer: TextMeasurer
) {
    if (points.isEmpty()) return

    val labelReserveWidth = 52.dp.toPx()
    val chartWidth = (size.width - labelReserveWidth).coerceAtLeast(10f)
    val chartHeight = size.height

    val maxActivated = points.maxOfOrNull { it.activatedUsd } ?: 0.0
    val maxPaidOff = points.maxOfOrNull { it.paidOffUsd } ?: 0.0
    val rawMax = max(maxActivated, maxPaidOff).coerceAtLeast(20.0)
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
    val activatedCoords = mutableListOf<Offset>()
    val paidOffCoords = mutableListOf<Offset>()

    points.forEachIndexed { index, pt ->
        val x = if (points.size == 1) chartWidth * 0.1f else index * slotWidth
        activatedCoords.add(Offset(x, mapY(pt.activatedUsd)))
        paidOffCoords.add(Offset(x, mapY(pt.paidOffUsd)))
    }

    drawLineSeriesWithFill(
        coords = activatedCoords,
        chartHeight = chartHeight,
        color = ExchangeCyan
    )
    drawLineSeriesWithFill(
        coords = paidOffCoords,
        chartHeight = chartHeight,
        color = LossCrimson
    )

    if (inspectedIndex != null && inspectedIndex in activatedCoords.indices && points.size > 1) {
        val focusX = activatedCoords[inspectedIndex].x
        drawLine(
            color = TextPrimary.copy(alpha = 0.5f),
            start = Offset(focusX, 0f),
            end = Offset(focusX, chartHeight),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )
        listOf(
            activatedCoords[inspectedIndex] to ExchangeCyan,
            paidOffCoords[inspectedIndex] to LossCrimson
        ).forEach { (point, color) ->
            drawCircle(color = TextPrimary, radius = 4.5.dp.toPx(), center = point)
            drawCircle(color = color, radius = 2.5.dp.toPx(), center = point)
        }
    }
}

private fun DrawScope.drawLineSeriesWithFill(
    coords: List<Offset>,
    chartHeight: Float,
    color: Color
) {
    if (coords.isEmpty()) return

    if (coords.size >= 2) {
        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                lineTo(coords[i].x, coords[i].y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, chartHeight)
            lineTo(coords.first().x, chartHeight)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    color.copy(alpha = 0.22f),
                    color.copy(alpha = 0.0f)
                )
            )
        )
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }

    val lastCoord = coords.last()
    drawCircle(
        color = color.copy(alpha = 0.25f),
        radius = 6.5.dp.toPx(),
        center = lastCoord
    )
    drawCircle(
        color = color,
        radius = 3.2.dp.toPx(),
        center = lastCoord
    )
}
