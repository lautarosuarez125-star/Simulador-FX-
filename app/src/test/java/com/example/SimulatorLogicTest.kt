package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PreferencesRepository
import com.example.model.AmericasCurrencyCatalog
import com.example.model.AmericasRegion
import com.example.model.AmericasRegionFilter
import com.example.model.CepoLevel
import com.example.model.CouplingStrength
import com.example.model.CrawlingPegMode
import com.example.model.CurrencyVolatilityTier
import com.example.model.DebtInstrumentType
import com.example.model.DiceConfig
import com.example.model.ImpactMode
import com.example.model.InterestRateMode
import com.example.util.NumberFormatters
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SimulatorLogicTest {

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
    fun `parse and format spanish two-decimal signed values`() {
        assertEquals(6.14, NumberFormatters.parseDecimalInput("6,14")!!, 0.0001)
        assertEquals(8.4, NumberFormatters.parseDecimalInput("8.4")!!, 0.0001)
        assertEquals(-1.38, NumberFormatters.parseDecimalInput(" -1,38 ")!!, 0.0001)
        assertNull(NumberFormatters.parseDecimalInput("abc"))
        assertNull(NumberFormatters.parseDecimalInput("-"))

        assertEquals("+6,14", NumberFormatters.formatDieFace(6.14))
        assertEquals("-1,38", NumberFormatters.formatDieFace(-1.38))
        assertEquals("+8,40", NumberFormatters.formatDieFace(8.4))
        assertEquals("-10,00", NumberFormatters.formatDieFace(-10.0))
    }

    @Test
    fun `inverse coupling and crawling peg update exchange rate deterministically`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val customConfig = DiceConfig(
            reservesMin = -10.0,
            reservesMax = -10.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.MODERATE,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.25,
            autoCentralBankDebt = false
        )
        viewModel.saveConfig(customConfig, resetAfterSave = true)

        viewModel.rollOnce()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(90.0, state.currentReserves, 0.001)
        // -(-10%) * 0.50 * 20.0 = +1.00 coupling + 0.25 crawling peg = 21.25
        assertEquals(1.0, state.lastExchangeCouplingDelta, 0.001)
        assertEquals(0.25, state.lastCrawlingPegDelta, 0.001)
        assertEquals(21.25, state.currentExchangeRate, 0.001)
    }

    @Test
    fun `critical reserves threshold activates swap rescue injection`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val customConfig = DiceConfig(
            reservesMin = -10.0,
            reservesMax = -10.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 55.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.MODERATE,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.25,
            autoCentralBankDebt = false
        )
        viewModel.saveConfig(customConfig, resetAfterSave = true)
        assertFalse(viewModel.uiState.value.isCriticalReserves)

        // Drops reserves from 55.0 to 45.0 -> below 50.0 critical threshold
        viewModel.rollOnce()
        advanceUntilIdle()

        val criticalState = viewModel.uiState.value
        assertTrue(criticalState.isCriticalReserves)
        assertEquals(3, criticalState.swapsRemaining)

        // Trigger Swap rescue: strictly positive injection + decrements swapsRemaining
        viewModel.triggerSwapRescue()
        advanceUntilIdle()

        val postSwapState = viewModel.uiState.value
        assertTrue(postSwapState.currentReserves > criticalState.currentReserves)
        assertEquals(2, postSwapState.swapsRemaining)
        assertTrue(postSwapState.lastRollWasSwap)
        assertTrue(postSwapState.rollHistory.first().isSwapRoll)
    }

    @Test
    fun `random rolls update advanced stats and reset clears session`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val customConfig = DiceConfig(
            reservesMin = -10.0,
            reservesMax = 10.0,
            exchangeMin = -10.0,
            exchangeMax = 10.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.MODERATE,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.25,
            autoCentralBankDebt = false
        )
        viewModel.saveConfig(customConfig, resetAfterSave = true)

        repeat(5) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }

        val state = viewModel.uiState.value
        assertEquals(5, state.stats.totalRolls)
        assertEquals(6, state.chartPoints.size)
        assertEquals(5, state.rollHistory.size)
        assertNotNull(state.lastReservesDieValue)
        assertNotNull(state.lastExchangeDieValue)
        assertTrue(state.rollHistory.all { it.reservesDieValue in -10.0..10.0 })
        assertTrue(state.rollHistory.all { it.exchangeDieValue in -10.0..10.0 })
        assertTrue(state.stats.avgReserves > 0.0)
        assertTrue(state.stats.reservesVolatility >= 0.0)

        viewModel.resetSession()
        val resetState = viewModel.uiState.value
        assertEquals(0, resetState.stats.totalRolls)
        assertEquals(3, resetState.swapsRemaining)
        assertEquals(100.0, resetState.currentReserves, 0.001)
        assertEquals(20.0, resetState.currentExchangeRate, 0.001)
        assertNull(resetState.stats.observedCorrelation)
        assertTrue(resetState.rollHistory.isEmpty())
    }

    @Test
    fun `issuing bill adds reserves and auto repays after 4 rolls`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val customConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            autoRolloverEnabled = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(customConfig, resetAfterSave = true)

        viewModel.issueDebt(DebtInstrumentType.BILL)
        val afterIssue = viewModel.uiState.value
        assertEquals(115.0, afterIssue.currentReserves, 0.001)
        assertEquals(16.5, afterIssue.totalDebt, 0.001)
        assertEquals(15.0, afterIssue.totalDebtIssued, 0.001)
        assertEquals(1, afterIssue.activeDebts.size)
        assertEquals(4, afterIssue.activeDebts.first().remainingRolls)
        assertEquals(3.30, afterIssue.activeDebts.first().installmentPerRoll, 0.001)
        assertEquals(15.0, afterIssue.debtChartPoints.last().issuedAmount, 0.001)
        assertEquals(-0.07, afterIssue.currentDebtReservesBias, 0.001)
        assertEquals(0.07, afterIssue.currentDebtExchangeBias, 0.001)

        // Rolls 1..3: countdown decrements, each roll amortizes 3.30 USD M and lowers remainingDue & bias
        repeat(3) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }
        val midState = viewModel.uiState.value
        assertEquals(104.93, midState.currentReserves, 0.001)
        assertEquals(1, midState.activeDebts.size)
        assertEquals(1, midState.activeDebts.first().remainingRolls)
        assertEquals(6.60, midState.activeDebts.first().remainingDue, 0.001)
        assertEquals(9.90, midState.totalDebtPaid, 0.001)

        // Roll 4: -0.03 debt bias + final maturity repayment (-6.60) -> 98.30
        viewModel.rollOnce()
        advanceUntilIdle()
        val finalState = viewModel.uiState.value
        assertEquals(98.30, finalState.currentReserves, 0.001)
        assertEquals(0, finalState.activeDebts.size)
        assertEquals(0.0, finalState.totalDebt, 0.001)
        assertEquals(0.0, finalState.currentDebtReservesBias, 0.001)
        assertEquals(0.0, finalState.currentDebtExchangeBias, 0.001)
        assertEquals(16.5, finalState.totalDebtPaid, 0.001)
        assertEquals(6.60, finalState.debtChartPoints.last().paidAmount, 0.001)
        assertEquals("Vencimiento", finalState.rollHistory.first().eventLabel)
    }

    @Test
    fun `manual and auto central bank intervention dampen fx shocks`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val customConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 6.0,
            exchangeMax = 6.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = true,
            autoCentralBankDebt = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false,
            liquidityMinFactor = 1.0,
            liquidityMaxFactor = 1.0
        )
        viewModel.saveConfig(customConfig, resetAfterSave = true)

        // Auto BCRA Venta triggers on +6.0 FX die (>= 4.5): sells 4.0 reserves and halves FX shock to +3.0
        viewModel.rollOnce()
        advanceUntilIdle()
        val afterAutoCb = viewModel.uiState.value
        assertEquals(96.0, afterAutoCb.currentReserves, 0.001)
        assertEquals(23.0, afterAutoCb.currentExchangeRate, 0.001)
        assertEquals("BCRA Venta", afterAutoCb.rollHistory.first().centralBankTag)

        // Manual BCRA Compra buys +5.0 reserves (liquidityCap = 5.0) and nudges FX upward
        viewModel.interveneCentralBank(sellReserves = false)
        val afterManualBuy = viewModel.uiState.value
        assertEquals(101.0, afterManualBuy.currentReserves, 0.001)
        assertTrue(afterManualBuy.currentExchangeRate > 23.0)
        assertEquals("BCRA Compra", afterManualBuy.rollHistory.first().centralBankTag)
    }

    @Test
    fun `bcra automatically issues bill on fx spike and bond on critical reserves drop`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val fxSpikeConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 6.0,
            exchangeMax = 6.0,
            initialReserves = 65.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = true,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(fxSpikeConfig, resetAfterSave = true)

        viewModel.rollOnce()
        advanceUntilIdle()

        val afterSpike = viewModel.uiState.value
        assertEquals(80.0, afterSpike.currentReserves, 0.001)
        assertEquals(1, afterSpike.activeDebts.size)
        assertEquals(DebtInstrumentType.BILL, afterSpike.activeDebts.first().type)
        assertEquals(3, afterSpike.autoDebtCooldownRolls)
        assertEquals(15.0, afterSpike.debtChartPoints.last().issuedAmount, 0.001)
        assertEquals("BCRA Auto-Letra", afterSpike.rollHistory.first().eventLabel)

        val criticalDropConfig = DiceConfig(
            reservesMin = -10.0,
            reservesMax = -10.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 55.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = true,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(criticalDropConfig, resetAfterSave = true)

        viewModel.rollOnce()
        advanceUntilIdle()

        val afterDrop = viewModel.uiState.value
        // 55 - 10 = 45 (< 50 critical) -> BCRA auto-issues BOND (+30) -> 75.0
        assertEquals(75.0, afterDrop.currentReserves, 0.001)
        assertEquals(1, afterDrop.activeDebts.size)
        assertEquals(DebtInstrumentType.BOND, afterDrop.activeDebts.first().type)
        assertEquals(30.0, afterDrop.debtChartPoints.last().issuedAmount, 0.001)
        assertEquals("BCRA Auto-Bono", afterDrop.rollHistory.first().eventLabel)
    }

    @Test
    fun `active debt lowers reserves die and raises fx die and toggle disables auto debt`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val neutralDiceConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = true,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(neutralDiceConfig, resetAfterSave = true)

        // Manual Bond issuance (+30 principal, 36.0 due, 3.09/t over 8t) works alongside automation
        viewModel.issueDebt(DebtInstrumentType.BOND)
        val postManual = viewModel.uiState.value
        assertEquals(-0.16, postManual.currentDebtReservesBias, 0.001)
        assertEquals(0.14, postManual.currentDebtExchangeBias, 0.001)

        // Rolling neutral 0.0/0.0 common dice yields -0.16 on Reserves die, +0.14 on FX die, and pays 3.09 installment
        viewModel.rollOnce()
        advanceUntilIdle()

        val afterSkewedRoll = viewModel.uiState.value
        assertEquals(-0.16, afterSkewedRoll.lastReservesDieValue!!, 0.001)
        assertEquals(0.14, afterSkewedRoll.lastExchangeDieValue!!, 0.001)
        assertEquals(126.75, afterSkewedRoll.currentReserves, 0.001)
        assertEquals(20.14, afterSkewedRoll.currentExchangeRate, 0.001)
        assertEquals(-0.16, afterSkewedRoll.rollHistory.first().debtBiasReserves, 0.001)
        assertEquals(0.14, afterSkewedRoll.rollHistory.first().debtBiasExchange, 0.001)

        // Toggling BCRA Auto-Deuda OFF prevents automatic issuance even under stress
        viewModel.toggleAutoCentralBankDebt()
        assertFalse(viewModel.uiState.value.config.autoCentralBankDebt)
    }

    @Test
    fun `exchange band defense triggers within bank liquidity die cap`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val bandConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 8.0,
            exchangeMax = 8.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 20.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = true,
            exchangeBandFloor = 16.0,
            exchangeBandCeiling = 24.0,
            liquidityMinFactor = 0.50,
            liquidityMaxFactor = 0.50
        )
        viewModel.saveConfig(bandConfig, resetAfterSave = true)

        // FX jumps to 28.0 > ceiling 24.0; Liquidity mini-die = 0.50x -> cap = 2.50 USD M
        viewModel.rollOnce()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(0.50, state.currentLiquidityFactor, 0.001)
        assertEquals(2.50, state.currentLiquidityCapUsd, 0.001)
        assertEquals("Def. Techo", state.rollHistory.first().bandDefenseTag)
        // BCRA spent reserves capped by 2.50 USD M and pushed FX below 28.0
        assertTrue(state.currentReserves >= 97.5)
        assertTrue(state.currentReserves < 100.0)
        assertTrue(state.currentExchangeRate < 28.0)
    }

    @Test
    fun `interest rate dampens fx die spikes and increases debt repayment cost`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val rateConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 10.0,
            exchangeMax = 10.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 60.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(rateConfig, resetAfterSave = true)

        viewModel.rollOnce()
        advanceUntilIdle()

        // 60% rate dampens +10.0 FX die by 45% -> +5.50
        val afterRoll = viewModel.uiState.value
        assertEquals(5.50, afterRoll.lastExchangeDieValue!!, 0.001)
        assertEquals(25.50, afterRoll.currentExchangeRate, 0.001)

        // Issuing a BILL under 60% rate (+22%) and 500 pb EMBI from FX spike (+1.25%): 16.50 * 1.2325 = 20.34
        viewModel.issueDebt(DebtInstrumentType.BILL)
        val afterDebt = viewModel.uiState.value
        assertEquals(20.34, afterDebt.activeDebts.first().totalDue, 0.001)
        assertEquals(20.34, afterDebt.totalDebt, 0.001)
    }

    @Test
    fun `cepo shields reserves die drops while widening parallel dollar and brecha`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val cepoConfig = DiceConfig(
            reservesMin = -10.0,
            reservesMax = -10.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.STRICT,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(cepoConfig, resetAfterSave = true)

        viewModel.rollOnce()
        advanceUntilIdle()

        val afterCepoRoll = viewModel.uiState.value
        // STRICT cepo shields 65% of -10.0 loss (+6.50 saved) -> net -3.50 -> 96.50
        assertEquals(96.50, afterCepoRoll.currentReserves, 0.001)
        assertEquals(6.50, afterCepoRoll.rollHistory.first().cepoShieldAmount, 0.001)
        assertTrue(afterCepoRoll.currentParallelExchangeRate > afterCepoRoll.currentExchangeRate)
        assertTrue(afterCepoRoll.currentExchangeGapPct > 0.0)
        assertTrue(afterCepoRoll.chartPoints.last().parallelExchangeRate > afterCepoRoll.chartPoints.last().exchangeRate)
    }

    @Test
    fun `negative interest rate lowers new debt cost while pushing dollar upward`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val negRateConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = -10.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(negRateConfig, resetAfterSave = true)

        // -10% discounts new debt by 8%: 16.50 * 0.92 = 15.18
        viewModel.issueDebt(DebtInstrumentType.BILL)
        val afterBill = viewModel.uiState.value
        assertEquals(15.18, afterBill.activeDebts.first().totalDue, 0.001)

        // Rolling neutral FX die (0.0) under -10% pushes dollar upward
        viewModel.rollOnce()
        advanceUntilIdle()
        val afterRoll = viewModel.uiState.value
        assertEquals(-10.0, afterRoll.rollHistory.first().appliedInterestRatePct, 0.001)
        assertTrue(afterRoll.currentExchangeRate > 20.0)
        assertTrue(afterRoll.lastExchangeDieValue!! > 0.0)
    }

    @Test
    fun `auto and dice interest rate modes adapt within minus 10 to 60 bounds`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        // Auto mode hikes rate on FX stress
        val autoConfig = DiceConfig(
            reservesMin = -8.0,
            reservesMax = -8.0,
            exchangeMin = 7.0,
            exchangeMax = 7.0,
            initialReserves = 55.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            interestRateMode = InterestRateMode.AUTO,
            interestRatePct = 10.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(autoConfig, resetAfterSave = true)

        viewModel.rollOnce()
        advanceUntilIdle()
        val afterAutoHike = viewModel.uiState.value
        assertTrue(afterAutoHike.currentInterestRatePct > 10.0)
        assertTrue(afterAutoHike.currentInterestRatePct <= 60.0)

        // Dice mode draws within configured [-10.0, 25.0] bounds
        val diceConfig = autoConfig.copy(
            interestRateMode = InterestRateMode.DICE,
            rateDieMin = -10.0,
            rateDieMax = 25.0
        )
        viewModel.saveConfig(diceConfig, resetAfterSave = true)

        repeat(4) {
            viewModel.rollOnce()
            advanceUntilIdle()
            val state = viewModel.uiState.value
            assertNotNull(state.lastRateDieValue)
            assertTrue(state.lastRateDieValue!! in -10.0..25.0)
            assertEquals(state.lastRateDieValue, state.rollHistory.first().appliedInterestRatePct, 0.001)
        }
    }

    @Test
    fun `infinite bonds and bills scale cost progressively and shorten maturities`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val debtConfig = DiceConfig(
            reservesMin = -10.0,
            reservesMax = -10.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 200.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = true,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(debtConfig, resetAfterSave = true)

        // Manually issue 6 Bills -> exceeds old cap of 4, progressively costlier with sane floor of 3t
        repeat(6) {
            viewModel.issueDebt(DebtInstrumentType.BILL)
        }

        val afterSix = viewModel.uiState.value
        assertEquals(6, afterSix.activeDebts.size)
        val firstBill = afterSix.activeDebts[0]
        val thirdBill = afterSix.activeDebts[2]
        val sixthBill = afterSix.activeDebts[5]
        assertTrue(thirdBill.totalDue > firstBill.totalDue)
        assertTrue(sixthBill.totalDue > thirdBill.totalDue)
        assertEquals(4, firstBill.totalRolls)
        assertEquals(4, thirdBill.totalRolls)
        assertEquals(3, sixthBill.totalRolls)
        assertEquals(3, afterSix.currentBillQuote.termRolls)

        // BCRA Auto-Deuda can still issue when ratio < 120% and cooldown == 0, then enters 3-roll cooldown
        viewModel.rollOnce()
        advanceUntilIdle()
        assertEquals(7, viewModel.uiState.value.activeDebts.size)
        assertEquals(3, viewModel.uiState.value.autoDebtCooldownRolls)
    }

    @Test
    fun `embi rises on negative dice and shortfall and drops on positive dice and cash payment`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val negativeDiceConfig = DiceConfig(
            reservesMin = -10.0,
            reservesMax = -10.0,
            exchangeMin = 8.0,
            exchangeMax = 8.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            autoRolloverEnabled = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(negativeDiceConfig, resetAfterSave = true)
        val baseBillDue = viewModel.uiState.value.currentBillQuote.totalDue
        assertEquals(450, viewModel.uiState.value.currentEmbiBps)

        // Roll 1: D1=-10 (+60 pb) and D2=+8 (+40 pb) => +100 pb -> 550 pb, raising new debt cost
        viewModel.rollOnce()
        advanceUntilIdle()
        val afterNegative = viewModel.uiState.value
        assertEquals(550, afterNegative.currentEmbiBps)
        assertEquals(100, afterNegative.lastEmbiDelta)
        assertTrue(afterNegative.currentBillQuote.embiSurchargePct > 0.0)
        assertTrue(afterNegative.currentBillQuote.totalDue > baseBillDue)

        // Roll 2: Positive D1=+10 (-50 pb) and negative D2=-5 (-20 pb) => -70 pb -> 480 pb
        viewModel.saveConfig(
            negativeDiceConfig.copy(
                reservesMin = 10.0,
                reservesMax = 10.0,
                exchangeMin = -5.0,
                exchangeMax = -5.0
            ),
            resetAfterSave = false
        )
        viewModel.rollOnce()
        advanceUntilIdle()
        val afterPositive = viewModel.uiState.value
        assertEquals(480, afterPositive.currentEmbiBps)
        assertEquals(-70, afterPositive.lastEmbiDelta)

        // Punctual cash repayment cuts EMBI by -45 pb
        val cashPayConfig = negativeDiceConfig.copy(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0
        )
        viewModel.saveConfig(cashPayConfig, resetAfterSave = true)
        viewModel.issueDebt(DebtInstrumentType.BILL)
        repeat(4) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }
        val afterCashPay = viewModel.uiState.value
        assertEquals(405, afterCashPay.currentEmbiBps)
        assertEquals(-45, afterCashPay.lastEmbiDelta)

        // Debt payment shortfall spikes EMBI by +350 pb
        val shortfallConfig = cashPayConfig.copy(
            initialReserves = 1.0,
            criticalReservesThreshold = 0.0
        )
        viewModel.saveConfig(shortfallConfig, resetAfterSave = true)
        viewModel.issueDebt(DebtInstrumentType.BILL)
        repeat(4) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }
        val afterShortfall = viewModel.uiState.value
        assertTrue(afterShortfall.rollHistory.first().debtPaymentShortfall)
        assertEquals(800, afterShortfall.currentEmbiBps)
        assertEquals(350, afterShortfall.lastEmbiDelta)
    }

    @Test
    fun `rollover adhesion die refinances matured debt and is penalized by high embi`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val rolloverConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 0.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            autoRolloverEnabled = true,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false,
            adhesionMinPct = 80,
            adhesionMaxPct = 80
        )
        viewModel.saveConfig(rolloverConfig, resetAfterSave = true)

        // Case A: Baseline EMBI (450 pb) gives 0% penalty -> 80% adhesion on matured 6.60 remaining of 16.50 BILL
        // Rollover spawns a long 6-turn Canje instrument
        viewModel.issueDebt(DebtInstrumentType.BILL)
        repeat(4) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }
        val afterBaselineRollover = viewModel.uiState.value
        assertEquals(80, afterBaselineRollover.lastAdhesionPct)
        assertEquals(80, afterBaselineRollover.rollHistory.first().rolloverAdhesionPct)
        assertEquals(5.28, afterBaselineRollover.lastRolloverRefinancedUsd, 0.001)
        assertEquals(1.32, afterBaselineRollover.lastRolloverCashPaidUsd, 0.001)
        assertEquals(1, afterBaselineRollover.activeDebts.size)
        assertTrue(afterBaselineRollover.activeDebts.first().isRollover)
        assertEquals(6, afterBaselineRollover.activeDebts.first().totalRolls)

        // Case B: High EMBI (800 pb via shortfall) penalizes 80% adhesion by 10% (round-even of 10.5) -> 70% effective
        viewModel.saveConfig(
            rolloverConfig.copy(initialReserves = 1.0, autoRolloverEnabled = false),
            resetAfterSave = true
        )
        viewModel.issueDebt(DebtInstrumentType.BILL)
        repeat(4) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }
        assertEquals(800, viewModel.uiState.value.currentEmbiBps)

        viewModel.toggleAutoRollover()
        assertTrue(viewModel.uiState.value.config.autoRolloverEnabled)
        viewModel.issueDebt(DebtInstrumentType.BILL)
        repeat(4) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }
        val afterPenalizedRollover = viewModel.uiState.value
        assertEquals(70, afterPenalizedRollover.lastAdhesionPct)
        assertTrue(afterPenalizedRollover.activeDebts.first().isRollover)
        assertEquals(6, afterPenalizedRollover.activeDebts.first().totalRolls)
        assertTrue(afterPenalizedRollover.lastRolloverCashPaidUsd > 1.32)

        // Case C: Toggling Canje OFF settles matured debt 100% in cash without adhesion die
        viewModel.saveConfig(rolloverConfig, resetAfterSave = true)
        viewModel.toggleAutoRollover()
        assertFalse(viewModel.uiState.value.config.autoRolloverEnabled)
        viewModel.issueDebt(DebtInstrumentType.BILL)
        repeat(4) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }
        val afterNoRollover = viewModel.uiState.value
        assertNull(afterNoRollover.rollHistory.first().rolloverAdhesionPct)
        assertTrue(afterNoRollover.activeDebts.isEmpty())
    }

    @Test
    fun `auto debt enforces 3 roll cooldown and 120 percent ratio cap and caps dice bias`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val stressedConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 40.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 80.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = true,
            autoRolloverEnabled = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(stressedConfig, resetAfterSave = true)

        // Roll 1: Reserves (40) < Critical (80) -> Auto-Bono issues, cooldown set to 3
        viewModel.rollOnce()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.activeDebts.size)
        assertEquals(3, viewModel.uiState.value.autoDebtCooldownRolls)

        // Rolls 2..4: Cooldown blocks additional Auto-Deuda even though reserves remain below 80
        viewModel.rollOnce()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.activeDebts.size)
        assertEquals(2, viewModel.uiState.value.autoDebtCooldownRolls)

        viewModel.rollOnce()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.activeDebts.size)
        assertEquals(1, viewModel.uiState.value.autoDebtCooldownRolls)

        viewModel.rollOnce()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.activeDebts.size)
        assertEquals(0, viewModel.uiState.value.autoDebtCooldownRolls)

        // Roll 5: Cooldown reached 0 and ratio < 120% -> eligible to issue 2nd Auto-Bono
        viewModel.rollOnce()
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.activeDebts.size)
        assertEquals(3, viewModel.uiState.value.autoDebtCooldownRolls)

        // Manual extreme issuance (12 bonds) pushes Debt/Reserves >= 120% and verifies dice bias caps (-1.80 / +1.60)
        viewModel.saveConfig(
            stressedConfig.copy(initialReserves = 100.0, criticalReservesThreshold = 500.0),
            resetAfterSave = true
        )
        repeat(12) {
            viewModel.issueDebt(DebtInstrumentType.BOND)
        }
        val heavyState = viewModel.uiState.value
        assertTrue(heavyState.isAutoDebtAtRatioCap)
        assertEquals(-1.80, heavyState.currentDebtReservesBias, 0.001)
        assertEquals(1.60, heavyState.currentDebtExchangeBias, 0.001)

        val countBeforeRoll = heavyState.activeDebts.size
        viewModel.rollOnce()
        advanceUntilIdle()
        assertEquals(countBeforeRoll, viewModel.uiState.value.activeDebts.size)
    }

    @Test
    fun `currency catalog contains all 84 countries across americas and europe regions`() {
        val all = AmericasCurrencyCatalog.All
        assertEquals(84, all.size)
        assertEquals(84, all.map { it.id }.toSet().size)
        assertEquals(3, AmericasCurrencyCatalog.byRegion(AmericasRegionFilter.NORTH_AMERICA).size)
        assertEquals(20, AmericasCurrencyCatalog.byRegion(AmericasRegionFilter.CENTRAL_CARIBBEAN).size)
        assertEquals(12, AmericasCurrencyCatalog.byRegion(AmericasRegionFilter.SOUTH_AMERICA).size)
        assertEquals(25, AmericasCurrencyCatalog.byRegion(AmericasRegionFilter.EUROPE_EURO).size)
        assertEquals(24, AmericasCurrencyCatalog.byRegion(AmericasRegionFilter.EUROPE_NATIONAL).size)

        val isoCodes = all.map { it.isoCode }.toSet()
        assertTrue(
            isoCodes.containsAll(
                listOf(
                    "CAD", "USD", "MXN", "XCD", "USD / BTC", "PAB / USD", "ARS", "BRL", "VES",
                    "EUR", "ALL", "AMD", "AZN", "BYN", "BAM", "DKK", "GEL", "HUF", "ISK",
                    "KZT", "CHF", "MKD", "MDL", "NOK", "PLN", "GBP", "CZK", "RON", "RUB",
                    "RSD", "SEK", "TRY", "UAH"
                )
            )
        )
        assertEquals(6, all.count { it.isoCode == "XCD" })
        assertEquals(25, all.count { it.isoCode == "EUR" })
        assertEquals(2, all.count { it.isoCode == "CHF" })
        assertTrue(
            AmericasCurrencyCatalog.byRegion(AmericasRegionFilter.EUROPE_EURO)
                .all { it.tier == CurrencyVolatilityTier.RESERVE_STRONG }
        )
        assertTrue(all.all { it.bilateralMinPct < it.bilateralMaxPct })
    }

    @Test
    fun `regional currency roulette and manual selection respect region filter`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        viewModel.selectSwapRegion(AmericasRegionFilter.SOUTH_AMERICA)
        repeat(6) {
            viewModel.rollCurrencyRoulette()
            val selected = viewModel.uiState.value.selectedSwapCurrency
            assertEquals(AmericasRegion.SOUTH_AMERICA, selected.region)
            assertNotNull(viewModel.uiState.value.lastCurrencySwapNote)
        }

        viewModel.selectSwapRegion(AmericasRegionFilter.CENTRAL_CARIBBEAN)
        repeat(6) {
            viewModel.rollCurrencyRoulette()
            assertEquals(AmericasRegion.CENTRAL_CARIBBEAN, viewModel.uiState.value.selectedSwapCurrency.region)
        }

        viewModel.selectSwapCurrency("ca_cad")
        assertEquals("CAD", viewModel.uiState.value.selectedSwapCurrency.isoCode)
        assertEquals(AmericasRegion.NORTH_AMERICA, viewModel.uiState.value.selectedSwapCurrency.region)
    }

    @Test
    fun `tactical regional swap injects reserves with bilateral die and unwinds after 5 rolls`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val neutralConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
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
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(neutralConfig, resetAfterSave = true)

        viewModel.selectSwapCurrency("br_brl")
        val brl = viewModel.uiState.value.selectedSwapCurrency
        viewModel.activateCurrencySwap()

        val afterFirstSwap = viewModel.uiState.value
        assertEquals(1, afterFirstSwap.activeCurrencySwaps.size)
        assertEquals(5, afterFirstSwap.activeCurrencySwaps.first().remainingRolls)
        assertTrue(afterFirstSwap.currentReserves >= 105.0)
        assertNotNull(afterFirstSwap.lastBilateralDiePct)
        assertTrue(afterFirstSwap.lastBilateralDiePct!! in brl.bilateralMinPct..brl.bilateralMaxPct)
        assertEquals("BRL", afterFirstSwap.rollHistory.first().swapCurrencyCode)

        // Concurrent swap cap is 5
        viewModel.selectSwapCurrency("ca_cad")
        viewModel.activateCurrencySwap()
        viewModel.selectSwapCurrency("mx_mxn")
        viewModel.activateCurrencySwap()
        viewModel.selectSwapCurrency("cl_clp")
        viewModel.activateCurrencySwap()
        viewModel.selectSwapCurrency("pe_pen")
        viewModel.activateCurrencySwap()
        assertEquals(5, viewModel.uiState.value.activeCurrencySwaps.size)
        viewModel.activateCurrencySwap()
        assertEquals(5, viewModel.uiState.value.activeCurrencySwaps.size)
        assertTrue(viewModel.uiState.value.activeSwapReservesUsd > 0.0)

        // Advance 4 rolls -> all 5 swaps remain open at remainingRolls = 1
        repeat(4) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }
        assertEquals(5, viewModel.uiState.value.activeCurrencySwaps.size)
        assertTrue(viewModel.uiState.value.activeCurrencySwaps.all { it.remainingRolls == 1 })

        // Roll 5 -> all 5 swaps mature and unwind with exit bilateral FX die; temporary reserves return to 0
        val reservesBeforeUnwind = viewModel.uiState.value.currentReserves
        viewModel.rollOnce()
        advanceUntilIdle()
        val afterUnwind = viewModel.uiState.value
        assertTrue(afterUnwind.activeCurrencySwaps.isEmpty())
        assertEquals(0.0, afterUnwind.activeSwapReservesUsd, 0.001)
        assertTrue(afterUnwind.currentReserves < reservesBeforeUnwind)
        assertTrue(afterUnwind.totalSwapPaidOffUsd > 0.0)
        val unwindRecord = afterUnwind.rollHistory.first()
        assertNotNull(unwindRecord.swapBilateralDiePct)
        assertTrue(unwindRecord.swapUnwindCostUsd > 0.0)
        assertTrue(afterUnwind.swapChartPoints.any { it.activatedUsd > 0.0 })
        assertTrue(afterUnwind.swapChartPoints.last().paidOffUsd > 0.0)
    }

    @Test
    fun `auto swap activates on dice stress with cooldown and tracks cumulative top 5 countries`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val autoSwapConfig = DiceConfig(
            reservesMin = -6.0,
            reservesMax = -6.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            autoRolloverEnabled = false,
            autoRegionalSwap = true,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(autoSwapConfig, resetAfterSave = true)

        // Roll 1: D1 = -6.0 triggers Auto-Swap automatically and sets 2-roll cooldown
        viewModel.rollOnce()
        advanceUntilIdle()
        val afterFirstAuto = viewModel.uiState.value
        assertEquals(1, afterFirstAuto.activeCurrencySwaps.size)
        assertEquals(2, afterFirstAuto.autoSwapCooldownRolls)
        assertTrue(afterFirstAuto.activeSwapReservesUsd > 0.0)
        assertTrue(afterFirstAuto.rollHistory.first().swapActivatedAmount > 0.0)
        assertTrue(afterFirstAuto.rollHistory.first().eventLabel?.contains("Auto-Swap") == true)

        // Rolls 2 & 3: cooldown prevents new auto-swap
        viewModel.rollOnce()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.activeCurrencySwaps.size)
        assertEquals(1, viewModel.uiState.value.autoSwapCooldownRolls)

        viewModel.rollOnce()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.activeCurrencySwaps.size)
        assertEquals(0, viewModel.uiState.value.autoSwapCooldownRolls)

        // Roll 4: cooldown == 0 -> 2nd Auto-Swap fires
        viewModel.rollOnce()
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.activeCurrencySwaps.size)
        assertEquals(2, viewModel.uiState.value.autoSwapCooldownRolls)

        // Toggle Auto-Swap OFF and verify Top 5 cumulative ranking across > 5 distinct countries
        viewModel.toggleAutoRegionalSwap()
        assertFalse(viewModel.uiState.value.config.autoRegionalSwap)

        viewModel.saveConfig(autoSwapConfig.copy(autoRegionalSwap = false), resetAfterSave = true)
        // Request Brazil 3 times, Canada 2 times, and 4 more countries 1 time each -> Top 5 capped at 5 & led by BRL
        repeat(3) {
            viewModel.selectSwapCurrency("br_brl")
            viewModel.activateCurrencySwap()
        }
        repeat(2) {
            viewModel.selectSwapCurrency("ca_cad")
            viewModel.activateCurrencySwap()
        }
        // Let those 5 mature so new slots open while cumulative Top 5 preserves history
        repeat(5) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }
        assertTrue(viewModel.uiState.value.activeCurrencySwaps.isEmpty())

        listOf("mx_mxn", "cl_clp", "pe_pen", "uy_uyu").forEach { id ->
            viewModel.selectSwapCurrency(id)
            viewModel.activateCurrencySwap()
        }

        val top5 = viewModel.uiState.value.topSwapCountries
        assertEquals(5, top5.size)
        assertEquals("BRL", top5[0].isoCode)
        assertEquals(3, top5[0].requestCount)
        assertEquals("CAD", top5[1].isoCode)
        assertEquals(2, top5[1].requestCount)
    }

    @Test
    fun `variable crawling peg die respects configured bounds and reacts to D2 bias`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val baseConfig = DiceConfig(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 10.0,
            exchangeMax = 10.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 20.0,
            crawlingPegStep = 0.25,
            crawlingPegMode = CrawlingPegMode.VARIABLE_DICE,
            crawlingPegDieMin = 0.0,
            crawlingPegDieMax = 0.75,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            autoRolloverEnabled = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(baseConfig, resetAfterSave = true)

        // High D2 (+10.0) accelerates/biases Variable Crawling Peg within [0.0, 0.75]
        repeat(6) {
            viewModel.rollOnce()
            advanceUntilIdle()
            val s = viewModel.uiState.value
            assertNotNull(s.lastCrawlingPegDieValue)
            assertTrue(s.lastCrawlingPegDieValue!! in 0.0..0.75)
            assertTrue(s.lastCrawlingPegRegime in listOf("Frena", "Acelera"))
            assertEquals(s.lastCrawlingPegRegime, s.rollHistory.first().crawlingPegRegimeTag)
            assertEquals(s.lastCrawlingPegDieValue!!, s.rollHistory.first().crawlingPegDelta, 0.001)
        }

        // Negative D2 (-10.0) compresses Variable Crawling Peg toward freeze/brake
        viewModel.saveConfig(
            baseConfig.copy(exchangeMin = -10.0, exchangeMax = -10.0),
            resetAfterSave = true
        )
        repeat(6) {
            viewModel.rollOnce()
            advanceUntilIdle()
            val s = viewModel.uiState.value
            assertNotNull(s.lastCrawlingPegDieValue)
            assertTrue(s.lastCrawlingPegDieValue!! in 0.0..0.38)
            assertTrue(s.lastCrawlingPegRegime in listOf("Congela", "Frena"))
            assertEquals(s.lastCrawlingPegRegime, s.rollHistory.first().crawlingPegRegimeTag)
        }

        // Switching back to FIXED restores exact fixed step (0.25) and clears regime tag
        viewModel.setCrawlingPegMode(CrawlingPegMode.FIXED)
        viewModel.saveConfig(
            baseConfig.copy(
                crawlingPegMode = CrawlingPegMode.FIXED,
                exchangeMin = 0.0,
                exchangeMax = 0.0
            ),
            resetAfterSave = true
        )
        viewModel.rollOnce()
        advanceUntilIdle()
        val fixedState = viewModel.uiState.value
        assertEquals(0.25, fixedState.lastCrawlingPegDelta, 0.001)
        assertEquals(20.25, fixedState.currentExchangeRate, 0.001)
        assertNull(fixedState.rollHistory.first().crawlingPegRegimeTag)
    }

    @Test
    fun `europe euro and national filters scope roulette and auto swap`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        // Roulette scoped to Eurozone + EU microstates
        viewModel.selectSwapRegion(AmericasRegionFilter.EUROPE_EURO)
        repeat(6) {
            viewModel.rollCurrencyRoulette()
            val selected = viewModel.uiState.value.selectedSwapCurrency
            assertEquals(AmericasRegion.EUROPE_EURO, selected.region)
            assertEquals("EUR", selected.isoCode)
        }

        // Roulette scoped to European national currencies
        viewModel.selectSwapRegion(AmericasRegionFilter.EUROPE_NATIONAL)
        repeat(6) {
            viewModel.rollCurrencyRoulette()
            assertEquals(AmericasRegion.EUROPE_NATIONAL, viewModel.uiState.value.selectedSwapCurrency.region)
        }

        // Auto-Swap triggered by stress respects active EUROPE_EURO filter
        val euroAutoConfig = DiceConfig(
            reservesMin = -6.0,
            reservesMax = -6.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 50.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            autoRolloverEnabled = false,
            autoRegionalSwap = true,
            selectedSwapRegion = AmericasRegionFilter.EUROPE_EURO,
            selectedSwapCurrencyId = "de_eur",
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(euroAutoConfig, resetAfterSave = true)

        viewModel.rollOnce()
        advanceUntilIdle()
        val afterEuroAuto = viewModel.uiState.value
        assertEquals(1, afterEuroAuto.activeCurrencySwaps.size)
        val activeSwap = afterEuroAuto.activeCurrencySwaps.first()
        assertEquals("EUR", activeSwap.isoCode)
        assertEquals(AmericasRegion.EUROPE_EURO, AmericasCurrencyCatalog.findById(activeSwap.currencyId).region)
        assertNotNull(afterEuroAuto.lastSwapPowerFactor)
        assertTrue(afterEuroAuto.lastSwapPowerFactor!! in 0.75..1.65)
    }

    @Test
    fun `auto swap triggers on two-roll negative D1 streak and band ceiling breach with D-SWAP power die`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        // 1. Two-roll gentle negative D1 streak (-2.0 twice, reserves > critical, no band breach) triggers "Racha"
        val streakConfig = DiceConfig(
            reservesMin = -2.0,
            reservesMax = -2.0,
            exchangeMin = 0.0,
            exchangeMax = 0.0,
            initialReserves = 120.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 40.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = false,
            autoCentralBankDebt = false,
            autoRolloverEnabled = false,
            autoRegionalSwap = true,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 0.0,
            cepoLevel = CepoLevel.OFF,
            exchangeBandEnabled = false
        )
        viewModel.saveConfig(streakConfig, resetAfterSave = true)

        // Roll 1: D1 = -2.0 -> streak = 1, no Auto-Swap yet
        viewModel.rollOnce()
        advanceUntilIdle()
        val roll1 = viewModel.uiState.value
        assertEquals(1, roll1.negativeReservesDieStreak)
        assertTrue(roll1.activeCurrencySwaps.isEmpty())
        assertNotNull(roll1.lastSwapPowerFactor)
        assertTrue(roll1.lastSwapPowerFactor!! in 0.75..1.65)

        // Roll 2: D1 = -2.0 -> streak = 2 -> triggers Auto-Swap "Racha"
        viewModel.rollOnce()
        advanceUntilIdle()
        val roll2 = viewModel.uiState.value
        assertEquals(2, roll2.negativeReservesDieStreak)
        assertEquals(1, roll2.activeCurrencySwaps.size)
        assertEquals("Racha", roll2.lastAutoSwapTriggerTag)
        assertEquals("Racha", roll2.rollHistory.first().autoSwapTriggerTag)
        assertTrue(roll2.rollHistory.first().swapPowerFactor!! in 0.75..1.65)
        assertTrue(roll2.rollHistory.first().swapActivatedAmount >= 5.0)

        // 2. Band ceiling breach when LIQ is tiny (0.25x -> 1.25 USD M) triggers "Banda" Auto-Swap + extra ceiling defense
        val bandConfig = streakConfig.copy(
            reservesMin = 0.0,
            reservesMax = 0.0,
            exchangeMin = 9.0,
            exchangeMax = 9.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            exchangeBandEnabled = true,
            exchangeBandFloor = 16.0,
            exchangeBandCeiling = 24.0,
            liquidityMinFactor = 0.25,
            liquidityMaxFactor = 0.25
        )
        viewModel.saveConfig(bandConfig, resetAfterSave = true)

        viewModel.rollOnce()
        advanceUntilIdle()
        val afterBandSwap = viewModel.uiState.value
        assertEquals(1, afterBandSwap.activeCurrencySwaps.size)
        assertEquals("Banda", afterBandSwap.lastAutoSwapTriggerTag)
        assertEquals("Banda", afterBandSwap.rollHistory.first().autoSwapTriggerTag)
        assertTrue(afterBandSwap.rollHistory.first().bandDefenseTag?.contains("Swap") == true)
        assertTrue(afterBandSwap.currentExchangeRate < 29.0)
        assertTrue(afterBandSwap.currentReserves > 100.0)
    }
}



