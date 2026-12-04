package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PreferencesRepository
import com.example.ui.SimulatorScreen
import com.example.ui.theme.ReservaFxTheme
import com.example.viewmodel.SimulatorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val repository = PreferencesRepository(applicationContext)

        setContent {
            ReservaFxTheme {
                val viewModel: SimulatorViewModel = viewModel(
                    factory = SimulatorViewModel.Factory(repository)
                )
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                SimulatorScreen(
                    state = uiState,
                    onRollOnce = viewModel::rollOnce,
                    onTriggerSwap = viewModel::triggerSwapRescue,
                    onIssueDebt = viewModel::issueDebt,
                    onToggleAutoCentralBankDebt = viewModel::toggleAutoCentralBankDebt,
                    onToggleAutoRollover = viewModel::toggleAutoRollover,
                    onCentralBankIntervene = viewModel::interveneCentralBank,
                    onToggleAutoCentralBank = viewModel::toggleAutoCentralBank,
                    onSelectInterestRateMode = viewModel::setInterestRateMode,
                    onSetManualInterestRate = viewModel::setManualInterestRate,
                    onSelectCrawlingPegMode = viewModel::setCrawlingPegMode,
                    onSelectCepoLevel = viewModel::setCepoLevel,
                    onToggleExchangeBand = viewModel::toggleExchangeBandEnabled,
                    onToggleAuto = viewModel::toggleAutoRoll,
                    onSelectSpeed = viewModel::setAutoSpeed,
                    onSelectSwapRegion = viewModel::selectSwapRegion,
                    onRollCurrencyRoulette = viewModel::rollCurrencyRoulette,
                    onOpenCurrencyPicker = viewModel::openCurrencyPicker,
                    onCloseCurrencyPicker = viewModel::closeCurrencyPicker,
                    onSelectSwapCurrency = viewModel::selectSwapCurrency,
                    onActivateCurrencySwap = viewModel::activateCurrencySwap,
                    onToggleAutoRegionalSwap = viewModel::toggleAutoRegionalSwap,
                    onChartModeChange = viewModel::setChartSeriesMode,
                    onResetSession = viewModel::resetSession,
                    onOpenConfig = viewModel::openConfigSheet,
                    onCloseConfig = viewModel::closeConfigSheet,
                    onSaveConfig = viewModel::saveConfig,
                    onToggleDiceModule = viewModel::toggleDiceModule,
                    onApplyDiceModulesPreset = viewModel::applyDiceModulesPreset,
                    onUseSovereignMulligan = viewModel::useSovereignMulligan,
                    onMonetizeGoldSdr = viewModel::monetizeGoldSdr,
                    onStartNewReservesTarget = viewModel::startNewReservesTarget,
                    onLockFuturesRofex = viewModel::lockFuturesRofexContract,
                    onRunMonteCarlo = viewModel::runMonteCarloProjection,
                    onSelectMonteCarloHorizon = viewModel::setMonteCarloHorizon,
                    onSelectMonteCarloSimCount = viewModel::setMonteCarloSimCount,
                    onSelectMonteCarloFocus = viewModel::setMonteCarloFocusSeries,
                    onOpenMinisterSheet = viewModel::openMinisterManagementSheet,
                    onCloseMinisterSheet = viewModel::closeMinisterManagementSheet,
                    onAppointMinister = viewModel::appointMinister,
                    onReelectMinister = viewModel::reelectActiveMinister,
                    onReleaseMinister = viewModel::releaseMinisterToFree,
                    onDismissReelectionPrompt = viewModel::dismissReelectionPrompt
                )
            }
        }
    }
}
