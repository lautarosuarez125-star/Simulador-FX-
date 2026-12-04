package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AmericasRegionFilter
import com.example.model.AutoSpeed
import com.example.model.CepoLevel
import com.example.model.ChartSeriesMode
import com.example.model.CrawlingPegMode
import com.example.model.DebtInstrumentType
import com.example.model.DiceConfig
import com.example.model.DiceModuleId
import com.example.model.DiceModulesConfig
import com.example.model.InterestRateMode
import com.example.model.MinisterProfile
import com.example.model.MonteCarloFocusSeries
import com.example.model.MonteCarloHorizon
import com.example.model.MonteCarloSimCount
import com.example.model.SimulatorUiState
import com.example.ui.components.ConfigBottomSheet
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.components.CurrencySwapSection
import com.example.ui.components.DebtChartPanel
import com.example.ui.components.DiceDeckSection
import com.example.ui.components.DiceLabSection
import com.example.ui.components.KpiHeaderSection
import com.example.ui.components.LiveChartPanel
import com.example.ui.components.MinisterHeaderChip
import com.example.ui.components.MinisterManagementSheet
import com.example.ui.components.MinisterReelectionSheet
import com.example.ui.components.MonetaryPolicySection
import com.example.ui.components.RollHistoryEmptyCard
import com.example.ui.components.RollHistoryHeaderCard
import com.example.ui.components.RollHistoryItemRow
import com.example.ui.components.SwapChartPanel
import com.example.ui.components.TreasuryDebtSection
import com.example.ui.components.analytics.AnalyticsHubPanel
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SimulatorScreen(
    state: SimulatorUiState,
    onRollOnce: () -> Unit,
    onTriggerSwap: () -> Unit,
    onIssueDebt: (DebtInstrumentType) -> Unit,
    onToggleAutoCentralBankDebt: () -> Unit,
    onToggleAutoRollover: () -> Unit,
    onCentralBankIntervene: (Boolean) -> Unit,
    onToggleAutoCentralBank: () -> Unit,
    onSelectInterestRateMode: (InterestRateMode) -> Unit,
    onSetManualInterestRate: (Double) -> Unit,
    onSelectCrawlingPegMode: (CrawlingPegMode) -> Unit,
    onSelectCepoLevel: (CepoLevel) -> Unit,
    onToggleExchangeBand: () -> Unit,
    onToggleAuto: () -> Unit,
    onSelectSpeed: (AutoSpeed) -> Unit,
    onSelectSwapRegion: (AmericasRegionFilter) -> Unit,
    onRollCurrencyRoulette: () -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onCloseCurrencyPicker: () -> Unit,
    onSelectSwapCurrency: (String) -> Unit,
    onActivateCurrencySwap: () -> Unit,
    onToggleAutoRegionalSwap: () -> Unit,
    onChartModeChange: (ChartSeriesMode) -> Unit,
    onResetSession: () -> Unit,
    onOpenConfig: () -> Unit,
    onCloseConfig: () -> Unit,
    onSaveConfig: (DiceConfig, Boolean) -> Unit,
    onToggleDiceModule: (DiceModuleId) -> Unit,
    onApplyDiceModulesPreset: (DiceModulesConfig) -> Unit,
    onUseSovereignMulligan: () -> Unit,
    onMonetizeGoldSdr: () -> Unit,
    onStartNewReservesTarget: () -> Unit,
    onLockFuturesRofex: () -> Unit,
    onRunMonteCarlo: () -> Unit,
    onSelectMonteCarloHorizon: (MonteCarloHorizon) -> Unit,
    onSelectMonteCarloSimCount: (MonteCarloSimCount) -> Unit,
    onSelectMonteCarloFocus: (MonteCarloFocusSeries) -> Unit,
    onOpenMinisterSheet: () -> Unit,
    onCloseMinisterSheet: () -> Unit,
    onAppointMinister: (MinisterProfile, Int) -> Unit,
    onReelectMinister: (Int) -> Unit,
    onReleaseMinister: () -> Unit,
    onDismissReelectionPrompt: () -> Unit
) {
    Scaffold(
        containerColor = TerminalObsidian,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TerminalTopBar(
                onResetSession = onResetSession,
                onOpenConfig = onOpenConfig
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideScreen = maxWidth >= 720.dp

            if (isWideScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MinisterHeaderChip(
                            state = state,
                            onClick = onOpenMinisterSheet
                        )
                        KpiHeaderSection(state = state)
                        LiveChartPanel(
                            state = state,
                            onChartModeChange = onChartModeChange
                        )
                        AnalyticsHubPanel(
                            state = state,
                            onRunMonteCarlo = onRunMonteCarlo,
                            onSelectMonteCarloHorizon = onSelectMonteCarloHorizon,
                            onSelectMonteCarloSimCount = onSelectMonteCarloSimCount,
                            onSelectMonteCarloFocus = onSelectMonteCarloFocus
                        )
                        DiceDeckSection(
                            state = state,
                            onRollOnce = onRollOnce,
                            onTriggerSwap = onTriggerSwap,
                            onCentralBankIntervene = onCentralBankIntervene,
                            onToggleAutoCentralBank = onToggleAutoCentralBank,
                            onToggleAuto = onToggleAuto,
                            onSelectSpeed = onSelectSpeed
                        )
                        DiceLabSection(
                            state = state,
                            onToggleModule = onToggleDiceModule,
                            onApplyPreset = onApplyDiceModulesPreset,
                            onUseMulligan = onUseSovereignMulligan,
                            onMonetizeGold = onMonetizeGoldSdr,
                            onStartTarget = onStartNewReservesTarget,
                            onLockFutures = onLockFuturesRofex
                        )
                        MonetaryPolicySection(
                            state = state,
                            onSelectInterestRateMode = onSelectInterestRateMode,
                            onSetManualInterestRate = onSetManualInterestRate,
                            onSelectCrawlingPegMode = onSelectCrawlingPegMode,
                            onSelectCepoLevel = onSelectCepoLevel,
                            onToggleExchangeBand = onToggleExchangeBand
                        )
                        TreasuryDebtSection(
                            state = state,
                            onIssueDebt = onIssueDebt,
                            onToggleAutoCentralBankDebt = onToggleAutoCentralBankDebt,
                            onToggleAutoRollover = onToggleAutoRollover
                        )
                        CurrencySwapSection(
                            state = state,
                            onSelectRegion = onSelectSwapRegion,
                            onRollRoulette = onRollCurrencyRoulette,
                            onOpenPicker = onOpenCurrencyPicker,
                            onActivateSwap = onActivateCurrencySwap,
                            onToggleAutoRegionalSwap = onToggleAutoRegionalSwap
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        item(key = "debt_chart") {
                            DebtChartPanel(state = state)
                        }
                        item(key = "swap_chart") {
                            SwapChartPanel(state = state)
                        }
                        item(key = "history_header") {
                            RollHistoryHeaderCard(stats = state.stats)
                        }
                        if (state.rollHistory.isEmpty()) {
                            item(key = "history_empty") {
                                RollHistoryEmptyCard()
                            }
                        } else {
                            items(
                                items = state.rollHistory,
                                key = { it.id }
                            ) { record ->
                                RollHistoryItemRow(record = record)
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 600.dp)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "minister_chip") {
                            MinisterHeaderChip(
                                state = state,
                                onClick = onOpenMinisterSheet
                            )
                        }
                        item(key = "kpi_header") {
                            KpiHeaderSection(state = state)
                        }
                        item(key = "live_chart") {
                            LiveChartPanel(
                                state = state,
                                onChartModeChange = onChartModeChange
                            )
                        }
                        item(key = "analytics_hub") {
                            AnalyticsHubPanel(
                                state = state,
                                onRunMonteCarlo = onRunMonteCarlo,
                                onSelectMonteCarloHorizon = onSelectMonteCarloHorizon,
                                onSelectMonteCarloSimCount = onSelectMonteCarloSimCount,
                                onSelectMonteCarloFocus = onSelectMonteCarloFocus
                            )
                        }
                        item(key = "dice_deck") {
                            DiceDeckSection(
                                state = state,
                                onRollOnce = onRollOnce,
                                onTriggerSwap = onTriggerSwap,
                                onCentralBankIntervene = onCentralBankIntervene,
                                onToggleAutoCentralBank = onToggleAutoCentralBank,
                                onToggleAuto = onToggleAuto,
                                onSelectSpeed = onSelectSpeed
                            )
                        }
                        item(key = "dice_lab") {
                            DiceLabSection(
                                state = state,
                                onToggleModule = onToggleDiceModule,
                                onApplyPreset = onApplyDiceModulesPreset,
                                onUseMulligan = onUseSovereignMulligan,
                                onMonetizeGold = onMonetizeGoldSdr,
                                onStartTarget = onStartNewReservesTarget,
                                onLockFutures = onLockFuturesRofex
                            )
                        }
                        item(key = "monetary_policy") {
                            MonetaryPolicySection(
                                state = state,
                                onSelectInterestRateMode = onSelectInterestRateMode,
                                onSetManualInterestRate = onSetManualInterestRate,
                                onSelectCrawlingPegMode = onSelectCrawlingPegMode,
                                onSelectCepoLevel = onSelectCepoLevel,
                                onToggleExchangeBand = onToggleExchangeBand
                            )
                        }
                        item(key = "treasury_debt") {
                            TreasuryDebtSection(
                                state = state,
                                onIssueDebt = onIssueDebt,
                                onToggleAutoCentralBankDebt = onToggleAutoCentralBankDebt,
                                onToggleAutoRollover = onToggleAutoRollover
                            )
                        }
                        item(key = "currency_swap") {
                            CurrencySwapSection(
                                state = state,
                                onSelectRegion = onSelectSwapRegion,
                                onRollRoulette = onRollCurrencyRoulette,
                                onOpenPicker = onOpenCurrencyPicker,
                                onActivateSwap = onActivateCurrencySwap,
                                onToggleAutoRegionalSwap = onToggleAutoRegionalSwap
                            )
                        }
                        item(key = "swap_chart") {
                            SwapChartPanel(state = state)
                        }
                        item(key = "debt_chart") {
                            DebtChartPanel(state = state)
                        }
                        item(key = "history_header") {
                            RollHistoryHeaderCard(stats = state.stats)
                        }
                        if (state.rollHistory.isEmpty()) {
                            item(key = "history_empty") {
                                RollHistoryEmptyCard()
                            }
                        } else {
                            items(
                                items = state.rollHistory,
                                key = { it.id }
                            ) { record ->
                                RollHistoryItemRow(record = record)
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isConfigSheetOpen) {
        ConfigBottomSheet(
            currentConfig = state.config,
            ministerSession = state.ministerSession,
            onDismiss = onCloseConfig,
            onSave = onSaveConfig
        )
    }

    if (state.isCurrencyPickerOpen) {
        CurrencyPickerSheet(
            selectedCurrencyId = state.selectedSwapCurrency.id,
            onSelectCurrency = onSelectSwapCurrency,
            onDismiss = onCloseCurrencyPicker
        )
    }

    if (state.ministerSession.isManagementSheetOpen) {
        MinisterManagementSheet(
            state = state,
            onAppointMinister = onAppointMinister,
            onReleaseToFree = onReleaseMinister,
            onDismiss = onCloseMinisterSheet
        )
    }

    if (state.ministerSession.isReelectionPromptOpen && state.ministerSession.isActive) {
        MinisterReelectionSheet(
            state = state,
            onReelect = onReelectMinister,
            onSwitchMinister = onOpenMinisterSheet,
            onReleaseToFree = onReleaseMinister,
            onDismiss = onDismissReelectionPrompt
        )
    }
}

@Composable
private fun TerminalTopBar(
    onResetSession: () -> Unit,
    onOpenConfig: () -> Unit
) {
    Surface(
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TerminalSurfaceElevated,
                    border = BorderStroke(1.dp, GainEmerald.copy(alpha = 0.4f))
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(GainEmerald.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CandlestickChart,
                            contentDescription = null,
                            tint = GainEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.terminal_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onResetSession,
                    modifier = Modifier.testTag("reset_session_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.action_reset_session),
                        tint = TextSecondary
                    )
                }
                IconButton(
                    onClick = onOpenConfig,
                    modifier = Modifier.testTag("open_config_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.action_configure_dice),
                        tint = GainEmerald
                    )
                }
            }
        }
    }
}
