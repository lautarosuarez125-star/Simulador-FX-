package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ChartPoint
import com.example.model.ChartSeriesMode
import com.example.model.SimulatorUiState
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.GainEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ParallelAmber
import com.example.ui.theme.ReservesGold
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TerminalSurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveChartPanel(
    state: SimulatorUiState,
    onChartModeChange: (ChartSeriesMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelReserveWidthPx = with(density) { 56.dp.toPx() }
    var canvasWidthPx by remember { mutableStateOf(0f) }
    var inspectedIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.chartPoints.size) {
        if (state.chartPoints.size <= 1) {
            inspectedIndex = null
        } else if (inspectedIndex != null && inspectedIndex!! >= state.chartPoints.size) {
            inspectedIndex = state.chartPoints.lastIndex
        }
    }

    val activePoint = inspectedIndex?.let { idx ->
        state.chartPoints.getOrNull(idx)
    }

    val pulseTransition = rememberInfiniteTransition(label = "livePulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    fun selectPointAtX(xOffset: Float) {
        val points = state.chartPoints
        if (points.size <= 1 || canvasWidthPx <= 0f) return
        val plotWidth = (canvasWidthPx - labelReserveWidthPx).coerceAtLeast(10f)
        val clampedX = xOffset.coerceIn(0f, plotWidth)
        val ratio = clampedX / plotWidth
        val nearest = (ratio * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
        inspectedIndex = nearest
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_chart_panel"),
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
                        imageVector = Icons.Rounded.ShowChart,
                        contentDescription = null,
                        tint = ExchangeCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.chart_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                if (activePoint != null) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { inspectedIndex = null }
                            .testTag("chart_clear_inspection"),
                        shape = RoundedCornerShape(999.dp),
                        color = ExchangeCyan.copy(alpha = 0.16f),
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
                                contentDescription = "Volver a vista en vivo",
                                tint = ExchangeCyan,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (state.isAutoRolling) GainEmeraldContainer else TerminalSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (state.isAutoRolling) GainEmerald.copy(alpha = 0.4f) else TerminalBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (state.isAutoRolling) GainEmerald.copy(alpha = pulseAlpha)
                                        else TextMuted
                                    )
                            )
                            Text(
                                text = if (state.isAutoRolling) {
                                    stringResource(R.string.chart_live_badge)
                                } else {
                                    "Ronda #${state.stats.totalRolls}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.isAutoRolling) GainEmerald else TextSecondary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChartModeChip(
                    label = stringResource(R.string.chart_mode_both),
                    selected = state.chartMode == ChartSeriesMode.BOTH,
                    accentColor = GainEmerald,
                    onClick = { onChartModeChange(ChartSeriesMode.BOTH) },
                    testTag = "chart_mode_both",
                    modifier = Modifier.weight(1f)
                )
                ChartModeChip(
                    label = stringResource(R.string.chart_mode_reserves),
                    selected = state.chartMode == ChartSeriesMode.RESERVES,
                    accentColor = ReservesGold,
                    onClick = { onChartModeChange(ChartSeriesMode.RESERVES) },
                    testTag = "chart_mode_reserves",
                    modifier = Modifier.weight(1f)
                )
                ChartModeChip(
                    label = stringResource(R.string.chart_mode_exchange),
                    selected = state.chartMode == ChartSeriesMode.EXCHANGE_RATE,
                    accentColor = ExchangeCyan,
                    onClick = { onChartModeChange(ChartSeriesMode.EXCHANGE_RATE) },
                    testTag = "chart_mode_exchange",
                    modifier = Modifier.weight(1f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TerminalObsidian)
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvasWidthPx = it.width.toFloat() }
                        .pointerInput(state.chartPoints.size) {
                            detectTapGestures { offset ->
                                selectPointAtX(offset.x)
                            }
                        }
                        .pointerInput(state.chartPoints.size) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                selectPointAtX(change.position.x)
                            }
                        }
                ) {
                    drawTerminalChart(
                        points = state.chartPoints,
                        mode = state.chartMode,
                        initialReserves = state.config.initialReserves,
                        initialExchange = state.config.initialExchangeRate,
                        criticalReservesThreshold = state.config.criticalReservesThreshold,
                        exchangeBandEnabled = state.config.exchangeBandEnabled,
                        exchangeBandFloor = state.config.exchangeBandFloor,
                        exchangeBandCeiling = state.config.exchangeBandCeiling,
                        inspectedIndex = inspectedIndex,
                        textMeasurer = textMeasurer
                    )
                }

                if (state.chartPoints.size <= 1) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = RoundedCornerShape(10.dp),
                        color = TerminalSurface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Text(
                            text = stringResource(R.string.chart_empty_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else if (activePoint == null) {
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

            val displayRes = activePoint?.reserves ?: state.currentReserves
            val displayFx = activePoint?.exchangeRate ?: state.currentExchangeRate
            val displayParallel = activePoint?.parallelExchangeRate ?: state.currentParallelExchangeRate
            val baseRes = state.config.initialReserves.coerceAtLeast(0.01)
            val baseFx = state.config.initialExchangeRate.coerceAtLeast(0.01)
            val displayResPct = ((displayRes - baseRes) / baseRes) * 100.0
            val displayFxPct = ((displayFx - baseFx) / baseFx) * 100.0
            val displayGapPct = ((displayParallel - displayFx) / displayFx.coerceAtLeast(0.01)) * 100.0

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.chartMode != ChartSeriesMode.EXCHANGE_RATE) {
                    SeriesLegendItem(
                        color = ReservesGold,
                        label = "Res:",
                        value = NumberFormatters.formatCurrency(displayRes),
                        pct = NumberFormatters.formatSignedPercent(displayResPct)
                    )
                }

                if (state.chartMode != ChartSeriesMode.RESERVES) {
                    SeriesLegendItem(
                        color = ExchangeCyan,
                        label = "FX:",
                        value = NumberFormatters.formatCurrency(displayFx),
                        pct = NumberFormatters.formatSignedPercent(displayFxPct)
                    )
                    SeriesLegendItem(
                        color = ParallelAmber,
                        label = "Par:",
                        value = NumberFormatters.formatCurrency(displayParallel),
                        pct = "+${NumberFormatters.formatEditableDecimal(displayGapPct)}%"
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartModeChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) TerminalSurfaceHighlight else TerminalSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor.copy(alpha = 0.7f) else TerminalBorder
        )
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SeriesLegendItem(
    color: Color,
    label: String,
    value: String,
    pct: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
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
            style = MonoSmallStyle,
            color = TextPrimary
        )
        Text(
            text = "($pct)",
            style = MonoSmallStyle.copy(fontSize = 11.sp),
            color = color
        )
    }
}

private fun DrawScope.drawTerminalChart(
    points: List<ChartPoint>,
    mode: ChartSeriesMode,
    initialReserves: Double,
    initialExchange: Double,
    criticalReservesThreshold: Double,
    exchangeBandEnabled: Boolean,
    exchangeBandFloor: Double,
    exchangeBandCeiling: Double,
    inspectedIndex: Int?,
    textMeasurer: TextMeasurer
) {
    val labelReserveWidth = 56.dp.toPx()
    val chartWidth = (size.width - labelReserveWidth).coerceAtLeast(10f)
    val chartHeight = size.height

    val baseRes = initialReserves.coerceAtLeast(0.01)
    val baseFx = initialExchange.coerceAtLeast(0.01)

    val seriesAValues: List<Double>
    val seriesBValues: List<Double>
    val seriesParallelValues: List<Double>
    val baselineValue: Double
    val isPercentScale: Boolean

    when (mode) {
        ChartSeriesMode.BOTH -> {
            seriesAValues = points.map { ((it.reserves - baseRes) / baseRes) * 100.0 }
            seriesBValues = points.map { ((it.exchangeRate - baseFx) / baseFx) * 100.0 }
            seriesParallelValues = points.map { ((it.parallelExchangeRate - baseFx) / baseFx) * 100.0 }
            baselineValue = 0.0
            isPercentScale = true
        }
        ChartSeriesMode.RESERVES -> {
            seriesAValues = points.map { it.reserves }
            seriesBValues = emptyList()
            seriesParallelValues = emptyList()
            baselineValue = initialReserves
            isPercentScale = false
        }
        ChartSeriesMode.EXCHANGE_RATE -> {
            seriesAValues = emptyList()
            seriesBValues = points.map { it.exchangeRate }
            seriesParallelValues = points.map { it.parallelExchangeRate }
            baselineValue = initialExchange
            isPercentScale = false
        }
    }

    val extraRef = buildList {
        if (mode == ChartSeriesMode.RESERVES && criticalReservesThreshold > 0.0) {
            add(criticalReservesThreshold)
        }
        if (mode == ChartSeriesMode.EXCHANGE_RATE && exchangeBandEnabled) {
            add(exchangeBandFloor)
            add(exchangeBandCeiling)
        }
    }
    val allValues = (seriesAValues + seriesBValues + seriesParallelValues + baselineValue + extraRef)
    val rawMin = allValues.minOrNull() ?: 0.0
    val rawMax = allValues.maxOrNull() ?: 1.0
    val rawSpan = (rawMax - rawMin).let { if (it < 0.5) 2.0 else it }
    val paddedMin = rawMin - rawSpan * 0.12
    val paddedMax = rawMax + rawSpan * 0.12
    val paddedSpan = (paddedMax - paddedMin).coerceAtLeast(0.01)

    fun mapY(value: Double): Float {
        val ratio = ((value - paddedMin) / paddedSpan).toFloat()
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
        val tickVal = paddedMax - (paddedSpan * fraction)

        drawLine(
            color = TerminalBorder.copy(alpha = 0.55f),
            start = Offset(0f, y),
            end = Offset(chartWidth, y),
            strokeWidth = 1.dp.toPx()
        )

        val tickLabel = if (isPercentScale) {
            val formatted = NumberFormatters.formatEditableDecimal(tickVal)
            if (tickVal > 0.05) "+$formatted%" else "$formatted%"
        } else {
            NumberFormatters.formatCurrency(tickVal)
        }
        val measured = textMeasurer.measure(tickLabel, style = axisTextStyle)
        val labelY = (y - measured.size.height / 2f)
            .coerceIn(0f, (chartHeight - measured.size.height).coerceAtLeast(0f))
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(chartWidth + 6.dp.toPx(), labelY)
        )
    }

    val baseY = mapY(baselineValue)
    drawLine(
        color = TextMuted.copy(alpha = 0.65f),
        start = Offset(0f, baseY),
        end = Offset(chartWidth, baseY),
        strokeWidth = 1.2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    )

    if (mode == ChartSeriesMode.RESERVES && criticalReservesThreshold > 0.0) {
        val critY = mapY(criticalReservesThreshold)
        drawLine(
            color = LossCrimson.copy(alpha = 0.8f),
            start = Offset(0f, critY),
            end = Offset(chartWidth, critY),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        )
        val critMeasured = textMeasurer.measure(
            text = "CRÍTICO",
            style = axisTextStyle.copy(color = LossCrimson, fontSize = 9.sp)
        )
        drawText(
            textLayoutResult = critMeasured,
            topLeft = Offset(4.dp.toPx(), (critY - critMeasured.size.height - 2.dp.toPx()).coerceAtLeast(0f))
        )
    }

    if (exchangeBandEnabled && mode != ChartSeriesMode.RESERVES) {
        val ceilingPlotVal = if (isPercentScale) {
            ((exchangeBandCeiling - baseFx) / baseFx) * 100.0
        } else {
            exchangeBandCeiling
        }
        val floorPlotVal = if (isPercentScale) {
            ((exchangeBandFloor - baseFx) / baseFx) * 100.0
        } else {
            exchangeBandFloor
        }

        if (ceilingPlotVal in paddedMin..paddedMax) {
            val ceilY = mapY(ceilingPlotVal)
            drawLine(
                color = LossCrimson.copy(alpha = 0.78f),
                start = Offset(0f, ceilY),
                end = Offset(chartWidth, ceilY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 5f))
            )
            val ceilMeasured = textMeasurer.measure(
                text = "TECHO",
                style = axisTextStyle.copy(color = LossCrimson, fontSize = 9.sp)
            )
            drawText(
                textLayoutResult = ceilMeasured,
                topLeft = Offset(4.dp.toPx(), (ceilY + 2.dp.toPx()).coerceAtMost((chartHeight - ceilMeasured.size.height).coerceAtLeast(0f)))
            )
        }

        if (floorPlotVal in paddedMin..paddedMax) {
            val floorY = mapY(floorPlotVal)
            drawLine(
                color = GainEmerald.copy(alpha = 0.78f),
                start = Offset(0f, floorY),
                end = Offset(chartWidth, floorY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 5f))
            )
            val floorMeasured = textMeasurer.measure(
                text = "PISO",
                style = axisTextStyle.copy(color = GainEmerald, fontSize = 9.sp)
            )
            drawText(
                textLayoutResult = floorMeasured,
                topLeft = Offset(4.dp.toPx(), (floorY - floorMeasured.size.height - 2.dp.toPx()).coerceAtLeast(0f))
            )
        }
    }

    if (seriesAValues.isNotEmpty()) {
        drawSeries(
            values = seriesAValues,
            chartWidth = chartWidth,
            chartHeight = chartHeight,
            mapY = ::mapY,
            lineColor = ReservesGold,
            fillArea = mode != ChartSeriesMode.BOTH,
            inspectedIndex = inspectedIndex
        )
    }

    if (seriesBValues.isNotEmpty()) {
        drawSeries(
            values = seriesBValues,
            chartWidth = chartWidth,
            chartHeight = chartHeight,
            mapY = ::mapY,
            lineColor = ExchangeCyan,
            fillArea = mode != ChartSeriesMode.BOTH,
            inspectedIndex = inspectedIndex
        )
    }

    if (seriesParallelValues.isNotEmpty()) {
        drawSeries(
            values = seriesParallelValues,
            chartWidth = chartWidth,
            chartHeight = chartHeight,
            mapY = ::mapY,
            lineColor = ParallelAmber,
            fillArea = false,
            inspectedIndex = inspectedIndex,
            isDashed = true
        )
    }

    if (inspectedIndex != null && points.size > 1 && inspectedIndex in points.indices) {
        val stepX = chartWidth / max(1, points.size - 1)
        val crossX = inspectedIndex * stepX
        drawLine(
            color = TextPrimary.copy(alpha = 0.55f),
            start = Offset(crossX, 0f),
            end = Offset(crossX, chartHeight),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )
    }
}

private fun DrawScope.drawSeries(
    values: List<Double>,
    chartWidth: Float,
    chartHeight: Float,
    mapY: (Double) -> Float,
    lineColor: Color,
    fillArea: Boolean,
    inspectedIndex: Int?,
    isDashed: Boolean = false
) {
    if (values.isEmpty()) return

    val coords = if (values.size == 1) {
        val y = mapY(values.first())
        listOf(Offset(0f, y), Offset(chartWidth * 0.15f, y))
    } else {
        val stepX = chartWidth / max(1, values.size - 1)
        values.mapIndexed { index, v ->
            Offset(index * stepX, mapY(v))
        }
    }

    val linePath = Path().apply {
        moveTo(coords.first().x, coords.first().y)
        for (i in 1 until coords.size) {
            lineTo(coords[i].x, coords[i].y)
        }
    }

    if (fillArea && coords.size >= 2) {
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
                    lineColor.copy(alpha = 0.28f),
                    lineColor.copy(alpha = 0.0f)
                )
            )
        )
    }

    drawPath(
        path = linePath,
        color = lineColor,
        style = Stroke(
            width = if (isDashed) 2.0.dp.toPx() else 2.4.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = if (isDashed) PathEffect.dashPathEffect(floatArrayOf(12f, 7f)) else null
        )
    )

    val last = coords.last()
    drawCircle(
        color = lineColor.copy(alpha = 0.25f),
        radius = 8.dp.toPx(),
        center = last
    )
    drawCircle(
        color = lineColor,
        radius = 3.8.dp.toPx(),
        center = last
    )

    if (inspectedIndex != null && inspectedIndex in coords.indices && values.size > 1) {
        val focus = coords[inspectedIndex]
        drawCircle(
            color = lineColor.copy(alpha = 0.35f),
            radius = 10.dp.toPx(),
            center = focus
        )
        drawCircle(
            color = TextPrimary,
            radius = 4.5.dp.toPx(),
            center = focus
        )
        drawCircle(
            color = lineColor,
            radius = 2.5.dp.toPx(),
            center = focus
        )
    }
}
