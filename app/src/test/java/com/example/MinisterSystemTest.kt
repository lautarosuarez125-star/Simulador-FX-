package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PreferencesRepository
import com.example.model.CepoLevel
import com.example.model.CrawlingPegMode
import com.example.model.DiceConfig
import com.example.model.InterestRateMode
import com.example.model.MinisterPolicyEngine
import com.example.model.MinisterProfile
import com.example.model.MonteCarloEngine
import com.example.model.PolicyLever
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
class MinisterSystemTest {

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
    fun `default minister is NONE with no locks or statistical distortion`() {
        val base = DiceConfig()
        assertEquals(MinisterProfile.NONE, base.activeMinister)
        assertEquals(base, MinisterPolicyEngine.enforceLockedConfig(base))

        val mods = MinisterPolicyEngine.applyPostDiceModifiers(
            profile = MinisterProfile.NONE,
            resDie = 4.5,
            fxDie = -2.0,
            currentReserves = 80.0,
            criticalThreshold = 50.0,
            debtToReservesRatio = 0.2,
            maturedDebtPaidOnTimeWithoutNewIssue = false
        )
        assertEquals(4.5, mods.adjustedResDie, 0.001)
        assertEquals(-2.0, mods.adjustedFxDie, 0.001)
        assertEquals(0, mods.embiShiftBps)
    }

    @Test
    fun `policy engine enforces doctrinal locks for all four historical ministers`() {
        val base = DiceConfig(initialExchangeRate = 25.0)

        val cereijo = MinisterPolicyEngine.enforceLockedConfig(base, MinisterProfile.CEREIJO, 25.0)
        assertEquals(CepoLevel.STRICT, cereijo.cepoLevel)
        assertEquals(InterestRateMode.MANUAL, cereijo.interestRateMode)
        assertEquals(-5.0, cereijo.interestRatePct, 0.001)
        assertTrue(cereijo.exchangeBandEnabled)
        assertFalse(cereijo.autoCentralBankDebt)

        val martinez = MinisterPolicyEngine.enforceLockedConfig(base, MinisterProfile.MARTINEZ_DE_HOZ, 25.0)
        assertEquals(CepoLevel.OFF, martinez.cepoLevel)
        assertEquals(CrawlingPegMode.FIXED, martinez.crawlingPegMode)
        assertEquals(0.35, martinez.crawlingPegStep, 0.001)
        assertEquals(InterestRateMode.AUTO, martinez.interestRateMode)
        assertTrue(martinez.autoCentralBankDebt)
        assertEquals(28.0, MinisterPolicyEngine.enforceInterestRateFloor(MinisterProfile.MARTINEZ_DE_HOZ, 12.0), 0.001)

        val cavallo = MinisterPolicyEngine.enforceLockedConfig(base, MinisterProfile.CAVALLO, 25.0)
        assertEquals(CepoLevel.OFF, cavallo.cepoLevel)
        assertEquals(0.0, cavallo.crawlingPegStep, 0.001)
        assertTrue(cavallo.exchangeBandEnabled)
        assertEquals(24.5, cavallo.exchangeBandFloor, 0.001)
        assertEquals(25.5, cavallo.exchangeBandCeiling, 0.001)
        assertTrue(cavallo.autoCentralBankIntervention)

        val lavagna = MinisterPolicyEngine.enforceLockedConfig(base, MinisterProfile.LAVAGNA, 25.0)
        assertEquals(CepoLevel.SOFT, lavagna.cepoLevel)
        assertEquals(CrawlingPegMode.VARIABLE_DICE, lavagna.crawlingPegMode)
        assertFalse(lavagna.autoCentralBankDebt)
        assertTrue(lavagna.autoCentralBankIntervention)
    }

    @Test
    fun `viewModel enforces locked levers and unlocks after returning to free management`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo, testDispatcher)

        viewModel.saveConfig(DiceConfig(autoCentralBankDebt = false), resetAfterSave = true)
        viewModel.appointMinister(MinisterProfile.CAVALLO, termRounds = 12)
        advanceUntilIdle()

        val activeState = viewModel.uiState.value
        assertTrue(activeState.ministerSession.isActive)
        assertTrue(activeState.ministerSession.isLeverLocked(PolicyLever.CEPO))
        assertEquals(CepoLevel.OFF, activeState.config.cepoLevel)

        // Attempt to override locked levers must be ignored
        viewModel.setCepoLevel(CepoLevel.STRICT)
        viewModel.setCrawlingPegMode(CrawlingPegMode.VARIABLE_DICE)
        viewModel.toggleExchangeBandEnabled()
        viewModel.setInterestRateMode(InterestRateMode.MANUAL)
        viewModel.toggleAutoCentralBank()
        advanceUntilIdle()

        val afterBlockedAttempts = viewModel.uiState.value
        assertEquals(CepoLevel.OFF, afterBlockedAttempts.config.cepoLevel)
        assertEquals(CrawlingPegMode.FIXED, afterBlockedAttempts.config.crawlingPegMode)
        assertTrue(afterBlockedAttempts.config.exchangeBandEnabled)
        assertEquals(InterestRateMode.AUTO, afterBlockedAttempts.config.interestRateMode)
        assertTrue(afterBlockedAttempts.config.autoCentralBankIntervention)

        // Release to free management unlocks levers
        viewModel.releaseMinisterToFree()
        advanceUntilIdle()
        viewModel.setCepoLevel(CepoLevel.SOFT)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.ministerSession.isActive)
        assertEquals(CepoLevel.SOFT, viewModel.uiState.value.config.cepoLevel)
    }

    @Test
    fun `fixed term countdown triggers reelection sheet at zero and reelect increments term`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo, testDispatcher)

        viewModel.saveConfig(
            DiceConfig(
                reservesMin = 1.0,
                reservesMax = 1.0,
                exchangeMin = 0.0,
                exchangeMax = 0.0,
                autoCentralBankDebt = false
            ),
            resetAfterSave = true
        )
        viewModel.appointMinister(MinisterProfile.LAVAGNA, termRounds = 8)
        advanceUntilIdle()

        repeat(7) {
            viewModel.rollOnce()
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.ministerSession.isReelectionPromptOpen)
        }
        assertEquals(1, viewModel.uiState.value.ministerSession.rollsRemainingInTerm)

        // 8th roll finishes the term and opens re-election prompt
        viewModel.rollOnce()
        advanceUntilIdle()

        val endTermState = viewModel.uiState.value
        assertEquals(0, endTermState.ministerSession.rollsRemainingInTerm)
        assertEquals(8, endTermState.ministerSession.rollsCompletedInTerm)
        assertTrue(endTermState.ministerSession.isReelectionPromptOpen)
        assertNotNull(endTermState.rollHistory.first().ministerTag)

        // Re-elect for 12 rounds -> term #2 starts cleanly
        viewModel.reelectActiveMinister(12)
        advanceUntilIdle()

        val termTwo = viewModel.uiState.value.ministerSession
        assertEquals(2, termTwo.termNumber)
        assertEquals(12, termTwo.rollsRemainingInTerm)
        assertEquals(0, termTwo.rollsCompletedInTerm)
        assertFalse(termTwo.isReelectionPromptOpen)
    }

    @Test
    fun `monte carlo simulation applies active minister modifiers and returns ordered percentiles`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        val viewModel = SimulatorViewModel(repo, testDispatcher)

        viewModel.appointMinister(MinisterProfile.CEREIJO, termRounds = 12)
        advanceUntilIdle()

        val result = MonteCarloEngine.runProjection(
            snapshot = viewModel.uiState.value,
            horizonRounds = 10,
            simCount = 60,
            random = Random(42)
        )
        assertEquals(11, result.steps.size)
        result.steps.forEach { step ->
            assertTrue(step.resP10 <= step.resP50 + 0.01)
            assertTrue(step.resP50 <= step.resP90 + 0.01)
            assertTrue(step.fxP10 <= step.fxP50 + 0.01)
            assertTrue(step.fxP50 <= step.fxP90 + 0.01)
        }
    }
}
