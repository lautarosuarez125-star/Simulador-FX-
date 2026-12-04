package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PreferencesRepository
import com.example.model.DiceConfig
import com.example.model.DiceModulesConfig
import com.example.model.MonteCarloEngine
import com.example.model.MonteCarloFocusSeries
import com.example.model.MonteCarloHorizon
import com.example.model.MonteCarloSimCount
import com.example.model.SimulatorUiState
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
class MonteCarloEngineTest {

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
    fun `monte carlo engine enforces ordered percentiles and bounded probabilities`() {
        val snapshot = SimulatorUiState(
            config = DiceConfig(
                reservesMin = -8.0,
                reservesMax = 8.0,
                exchangeMin = -6.0,
                exchangeMax = 8.0,
                initialReserves = 100.0,
                initialExchangeRate = 20.0,
                criticalReservesThreshold = 75.0,
                exchangeBandEnabled = true,
                exchangeBandFloor = 16.0,
                exchangeBandCeiling = 24.0,
                diceModules = DiceModulesConfig.CoreWave
            ),
            currentReserves = 100.0,
            currentExchangeRate = 20.0
        )

        val result = MonteCarloEngine.runProjection(
            snapshot = snapshot,
            horizonRounds = 20,
            simCount = 120,
            random = Random(12345)
        )

        assertEquals(20, result.horizonRounds)
        assertEquals(120, result.simCount)
        assertEquals(21, result.steps.size)
        assertTrue(result.samplePaths.isNotEmpty())

        result.steps.forEach { step ->
            assertTrue(step.resP10 <= step.resP50)
            assertTrue(step.resP50 <= step.resP90)
            assertTrue(step.fxP10 <= step.fxP50)
            assertTrue(step.fxP50 <= step.fxP90)
            assertTrue(step.resP10 >= 0.0)
            assertTrue(step.fxP10 >= 0.01)
        }

        assertTrue(result.criticalReservesProbPct in 0.0..100.0)
        assertTrue(result.zeroReservesProbPct in 0.0..100.0)
        assertTrue(result.bandCeilingBreachProbPct in 0.0..100.0)
        assertTrue(result.medianEmbiBps >= 100)
    }

    @Test
    fun `monte carlo projection works with all 20 dice modules enabled`() {
        val snapshot = SimulatorUiState(
            config = DiceConfig(
                diceModules = DiceModulesConfig.AllOn
            ),
            currentReserves = 100.0,
            currentExchangeRate = 20.0
        )

        val result = MonteCarloEngine.runProjection(
            snapshot = snapshot,
            horizonRounds = 15,
            simCount = 100,
            random = Random(99)
        )

        assertEquals(16, result.steps.size)
        val terminal = result.steps.last()
        assertTrue(terminal.resP90 > terminal.resP10)
        assertTrue(terminal.fxP90 > terminal.fxP10)
    }

    @Test
    fun `viewmodel runs monte carlo projection and marks stale after roll`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo, computeDispatcher = testDispatcher)
        advanceUntilIdle()

        viewModel.setMonteCarloHorizon(MonteCarloHorizon.TEN)
        advanceUntilIdle()
        val res1 = viewModel.uiState.value.monteCarlo.result
        assertNotNull(res1)
        assertEquals(10, res1?.horizonRounds)
        assertFalse(viewModel.uiState.value.monteCarlo.isStale)
        assertFalse(viewModel.uiState.value.monteCarlo.isRunning)

        viewModel.setMonteCarloFocusSeries(MonteCarloFocusSeries.EXCHANGE_RATE)
        assertEquals(MonteCarloFocusSeries.EXCHANGE_RATE, viewModel.uiState.value.monteCarlo.focusSeries)

        viewModel.setMonteCarloSimCount(MonteCarloSimCount.N100)
        advanceUntilIdle()
        assertEquals(100, viewModel.uiState.value.monteCarlo.result?.simCount)

        // Rolling dice advances world state and marks previous projection stale
        viewModel.rollOnce()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.monteCarlo.isStale)
    }
}
