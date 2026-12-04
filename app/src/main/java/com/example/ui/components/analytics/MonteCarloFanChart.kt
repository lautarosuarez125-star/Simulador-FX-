package com.example.ui.components.analytics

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MonteCarloFocusSeries
import com.example.model.MonteCarloHorizon
import com.example.model.MonteCarloResult
import com.example.model.MonteCarloSimCount
import com.example.model.SimulatorUiState
import com.example.ui.theme.DebtViolet
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.GainEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ParallelAmber
import com.example.ui.theme.ParallelAmberContainer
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
fun MonteCarloTabPanel(
    state: SimulatorUiState,
    chartHeight: Dp,
    onRunSimulation: () -> Unit,
    onSelectHorizon: (MonteCarloHorizon) -> Unit,
    onSelectSimCount: (MonteCarloSimCount) -> Unit,
    onSelectFocus: (MonteCarloFocusSeries) -> Unit,
    modifier: Modifier = Modifier
) {
    val mc = state.monteCarlo
    val result = mc.result
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelReservePx = with(density) { 54.dp.toPx() }
    var canvasWidthPx by remember { mutableStateOf(0f) }
    var inspectedOffsetIdx by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(result?.steps?.size) {
        val count = result?.steps?.size ?: 0
        if (count <= 1) {
            inspectedOffsetIdx = null
        } else if (inspectedOffsetIdx != null && inspectedOffsetIdx!! >= count) {
            inspectedOffsetIdx = count - 1
        }
    }

    fun selectAtX(x: Float) {
        val steps = result?.steps ?: return
        if (steps.size <= 1 || canvasWidthPx <= 0f) return
        val plotW = (canvasWidthPx - labelReservePx).coerceAtLeast(10f)
        val ratio = (x.coerceIn(0f, plotW)) / plotW
        inspectedOffsetIdx = (ratio * (steps.size - 1)).roundToInt().coerceIn(0, steps.lastIndex)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Focus Series Toggle + Run Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonteCarloFocusSeries.entries.forEach { series ->
                val selected = mc.focusSeries == series
                val accent = if (series == MonteCarloFocusSeries.RESERVES) ReservesGold else ExchangeCyan
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelectFocus(series) }
                        .testTag("mc_focus_${series.name.lowercase()}"),
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) TerminalSurfaceHighlight else TerminalSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (selected) accent.copy(alpha = 0.75f) else TerminalBorder
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = series.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) TextPrimary else TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(enabled = !mc.isRunning, onClick = onRunSimulation)
                    .testTag("mc_run_button"),
                shape = RoundedCornerShape(9.dp),
                color = if (mc.isStale) ParallelAmberContainer else GainEmeraldContainer,
                border = BorderStroke(
                    1.dp,
                    if (mc.isStale) ParallelAmber.copy(alpha = 0.75f) else GainEmerald.copy(alpha = 0.7f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (mc.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = GainEmerald
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = if (mc.isStale) ParallelAmber else GainEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = if (mc.isStale) "Actualizar" else "Simular",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (mc.isStale) ParallelAmber else GainEmerald
                    )
                }
            }
        }

        // Horizon & Simulation Count Controls
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MonteCarloHorizon.entries.forEach { h ->
                McOptionChip(
                    label = h.label,
                    selected = mc.horizon == h,
                    accent = ExchangeCyan,
                    onClick = { onSelectHorizon(h) },
                    testTag = "mc_horizon_${h.name.lowercase()}"
                )
            }
            MonteCarloSimCount.entries.forEach { c ->
                McOptionChip(
                    label = c.label,
                    selected = mc.simCount == c,
                    accent = DebtViolet,
                    onClick = { onSelectSimCount(c) },
                    testTag = "mc_count_${c.name.lowercase()}"
                )
            }
            if (result != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TerminalSurfaceElevated,
                    border = BorderStroke(1.dp, TerminalBorder)
                ) {
                    Text(
                        text = if (mc.isStale) "Base R#${result.generatedAtRollStep} (desact.)" else "Base R#${result.generatedAtRollStep}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (mc.isStale) ParallelAmber else TextMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Fan Chart Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .clip(RoundedCornerShape(10.dp))
                .background(TerminalObsidian)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            if (result != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvasWidthPx = it.width.toFloat() }
                        .pointerInput(result.steps.size) {
                            detectTapGestures { offset -> selectAtX(offset.x) }
                        }
                        .pointerInput(result.steps.size) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                selectAtX(change.position.x)
                            }
                        }
                ) {
                    drawMonteCarloFanChart(
                        result = result,
                        focus = mc.focusSeries,
                        criticalReservesThreshold = state.config.criticalReservesThreshold,
                        exchangeBandEnabled = state.config.exchangeBandEnabled,
                        exchangeBandFloor = state.config.exchangeBandFloor,
                        exchangeBandCeiling = state.config.exchangeBandCeiling,
                        inspectedIdx = inspectedOffsetIdx,
                        textMeasurer = textMeasurer
                    )
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TerminalSurface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Text(
                            text = if (mc.isRunning) {
                                "Calculando ${mc.simCount.count} trayectorias..."
                            } else {
                                "Presiona Simular para proyectar conos P10 / P50 / P90 con los dados actuales."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Inspected or Terminal Step Percentile Legend
        if (result != null) {
            val activeStep = (inspectedOffsetIdx?.let { result.steps.getOrNull(it) }) ?: result.steps.lastOrNull()
            if (activeStep != null) {
                val p10 = if (mc.focusSeries == MonteCarloFocusSeries.RESERVES) activeStep.resP10 else activeStep.fxP10
                val p50 = if (mc.focusSeries == MonteCarloFocusSeries.RESERVES) activeStep.resP50 else activeStep.fxP50
                val p90 = if (mc.focusSeries == MonteCarloFocusSeries.RESERVES) activeStep.resP90 else activeStep.fxP90
                val p10Color = if (mc.focusSeries == MonteCarloFocusSeries.RESERVES) LossCrimson else GainEmerald
                val p50Color = if (mc.focusSeries == MonteCarloFocusSeries.RESERVES) ReservesGold else ExchangeCyan
                val p90Color = if (mc.focusSeries == MonteCarloFocusSeries.RESERVES) GainEmerald else LossCrimson

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    McLegendPill(TextPrimary, "Horiz.:", "t+${activeStep.stepOffset}")
                    McLegendPill(p10Color, "P10:", NumberFormatters.formatCurrency(p10))
                    McLegendPill(p50Color, "P50:", NumberFormatters.formatCurrency(p50))
                    McLegendPill(p90Color, "P90:", NumberFormatters.formatCurrency(p90))
                }
            }

            // Risk Probability KPI Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                McRiskCard(
                    label = "R. Crítico",
                    value = "${NumberFormatters.formatEditableDecimal(result.criticalReservesProbPct)}%",
                    accent = if (result.criticalReservesProbPct >= 35.0) LossCrimson else ParallelAmber,
                    modifier = Modifier.weight(1f)
                )
                McRiskCard(
                    label = "Piso \$0",
                    value = "${NumberFormatters.formatEditableDecimal(result.zeroReservesProbPct)}%",
                    accent = if (result.zeroReservesProbPct >= 15.0) LossCrimson else GainEmerald,
                    modifier = Modifier.weight(1f)
                )
                McRiskCard(
                    label = "Techo FX",
                    value = "${NumberFormatters.formatEditableDecimal(result.bandCeilingBreachProbPct)}%",
                    accent = if (result.bandCeilingBreachProbPct >= 35.0) ParallelAmber else ExchangeCyan,
                    modifier = Modifier.weight(1f)
                )
                McRiskCard(
                    label = "EMBI P50",
                    value = "${result.medianEmbiBps}",
                    accent = DebtViolet,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun McOptionChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) TerminalSurfaceHighlight else TerminalSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.75f) else TerminalBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) TextPrimary else TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun McLegendPill(color: Color, label: String, value: String) {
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
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Text(text = value, style = MonoSmallStyle.copy(fontSize = 11.sp), color = color)
    }
}

@Composable
private fun McRiskCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = TerminalSurfaceElevated,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = TextMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MonoSmallStyle.copy(fontSize = 11.5.sp),
                color = accent,
                maxLines = 1
            )
        }
    }
}

private fun DrawScope.drawMonteCarloFanChart(
    result: MonteCarloResult,
    focus: MonteCarloFocusSeries,
    criticalReservesThreshold: Double,
    exchangeBandEnabled: Boolean,
    exchangeBandFloor: Double,
    exchangeBandCeiling: Double,
    inspectedIdx: Int?,
    textMeasurer: TextMeasurer
) {
    val steps = result.steps
    if (steps.isEmpty()) return

    val labelReserveWidth = 54.dp.toPx()
    val chartWidth = (size.width - labelReserveWidth).coerceAtLeast(10f)
    val chartHeight = size.height

    val p10Vals = steps.map { if (focus == MonteCarloFocusSeries.RESERVES) it.resP10 else it.fxP10 }
    val p50Vals = steps.map { if (focus == MonteCarloFocusSeries.RESERVES) it.resP50 else it.fxP50 }
    val p90Vals = steps.map { if (focus == MonteCarloFocusSeries.RESERVES) it.resP90 else it.fxP90 }

    val sampleSeries = result.samplePaths.map { path ->
        if (focus == MonteCarloFocusSeries.RESERVES) path.reserves else path.exchange
    }
    val extraRef = buildList {
        if (focus == MonteCarloFocusSeries.RESERVES && criticalReservesThreshold > 0.0) {
            add(criticalReservesThreshold)
        }
        if (focus == MonteCarloFocusSeries.EXCHANGE_RATE && exchangeBandEnabled) {
            add(exchangeBandFloor)
            add(exchangeBandCeiling)
        }
    }
    val allVals = p10Vals + p90Vals + sampleSeries.flatten() + extraRef
    val rawMin = allVals.minOrNull() ?: 0.0
    val rawMax = allVals.maxOrNull() ?: 1.0
    val span = (rawMax - rawMin).let { if (it < 1.0) 4.0 else it }
    val paddedMin = (rawMin - span * 0.10).coerceAtLeast(0.0)
    val paddedMax = rawMax + span * 0.10
    val paddedSpan = (paddedMax - paddedMin).coerceAtLeast(0.01)

    fun mapY(v: Double): Float {
        val ratio = ((v - paddedMin) / paddedSpan).toFloat().coerceIn(0f, 1f)
        return chartHeight - (ratio * chartHeight)
    }

    val axisStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = TextMuted)
    for (i in 0..3) {
        val frac = i.toFloat() / 3f
        val y = chartHeight * frac
        val tickVal = paddedMax - (paddedSpan * frac)
        drawLine(
            color = TerminalBorder.copy(alpha = 0.5f),
            start = Offset(0f, y),
            end = Offset(chartWidth, y),
            strokeWidth = 1.dp.toPx()
        )
        val measured = textMeasurer.measure(NumberFormatters.formatCurrency(tickVal), style = axisStyle)
        val labelY = (y - measured.size.height / 2f).coerceIn(0f, (chartHeight - measured.size.height).coerceAtLeast(0f))
        drawText(measured, topLeft = Offset(chartWidth + 6.dp.toPx(), labelY))
    }

    val slotW = if (steps.size <= 1) chartWidth * 0.3f else chartWidth / max(1, steps.size - 1)
    fun xOf(idx: Int): Float = if (steps.size == 1) chartWidth * 0.15f else idx * slotW

    val coneColor = if (focus == MonteCarloFocusSeries.RESERVES) ReservesGold else ExchangeCyan
    val p10Color = if (focus == MonteCarloFocusSeries.RESERVES) LossCrimson else GainEmerald
    val p90Color = if (focus == MonteCarloFocusSeries.RESERVES) GainEmerald else LossCrimson

    // P10 - P90 probability fan polygon
    if (steps.size >= 2) {
        val conePath = Path().apply {
            moveTo(xOf(0), mapY(p90Vals.first()))
            for (i in 1 until steps.size) lineTo(xOf(i), mapY(p90Vals[i]))
            for (i in steps.lastIndex downTo 0) lineTo(xOf(i), mapY(p10Vals[i]))
            close()
        }
        drawPath(
            path = conePath,
            brush = Brush.verticalGradient(
                colors = listOf(coneColor.copy(alpha = 0.28f), coneColor.copy(alpha = 0.08f))
            )
        )
    }

    // Ghost sample trajectories
    sampleSeries.forEach { sample ->
        if (sample.size >= 2) {
            val sPath = Path().apply {
                moveTo(xOf(0), mapY(sample.first()))
                for (i in 1 until minOf(sample.size, steps.size)) {
                    lineTo(xOf(i), mapY(sample[i]))
                }
            }
            drawPath(
                path = sPath,
                color = TextSecondary.copy(alpha = 0.22f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }

    // Reference thresholds
    if (focus == MonteCarloFocusSeries.RESERVES && criticalReservesThreshold in paddedMin..paddedMax) {
        val critY = mapY(criticalReservesThreshold)
        drawLine(
            color = LossCrimson.copy(alpha = 0.75f),
            start = Offset(0f, critY),
            end = Offset(chartWidth, critY),
            strokeWidth = 1.1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        )
    } else if (focus == MonteCarloFocusSeries.EXCHANGE_RATE && exchangeBandEnabled) {
        if (exchangeBandCeiling in paddedMin..paddedMax) {
            val ceilY = mapY(exchangeBandCeiling)
            drawLine(
                color = LossCrimson.copy(alpha = 0.75f),
                start = Offset(0f, ceilY),
                end = Offset(chartWidth, ceilY),
                strokeWidth = 1.1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            )
        }
        if (exchangeBandFloor in paddedMin..paddedMax) {
            val floorY = mapY(exchangeBandFloor)
            drawLine(
                color = GainEmerald.copy(alpha = 0.75f),
                start = Offset(0f, floorY),
                end = Offset(chartWidth, floorY),
                strokeWidth = 1.1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            )
        }
    }

    // P10, P90 dashed & P50 solid median
    if (steps.size >= 2) {
        drawPercentileLine(p90Vals, ::xOf, ::mapY, p90Color.copy(alpha = 0.85f), 1.6.dp.toPx(), dashed = true)
        drawPercentileLine(p10Vals, ::xOf, ::mapY, p10Color.copy(alpha = 0.85f), 1.6.dp.toPx(), dashed = true)
        drawPercentileLine(p50Vals, ::xOf, ::mapY, coneColor, 2.6.dp.toPx(), dashed = false)
    }

    if (inspectedIdx != null && inspectedIdx in steps.indices) {
        val fx = xOf(inspectedIdx)
        drawLine(
            color = TextPrimary.copy(alpha = 0.6f),
            start = Offset(fx, 0f),
            end = Offset(fx, chartHeight),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
        )
        listOf(
            p90Vals[inspectedIdx] to p90Color,
            p50Vals[inspectedIdx] to coneColor,
            p10Vals[inspectedIdx] to p10Color
        ).forEach { (v, clr) ->
            val cy = mapY(v)
            drawCircle(color = TextPrimary, radius = 4.2.dp.toPx(), center = Offset(fx, cy))
            drawCircle(color = clr, radius = 2.4.dp.toPx(), center = Offset(fx, cy))
        }
    }
}

private fun DrawScope.drawPercentileLine(
    values: List<Double>,
    xOf: (Int) -> Float,
    mapY: (Double) -> Float,
    color: Color,
    strokeWidth: Float,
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
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(9f, 5f)) else null
        )
    )
}
