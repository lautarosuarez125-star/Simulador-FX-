package com.example.ui.components.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AnalyticsChartPoint
import com.example.model.AnalyticsTab
import com.example.model.AnalyticsWindow
import com.example.model.CandleGrouping
import com.example.model.MonteCarloFocusSeries
import com.example.model.MonteCarloHorizon
import com.example.model.MonteCarloSimCount
import com.example.model.OhlcCandle
import com.example.model.SimulatorUiState
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface

@Composable
fun AnalyticsFullscreenDialog(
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
    onSelectTab: (AnalyticsTab) -> Unit,
    onSelectWindow: (AnalyticsWindow) -> Unit,
    onSelectGrouping: (CandleGrouping) -> Unit,
    onAdjustZoom: (Float) -> Unit,
    onStepPan: (Float) -> Unit,
    onZoomPanGesture: (Float, Float) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onClearInspection: () -> Unit,
    onRunMonteCarlo: () -> Unit,
    onSelectMonteCarloHorizon: (MonteCarloHorizon) -> Unit,
    onSelectMonteCarloSimCount: (MonteCarloSimCount) -> Unit,
    onSelectMonteCarloFocus: (MonteCarloFocusSeries) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(TerminalObsidian)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
                .testTag("analytics_fullscreen_dialog")
        ) {
            val available = maxHeight
            val mainChartHeight = (available * 0.40f).coerceIn(200.dp, 360.dp)
            val subChartHeight = (available * 0.16f).coerceIn(90.dp, 150.dp)
            val singleHeight = (available * 0.56f).coerceIn(260.dp, 460.dp)

            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = MaterialTheme.shapes.medium,
                color = TerminalSurface,
                border = BorderStroke(1.dp, TerminalBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    AnalyticsHubContent(
                        state = state,
                        activeTab = activeTab,
                        window = window,
                        candleGrouping = candleGrouping,
                        zoomLevel = zoomLevel,
                        canPanBack = canPanBack,
                        canPanForward = canPanForward,
                        slicedPoints = slicedPoints,
                        candles = candles,
                        inspectedIndex = inspectedIndex,
                        mainHeight = mainChartHeight,
                        subHeight = subChartHeight,
                        singleChartHeight = singleHeight,
                        isFullscreen = true,
                        onSelectTab = onSelectTab,
                        onSelectWindow = onSelectWindow,
                        onSelectGrouping = onSelectGrouping,
                        onAdjustZoom = onAdjustZoom,
                        onStepPan = onStepPan,
                        onZoomPanGesture = onZoomPanGesture,
                        onSelectIndex = onSelectIndex,
                        onClearInspection = onClearInspection,
                        onToggleFullscreen = onDismiss,
                        onRunMonteCarlo = onRunMonteCarlo,
                        onSelectMonteCarloHorizon = onSelectMonteCarloHorizon,
                        onSelectMonteCarloSimCount = onSelectMonteCarloSimCount,
                        onSelectMonteCarloFocus = onSelectMonteCarloFocus
                    )
                }
            }
        }
    }
}
