package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PreferencesRepository
import com.example.model.AnalyticsChartPoint
import com.example.model.AnalyticsMath
import com.example.model.AnalyticsWindow
import com.example.model.CandleGrouping
import com.example.model.CepoLevel
import com.example.model.CouplingStrength
import com.example.model.DebtInstrumentType
import com.example.model.DiceConfig
import com.example.model.DiceModulesConfig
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnalyticsMathTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun samplePoints(count: Int): List<AnalyticsChartPoint> {
        return (0 until count).map { idx ->
            val fx = 20.0 + idx * 0.4
            AnalyticsChartPoint(
                step = idx,
                fxOpen = fx - 0.2,
                fxHigh = fx + 0.5,
                fxLow = fx - 0.4,
                fxClose = fx,
                parallelFx = fx * 1.15,
                gapPct = 15.0,
                liquidTotalUsd = 100.0 + idx,
                ownNetLiquidUsd = 70.0 + idx,
                swapsUsd = 18.0,
                transitoryUsd = 12.0,
                goldSdrUsd = 25.0,
                totalDebtUsd = 30.0,
                interestRatePct = 20.0,
                carryIndex = 100.0 + idx * 0.5,
                inflationIndex = 100.0 + idx * 0.8,
                realExchangeIndex = 100.0 - idx * 0.2,
                remExpectedFxDie = 0.5,
                actualFxDie = 0.8
            )
        }
    }

    @Test
    fun `sliceWindow supports 15t 30t All and zoom panning bounds`() {
        val pts = samplePoints(40)

        val win15 = AnalyticsMath.sliceWindow(pts, AnalyticsWindow.LAST_15, zoomLevel = 1f, panOffsetFraction = 0f)
        assertEquals(15, win15.points.size)
        assertEquals(25, win15.points.first().step)
        assertEquals(39, win15.points.last().step)
        assertTrue(win15.canPanBack)
        assertFalse(win15.canPanForward)

        // Zoom 2x on ALL (40 points -> 20 visible)
        val zoomedRight = AnalyticsMath.sliceWindow(pts, AnalyticsWindow.ALL, zoomLevel = 2f, panOffsetFraction = 0f)
        assertEquals(20, zoomedRight.points.size)
        assertEquals(20, zoomedRight.points.first().step)
        assertTrue(zoomedRight.canPanBack)
        assertFalse(zoomedRight.canPanForward)

        val zoomedLeft = AnalyticsMath.sliceWindow(pts, AnalyticsWindow.ALL, zoomLevel = 2f, panOffsetFraction = 1f)
        assertEquals(20, zoomedLeft.points.size)
        assertEquals(0, zoomedLeft.points.first().step)
        assertFalse(zoomedLeft.canPanBack)
        assertTrue(zoomedLeft.canPanForward)
    }

    @Test
    fun `buildOhlcCandles aggregates open high low close and volatility bands`() {
        val pts = samplePoints(9)
        val grouped3 = AnalyticsMath.buildOhlcCandles(pts, CandleGrouping.THREE)
        assertEquals(3, grouped3.size)

        val first = grouped3.first()
        assertEquals(0, first.startStep)
        assertEquals(2, first.endStep)
        assertEquals(pts[0].fxOpen, first.open, 0.001)
        assertEquals(pts[2].fxClose, first.close, 0.001)
        assertTrue(first.high >= first.close)
        assertTrue(first.low <= first.open)
        assertTrue(first.bandUpper > first.rollingMean)
        assertTrue(first.bandLower < first.rollingMean)
    }

    @Test
    fun `viewmodel records composition ohlc and macro indices across rolls and swaps`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo)

        val cfg = DiceConfig(
            reservesMin = 2.0,
            reservesMax = 2.0,
            exchangeMin = 3.0,
            exchangeMax = 3.0,
            initialReserves = 100.0,
            initialExchangeRate = 20.0,
            impactMode = ImpactMode.DIRECT,
            couplingStrength = CouplingStrength.OFF,
            criticalReservesThreshold = 30.0,
            crawlingPegStep = 0.0,
            autoCentralBankIntervention = true,
            autoCentralBankDebt = false,
            autoRolloverEnabled = false,
            interestRateMode = InterestRateMode.MANUAL,
            interestRatePct = 25.0,
            cepoLevel = CepoLevel.SOFT,
            exchangeBandEnabled = true,
            exchangeBandFloor = 16.0,
            exchangeBandCeiling = 21.5,
            diceModules = DiceModulesConfig.AllOn
        )
        viewModel.saveConfig(cfg, resetAfterSave = true)

        viewModel.issueDebt(DebtInstrumentType.BOND)
        viewModel.activateCurrencySwap()
        repeat(4) {
            viewModel.rollOnce()
            advanceUntilIdle()
        }

        val state = viewModel.uiState.value
        assertEquals(7, state.analyticsChartPoints.size)
        val latest = state.analyticsChartPoints.last()
        assertTrue(latest.grossReservesUsd >= latest.liquidTotalUsd)
        assertEquals(
            latest.liquidTotalUsd,
            AnalyticsMath.round2(latest.ownNetLiquidUsd + latest.swapsUsd + latest.transitoryUsd),
            0.05
        )
        assertTrue(latest.totalDebtUsd > 0.0)
        assertTrue(latest.carryIndex != 100.0)
        assertTrue(latest.inflationIndex > 100.0)
    }
}
