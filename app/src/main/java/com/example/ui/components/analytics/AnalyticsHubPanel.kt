package com.example.ui.components.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnalyticsChartPoint
import com.example.model.AnalyticsMath
import com.example.model.AnalyticsTab
import com.example.model.AnalyticsWindow
import com.example.model.CandleGrouping
import com.example.model.MonteCarloFocusSeries
import com.example.model.MonteCarloHorizon
import com.example.model.MonteCarloSimCount
import com.example.model.OhlcCandle
import com.example.model.SimulatorUiState
import com.example.ui.theme.DebtViolet
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.ExchangeCyanContainer
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.GainEmeraldContainer
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ParallelAmber
import com.example.ui.theme.ReservesGold
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TerminalSurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters

@Composable
fun AnalyticsHubPanel(
    state: SimulatorUiState,
    onRunMonteCarlo: () -> Unit,
    onSelectMonteCarloHorizon: (MonteCarloHorizon) -> Unit,
    onSelectMonteCarloSimCount: (MonteCarloSimCount) -> Unit,
    onSelectMonteCarloFocus: (MonteCarloFocusSeries) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(AnalyticsTab.FX_CANDLES) }
    var window by remember { mutableStateOf(AnalyticsWindow.LAST_30) }
    var candleGrouping by remember { mutableStateOf(CandleGrouping.ONE) }
    var zoomLevel by remember { mutableFloatStateOf(1f) }
    var panOffsetFraction by remember { mutableFloatStateOf(0f) }
    var inspectedIndex by remember { mutableStateOf<Int?>(null) }
    var isFullscreenOpen by remember { mutableStateOf(false) }

    val sliced = remember(state.analyticsChartPoints, window, zoomLevel, panOffsetFraction) {
        AnalyticsMath.sliceWindow(
            points = state.analyticsChartPoints,
            window = window,
            zoomLevel = zoomLevel,
            panOffsetFraction = panOffsetFraction
        )
    }

    val candles = remember(sliced.points, candleGrouping) {
        AnalyticsMath.buildOhlcCandles(sliced.points, candleGrouping)
    }

    LaunchedEffect(activeTab) {
        if (activeTab == AnalyticsTab.MONTE_CARLO && state.monteCarlo.result == null && !state.monteCarlo.isRunning) {
            onRunMonteCarlo()
        }
    }

    val activeItemCount = if (activeTab == AnalyticsTab.FX_CANDLES) candles.size else sliced.points.size
    LaunchedEffect(activeItemCount, activeTab) {
        if (activeItemCount <= 1) {
            inspectedIndex = null
        } else if (inspectedIndex != null && inspectedIndex!! >= activeItemCount) {
            inspectedIndex = activeItemCount - 1
        }
    }

    fun handleZoomPan(zoomFactor: Float, panDeltaFraction: Float) {
        val nextZoom = (zoomLevel * zoomFactor).coerceIn(1f, 4f)
        zoomLevel = nextZoom
        if (nextZoom <= 1.02f) {
            zoomLevel = 1f
            panOffsetFraction = 0f
        } else {
            panOffsetFraction = (panOffsetFraction + panDeltaFraction).coerceIn(0f, 1f)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("analytics_hub_panel"),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        AnalyticsHubContent(
            state = state,
            activeTab = activeTab,
            window = window,
            candleGrouping = candleGrouping,
            zoomLevel = zoomLevel,
            canPanBack = sliced.canPanBack,
            canPanForward = sliced.canPanForward,
            slicedPoints = sliced.points,
            candles = candles,
            inspectedIndex = inspectedIndex,
            mainHeight = 190.dp,
            subHeight = 82.dp,
            singleChartHeight = 250.dp,
            isFullscreen = false,
            onSelectTab = {
                activeTab = it
                inspectedIndex = null
            },
            onSelectWindow = {
                window = it
                zoomLevel = 1f
                panOffsetFraction = 0f
                inspectedIndex = null
            },
            onSelectGrouping = {
                candleGrouping = it
                inspectedIndex = null
            },
            onAdjustZoom = { delta ->
                val nextZoom = (zoomLevel + delta).coerceIn(1f, 4f)
                zoomLevel = nextZoom
                if (nextZoom <= 1.01f) {
                    zoomLevel = 1f
                    panOffsetFraction = 0f
                }
            },
            onStepPan = { deltaFraction ->
                panOffsetFraction = (panOffsetFraction + deltaFraction).coerceIn(0f, 1f)
            },
            onZoomPanGesture = ::handleZoomPan,
            onSelectIndex = { inspectedIndex = it },
            onClearInspection = { inspectedIndex = null },
            onToggleFullscreen = { isFullscreenOpen = true },
            onRunMonteCarlo = onRunMonteCarlo,
            onSelectMonteCarloHorizon = onSelectMonteCarloHorizon,
            onSelectMonteCarloSimCount = onSelectMonteCarloSimCount,
            onSelectMonteCarloFocus = onSelectMonteCarloFocus
        )
    }

    if (isFullscreenOpen) {
        AnalyticsFullscreenDialog(
            state = state,
            activeTab = activeTab,
            window = window,
            candleGrouping = candleGrouping,
            zoomLevel = zoomLevel,
            canPanBack = sliced.canPanBack,
            canPanForward = sliced.canPanForward,
            slicedPoints = sliced.points,
            candles = candles,
            inspectedIndex = inspectedIndex,
            onSelectTab = {
                activeTab = it
                inspectedIndex = null
            },
            onSelectWindow = {
                window = it
                zoomLevel = 1f
                panOffsetFraction = 0f
                inspectedIndex = null
            },
            onSelectGrouping = {
                candleGrouping = it
                inspectedIndex = null
            },
            onAdjustZoom = { delta ->
                val nextZoom = (zoomLevel + delta).coerceIn(1f, 4f)
                zoomLevel = nextZoom
                if (nextZoom <= 1.01f) {
                    zoomLevel = 1f
                    panOffsetFraction = 0f
                }
            },
            onStepPan = { deltaFraction ->
                panOffsetFraction = (panOffsetFraction + deltaFraction).coerceIn(0f, 1f)
            },
            onZoomPanGesture = ::handleZoomPan,
            onSelectIndex = { inspectedIndex = it },
            onClearInspection = { inspectedIndex = null },
            onRunMonteCarlo = onRunMonteCarlo,
            onSelectMonteCarloHorizon = onSelectMonteCarloHorizon,
            onSelectMonteCarloSimCount = onSelectMonteCarloSimCount,
            onSelectMonteCarloFocus = onSelectMonteCarloFocus,
            onDismiss = { isFullscreenOpen = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AnalyticsHubContent(
    state: SimulatorUiState,
    activeTab: AnalyticsTab,
    window: AnalyticsWindow,
    candleGrouping: CandleGrouping,
    zoomLevel: Float,
    canPanBack: Boolean,
    canPanForward: Boolean,
    slicedPoints: List<AnalyticsChartPoint>,
    candles: List<OhlcCandle>,
    inspectedIndex: Int?,
    mainHeight: Dp,
    subHeight: Dp,
    singleChartHeight: Dp,
    isFullscreen: Boolean,
    onSelectTab: (AnalyticsTab) -> Unit,
    onSelectWindow: (AnalyticsWindow) -> Unit,
    onSelectGrouping: (CandleGrouping) -> Unit,
    onAdjustZoom: (Float) -> Unit,
    onStepPan: (Float) -> Unit,
    onZoomPanGesture: (Float, Float) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onClearInspection: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onRunMonteCarlo: () -> Unit,
    onSelectMonteCarloHorizon: (MonteCarloHorizon) -> Unit,
    onSelectMonteCarloSimCount: (MonteCarloSimCount) -> Unit,
    onSelectMonteCarloFocus: (MonteCarloFocusSeries) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Analytics,
                    contentDescription = null,
                    tint = ReservesGold,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Hub Analítico Interactivo",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeTab.fullLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (inspectedIndex != null) {
                    val badgeText = when (activeTab) {
                        AnalyticsTab.FX_CANDLES -> candles.getOrNull(inspectedIndex)?.let {
                            if (it.startStep == it.endStep) "R#${it.startStep}" else "R#${it.startStep}-${it.endStep}"
                        }
                        else -> slicedPoints.getOrNull(inspectedIndex)?.let { "R#${it.step}" }
                    }
                    if (badgeText != null) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onClearInspection)
                                .testTag("analytics_clear_inspection"),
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
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ExchangeCyan
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Limpiar inspección",
                                    tint = ExchangeCyan,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.testTag(
                        if (isFullscreen) "analytics_close_fullscreen_button" else "analytics_open_fullscreen_button"
                    )
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.Close else Icons.Rounded.OpenInFull,
                        contentDescription = if (isFullscreen) "Cerrar pantalla completa" else "Expandir gráfico",
                        tint = ReservesGold
                    )
                }
            }
        }

        // 4 Analytical Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AnalyticsTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val accent = when (tab) {
                    AnalyticsTab.FX_CANDLES -> ExchangeCyan
                    AnalyticsTab.RESERVES_COMPOSITION -> GainEmerald
                    AnalyticsTab.CARRY_INFLATION -> ReservesGold
                    AnalyticsTab.MONTE_CARLO -> DebtViolet
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("analytics_tab_${tab.name.lowercase()}"),
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) TerminalSurfaceHighlight else TerminalSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (selected) accent.copy(alpha = 0.75f) else TerminalBorder
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.shortLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                            color = if (selected) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Historical Window, Candle Grouping & Zoom/Pan Controls (shown on historical tabs)
        if (activeTab != AnalyticsTab.MONTE_CARLO) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnalyticsWindow.entries.forEach { w ->
                    MiniControlChip(
                        label = w.label,
                        selected = window == w,
                        accentColor = ExchangeCyan,
                        onClick = { onSelectWindow(w) },
                        testTag = "analytics_window_${w.name.lowercase()}"
                    )
                }

                if (activeTab == AnalyticsTab.FX_CANDLES) {
                    CandleGrouping.entries.forEach { grp ->
                        MiniControlChip(
                            label = grp.label,
                            selected = candleGrouping == grp,
                            accentColor = ParallelAmber,
                            onClick = { onSelectGrouping(grp) },
                            testTag = "analytics_grouping_${grp.name.lowercase()}"
                        )
                    }
                }

                MiniIconControlButton(
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = "Alejar zoom",
                            tint = if (zoomLevel > 1f) TextPrimary else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    enabled = zoomLevel > 1f,
                    onClick = { onAdjustZoom(-0.5f) },
                    testTag = "analytics_zoom_out"
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TerminalSurfaceElevated,
                    border = BorderStroke(1.dp, TerminalBorder)
                ) {
                    Text(
                        text = "${NumberFormatters.formatEditableDecimal(zoomLevel.toDouble())}×",
                        style = MonoSmallStyle.copy(fontSize = 11.sp),
                        color = if (zoomLevel > 1f) GainEmerald else TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                MiniIconControlButton(
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Acercar zoom",
                            tint = if (zoomLevel < 4f) TextPrimary else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    enabled = zoomLevel < 4f,
                    onClick = { onAdjustZoom(0.5f) },
                    testTag = "analytics_zoom_in"
                )

                if (canPanBack || canPanForward) {
                    MiniIconControlButton(
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Ver rondas anteriores",
                                tint = if (canPanBack) TextPrimary else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        enabled = canPanBack,
                        onClick = { onStepPan(0.25f) },
                        testTag = "analytics_pan_back"
                    )
                    MiniIconControlButton(
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Ver rondas más recientes",
                                tint = if (canPanForward) TextPrimary else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        enabled = canPanForward,
                        onClick = { onStepPan(-0.25f) },
                        testTag = "analytics_pan_forward"
                    )
                }
            }
        }

        // Active Chart Canvas
        when (activeTab) {
            AnalyticsTab.FX_CANDLES -> {
                FxCandlesAndGapPanel(
                    candles = candles,
                    inspectedIndex = inspectedIndex,
                    exchangeBandEnabled = state.config.exchangeBandEnabled,
                    exchangeBandFloor = state.config.exchangeBandFloor,
                    exchangeBandCeiling = state.config.exchangeBandCeiling,
                    mainHeight = mainHeight,
                    subHeight = subHeight,
                    onSelectIndex = onSelectIndex,
                    onZoomPan = onZoomPanGesture
                )
                FxCandlesLegend(
                    candle = inspectedIndex?.let { candles.getOrNull(it) } ?: candles.lastOrNull()
                )
            }

            AnalyticsTab.RESERVES_COMPOSITION -> {
                ReservesCompositionPanel(
                    points = slicedPoints,
                    inspectedIndex = inspectedIndex,
                    criticalThreshold = state.config.criticalReservesThreshold,
                    chartHeight = singleChartHeight,
                    onSelectIndex = onSelectIndex,
                    onZoomPan = onZoomPanGesture
                )
                ReservesCompositionLegend(
                    point = inspectedIndex?.let { slicedPoints.getOrNull(it) } ?: slicedPoints.lastOrNull()
                )
            }

            AnalyticsTab.CARRY_INFLATION -> {
                CarryRemInflationPanel(
                    points = slicedPoints,
                    inspectedIndex = inspectedIndex,
                    mainHeight = mainHeight,
                    subHeight = subHeight,
                    onSelectIndex = onSelectIndex,
                    onZoomPan = onZoomPanGesture
                )
                CarryInflationLegend(
                    point = inspectedIndex?.let { slicedPoints.getOrNull(it) } ?: slicedPoints.lastOrNull()
                )
            }

            AnalyticsTab.MONTE_CARLO -> {
                MonteCarloTabPanel(
                    state = state,
                    chartHeight = singleChartHeight,
                    onRunSimulation = onRunMonteCarlo,
                    onSelectHorizon = onSelectMonteCarloHorizon,
                    onSelectSimCount = onSelectMonteCarloSimCount,
                    onSelectFocus = onSelectMonteCarloFocus
                )
            }
        }
    }
}

@Composable
private fun MiniControlChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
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
        border = BorderStroke(
            1.dp,
            if (selected) accentColor.copy(alpha = 0.75f) else TerminalBorder
        )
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
private fun MiniIconControlButton(
    icon: @Composable () -> Unit,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(8.dp),
        color = TerminalSurfaceElevated,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FxCandlesLegend(candle: OhlcCandle?) {
    if (candle == null) return
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        LegendMetric(LossCrimson, "Ap/Ci:", "${NumberFormatters.formatCurrency(candle.open)}→${NumberFormatters.formatCurrency(candle.close)}")
        LegendMetric(GainEmerald, "Rango:", "${NumberFormatters.formatCurrency(candle.low)}–${NumberFormatters.formatCurrency(candle.high)}")
        LegendMetric(ParallelAmber, "Brecha:", "${NumberFormatters.formatEditableDecimal(candle.gapPct)}%")
        LegendMetric(ExchangeCyan, "±2σ:", "${NumberFormatters.formatCurrency(candle.bandLower)}–${NumberFormatters.formatCurrency(candle.bandUpper)}")
        candle.eventBadge?.let { badge ->
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = GainEmeraldContainer,
                border = BorderStroke(1.dp, GainEmerald.copy(alpha = 0.45f))
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = GainEmerald,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReservesCompositionLegend(point: AnalyticsChartPoint?) {
    if (point == null) return
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        LegendMetric(TextPrimary, "Brutas:", NumberFormatters.formatCurrency(point.grossReservesUsd))
        LegendMetric(GainEmerald, "Netas:", NumberFormatters.formatCurrency(point.ownNetLiquidUsd))
        LegendMetric(ReservesGold, "Oro/DEG:", NumberFormatters.formatCurrency(point.goldSdrUsd))
        LegendMetric(DebtViolet, "Trans.:", NumberFormatters.formatCurrency(point.transitoryUsd))
        LegendMetric(ExchangeCyan, "Swaps:", NumberFormatters.formatCurrency(point.swapsUsd))
        LegendMetric(LossCrimson, "Deuda:", NumberFormatters.formatCurrency(point.totalDebtUsd))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CarryInflationLegend(point: AnalyticsChartPoint?) {
    if (point == null) return
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        LegendMetric(GainEmerald, "Carry 100:", NumberFormatters.formatEditableDecimal(point.carryIndex))
        LegendMetric(LossCrimson, "Infl. 100:", NumberFormatters.formatEditableDecimal(point.inflationIndex))
        LegendMetric(ExchangeCyan, "TCR 100:", NumberFormatters.formatEditableDecimal(point.realExchangeIndex))
        LegendMetric(ReservesGold, "REM/D2:", "${NumberFormatters.formatDieFace(point.remExpectedFxDie)} vs ${NumberFormatters.formatDieFace(point.actualFxDie)}")
    }
}

@Composable
private fun LegendMetric(color: Color, label: String, value: String) {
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
