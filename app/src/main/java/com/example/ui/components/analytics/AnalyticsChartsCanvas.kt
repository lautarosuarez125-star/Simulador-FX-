package com.example.ui.components.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnalyticsChartPoint
import com.example.model.OhlcCandle
import com.example.ui.theme.DebtViolet
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.ParallelAmber
import com.example.ui.theme.ReservesGold
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private fun Modifier.analyticsChartTouchGestures(
    itemCount: Int,
    canvasWidthPx: Float,
    labelReservePx: Float,
    onSelectIndex: (Int) -> Unit,
    onZoomPan: (zoomFactor: Float, panDeltaFraction: Float) -> Unit
): Modifier = this.pointerInput(itemCount, canvasWidthPx) {
    if (itemCount <= 0) return@pointerInput
    val plotWidth = (canvasWidthPx - labelReservePx).coerceAtLeast(10f)
    awaitEachGesture {
        val firstDown = awaitFirstDown(requireUnconsumed = false)
        fun mapXToIndex(x: Float): Int {
            if (itemCount <= 1) return 0
            val ratio = (x.coerceIn(0f, plotWidth)) / plotWidth
            return (ratio * (itemCount - 1)).roundToInt().coerceIn(0, itemCount - 1)
        }
        onSelectIndex(mapXToIndex(firstDown.position.x))
        do {
            val event = awaitPointerEvent()
            val pressed = event.changes.count { it.pressed }
            if (pressed >= 2) {
                val zoomChange = event.calculateZoom()
                val pan = event.calculatePan()
                if (abs(zoomChange - 1f) > 0.01f || abs(pan.x) > 1f) {
                    val panFraction = pan.x / plotWidth
                    onZoomPan(zoomChange, panFraction)
                    event.changes.forEach { it.consume() }
                }
            } else if (pressed == 1) {
                val activeChange = event.changes.firstOrNull { it.pressed }
                if (activeChange != null) {
                    onSelectIndex(mapXToIndex(activeChange.position.x))
                    activeChange.consume()
                }
            }
        } while (event.changes.any { it.pressed })
    }
}

@Composable
fun FxCandlesAndGapPanel(
    candles: List<OhlcCandle>,
    inspectedIndex: Int?,
    exchangeBandEnabled: Boolean,
    exchangeBandFloor: Double,
    exchangeBandCeiling: Double,
    mainHeight: Dp,
    subHeight: Dp,
    onSelectIndex: (Int) -> Unit,
    onZoomPan: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelReservePx = with(density) { 54.dp.toPx() }
    var canvasWidthPx by remember { mutableStateOf(0f) }
    val safeInspected = inspectedIndex?.coerceIn(0, (candles.size - 1).coerceAtLeast(0))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(mainHeight)
                .clip(RoundedCornerShape(10.dp))
                .background(TerminalObsidian)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasWidthPx = it.width.toFloat() }
                    .analyticsChartTouchGestures(
                        itemCount = candles.size,
                        canvasWidthPx = canvasWidthPx,
                        labelReservePx = labelReservePx,
                        onSelectIndex = onSelectIndex,
                        onZoomPan = onZoomPan
                    )
            ) {
                drawFxCandlesChart(
                    candles = candles,
                    inspectedIndex = safeInspected,
                    exchangeBandEnabled = exchangeBandEnabled,
                    exchangeBandFloor = exchangeBandFloor,
                    exchangeBandCeiling = exchangeBandCeiling,
                    textMeasurer = textMeasurer
                )
            }
            if (candles.size <= 1) {
                EmptyAnalyticsOverlay("Lanza los dados para formar velas OHLC y bandas de volatilidad ±2σ.")
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(subHeight)
                .clip(RoundedCornerShape(10.dp))
                .background(TerminalObsidian)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .analyticsChartTouchGestures(
                        itemCount = candles.size,
                        canvasWidthPx = canvasWidthPx,
                        labelReservePx = labelReservePx,
                        onSelectIndex = onSelectIndex,
                        onZoomPan = onZoomPan
                    )
            ) {
                drawGapHistogramSubPanel(
                    candles = candles,
                    inspectedIndex = safeInspected,
                    textMeasurer = textMeasurer
                )
            }
            Text(
                text = "BRECHA CAMBIARIA (%)",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = ParallelAmber.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.TopStart)
            )
        }
    }
}

@Composable
fun ReservesCompositionPanel(
    points: List<AnalyticsChartPoint>,
    inspectedIndex: Int?,
    criticalThreshold: Double,
    chartHeight: Dp,
    onSelectIndex: (Int) -> Unit,
    onZoomPan: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelReservePx = with(density) { 54.dp.toPx() }
    var canvasWidthPx by remember { mutableStateOf(0f) }
    val safeInspected = inspectedIndex?.coerceIn(0, (points.size - 1).coerceAtLeast(0))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(chartHeight)
            .clip(RoundedCornerShape(10.dp))
            .background(TerminalObsidian)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasWidthPx = it.width.toFloat() }
                .analyticsChartTouchGestures(
                    itemCount = points.size,
                    canvasWidthPx = canvasWidthPx,
                    labelReservePx = labelReservePx,
                    onSelectIndex = onSelectIndex,
                    onZoomPan = onZoomPan
                )
        ) {
            drawReservesStackedChart(
                points = points,
                inspectedIndex = safeInspected,
                criticalThreshold = criticalThreshold,
                textMeasurer = textMeasurer
            )
        }
        if (points.size <= 1) {
            EmptyAnalyticsOverlay("Activa módulos o lanza dados para ver reservas netas, oro, encajes y swaps.")
        }
    }
}

@Composable
fun CarryRemInflationPanel(
    points: List<AnalyticsChartPoint>,
    inspectedIndex: Int?,
    mainHeight: Dp,
    subHeight: Dp,
    onSelectIndex: (Int) -> Unit,
    onZoomPan: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelReservePx = with(density) { 54.dp.toPx() }
    var canvasWidthPx by remember { mutableStateOf(0f) }
    val safeInspected = inspectedIndex?.coerceIn(0, (points.size - 1).coerceAtLeast(0))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(mainHeight)
                .clip(RoundedCornerShape(10.dp))
                .background(TerminalObsidian)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasWidthPx = it.width.toFloat() }
                    .analyticsChartTouchGestures(
                        itemCount = points.size,
                        canvasWidthPx = canvasWidthPx,
                        labelReservePx = labelReservePx,
                        onSelectIndex = onSelectIndex,
                        onZoomPan = onZoomPan
                    )
            ) {
                drawCarryAndTcrChart(
                    points = points,
                    inspectedIndex = safeInspected,
                    textMeasurer = textMeasurer
                )
            }
            if (points.size <= 1) {
                EmptyAnalyticsOverlay("Lanza los dados para comparar Carry Trade, Inflación y Tipo de Cambio Real.")
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(subHeight)
                .clip(RoundedCornerShape(10.dp))
                .background(TerminalObsidian)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .analyticsChartTouchGestures(
                        itemCount = points.size,
                        canvasWidthPx = canvasWidthPx,
                        labelReservePx = labelReservePx,
                        onSelectIndex = onSelectIndex,
                        onZoomPan = onZoomPan
                    )
            ) {
                drawRemSurpriseSubPanel(
                    points = points,
                    inspectedIndex = safeInspected,
                    textMeasurer = textMeasurer
                )
            }
            Text(
                text = "SORPRESA REM vs DADO 2",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = ReservesGold.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.TopStart)
            )
        }
    }
}

@Composable
private fun EmptyAnalyticsOverlay(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = TerminalSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, TerminalBorder)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

private fun DrawScope.drawHorizontalGrid(
    chartWidth: Float,
    chartHeight: Float,
    paddedMin: Double,
    paddedMax: Double,
    textMeasurer: TextMeasurer,
    formatter: (Double) -> String
) {
    val axisTextStyle = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontSize = 9.5.sp,
        color = TextMuted
    )
    val span = (paddedMax - paddedMin).coerceAtLeast(0.01)
    val gridSteps = 3
    for (i in 0..gridSteps) {
        val fraction = i.toFloat() / gridSteps.toFloat()
        val y = chartHeight * fraction
        val tickVal = paddedMax - (span * fraction)
        drawLine(
            color = TerminalBorder.copy(alpha = 0.5f),
            start = Offset(0f, y),
            end = Offset(chartWidth, y),
            strokeWidth = 1.dp.toPx()
        )
        val measured = textMeasurer.measure(formatter(tickVal), style = axisTextStyle)
        val labelY = (y - measured.size.height / 2f)
            .coerceIn(0f, (chartHeight - measured.size.height).coerceAtLeast(0f))
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(chartWidth + 6.dp.toPx(), labelY)
        )
    }
}

private fun DrawScope.drawFxCandlesChart(
    candles: List<OhlcCandle>,
    inspectedIndex: Int?,
    exchangeBandEnabled: Boolean,
    exchangeBandFloor: Double,
    exchangeBandCeiling: Double,
    textMeasurer: TextMeasurer
) {
    if (candles.isEmpty()) return
    val labelReserveWidth = 54.dp.toPx()
    val chartWidth = (size.width - labelReserveWidth).coerceAtLeast(10f)
    val chartHeight = size.height

    val extras = buildList {
        if (exchangeBandEnabled) {
            add(exchangeBandFloor)
            add(exchangeBandCeiling)
        }
        candles.forEach {
            add(it.bandUpper)
            add(it.bandLower)
            add(it.parallelFx)
            it.rofexAnchorFx?.let { anchor -> add(anchor) }
        }
    }
    val allVals = candles.flatMap { listOf(it.low, it.high) } + extras
    val rawMin = allVals.minOrNull() ?: 0.0
    val rawMax = allVals.maxOrNull() ?: 1.0
    val rawSpan = (rawMax - rawMin).let { if (it < 0.5) 2.0 else it }
    val paddedMin = (rawMin - rawSpan * 0.12).coerceAtLeast(0.0)
    val paddedMax = rawMax + rawSpan * 0.12
    val paddedSpan = (paddedMax - paddedMin).coerceAtLeast(0.01)

    fun mapY(v: Double): Float {
        val ratio = ((v - paddedMin) / paddedSpan).toFloat().coerceIn(0f, 1f)
        return chartHeight - (ratio * chartHeight)
    }

    drawHorizontalGrid(chartWidth, chartHeight, paddedMin, paddedMax, textMeasurer) {
        NumberFormatters.formatCurrency(it)
    }

    val slotWidth = if (candles.size <= 1) chartWidth * 0.3f else chartWidth / max(1, candles.size - 1)
    fun xOf(index: Int): Float = if (candles.size == 1) chartWidth * 0.15f else index * slotWidth

    // Volatility envelope (+/- 2 sigma)
    if (candles.size >= 2) {
        val envelopePath = Path().apply {
            moveTo(xOf(0), mapY(candles.first().bandUpper))
            for (i in 1 until candles.size) {
                lineTo(xOf(i), mapY(candles[i].bandUpper))
            }
            for (i in candles.lastIndex downTo 0) {
                lineTo(xOf(i), mapY(candles[i].bandLower))
            }
            close()
        }
        drawPath(
            path = envelopePath,
            color = ExchangeCyan.copy(alpha = 0.09f)
        )
        val meanPath = Path().apply {
            moveTo(xOf(0), mapY(candles.first().rollingMean))
            for (i in 1 until candles.size) lineTo(xOf(i), mapY(candles[i].rollingMean))
        }
        drawPath(
            path = meanPath,
            color = TextSecondary.copy(alpha = 0.5f),
            style = Stroke(
                width = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )
        )
    }

    // Exchange band floor & ceiling
    if (exchangeBandEnabled) {
        if (exchangeBandCeiling in paddedMin..paddedMax) {
            val ceilY = mapY(exchangeBandCeiling)
            drawLine(
                color = LossCrimson.copy(alpha = 0.65f),
                start = Offset(0f, ceilY),
                end = Offset(chartWidth, ceilY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f))
            )
        }
        if (exchangeBandFloor in paddedMin..paddedMax) {
            val floorY = mapY(exchangeBandFloor)
            drawLine(
                color = GainEmerald.copy(alpha = 0.65f),
                start = Offset(0f, floorY),
                end = Offset(chartWidth, floorY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f))
            )
        }
    }

    // Parallel FX line
    if (candles.size >= 2) {
        val parPath = Path().apply {
            moveTo(xOf(0), mapY(candles.first().parallelFx))
            for (i in 1 until candles.size) lineTo(xOf(i), mapY(candles[i].parallelFx))
        }
        drawPath(
            path = parPath,
            color = ParallelAmber.copy(alpha = 0.85f),
            style = Stroke(
                width = 1.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
            )
        )
    }

    // OHLC Candlesticks
    val bodyWidth = (slotWidth * 0.52f).coerceIn(4.dp.toPx(), 16.dp.toPx())
    candles.forEachIndexed { idx, c ->
        val cx = xOf(idx)
        val isDepreciation = c.close >= c.open
        val candleColor = if (isDepreciation) LossCrimson else GainEmerald
        val highY = mapY(c.high)
        val lowY = mapY(c.low)
        val openY = mapY(c.open)
        val closeY = mapY(c.close)

        drawLine(
            color = candleColor.copy(alpha = 0.9f),
            start = Offset(cx, highY),
            end = Offset(cx, lowY),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        val topY = min(openY, closeY)
        val rawBodyHeight = abs(closeY - openY)
        val bodyHeight = max(rawBodyHeight, 2.5.dp.toPx())
        drawRoundRect(
            color = candleColor,
            topLeft = Offset((cx - bodyWidth / 2f).coerceAtLeast(0f), topY),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )

        c.rofexAnchorFx?.let { anchor ->
            drawCircle(
                color = ReservesGold,
                radius = 3.dp.toPx(),
                center = Offset(cx, mapY(anchor))
            )
        }

        if (c.eventBadge != null) {
            drawCircle(
                color = ReservesGold,
                radius = 2.6.dp.toPx(),
                center = Offset(cx, (highY - 5.dp.toPx()).coerceAtLeast(3.dp.toPx()))
            )
        }
    }

    if (inspectedIndex != null && inspectedIndex in candles.indices) {
        val fx = xOf(inspectedIndex)
        drawLine(
            color = TextPrimary.copy(alpha = 0.6f),
            start = Offset(fx, 0f),
            end = Offset(fx, chartHeight),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
        )
        val focusY = mapY(candles[inspectedIndex].close)
        drawCircle(color = TextPrimary, radius = 4.5.dp.toPx(), center = Offset(fx, focusY))
        drawCircle(color = ExchangeCyan, radius = 2.5.dp.toPx(), center = Offset(fx, focusY))
    }
}

private fun DrawScope.drawGapHistogramSubPanel(
    candles: List<OhlcCandle>,
    inspectedIndex: Int?,
    textMeasurer: TextMeasurer
) {
    if (candles.isEmpty()) return
    val labelReserveWidth = 54.dp.toPx()
    val chartWidth = (size.width - labelReserveWidth).coerceAtLeast(10f)
    val chartHeight = size.height

    val maxGap = (candles.maxOfOrNull { it.gapPct } ?: 0.0).coerceAtLeast(10.0) * 1.15
    drawHorizontalGrid(chartWidth, chartHeight, 0.0, maxGap, textMeasurer) {
        "${NumberFormatters.formatEditableDecimal(it)}%"
    }

    val slotWidth = if (candles.size <= 1) chartWidth * 0.3f else chartWidth / max(1, candles.size - 1)
    val barWidth = (slotWidth * 0.48f).coerceIn(3.dp.toPx(), 14.dp.toPx())

    candles.forEachIndexed { idx, c ->
        val cx = if (candles.size == 1) chartWidth * 0.15f else idx * slotWidth
        val ratio = (c.gapPct / maxGap).toFloat().coerceIn(0f, 1f)
        val barH = (chartHeight * ratio).coerceAtLeast(2.dp.toPx())
        val barColor = if (c.gapPct >= 20.0) ParallelAmber else ExchangeCyan.copy(alpha = 0.78f)
        drawRoundRect(
            color = if (inspectedIndex == idx) TextPrimary else barColor,
            topLeft = Offset((cx - barWidth / 2f).coerceAtLeast(0f), chartHeight - barH),
            size = Size(barWidth, barH),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }

    if (inspectedIndex != null && inspectedIndex in candles.indices) {
        val fx = if (candles.size == 1) chartWidth * 0.15f else inspectedIndex * slotWidth
        drawLine(
            color = TextPrimary.copy(alpha = 0.55f),
            start = Offset(fx, 0f),
            end = Offset(fx, chartHeight),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
        )
    }
}

private fun DrawScope.drawReservesStackedChart(
    points: List<AnalyticsChartPoint>,
    inspectedIndex: Int?,
    criticalThreshold: Double,
    textMeasurer: TextMeasurer
) {
    if (points.isEmpty()) return
    val labelReserveWidth = 54.dp.toPx()
    val chartWidth = (size.width - labelReserveWidth).coerceAtLeast(10f)
    val chartHeight = size.height

    val maxGross = points.maxOfOrNull { it.grossReservesUsd } ?: 100.0
    val maxDebt = points.maxOfOrNull { it.totalDebtUsd } ?: 0.0
    val rawMax = max(maxGross, max(maxDebt, criticalThreshold)).coerceAtLeast(25.0)
    val paddedMax = rawMax * 1.12

    fun mapY(v: Double): Float {
        val ratio = (v / paddedMax).toFloat().coerceIn(0f, 1f)
        return chartHeight - (ratio * chartHeight)
    }

    drawHorizontalGrid(chartWidth, chartHeight, 0.0, paddedMax, textMeasurer) {
        NumberFormatters.formatCurrency(it)
    }

    val slotWidth = if (points.size <= 1) chartWidth * 0.3f else chartWidth / max(1, points.size - 1)
    fun xOf(idx: Int): Float = if (points.size == 1) chartWidth * 0.15f else idx * slotWidth

    // Compute stacked cumulative curves: OwnNet -> +Gold -> +Transitory -> +Swaps (Gross)
    val yLayer1 = points.map { it.ownNetLiquidUsd }
    val yLayer2 = points.map { it.ownNetLiquidUsd + it.goldSdrUsd }
    val yLayer3 = points.map { it.ownNetLiquidUsd + it.goldSdrUsd + it.transitoryUsd }
    val yLayer4 = points.map { it.ownNetLiquidUsd + it.goldSdrUsd + it.transitoryUsd + it.swapsUsd }

    if (points.size >= 2) {
        drawStackedBand(List(points.size) { 0.0 }, yLayer1, ::xOf, ::mapY, GainEmerald, 0.35f)
        drawStackedBand(yLayer1, yLayer2, ::xOf, ::mapY, ReservesGold, 0.38f)
        drawStackedBand(yLayer2, yLayer3, ::xOf, ::mapY, DebtViolet, 0.35f)
        drawStackedBand(yLayer3, yLayer4, ::xOf, ::mapY, ExchangeCyan, 0.38f)

        // Gross total top edge stroke
        val grossPath = Path().apply {
            moveTo(xOf(0), mapY(yLayer4.first()))
            for (i in 1 until points.size) lineTo(xOf(i), mapY(yLayer4[i]))
        }
        drawPath(
            path = grossPath,
            color = TextPrimary.copy(alpha = 0.85f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Total Debt dashed overlay
        if (maxDebt > 0.1) {
            val debtPath = Path().apply {
                moveTo(xOf(0), mapY(points.first().totalDebtUsd))
                for (i in 1 until points.size) lineTo(xOf(i), mapY(points[i].totalDebtUsd))
            }
            drawPath(
                path = debtPath,
                color = LossCrimson,
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                )
            )
        }
    }

    if (criticalThreshold > 0.1 && criticalThreshold <= paddedMax) {
        val critY = mapY(criticalThreshold)
        drawLine(
            color = LossCrimson.copy(alpha = 0.6f),
            start = Offset(0f, critY),
            end = Offset(chartWidth, critY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f))
        )
    }

    if (inspectedIndex != null && inspectedIndex in points.indices) {
        val fx = xOf(inspectedIndex)
        drawLine(
            color = TextPrimary.copy(alpha = 0.6f),
            start = Offset(fx, 0f),
            end = Offset(fx, chartHeight),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
        )
        listOf(
            yLayer1[inspectedIndex] to GainEmerald,
            yLayer4[inspectedIndex] to ExchangeCyan
        ).forEach { (valUsd, clr) ->
            val cy = mapY(valUsd)
            drawCircle(color = TextPrimary, radius = 4.dp.toPx(), center = Offset(fx, cy))
            drawCircle(color = clr, radius = 2.2.dp.toPx(), center = Offset(fx, cy))
        }
    }
}

private fun DrawScope.drawStackedBand(
    lowerVals: List<Double>,
    upperVals: List<Double>,
    xOf: (Int) -> Float,
    mapY: (Double) -> Float,
    color: Color,
    alpha: Float
) {
    if (upperVals.size < 2) return
    val bandPath = Path().apply {
        moveTo(xOf(0), mapY(upperVals.first()))
        for (i in 1 until upperVals.size) {
            lineTo(xOf(i), mapY(upperVals[i]))
        }
        for (i in lowerVals.lastIndex downTo 0) {
            lineTo(xOf(i), mapY(lowerVals[i]))
        }
        close()
    }
    drawPath(
        path = bandPath,
        brush = Brush.verticalGradient(
            colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.4f))
        )
    )
    val upperEdge = Path().apply {
        moveTo(xOf(0), mapY(upperVals.first()))
        for (i in 1 until upperVals.size) lineTo(xOf(i), mapY(upperVals[i]))
    }
    drawPath(
        path = upperEdge,
        color = color.copy(alpha = 0.85f),
        style = Stroke(width = 1.4.dp.toPx())
    )
}

private fun DrawScope.drawCarryAndTcrChart(
    points: List<AnalyticsChartPoint>,
    inspectedIndex: Int?,
    textMeasurer: TextMeasurer
) {
    if (points.isEmpty()) return
    val labelReserveWidth = 54.dp.toPx()
    val chartWidth = (size.width - labelReserveWidth).coerceAtLeast(10f)
    val chartHeight = size.height

    val allVals = points.flatMap { listOf(it.carryIndex, it.inflationIndex, it.realExchangeIndex) } + 100.0
    val rawMin = allVals.minOrNull() ?: 80.0
    val rawMax = allVals.maxOrNull() ?: 120.0
    val span = (rawMax - rawMin).let { if (it < 8.0) 16.0 else it }
    val paddedMin = rawMin - span * 0.12
    val paddedMax = rawMax + span * 0.12
    val paddedSpan = (paddedMax - paddedMin).coerceAtLeast(0.01)

    fun mapY(v: Double): Float {
        val ratio = ((v - paddedMin) / paddedSpan).toFloat().coerceIn(0f, 1f)
        return chartHeight - (ratio * chartHeight)
    }

    drawHorizontalGrid(chartWidth, chartHeight, paddedMin, paddedMax, textMeasurer) {
        NumberFormatters.formatEditableDecimal(it)
    }

    val baseY = mapY(100.0)
    drawLine(
        color = TextMuted.copy(alpha = 0.6f),
        start = Offset(0f, baseY),
        end = Offset(chartWidth, baseY),
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
    )

    val slotWidth = if (points.size <= 1) chartWidth * 0.3f else chartWidth / max(1, points.size - 1)
    fun xOf(idx: Int): Float = if (points.size == 1) chartWidth * 0.15f else idx * slotWidth

    if (points.size >= 2) {
        drawSimpleCurve(points.map { it.carryIndex }, ::xOf, ::mapY, GainEmerald, dashed = false)
        drawSimpleCurve(points.map { it.inflationIndex }, ::xOf, ::mapY, LossCrimson, dashed = false)
        drawSimpleCurve(points.map { it.realExchangeIndex }, ::xOf, ::mapY, ExchangeCyan, dashed = true)
    }

    if (inspectedIndex != null && inspectedIndex in points.indices) {
        val fx = xOf(inspectedIndex)
        drawLine(
            color = TextPrimary.copy(alpha = 0.6f),
            start = Offset(fx, 0f),
            end = Offset(fx, chartHeight),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
        )
        val pt = points[inspectedIndex]
        listOf(
            pt.carryIndex to GainEmerald,
            pt.inflationIndex to LossCrimson,
            pt.realExchangeIndex to ExchangeCyan
        ).forEach { (value, clr) ->
            val cy = mapY(value)
            drawCircle(color = TextPrimary, radius = 4.dp.toPx(), center = Offset(fx, cy))
            drawCircle(color = clr, radius = 2.2.dp.toPx(), center = Offset(fx, cy))
        }
    }
}

private fun DrawScope.drawSimpleCurve(
    values: List<Double>,
    xOf: (Int) -> Float,
    mapY: (Double) -> Float,
    color: Color,
    dashed: Boolean
) {
    val path = Path().apply {
        moveTo(xOf(0), mapY(values.first()))
        for (i in 1 until values.size) lineTo(xOf(i), mapY(values[i]))
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 6f)) else null
        )
    )
}

private fun DrawScope.drawRemSurpriseSubPanel(
    points: List<AnalyticsChartPoint>,
    inspectedIndex: Int?,
    textMeasurer: TextMeasurer
) {
    if (points.isEmpty()) return
    val labelReserveWidth = 54.dp.toPx()
    val chartWidth = (size.width - labelReserveWidth).coerceAtLeast(10f)
    val chartHeight = size.height

    val maxAbs = points.maxOfOrNull { max(abs(it.actualFxDie), abs(it.remExpectedFxDie)) }
        ?.coerceAtLeast(2.0) ?: 4.0
    val bound = maxAbs * 1.2
    fun mapY(v: Double): Float {
        val ratio = ((v + bound) / (bound * 2.0)).toFloat().coerceIn(0f, 1f)
        return chartHeight - (ratio * chartHeight)
    }

    drawHorizontalGrid(chartWidth, chartHeight, -bound, bound, textMeasurer) {
        NumberFormatters.formatDieFace(it)
    }

    val zeroY = mapY(0.0)
    drawLine(
        color = TextMuted.copy(alpha = 0.65f),
        start = Offset(0f, zeroY),
        end = Offset(chartWidth, zeroY),
        strokeWidth = 1.dp.toPx()
    )

    val slotWidth = if (points.size <= 1) chartWidth * 0.3f else chartWidth / max(1, points.size - 1)
    val barWidth = (slotWidth * 0.45f).coerceIn(3.dp.toPx(), 12.dp.toPx())

    points.forEachIndexed { idx, pt ->
        val cx = if (points.size == 1) chartWidth * 0.15f else idx * slotWidth
        val valY = mapY(pt.actualFxDie)
        val top = min(zeroY, valY)
        val h = abs(valY - zeroY).coerceAtLeast(2.dp.toPx())
        val barColor = if (pt.actualFxDie >= 0.0) LossCrimson.copy(alpha = 0.85f) else GainEmerald.copy(alpha = 0.85f)
        drawRoundRect(
            color = if (inspectedIndex == idx) TextPrimary else barColor,
            topLeft = Offset((cx - barWidth / 2f).coerceAtLeast(0f), top),
            size = Size(barWidth, h),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        // REM expected marker
        val remY = mapY(pt.remExpectedFxDie)
        drawCircle(
            color = ReservesGold,
            radius = 2.8.dp.toPx(),
            center = Offset(cx, remY)
        )
    }

    if (inspectedIndex != null && inspectedIndex in points.indices) {
        val fx = if (points.size == 1) chartWidth * 0.15f else inspectedIndex * slotWidth
        drawLine(
            color = TextPrimary.copy(alpha = 0.55f),
            start = Offset(fx, 0f),
            end = Offset(fx, chartHeight),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
        )
    }
}
