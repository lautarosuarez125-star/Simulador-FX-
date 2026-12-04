package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PreferencesRepository
import com.example.model.CepoLevel
import com.example.model.CouplingStrength
import com.example.model.DiceConfig
import com.example.model.DiceModuleDomain
import com.example.model.DiceModuleId
import com.example.model.DiceModulesConfig
import com.example.model.DiceModulesEngine
import com.example.model.DiceModulesMemoryState
import com.example.model.HarvestPhase
import com.example.model.ImpactMode
import com.example.model.InterestRateMode
import com.example.viewmodel.SimulatorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiceModulesTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `catalog contains 10 reserves and 10 exchange modules with lossless encode decode`() {
        val reservesModules = DiceModuleId.entries.filter { it.domain == DiceModuleDomain.RESERVES }
        val fxModules = DiceModuleId.entries.filter { it.domain == DiceModuleDomain.EXCHANGE }
        assertEquals(10, reservesModules.size)
        assertEquals(10, fxModules.size)
        assertEquals(20, DiceModulesConfig.AllOn.activeCount())
        assertEquals(0, DiceModulesConfig.AllOff.activeCount())

        val decodedAll = DiceModulesConfig.decodeFlags(DiceModulesConfig.AllOn.encodeFlags())
        assertEquals(DiceModulesConfig.AllOn, decodedAll)

        val decodedCore = DiceModulesConfig.decodeFlags(DiceModulesConfig.CoreWave.encodeFlags())
        assertEquals(DiceModulesConfig.CoreWave, decodedCore)
    }

    @Test
    fun `harvest seasonality and snowball multiplier mutate reserves die`() {
        val cfg = DiceConfig(
            reservesMin = -5.0,
            reservesMax = 5.0,
            criticalReservesThreshold = 50.0
        )
        val modules = DiceModulesConfig(
            harvestSeasonalityEnabled = true,
            snowballRunEnabled = true
        )
        val memory = DiceModulesMemoryState(harvestPhase = HarvestPhase.GROSS_HARVEST)

        val pre = DiceModulesEngine.preparePreRollContext(
            config = cfg,
            modules = modules,
            memory = memory,
            currentReserves = 100.0,
            currentExchangeRate = 20.0,
            random = Random(42)
        )
        assertEquals(2.50, pre.resBias, 0.001)
        assertTrue(pre.badges.any { it.contains("COSECHA") })

        val post = DiceModulesEngine.applyDiceModules(
            config = cfg,
            modules = modules,
            memory = memory,
            preRoll = pre,
            rawResDie = -4.0,
            rawFxDie = 0.0,
            currentReserves = 100.0,
            currentExchangeRate = 20.0,
            activeInterestRatePct = 15.0,
            debtToReservesRatio = 0.0,
            negReservesStreakBeforeRoll = 2,
            random = Random(42)
        )
        // Streak 2 triggers 1.60x multiplier -> -4.0 * 1.60 = -6.40
        assertEquals(-6.40, post.adjustedResDie, 0.001)
        assertEquals(1.60, post.updatedMemory.lastSnowballMultiplier, 0.001)
        assertEquals(HarvestPhase.FINE_HARVEST, post.updatedMemory.harvestPhase)
    }

    @Test
    fun `gold monetization and sovereign mulligan work in viewmodel`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val cfg = DiceConfig(
            reservesMin = -8.0,
            reservesMax = -8.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 20.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            autoRolloverEnabled = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false,
            diceModules = DiceModulesConfig(
                goldSdrEnabled = true,
                sovereignMulliganEnabled = true
            )
        )
        viewModel.saveConfig(cfg, resetAfterSave = true)

        // Monetize Gold/SDR adds liquid reserves and lowers gold holdings
        val goldBefore = viewModel.uiState.value.diceModulesMemory.goldSdrHoldingsUsd
        viewModel.monetizeGoldSdr()
        val afterGold = viewModel.uiState.value
        assertTrue(afterGold.currentReserves > 100.0)
        assertTrue(afterGold.diceModulesMemory.goldSdrHoldingsUsd < goldBefore)

        // Negative D1 enables Mulligan; using Mulligan consumes it and arms 3-round ceiling penalty
        viewModel.rollOnce()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.diceModulesMemory.canUseMulligan)

        viewModel.useSovereignMulligan()
        val afterMulligan = viewModel.uiState.value
        assertFalse(afterMulligan.diceModulesMemory.canUseMulligan)
        assertEquals(3, afterMulligan.diceModulesMemory.mulliganPenaltyRounds)
    }

    @Test
    fun `overshooting reversion and rofex futures hedge execute cleanly`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val cfg = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 6.0,
            exchangeMax = 6.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 20.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            autoRolloverEnabled = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false,
            diceModules = DiceModulesConfig(
                overshootingReversionEnabled = true,
                futuresRofexEnabled = true
            )
        )
        viewModel.saveConfig(cfg, resetAfterSave = true)

        viewModel.lockFuturesRofexContract()
        assertEquals(3, viewModel.uiState.value.diceModulesMemory.activeFuturesRoundsLeft)
        assertNotNull(viewModel.uiState.value.diceModulesMemory.activeFuturesAnchorFx)

        // Roll 1: D2 = +6.0 arms 2 rounds of Overshooting reversion and counts down ROFEX
        viewModel.rollOnce()
        advanceUntilIdle()
        val after1 = viewModel.uiState.value
        assertEquals(2, after1.diceModulesMemory.overshootingReversionRounds)
        assertEquals(2, after1.diceModulesMemory.activeFuturesRoundsLeft)

        // Rolls 2 & 3: settles ROFEX contract at maturity and applies reversion drag
        viewModel.rollOnce()
        advanceUntilIdle()
        viewModel.rollOnce()
        advanceUntilIdle()
        val after3 = viewModel.uiState.value
        assertEquals(0, after3.diceModulesMemory.activeFuturesRoundsLeft)
        assertTrue(after3.diceModulesMemory.lastFuturesSettlementNote?.contains("Vence Futuro") == true)
    }

    @Test
    fun `activating all 20 dice modules runs stable simulation session`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        viewModel.applyDiceModulesPreset(DiceModulesConfig.AllOn)
        assertEquals(20, viewModel.uiState.value.config.diceModules.activeCount())

        repeat(6) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }

        val state = viewModel.uiState.value
        assertEquals(6, state.stats.totalRolls)
        assertEquals(6, state.rollHistory.size)
        assertTrue(state.rollHistory.any { it.moduleBadges.isNotEmpty() })
        assertTrue(state.currentReserves >= 0.0)
        assertTrue(state.currentExchangeRate >= 0.01)
    }
}
