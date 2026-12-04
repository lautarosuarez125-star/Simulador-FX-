package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.model.ActiveCurrencySwap
import com.example.model.AmericasCurrencyCatalog
import com.example.model.AmericasRegionFilter
import com.example.model.AnalyticsChartPoint
import com.example.model.AnalyticsMath
import com.example.model.AutoSpeed
import com.example.model.CepoLevel
import com.example.model.ChartPoint
import com.example.model.ChartSeriesMode
import com.example.model.CrawlingPegMode
import com.example.model.CurrencyVolatilityTier
import com.example.model.DebtChartPoint
import com.example.model.DebtInstrument
import com.example.model.DebtInstrumentType
import com.example.model.DebtQuote
import com.example.model.DiceConfig
import com.example.model.DiceModuleId
import com.example.model.DiceModulesConfig
import com.example.model.DiceModulesEngine
import com.example.model.DiceModulesMemoryState
import com.example.model.ImpactMode
import com.example.model.InterestRateMode
import com.example.model.MinisterPolicyEngine
import com.example.model.MinisterProfile
import com.example.model.MinisterSessionState
import com.example.model.MinisterTermLength
import com.example.model.MonetaryPolicyMath
import com.example.model.MonteCarloEngine
import com.example.model.PolicyLever
import com.example.model.MonteCarloFocusSeries
import com.example.model.MonteCarloHorizon
import com.example.model.MonteCarloSimCount
import com.example.model.MonteCarloUiState
import com.example.model.RollRecord
import com.example.model.SessionStats
import com.example.model.SimulatorUiState
import com.example.model.SwapChartPoint
import com.example.model.SwapCountryUsage
import com.example.util.NumberFormatters
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

class SimulatorViewModel(
    private val repository: PreferencesRepository,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _uiState = MutableStateFlow(SimulatorUiState())
    val uiState: StateFlow<SimulatorUiState> = _uiState.asStateFlow()

    private var autoRollJob: Job? = null
    private var singleRollJob: Job? = null
    private var initialLoadJob: Job? = null
    private var monteCarloJob: Job? = null

    private var nextDebtId: Int = 1
    private var nextCurrencySwapId: Int = 1
    private var nextRecordId: Long = 1L

    private val reservesSeries = mutableListOf<Double>()
    private val exchangeSeries = mutableListOf<Double>()
    private val reservesDeltas = mutableListOf<Double>()
    private val exchangeDeltas = mutableListOf<Double>()
    private val swapCountryUsageMap = mutableMapOf<String, SwapCountryUsage>()

    init {
        initialLoadJob = viewModelScope.launch {
            val savedConfig = repository.configFlow.first()
            _uiState.update { state ->
                if (state.rollHistory.isEmpty() && state.activeDebts.isEmpty() && state.activeCurrencySwaps.isEmpty()) {
                    buildResetState(savedConfig, state.chartMode)
                } else {
                    state.copy(
                        config = savedConfig,
                        selectedSwapCurrency = AmericasCurrencyCatalog.findById(savedConfig.selectedSwapCurrencyId),
                        isCriticalReserves = state.currentReserves < savedConfig.criticalReservesThreshold
                    )
                }
            }
        }
    }

    fun rollOnce() {
        val current = _uiState.value
        if (current.isRolling) return
        singleRollJob?.cancel()
        singleRollJob = viewModelScope.launch {
            performAnimatedRoll(isSwap = false)
        }
    }

    fun triggerSwapRescue() {
        val current = _uiState.value
        if (current.isRolling || !current.isCriticalReserves || current.swapsRemaining <= 0) return
        if (current.isAutoRolling) {
            stopAutoRoll()
        }
        singleRollJob?.cancel()
        singleRollJob = viewModelScope.launch {
            performAnimatedRoll(isSwap = true)
        }
    }

    fun selectSwapRegion(region: AmericasRegionFilter) {
        val currentCurrency = _uiState.value.selectedSwapCurrency
        val pool = AmericasCurrencyCatalog.byRegion(region)
        val nextCurrency = if (pool.any { it.id == currentCurrency.id }) {
            currentCurrency
        } else {
            pool.first()
        }
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(
                    selectedSwapRegion = region,
                    selectedSwapCurrencyId = nextCurrency.id
                ),
                selectedSwapCurrency = nextCurrency
            )
        }
        viewModelScope.launch {
            repository.updateSelectedSwapRegion(region)
            if (nextCurrency.id != currentCurrency.id) {
                repository.updateSelectedSwapCurrencyId(nextCurrency.id)
            }
        }
    }

    fun selectSwapCurrency(currencyId: String) {
        val chosen = AmericasCurrencyCatalog.findById(currencyId)
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(selectedSwapCurrencyId = chosen.id),
                selectedSwapCurrency = chosen,
                isCurrencyPickerOpen = false
            )
        }
        viewModelScope.launch {
            repository.updateSelectedSwapCurrencyId(chosen.id)
        }
    }

    fun rollCurrencyRoulette() {
        val state = _uiState.value
        val pool = AmericasCurrencyCatalog.byRegion(state.config.selectedSwapRegion)
        val candidates = if (pool.size > 1) pool.filter { it.id != state.selectedSwapCurrency.id } else pool
        val picked = candidates[Random.nextInt(candidates.size)]
        _uiState.update {
            it.copy(
                config = it.config.copy(selectedSwapCurrencyId = picked.id),
                selectedSwapCurrency = picked,
                lastSwapCountryLabel = "${picked.countryName} (${picked.isoCode})",
                lastCurrencySwapNote = "Ruleta ${state.config.selectedSwapRegion.label}: ${picked.countryName} · ${picked.currencyName} (${picked.isoCode})"
            )
        }
        viewModelScope.launch {
            repository.updateSelectedSwapCurrencyId(picked.id)
        }
    }

    fun openCurrencyPicker() {
        _uiState.update { it.copy(isCurrencyPickerOpen = true) }
    }

    fun closeCurrencyPicker() {
        _uiState.update { it.copy(isCurrencyPickerOpen = false) }
    }

    fun activateCurrencySwap() {
        _uiState.update { state ->
            if (state.isRolling || state.activeCurrencySwaps.size >= MonetaryPolicyMath.MAX_ACTIVE_REGIONAL_SWAPS) {
                return@update state
            }
            val partner = state.selectedSwapCurrency
            val entryDiePct = rollRandomOneDecimalRaw(partner.bilateralMinPct, partner.bilateralMaxPct)
            val principalUsd = roundToTwoDecimals(
                (MonetaryPolicyMath.REGIONAL_SWAP_BASE_USD * (1.0 + entryDiePct / 100.0)).coerceAtLeast(5.0)
            )
            val newReserves = roundToTwoDecimals(state.currentReserves + principalUsd)
            val swapLine = ActiveCurrencySwap(
                id = nextCurrencySwapId++,
                currencyId = partner.id,
                countryName = partner.countryName,
                isoCode = partner.isoCode,
                principalUsd = principalUsd,
                entryBilateralDiePct = entryDiePct,
                spreadPct = partner.baseSpreadPct,
                remainingRolls = MonetaryPolicyMath.REGIONAL_SWAP_TERM_ROLLS,
                totalRolls = MonetaryPolicyMath.REGIONAL_SWAP_TERM_ROLLS
            )
            val updatedSwaps = state.activeCurrencySwaps + swapLine
            val activeSwapBalance = roundToTwoDecimals(updatedSwaps.sumOf { it.principalUsd })
            val updatedTopCountries = recordSwapCountryUsage(partner, principalUsd)

            val embiShift = when {
                partner.tier == CurrencyVolatilityTier.RESERVE_STRONG -> -partner.embiReliefBps
                entryDiePct >= 5.0 -> -partner.embiReliefBps
                partner.tier == CurrencyVolatilityTier.HIGH_VOLATILITY && entryDiePct < -5.0 -> 15
                else -> 0
            }
            val newEmbiBps = MonetaryPolicyMath.clampEmbi(state.currentEmbiBps + embiShift)
            val embiDelta = newEmbiBps - state.currentEmbiBps

            val (nextBillQuote, nextBondQuote) = refreshDebtQuotes(
                debts = state.activeDebts,
                reserves = newReserves,
                ratePct = state.currentInterestRatePct,
                embiBps = newEmbiBps
            )
            val debtRatio = state.totalDebt / newReserves.coerceAtLeast(1.0)
            val stepRef = state.stats.totalRolls
            val updatedMainChart = (state.chartPoints + ChartPoint(
                step = stepRef,
                reserves = newReserves,
                exchangeRate = state.currentExchangeRate,
                parallelExchangeRate = state.currentParallelExchangeRate
            )).takeLast(80)
            val updatedAnalyticsChart = appendAnalyticsPoint(
                previousList = state.analyticsChartPoints,
                step = stepRef,
                fxOpen = state.currentExchangeRate,
                fxIntraday = state.currentExchangeRate,
                fxClose = state.currentExchangeRate,
                parallelFx = state.currentParallelExchangeRate,
                gapPct = state.currentExchangeGapPct,
                liquidTotalUsd = newReserves,
                swapsUsd = activeSwapBalance,
                transitoryUsd = state.diceModulesMemory.transitoryReservesUsd,
                goldSdrUsd = if (state.config.diceModules.goldSdrEnabled) state.diceModulesMemory.goldSdrHoldingsUsd else 0.0,
                totalDebtUsd = state.totalDebt,
                interestRatePct = state.currentInterestRatePct,
                initialExchangeRate = state.config.initialExchangeRate,
                remExpectedFxDie = state.diceModulesMemory.remExpectedFxDie,
                actualFxDie = 0.0,
                passThroughPct = state.diceModulesMemory.lastPassThroughPct,
                rofexAnchorFx = state.diceModulesMemory.activeFuturesAnchorFx,
                carryUnwindTriggered = false,
                carryAccumulatedGain = state.diceModulesMemory.carryAccumulatedGain,
                eventBadge = "SWAP ${partner.isoCode}"
            )
            val updatedSwapChart = (state.swapChartPoints + SwapChartPoint(
                step = stepRef,
                activatedUsd = principalUsd,
                paidOffUsd = 0.0,
                activeSwapBalanceUsd = activeSwapBalance
            )).takeLast(80)

            val record = RollRecord(
                id = nextRecordId++,
                step = stepRef,
                reservesDieValue = 0.0,
                exchangeDieValue = 0.0,
                liquidityFactor = state.currentLiquidityFactor,
                liquidityCapUsd = state.currentLiquidityCapUsd,
                appliedInterestRatePct = state.currentInterestRatePct,
                embiBps = newEmbiBps,
                embiDelta = embiDelta,
                reservesDelta = principalUsd,
                exchangeDelta = 0.0,
                exchangeCouplingDelta = 0.0,
                crawlingPegDelta = 0.0,
                eventLabel = "Swap ${partner.isoCode}",
                newReserves = newReserves,
                newExchangeRate = state.currentExchangeRate,
                newParallelExchangeRate = state.currentParallelExchangeRate,
                exchangeGapPct = state.currentExchangeGapPct,
                reservesHitFloor = false,
                exchangeHitFloor = false,
                isSwapRoll = true,
                swapCurrencyCode = partner.isoCode,
                swapBilateralDiePct = entryDiePct,
                swapActivatedAmount = principalUsd,
                timestampText = NumberFormatters.currentTimestamp()
            )

            val note = "Swap ${partner.countryName} (${partner.isoCode}) #${swapLine.id}: dado bilateral ${NumberFormatters.formatDieFace(entryDiePct)}% -> +${NumberFormatters.formatCurrency(principalUsd)} USD M (${swapLine.totalRolls}t)"

            state.copy(
                currentReserves = newReserves,
                lastReservesDelta = principalUsd,
                reservesHitFloor = false,
                isCriticalReserves = newReserves < state.config.criticalReservesThreshold,
                currentEmbiBps = newEmbiBps,
                lastEmbiDelta = embiDelta,
                debtToReservesRatioPct = roundToTwoDecimals(debtRatio * 100.0),
                isAutoDebtAtRatioCap = debtRatio >= MonetaryPolicyMath.AUTO_DEBT_MAX_DEBT_TO_RESERVES_RATIO,
                currentBillQuote = nextBillQuote,
                currentBondQuote = nextBondQuote,
                activeCurrencySwaps = updatedSwaps,
                activeSwapReservesUsd = activeSwapBalance,
                totalSwapActivatedUsd = roundToTwoDecimals(state.totalSwapActivatedUsd + principalUsd),
                swapChartPoints = updatedSwapChart,
                topSwapCountries = updatedTopCountries,
                lastBilateralDiePct = entryDiePct,
                lastSwapCountryLabel = "${partner.countryName} (${partner.isoCode})",
                lastCurrencySwapNote = note,
                chartPoints = updatedMainChart,
                analyticsChartPoints = updatedAnalyticsChart,
                rollHistory = (listOf(record) + state.rollHistory).take(100),
                stats = state.stats.copy(
                    minReserves = min(state.stats.minReserves, newReserves),
                    maxReserves = max(state.stats.maxReserves, newReserves),
                    netReservesPct = ((newReserves - state.config.initialReserves.coerceAtLeast(0.01)) /
                        state.config.initialReserves.coerceAtLeast(0.01)) * 100.0
                )
            )
        }
    }

    fun issueDebt(type: DebtInstrumentType) {
        _uiState.update { state ->
            val quote = MonetaryPolicyMath.quoteDebt(
                type = type,
                activeDebtCount = state.activeDebts.size,
                totalActiveDebt = state.totalDebt,
                currentReserves = state.currentReserves,
                interestRatePct = state.currentInterestRatePct,
                embiBps = state.currentEmbiBps,
                progressiveReliefFactor = MinisterPolicyEngine.quoteReliefFactor(state.config.activeMinister)
            )
            val instrument = DebtInstrument(
                id = nextDebtId++,
                type = type,
                principal = quote.principal,
                totalDue = quote.totalDue,
                remainingDue = quote.totalDue,
                installmentPerRoll = quote.installmentPerRoll,
                remainingRolls = quote.termRolls,
                totalRolls = quote.termRolls
            )
            val newReserves = state.currentReserves + quote.principal
            val updatedDebts = state.activeDebts + instrument
            val newTotalDebt = roundToTwoDecimals(updatedDebts.sumOf { it.remainingDue })
            val (newResBias, newFxBias) = computeDebtBiases(newTotalDebt, state.config)
            val (nextBillQuote, nextBondQuote) = refreshDebtQuotes(
                debts = updatedDebts,
                reserves = newReserves,
                ratePct = state.currentInterestRatePct,
                embiBps = state.currentEmbiBps,
                minister = state.config.activeMinister
            )
            val debtRatio = newTotalDebt / newReserves.coerceAtLeast(1.0)
            val stepRef = state.stats.totalRolls

            val updatedDebtChart = (state.debtChartPoints + DebtChartPoint(
                step = stepRef,
                totalDebt = newTotalDebt,
                issuedAmount = quote.principal,
                paidAmount = 0.0
            )).takeLast(80)

            val updatedMainChart = (state.chartPoints + ChartPoint(
                step = stepRef,
                reserves = newReserves,
                exchangeRate = state.currentExchangeRate,
                parallelExchangeRate = state.currentParallelExchangeRate
            )).takeLast(80)
            val updatedAnalyticsChart = appendAnalyticsPoint(
                previousList = state.analyticsChartPoints,
                step = stepRef,
                fxOpen = state.currentExchangeRate,
                fxIntraday = state.currentExchangeRate,
                fxClose = state.currentExchangeRate,
                parallelFx = state.currentParallelExchangeRate,
                gapPct = state.currentExchangeGapPct,
                liquidTotalUsd = newReserves,
                swapsUsd = state.activeSwapReservesUsd,
                transitoryUsd = state.diceModulesMemory.transitoryReservesUsd,
                goldSdrUsd = if (state.config.diceModules.goldSdrEnabled) state.diceModulesMemory.goldSdrHoldingsUsd else 0.0,
                totalDebtUsd = newTotalDebt,
                interestRatePct = state.currentInterestRatePct,
                initialExchangeRate = state.config.initialExchangeRate,
                remExpectedFxDie = state.diceModulesMemory.remExpectedFxDie,
                actualFxDie = 0.0,
                passThroughPct = state.diceModulesMemory.lastPassThroughPct,
                rofexAnchorFx = state.diceModulesMemory.activeFuturesAnchorFx,
                carryUnwindTriggered = false,
                carryAccumulatedGain = state.diceModulesMemory.carryAccumulatedGain,
                eventBadge = "DEUDA ${type.label.uppercase()}"
            )

            val record = RollRecord(
                id = nextRecordId++,
                step = stepRef,
                reservesDieValue = 0.0,
                exchangeDieValue = 0.0,
                liquidityFactor = state.currentLiquidityFactor,
                liquidityCapUsd = state.currentLiquidityCapUsd,
                appliedInterestRatePct = state.currentInterestRatePct,
                embiBps = state.currentEmbiBps,
                embiDelta = 0,
                reservesDelta = quote.principal,
                exchangeDelta = 0.0,
                exchangeCouplingDelta = 0.0,
                crawlingPegDelta = 0.0,
                debtIssuedAmount = quote.principal,
                debtPaidAmount = 0.0,
                eventLabel = "Emisión ${type.label} (${quote.termRolls}t)",
                newReserves = newReserves,
                newExchangeRate = state.currentExchangeRate,
                newParallelExchangeRate = state.currentParallelExchangeRate,
                exchangeGapPct = state.currentExchangeGapPct,
                reservesHitFloor = false,
                exchangeHitFloor = false,
                isSwapRoll = false,
                timestampText = NumberFormatters.currentTimestamp()
            )

            val surchargeTotalPct = quote.rateSurchargePct + quote.progressiveSurchargePct + quote.embiSurchargePct
            state.copy(
                currentReserves = newReserves,
                lastReservesDelta = quote.principal,
                reservesHitFloor = false,
                isCriticalReserves = newReserves < state.config.criticalReservesThreshold,
                activeDebts = updatedDebts,
                totalDebt = newTotalDebt,
                totalDebtIssued = state.totalDebtIssued + quote.principal,
                debtToReservesRatioPct = roundToTwoDecimals(debtRatio * 100.0),
                isAutoDebtAtRatioCap = debtRatio >= MonetaryPolicyMath.AUTO_DEBT_MAX_DEBT_TO_RESERVES_RATIO,
                currentDebtReservesBias = newResBias,
                currentDebtExchangeBias = newFxBias,
                currentBillQuote = nextBillQuote,
                currentBondQuote = nextBondQuote,
                debtChartPoints = updatedDebtChart,
                chartPoints = updatedMainChart,
                analyticsChartPoints = updatedAnalyticsChart,
                lastDebtEventNote = "Emitido ${type.label} #${instrument.id}: +${NumberFormatters.formatCurrency(quote.principal)} USD M · cuota ${NumberFormatters.formatCurrency(quote.installmentPerRoll)}/t (${quote.termRolls}t · recargo ${NumberFormatters.formatRatePercent(surchargeTotalPct)})",
                rollHistory = (listOf(record) + state.rollHistory).take(100),
                stats = state.stats.copy(
                    minReserves = min(state.stats.minReserves, newReserves),
                    maxReserves = max(state.stats.maxReserves, newReserves),
                    netReservesPct = ((newReserves - state.config.initialReserves.coerceAtLeast(0.01)) /
                        state.config.initialReserves.coerceAtLeast(0.01)) * 100.0
                )
            )
        }
    }

    fun interveneCentralBank(sellReserves: Boolean) {
        _uiState.update { state ->
            val prevRes = state.currentReserves
            val maxCap = state.currentLiquidityCapUsd.coerceAtLeast(0.5)
            if (sellReserves && prevRes <= 0.01) return@update state

            val interventionAmount = if (sellReserves) min(maxCap, prevRes) else maxCap
            val resDelta = if (sellReserves) -interventionAmount else interventionAmount
            val newReserves = (prevRes + resDelta).coerceAtLeast(0.0)

            val prevResBase = prevRes.coerceAtLeast(1.0)
            val fxRatioImpact = (interventionAmount / prevResBase) * state.currentExchangeRate
            val fxDeltaRaw = if (sellReserves) -(fxRatioImpact * 1.2) else (fxRatioImpact * 0.8)
            val newExchange = (state.currentExchangeRate + fxDeltaRaw).coerceAtLeast(0.01)
            val actualFxDelta = newExchange - state.currentExchangeRate

            val newParallel = roundToTwoDecimals(
                max(
                    newExchange,
                    if (sellReserves && state.config.cepoLevel != CepoLevel.OFF) {
                        state.currentParallelExchangeRate
                    } else {
                        state.currentParallelExchangeRate + (actualFxDelta * 0.5)
                    }
                )
            )
            val newGapPct = roundToTwoDecimals(((newParallel - newExchange) / newExchange.coerceAtLeast(0.01)) * 100.0)

            val stepRef = state.stats.totalRolls
            val tag = if (sellReserves) "BCRA Venta" else "BCRA Compra"

            val updatedMainChart = (state.chartPoints + ChartPoint(
                step = stepRef,
                reserves = newReserves,
                exchangeRate = newExchange,
                parallelExchangeRate = newParallel
            )).takeLast(80)
            val updatedAnalyticsChart = appendAnalyticsPoint(
                previousList = state.analyticsChartPoints,
                step = stepRef,
                fxOpen = state.currentExchangeRate,
                fxIntraday = newExchange,
                fxClose = newExchange,
                parallelFx = newParallel,
                gapPct = newGapPct,
                liquidTotalUsd = newReserves,
                swapsUsd = state.activeSwapReservesUsd,
                transitoryUsd = state.diceModulesMemory.transitoryReservesUsd,
                goldSdrUsd = if (state.config.diceModules.goldSdrEnabled) state.diceModulesMemory.goldSdrHoldingsUsd else 0.0,
                totalDebtUsd = state.totalDebt,
                interestRatePct = state.currentInterestRatePct,
                initialExchangeRate = state.config.initialExchangeRate,
                remExpectedFxDie = state.diceModulesMemory.remExpectedFxDie,
                actualFxDie = 0.0,
                passThroughPct = state.diceModulesMemory.lastPassThroughPct,
                rofexAnchorFx = state.diceModulesMemory.activeFuturesAnchorFx,
                carryUnwindTriggered = false,
                carryAccumulatedGain = state.diceModulesMemory.carryAccumulatedGain,
                eventBadge = tag.uppercase()
            )

            val (nextBillQuote, nextBondQuote) = refreshDebtQuotes(
                debts = state.activeDebts,
                reserves = newReserves,
                ratePct = state.currentInterestRatePct,
                embiBps = state.currentEmbiBps
            )

            val record = RollRecord(
                id = nextRecordId++,
                step = stepRef,
                reservesDieValue = 0.0,
                exchangeDieValue = 0.0,
                liquidityFactor = state.currentLiquidityFactor,
                liquidityCapUsd = state.currentLiquidityCapUsd,
                appliedInterestRatePct = state.currentInterestRatePct,
                embiBps = state.currentEmbiBps,
                embiDelta = 0,
                reservesDelta = newReserves - prevRes,
                exchangeDelta = actualFxDelta,
                exchangeCouplingDelta = 0.0,
                crawlingPegDelta = 0.0,
                centralBankTag = tag,
                newReserves = newReserves,
                newExchangeRate = newExchange,
                newParallelExchangeRate = newParallel,
                exchangeGapPct = newGapPct,
                reservesHitFloor = newReserves <= 0.0,
                exchangeHitFloor = newExchange <= 0.01,
                isSwapRoll = false,
                timestampText = NumberFormatters.currentTimestamp()
            )

            val baseRes = state.config.initialReserves.coerceAtLeast(0.01)
            val baseFx = state.config.initialExchangeRate.coerceAtLeast(0.01)

            val debtRatio = state.totalDebt / newReserves.coerceAtLeast(1.0)
            state.copy(
                currentReserves = newReserves,
                currentExchangeRate = newExchange,
                currentParallelExchangeRate = newParallel,
                currentExchangeGapPct = newGapPct,
                lastReservesDelta = newReserves - prevRes,
                lastExchangeDelta = actualFxDelta,
                reservesHitFloor = newReserves <= 0.0,
                exchangeHitFloor = newExchange <= 0.01,
                isCriticalReserves = newReserves < state.config.criticalReservesThreshold,
                debtToReservesRatioPct = roundToTwoDecimals(debtRatio * 100.0),
                isAutoDebtAtRatioCap = debtRatio >= MonetaryPolicyMath.AUTO_DEBT_MAX_DEBT_TO_RESERVES_RATIO,
                currentBillQuote = nextBillQuote,
                currentBondQuote = nextBondQuote,
                chartPoints = updatedMainChart,
                analyticsChartPoints = updatedAnalyticsChart,
                rollHistory = (listOf(record) + state.rollHistory).take(100),
                stats = state.stats.copy(
                    minReserves = min(state.stats.minReserves, newReserves),
                    maxReserves = max(state.stats.maxReserves, newReserves),
                    minExchange = min(state.stats.minExchange, newExchange),
                    maxExchange = max(state.stats.maxExchange, newExchange),
                    netReservesPct = ((newReserves - baseRes) / baseRes) * 100.0,
                    netExchangePct = ((newExchange - baseFx) / baseFx) * 100.0
                )
            )
        }
    }

    fun toggleAutoCentralBank() {
        if (_uiState.value.ministerSession.isLeverLocked(PolicyLever.AUTO_CB_INTERVENTION)) return
        val nextEnabled = !_uiState.value.config.autoCentralBankIntervention
        _uiState.update {
            it.copy(config = it.config.copy(autoCentralBankIntervention = nextEnabled))
        }
        viewModelScope.launch {
            repository.updateAutoCentralBank(nextEnabled)
        }
    }

    fun toggleAutoCentralBankDebt() {
        if (_uiState.value.ministerSession.isLeverLocked(PolicyLever.AUTO_CB_DEBT)) return
        val nextEnabled = !_uiState.value.config.autoCentralBankDebt
        _uiState.update {
            it.copy(config = it.config.copy(autoCentralBankDebt = nextEnabled))
        }
        viewModelScope.launch {
            repository.updateAutoCentralBankDebt(nextEnabled)
        }
    }

    fun toggleAutoRollover() {
        val nextEnabled = !_uiState.value.config.autoRolloverEnabled
        _uiState.update {
            it.copy(config = it.config.copy(autoRolloverEnabled = nextEnabled))
        }
        viewModelScope.launch {
            repository.updateAutoRolloverEnabled(nextEnabled)
        }
    }

    fun toggleAutoRegionalSwap() {
        val nextEnabled = !_uiState.value.config.autoRegionalSwap
        _uiState.update {
            it.copy(config = it.config.copy(autoRegionalSwap = nextEnabled))
        }
        viewModelScope.launch {
            repository.updateAutoRegionalSwap(nextEnabled)
        }
    }

    fun setInterestRateMode(mode: InterestRateMode) {
        if (_uiState.value.ministerSession.isLeverLocked(PolicyLever.INTEREST_RATE_MODE)) return
        _uiState.update { state ->
            val nextRate = if (mode == InterestRateMode.MANUAL) {
                MonetaryPolicyMath.clampInterestRate(state.config.interestRatePct)
            } else {
                state.currentInterestRatePct
            }
            val (billQ, bondQ) = refreshDebtQuotes(
                debts = state.activeDebts,
                reserves = state.currentReserves,
                ratePct = nextRate,
                embiBps = state.currentEmbiBps,
                minister = state.config.activeMinister
            )
            state.copy(
                config = state.config.copy(interestRateMode = mode),
                currentInterestRatePct = nextRate,
                currentBillQuote = billQ,
                currentBondQuote = bondQ
            )
        }
        viewModelScope.launch {
            repository.updateInterestRateMode(mode)
        }
    }

    fun setManualInterestRate(ratePct: Double) {
        val session = _uiState.value.ministerSession
        if (session.isLeverLocked(PolicyLever.INTEREST_RATE_MODE) ||
            session.isLeverLocked(PolicyLever.INTEREST_RATE_VALUE)
        ) {
            return
        }
        val clamped = MonetaryPolicyMath.clampInterestRate(ratePct)
        _uiState.update { state ->
            val (billQ, bondQ) = refreshDebtQuotes(
                debts = state.activeDebts,
                reserves = state.currentReserves,
                ratePct = clamped,
                embiBps = state.currentEmbiBps,
                minister = state.config.activeMinister
            )
            state.copy(
                config = state.config.copy(
                    interestRateMode = InterestRateMode.MANUAL,
                    interestRatePct = clamped
                ),
                currentInterestRatePct = clamped,
                currentBillQuote = billQ,
                currentBondQuote = bondQ
            )
        }
        viewModelScope.launch {
            repository.updateInterestRateMode(InterestRateMode.MANUAL)
            repository.updateInterestRatePct(clamped)
        }
    }

    fun setCepoLevel(level: CepoLevel) {
        if (_uiState.value.ministerSession.isLeverLocked(PolicyLever.CEPO)) return
        _uiState.update {
            it.copy(config = it.config.copy(cepoLevel = level))
        }
        viewModelScope.launch {
            repository.updateCepoLevel(level)
        }
    }

    fun toggleExchangeBandEnabled() {
        if (_uiState.value.ministerSession.isLeverLocked(PolicyLever.EXCHANGE_BAND_TOGGLE)) return
        val nextEnabled = !_uiState.value.config.exchangeBandEnabled
        _uiState.update {
            it.copy(config = it.config.copy(exchangeBandEnabled = nextEnabled))
        }
        viewModelScope.launch {
            repository.updateExchangeBandEnabled(nextEnabled)
        }
    }

    fun setCrawlingPegMode(mode: CrawlingPegMode) {
        if (_uiState.value.ministerSession.isLeverLocked(PolicyLever.CRAWLING_PEG)) return
        _uiState.update {
            it.copy(config = it.config.copy(crawlingPegMode = mode))
        }
        viewModelScope.launch {
            repository.updateCrawlingPegMode(mode)
        }
    }

    fun openMinisterManagementSheet() {
        if (_uiState.value.isAutoRolling) {
            stopAutoRoll()
        }
        _uiState.update {
            it.copy(
                ministerSession = it.ministerSession.copy(
                    isManagementSheetOpen = true,
                    isReelectionPromptOpen = false
                )
            )
        }
    }

    fun closeMinisterManagementSheet() {
        _uiState.update {
            it.copy(
                ministerSession = it.ministerSession.copy(isManagementSheetOpen = false)
            )
        }
    }

    fun dismissReelectionPrompt() {
        _uiState.update {
            it.copy(
                ministerSession = it.ministerSession.copy(isReelectionPromptOpen = false)
            )
        }
    }

    fun appointMinister(
        profile: MinisterProfile,
        termRounds: Int = _uiState.value.config.ministerTermRounds
    ) {
        initialLoadJob?.cancel()
        val safeTerm = termRounds.coerceIn(MinisterTermLength.SHORT.rounds, 30)
        var configToPersist: DiceConfig? = null
        _uiState.update { state ->
            val updatedBase = state.config.copy(
                activeMinister = profile,
                ministerTermRounds = safeTerm
            )
            val enforced = MinisterPolicyEngine.enforceLockedConfig(
                config = updatedBase,
                profile = profile,
                anchorExchangeRate = state.currentExchangeRate
            )
            configToPersist = enforced
            val nextRate = if (enforced.interestRateMode == InterestRateMode.MANUAL) {
                enforced.interestRatePct
            } else {
                MinisterPolicyEngine.enforceInterestRateFloor(profile, state.currentInterestRatePct)
            }
            val (billQ, bondQ) = refreshDebtQuotes(
                debts = state.activeDebts,
                reserves = state.currentReserves,
                ratePct = nextRate,
                embiBps = state.currentEmbiBps,
                minister = profile
            )
            val nextSession = if (profile == MinisterProfile.NONE) {
                MinisterSessionState(
                    profile = MinisterProfile.NONE,
                    termLengthRounds = safeTerm,
                    rollsCompletedInTerm = 0,
                    rollsRemainingInTerm = 0,
                    termNumber = 0,
                    termStartReserves = state.currentReserves,
                    termStartExchangeRate = state.currentExchangeRate,
                    termStartGapPct = state.currentExchangeGapPct,
                    termStartEmbiBps = state.currentEmbiBps,
                    isManagementSheetOpen = false,
                    isReelectionPromptOpen = false
                )
            } else {
                MinisterSessionState(
                    profile = profile,
                    termLengthRounds = safeTerm,
                    rollsCompletedInTerm = 0,
                    rollsRemainingInTerm = safeTerm,
                    termNumber = 1,
                    termStartReserves = state.currentReserves,
                    termStartExchangeRate = state.currentExchangeRate,
                    termStartGapPct = state.currentExchangeGapPct,
                    termStartEmbiBps = state.currentEmbiBps,
                    isManagementSheetOpen = false,
                    isReelectionPromptOpen = false,
                    lastRegulatoryTag = "${profile.shortName} Designado",
                    lastRegulatoryNote = profile.lockSummary
                )
            }
            state.copy(
                config = enforced,
                currentInterestRatePct = nextRate,
                currentBillQuote = billQ,
                currentBondQuote = bondQ,
                ministerSession = nextSession,
                monteCarlo = state.monteCarlo.copy(isStale = state.monteCarlo.result != null)
            )
        }
        configToPersist?.let { persisted ->
            viewModelScope.launch {
                repository.saveConfig(persisted)
            }
        }
    }

    fun reelectActiveMinister(termRounds: Int = _uiState.value.ministerSession.termLengthRounds) {
        initialLoadJob?.cancel()
        val safeTerm = termRounds.coerceIn(MinisterTermLength.SHORT.rounds, 30)
        var profileToPersist: MinisterProfile? = null
        _uiState.update { state ->
            val active = state.ministerSession.profile
            if (active == MinisterProfile.NONE) return@update state
            profileToPersist = active
            state.copy(
                config = state.config.copy(ministerTermRounds = safeTerm),
                ministerSession = state.ministerSession.copy(
                    termLengthRounds = safeTerm,
                    rollsCompletedInTerm = 0,
                    rollsRemainingInTerm = safeTerm,
                    termNumber = state.ministerSession.termNumber + 1,
                    termStartReserves = state.currentReserves,
                    termStartExchangeRate = state.currentExchangeRate,
                    termStartGapPct = state.currentExchangeGapPct,
                    termStartEmbiBps = state.currentEmbiBps,
                    isManagementSheetOpen = false,
                    isReelectionPromptOpen = false,
                    lastRegulatoryTag = "${active.shortName} Reelecto",
                    lastRegulatoryNote = "Nuevo mandato de ${safeTerm}t iniciado"
                )
            )
        }
        profileToPersist?.let { profile ->
            viewModelScope.launch {
                repository.updateActiveMinister(profile, safeTerm)
            }
        }
    }

    fun releaseMinisterToFree() {
        appointMinister(MinisterProfile.NONE)
    }

    fun toggleDiceModule(id: DiceModuleId) {
        initialLoadJob?.cancel()
        val currentModules = _uiState.value.config.diceModules
        val nextModules = currentModules.withModule(id, !currentModules.isEnabled(id))
        _uiState.update {
            it.copy(
                config = it.config.copy(diceModules = nextModules),
                monteCarlo = it.monteCarlo.copy(isStale = it.monteCarlo.result != null)
            )
        }
        viewModelScope.launch {
            repository.updateDiceModules(nextModules)
        }
    }

    fun applyDiceModulesPreset(modules: DiceModulesConfig) {
        initialLoadJob?.cancel()
        _uiState.update {
            it.copy(
                config = it.config.copy(diceModules = modules),
                monteCarlo = it.monteCarlo.copy(isStale = it.monteCarlo.result != null)
            )
        }
        viewModelScope.launch {
            repository.updateDiceModules(modules)
        }
    }

    fun runMonteCarloProjection() {
        val snapshot = _uiState.value
        val horizon = snapshot.monteCarlo.horizon.rounds
        val count = snapshot.monteCarlo.simCount.count
        monteCarloJob?.cancel()
        _uiState.update {
            it.copy(monteCarlo = it.monteCarlo.copy(isRunning = true))
        }
        monteCarloJob = viewModelScope.launch {
            val result = withContext(computeDispatcher) {
                MonteCarloEngine.runProjection(
                    snapshot = snapshot,
                    horizonRounds = horizon,
                    simCount = count
                )
            }
            _uiState.update { state ->
                state.copy(
                    monteCarlo = state.monteCarlo.copy(
                        isRunning = false,
                        isStale = false,
                        result = result
                    )
                )
            }
        }
    }

    fun setMonteCarloHorizon(horizon: MonteCarloHorizon) {
        _uiState.update {
            it.copy(monteCarlo = it.monteCarlo.copy(horizon = horizon))
        }
        runMonteCarloProjection()
    }

    fun setMonteCarloSimCount(simCount: MonteCarloSimCount) {
        _uiState.update {
            it.copy(monteCarlo = it.monteCarlo.copy(simCount = simCount))
        }
        runMonteCarloProjection()
    }

    fun setMonteCarloFocusSeries(focus: MonteCarloFocusSeries) {
        _uiState.update {
            it.copy(monteCarlo = it.monteCarlo.copy(focusSeries = focus))
        }
    }

    fun useSovereignMulligan() {
        _uiState.update { state ->
            val memory = state.diceModulesMemory
            if (state.isRolling || !state.config.diceModules.sovereignMulliganEnabled || !memory.canUseMulligan) {
                return@update state
            }
            val oldResDie = memory.lastPreMulliganResDie ?: return@update state
            val newRawDie = rollRandomDecimal(state.config.reservesMin, state.config.reservesMax)
            val diffDie = roundToTwoDecimals(newRawDie - oldResDie)
            val reservesDelta = when (state.config.impactMode) {
                ImpactMode.DIRECT -> diffDie
                ImpactMode.PERCENTAGE -> roundToTwoDecimals(state.currentReserves * (diffDie / 100.0))
            }
            val newReserves = roundToTwoDecimals((state.currentReserves + reservesDelta).coerceAtLeast(0.0))
            val stepRef = state.stats.totalRolls
            val record = RollRecord(
                id = nextRecordId++,
                step = stepRef,
                reservesDieValue = newRawDie,
                exchangeDieValue = 0.0,
                liquidityFactor = state.currentLiquidityFactor,
                liquidityCapUsd = state.currentLiquidityCapUsd,
                appliedInterestRatePct = state.currentInterestRatePct,
                embiBps = state.currentEmbiBps,
                embiDelta = 0,
                reservesDelta = reservesDelta,
                exchangeDelta = 0.0,
                exchangeCouplingDelta = 0.0,
                crawlingPegDelta = 0.0,
                eventLabel = "Mulligan D1 (-35% techo 3t)",
                newReserves = newReserves,
                newExchangeRate = state.currentExchangeRate,
                newParallelExchangeRate = state.currentParallelExchangeRate,
                exchangeGapPct = state.currentExchangeGapPct,
                reservesHitFloor = newReserves <= 0.0,
                exchangeHitFloor = false,
                isSwapRoll = false,
                moduleBadges = listOf("MULLIGAN ${NumberFormatters.formatDieFace(newRawDie)}"),
                timestampText = NumberFormatters.currentTimestamp()
            )
            val baseRes = state.config.initialReserves.coerceAtLeast(0.01)
            state.copy(
                currentReserves = newReserves,
                lastReservesDieValue = newRawDie,
                lastReservesDelta = reservesDelta,
                isCriticalReserves = newReserves < state.config.criticalReservesThreshold,
                diceModulesMemory = memory.copy(
                    canUseMulligan = false,
                    mulliganPenaltyRounds = 3,
                    lastPreMulliganResDie = null,
                    lastTriggeredBadges = listOf("MULLIGAN")
                ),
                chartPoints = (state.chartPoints + ChartPoint(
                    step = stepRef,
                    reserves = newReserves,
                    exchangeRate = state.currentExchangeRate,
                    parallelExchangeRate = state.currentParallelExchangeRate
                )).takeLast(80),
                analyticsChartPoints = appendAnalyticsPoint(
                    previousList = state.analyticsChartPoints,
                    step = stepRef,
                    fxOpen = state.currentExchangeRate,
                    fxIntraday = state.currentExchangeRate,
                    fxClose = state.currentExchangeRate,
                    parallelFx = state.currentParallelExchangeRate,
                    gapPct = state.currentExchangeGapPct,
                    liquidTotalUsd = newReserves,
                    swapsUsd = state.activeSwapReservesUsd,
                    transitoryUsd = memory.transitoryReservesUsd,
                    goldSdrUsd = if (state.config.diceModules.goldSdrEnabled) memory.goldSdrHoldingsUsd else 0.0,
                    totalDebtUsd = state.totalDebt,
                    interestRatePct = state.currentInterestRatePct,
                    initialExchangeRate = state.config.initialExchangeRate,
                    remExpectedFxDie = memory.remExpectedFxDie,
                    actualFxDie = 0.0,
                    passThroughPct = memory.lastPassThroughPct,
                    rofexAnchorFx = memory.activeFuturesAnchorFx,
                    carryUnwindTriggered = false,
                    carryAccumulatedGain = memory.carryAccumulatedGain,
                    eventBadge = "MULLIGAN"
                ),
                rollHistory = (listOf(record) + state.rollHistory).take(100),
                stats = state.stats.copy(
                    minReserves = min(state.stats.minReserves, newReserves),
                    maxReserves = max(state.stats.maxReserves, newReserves),
                    netReservesPct = ((newReserves - baseRes) / baseRes) * 100.0
                )
            )
        }
    }

    fun monetizeGoldSdr() {
        _uiState.update { state ->
            val memory = state.diceModulesMemory
            if (state.isRolling || !state.config.diceModules.goldSdrEnabled || memory.goldSdrHoldingsUsd < 1.0) {
                return@update state
            }
            val slice = min(10.0, memory.goldSdrHoldingsUsd)
            val conversionDiePct = Random.nextInt(75, 99)
            val cashUsd = roundToTwoDecimals(slice * (conversionDiePct / 100.0))
            val remainingGold = roundToTwoDecimals((memory.goldSdrHoldingsUsd - slice).coerceAtLeast(0.0))
            val newReserves = roundToTwoDecimals(state.currentReserves + cashUsd)
            val stepRef = state.stats.totalRolls
            val record = RollRecord(
                id = nextRecordId++,
                step = stepRef,
                reservesDieValue = 0.0,
                exchangeDieValue = 0.0,
                liquidityFactor = state.currentLiquidityFactor,
                liquidityCapUsd = state.currentLiquidityCapUsd,
                appliedInterestRatePct = state.currentInterestRatePct,
                embiBps = state.currentEmbiBps,
                embiDelta = 0,
                reservesDelta = cashUsd,
                exchangeDelta = 0.0,
                exchangeCouplingDelta = 0.0,
                crawlingPegDelta = 0.0,
                eventLabel = "Monetiza Oro/DEG ($conversionDiePct%)",
                newReserves = newReserves,
                newExchangeRate = state.currentExchangeRate,
                newParallelExchangeRate = state.currentParallelExchangeRate,
                exchangeGapPct = state.currentExchangeGapPct,
                reservesHitFloor = false,
                exchangeHitFloor = false,
                isSwapRoll = false,
                moduleBadges = listOf("ORO +${NumberFormatters.formatEditableDecimal(cashUsd)}"),
                timestampText = NumberFormatters.currentTimestamp()
            )
            val baseRes = state.config.initialReserves.coerceAtLeast(0.01)
            state.copy(
                currentReserves = newReserves,
                lastReservesDelta = cashUsd,
                isCriticalReserves = newReserves < state.config.criticalReservesThreshold,
                diceModulesMemory = memory.copy(
                    goldSdrHoldingsUsd = remainingGold,
                    lastTriggeredBadges = listOf("MONETIZA ORO +$cashUsd")
                ),
                chartPoints = (state.chartPoints + ChartPoint(
                    step = stepRef,
                    reserves = newReserves,
                    exchangeRate = state.currentExchangeRate,
                    parallelExchangeRate = state.currentParallelExchangeRate
                )).takeLast(80),
                analyticsChartPoints = appendAnalyticsPoint(
                    previousList = state.analyticsChartPoints,
                    step = stepRef,
                    fxOpen = state.currentExchangeRate,
                    fxIntraday = state.currentExchangeRate,
                    fxClose = state.currentExchangeRate,
                    parallelFx = state.currentParallelExchangeRate,
                    gapPct = state.currentExchangeGapPct,
                    liquidTotalUsd = newReserves,
                    swapsUsd = state.activeSwapReservesUsd,
                    transitoryUsd = memory.transitoryReservesUsd,
                    goldSdrUsd = remainingGold,
                    totalDebtUsd = state.totalDebt,
                    interestRatePct = state.currentInterestRatePct,
                    initialExchangeRate = state.config.initialExchangeRate,
                    remExpectedFxDie = memory.remExpectedFxDie,
                    actualFxDie = 0.0,
                    passThroughPct = memory.lastPassThroughPct,
                    rofexAnchorFx = memory.activeFuturesAnchorFx,
                    carryUnwindTriggered = false,
                    carryAccumulatedGain = memory.carryAccumulatedGain,
                    eventBadge = "MONETIZA ORO"
                ),
                rollHistory = (listOf(record) + state.rollHistory).take(100),
                stats = state.stats.copy(
                    minReserves = min(state.stats.minReserves, newReserves),
                    maxReserves = max(state.stats.maxReserves, newReserves),
                    netReservesPct = ((newReserves - baseRes) / baseRes) * 100.0
                )
            )
        }
    }

    fun startNewReservesTarget() {
        _uiState.update { state ->
            val goal = roundToTwoDecimals(max(8.0, state.currentReserves * 0.10))
            state.copy(
                diceModulesMemory = state.diceModulesMemory.copy(
                    targetGoalUsd = goal,
                    targetRollsRemaining = 5,
                    targetProgressUsd = 0.0,
                    lastTargetAuditNote = "Meta fijada: +${NumberFormatters.formatCurrency(goal)} USD M en 5 tiradas"
                )
            )
        }
    }

    fun lockFuturesRofexContract() {
        _uiState.update { state ->
            if (state.isRolling || !state.config.diceModules.futuresRofexEnabled || state.diceModulesMemory.activeFuturesRoundsLeft > 0) {
                return@update state
            }
            val factor = rollRandomDecimal(0.96, 1.06)
            val anchor = roundToTwoDecimals((state.currentExchangeRate * factor).coerceAtLeast(0.01))
            state.copy(
                diceModulesMemory = state.diceModulesMemory.copy(
                    activeFuturesAnchorFx = anchor,
                    activeFuturesRoundsLeft = 3,
                    lastFuturesSettlementNote = "Futuro ROFEX pactado en ${NumberFormatters.formatCurrency(anchor)} (vence en 3t)",
                    lastTriggeredBadges = listOf("ROFEX ${NumberFormatters.formatCurrency(anchor)}")
                )
            )
        }
    }

    fun toggleAutoRoll() {
        val currentlyAuto = _uiState.value.isAutoRolling
        if (currentlyAuto) {
            stopAutoRoll()
        } else {
            startAutoRoll()
        }
    }

    private fun startAutoRoll() {
        autoRollJob?.cancel()
        _uiState.update { it.copy(isAutoRolling = true) }
        autoRollJob = viewModelScope.launch {
            while (true) {
                performAnimatedRoll(isSwap = false)
                if (_uiState.value.ministerSession.isReelectionPromptOpen) {
                    stopAutoRoll()
                    break
                }
                val interval = _uiState.value.config.autoSpeed.intervalMs
                val remainingDelay = (interval - 180L).coerceAtLeast(120L)
                delay(remainingDelay)
            }
        }
    }

    private fun stopAutoRoll() {
        autoRollJob?.cancel()
        autoRollJob = null
        _uiState.update { it.copy(isAutoRolling = false) }
    }

    fun setAutoSpeed(speed: AutoSpeed) {
        _uiState.update { it.copy(config = it.config.copy(autoSpeed = speed)) }
        viewModelScope.launch {
            repository.updateAutoSpeed(speed)
        }
    }

    fun setChartSeriesMode(mode: ChartSeriesMode) {
        _uiState.update { it.copy(chartMode = mode) }
    }

    fun resetSession() {
        stopAutoRoll()
        singleRollJob?.cancel()
        singleRollJob = null
        monteCarloJob?.cancel()
        monteCarloJob = null
        val current = _uiState.value
        _uiState.value = buildResetState(current.config, current.chartMode)
    }

    fun openConfigSheet() {
        if (_uiState.value.isAutoRolling) {
            stopAutoRoll()
        }
        _uiState.update { it.copy(isConfigSheetOpen = true) }
    }

    fun closeConfigSheet() {
        _uiState.update { it.copy(isConfigSheetOpen = false) }
    }

    fun saveConfig(newConfig: DiceConfig, resetAfterSave: Boolean) {
        initialLoadJob?.cancel()
        val resMin = min(newConfig.reservesMin, newConfig.reservesMax)
        val resMax = max(newConfig.reservesMin, newConfig.reservesMax)
        val fxMin = min(newConfig.exchangeMin, newConfig.exchangeMax)
        val fxMax = max(newConfig.exchangeMin, newConfig.exchangeMax)

        val bandFloor = min(newConfig.exchangeBandFloor, newConfig.exchangeBandCeiling).coerceAtLeast(0.01)
        val bandCeiling = max(newConfig.exchangeBandFloor, newConfig.exchangeBandCeiling).coerceAtLeast(bandFloor + 0.01)
        val liqMin = min(newConfig.liquidityMinFactor, newConfig.liquidityMaxFactor).coerceIn(0.10, 3.0)
        val liqMax = max(newConfig.liquidityMinFactor, newConfig.liquidityMaxFactor).coerceIn(liqMin, 3.0)

        val rateMin = MonetaryPolicyMath.clampInterestRate(min(newConfig.rateDieMin, newConfig.rateDieMax))
        val rateMax = MonetaryPolicyMath.clampInterestRate(max(newConfig.rateDieMin, newConfig.rateDieMax))
        val clampedRatePct = MonetaryPolicyMath.clampInterestRate(newConfig.interestRatePct)
        val pegDieMin = min(newConfig.crawlingPegDieMin, newConfig.crawlingPegDieMax).coerceIn(0.0, 10.0)
        val pegDieMax = max(newConfig.crawlingPegDieMin, newConfig.crawlingPegDieMax).coerceIn(pegDieMin, 10.0)

        val rawSanitized = newConfig.copy(
            reservesMin = resMin,
            reservesMax = resMax,
            exchangeMin = fxMin,
            exchangeMax = fxMax,
            initialReserves = newConfig.initialReserves.coerceAtLeast(1.0),
            initialExchangeRate = newConfig.initialExchangeRate.coerceAtLeast(0.01),
            criticalReservesThreshold = newConfig.criticalReservesThreshold.coerceAtLeast(0.0),
            crawlingPegDieMin = pegDieMin,
            crawlingPegDieMax = pegDieMax,
            interestRatePct = clampedRatePct,
            rateDieMin = rateMin,
            rateDieMax = rateMax,
            exchangeBandFloor = bandFloor,
            exchangeBandCeiling = bandCeiling,
            liquidityMinFactor = liqMin,
            liquidityMaxFactor = liqMax
        )
        val currentState = _uiState.value
        val activeMinister = currentState.config.activeMinister
        val sanitized = MinisterPolicyEngine.enforceLockedConfig(
            config = rawSanitized.copy(
                activeMinister = activeMinister,
                ministerTermRounds = currentState.config.ministerTermRounds
            ),
            profile = activeMinister,
            anchorExchangeRate = if (resetAfterSave) rawSanitized.initialExchangeRate else currentState.currentExchangeRate
        )
        viewModelScope.launch {
            repository.saveConfig(sanitized)
        }
        if (resetAfterSave) {
            stopAutoRoll()
            singleRollJob?.cancel()
            _uiState.value = buildResetState(sanitized, _uiState.value.chartMode).copy(
                isConfigSheetOpen = false
            )
        } else {
            _uiState.update {
                val nextRate = if (sanitized.interestRateMode == InterestRateMode.MANUAL) {
                    sanitized.interestRatePct
                } else {
                    MinisterPolicyEngine.enforceInterestRateFloor(activeMinister, it.currentInterestRatePct)
                }
                val (resBias, fxBias) = computeDebtBiases(it.totalDebt, sanitized)
                val (billQ, bondQ) = refreshDebtQuotes(
                    debts = it.activeDebts,
                    reserves = it.currentReserves,
                    ratePct = nextRate,
                    embiBps = it.currentEmbiBps,
                    minister = activeMinister
                )
                it.copy(
                    config = sanitized,
                    selectedSwapCurrency = AmericasCurrencyCatalog.findById(sanitized.selectedSwapCurrencyId),
                    currentInterestRatePct = nextRate,
                    currentDebtReservesBias = resBias,
                    currentDebtExchangeBias = fxBias,
                    currentBillQuote = billQ,
                    currentBondQuote = bondQ,
                    isCriticalReserves = it.currentReserves < sanitized.criticalReservesThreshold,
                    isConfigSheetOpen = false,
                    monteCarlo = it.monteCarlo.copy(isStale = it.monteCarlo.result != null)
                )
            }
        }
    }

    private suspend fun performAnimatedRoll(isSwap: Boolean) {
        val snapshot = _uiState.value
        val config = snapshot.config
        _uiState.update { it.copy(isRolling = true) }

        val (swapMin, swapMax) = computeSwapBounds(config)
        val (debtResBias, debtFxBias) = if (isSwap) (0.0 to 0.0) else computeDebtBiases(snapshot.totalDebt, config)

        repeat(3) {
            val previewRate = if (!isSwap && config.interestRateMode == InterestRateMode.DICE) {
                rollRandomOneDecimal(config.rateDieMin, config.rateDieMax)
            } else {
                null
            }
            val effectivePreviewRate = previewRate ?: snapshot.currentInterestRatePct
            val previewRes = if (isSwap) {
                rollRandomDecimal(swapMin, swapMax)
            } else {
                roundToTwoDecimals(rollRandomDecimal(config.reservesMin, config.reservesMax) + debtResBias)
            }
            val previewFx = if (isSwap) {
                0.0
            } else {
                val rawFx = roundToTwoDecimals(rollRandomDecimal(config.exchangeMin, config.exchangeMax) + debtFxBias)
                applyInterestRateToFxDie(rawFx, effectivePreviewRate)
            }
            val previewLiq = if (isSwap) null else rollRandomDecimal(config.liquidityMinFactor, config.liquidityMaxFactor)
            val previewPeg = if (!isSwap && config.crawlingPegMode == CrawlingPegMode.VARIABLE_DICE) {
                rollRandomDecimal(config.crawlingPegDieMin, config.crawlingPegDieMax)
            } else {
                null
            }
            val previewSwapPower = if (!isSwap && config.autoRegionalSwap) {
                rollRandomDecimal(MonetaryPolicyMath.SWAP_DIE_MIN_POWER, MonetaryPolicyMath.SWAP_DIE_MAX_POWER)
            } else {
                null
            }
            _uiState.update {
                it.copy(
                    previewReservesDieValue = previewRes,
                    previewExchangeDieValue = previewFx,
                    previewLiquidityFactor = previewLiq,
                    previewRateDieValue = previewRate,
                    previewCrawlingPegDieValue = previewPeg,
                    previewSwapPowerFactor = previewSwapPower
                )
            }
            delay(55L)
        }

        commitRollResult(isSwap)
    }

    private fun commitRollResult(isSwap: Boolean) {
        _uiState.update { state ->
            val cfg = state.config
            val (swapMin, swapMax) = computeSwapBounds(cfg)
            val (debtResBias, debtFxBias) = if (isSwap) (0.0 to 0.0) else computeDebtBiases(state.totalDebt, cfg)

            // 0. Pre-roll Liquidity Mini-Die sets BCRA intervention firepower for this round
            val liquidityFactor = if (isSwap) {
                state.currentLiquidityFactor
            } else {
                rollRandomDecimal(cfg.liquidityMinFactor, cfg.liquidityMaxFactor)
            }
            val liquidityCapUsd = roundToTwoDecimals(5.0 * liquidityFactor)
            var remainingLiquidityUsd = liquidityCapUsd

            val selectedPartner = state.selectedSwapCurrency
            val rescueBilateralDiePct = if (isSwap) {
                rollRandomOneDecimalRaw(selectedPartner.bilateralMinPct, selectedPartner.bilateralMaxPct)
            } else {
                null
            }
            val modulesActive = cfg.diceModules.activeCount() > 0
            val preRollContext = if (!isSwap && modulesActive) {
                DiceModulesEngine.preparePreRollContext(
                    config = cfg,
                    modules = cfg.diceModules,
                    memory = state.diceModulesMemory,
                    currentReserves = state.currentReserves,
                    currentExchangeRate = state.currentExchangeRate
                )
            } else {
                null
            }

            val rawResDie = if (isSwap) {
                val baseSwap = rollRandomDecimal(swapMin, swapMax)
                val multiplier = 1.0 + ((rescueBilateralDiePct ?: 0.0) / 100.0)
                roundToTwoDecimals((baseSwap * multiplier).coerceAtLeast(2.5))
            } else if (preRollContext != null) {
                rollRandomDecimal(preRollContext.effectiveResMin, preRollContext.effectiveResMax)
            } else {
                rollRandomDecimal(cfg.reservesMin, cfg.reservesMax)
            }
            val rawFxDie = if (isSwap) {
                0.0
            } else if (preRollContext != null) {
                rollRandomDecimal(preRollContext.effectiveFxMin, preRollContext.effectiveFxMax)
            } else {
                rollRandomDecimal(cfg.exchangeMin, cfg.exchangeMax)
            }

            // 0b. Determine active Interest Rate for this roll (Manual, Auto, or Rate Die)
            val rolledRateDie = if (!isSwap && cfg.interestRateMode == InterestRateMode.DICE) {
                rollRandomOneDecimal(cfg.rateDieMin, cfg.rateDieMax)
            } else {
                null
            }
            val rawActiveRatePct = when {
                isSwap -> state.currentInterestRatePct
                cfg.interestRateMode == InterestRateMode.MANUAL -> MonetaryPolicyMath.clampInterestRate(cfg.interestRatePct)
                cfg.interestRateMode == InterestRateMode.DICE -> rolledRateDie ?: state.currentInterestRatePct
                cfg.interestRateMode == InterestRateMode.AUTO -> computeAutoInterestRate(
                    currentRate = state.currentInterestRatePct,
                    rawResDie = rawResDie,
                    rawFxDie = rawFxDie,
                    currentReserves = state.currentReserves,
                    currentExchange = state.currentExchangeRate,
                    exchangeGapPct = state.currentExchangeGapPct,
                    config = cfg
                )
                else -> cfg.interestRatePct
            }
            val activeRatePct = if (isSwap) {
                rawActiveRatePct
            } else {
                MinisterPolicyEngine.enforceInterestRateFloor(cfg.activeMinister, rawActiveRatePct)
            }

            // Active debt + active dice modules shift dice; Interest Rate dampens (+) or stimulates (-) FX Die
            val preBiasedResDie = if (isSwap) rawResDie else roundToTwoDecimals(rawResDie + debtResBias + (preRollContext?.resBias ?: 0.0))
            val preBiasedFxDie = if (isSwap) 0.0 else roundToTwoDecimals(rawFxDie + debtFxBias + (preRollContext?.fxBias ?: 0.0))

            val postModules = if (!isSwap && preRollContext != null) {
                DiceModulesEngine.applyDiceModules(
                    config = cfg,
                    modules = cfg.diceModules,
                    memory = state.diceModulesMemory,
                    preRoll = preRollContext,
                    rawResDie = preBiasedResDie,
                    rawFxDie = preBiasedFxDie,
                    currentReserves = state.currentReserves,
                    currentExchangeRate = state.currentExchangeRate,
                    activeInterestRatePct = activeRatePct,
                    debtToReservesRatio = state.totalDebt / state.currentReserves.coerceAtLeast(1.0),
                    negReservesStreakBeforeRoll = state.negativeReservesDieStreak
                )
            } else {
                null
            }

            val resDieAfterModules = postModules?.adjustedResDie ?: preBiasedResDie
            val biasedFxDie = postModules?.adjustedFxDie ?: preBiasedFxDie
            val rateAdjustedFxDie = if (isSwap) 0.0 else applyInterestRateToFxDie(biasedFxDie, activeRatePct)
            val ministerMods = if (isSwap) {
                MinisterPolicyEngine.applyPostDiceModifiers(
                    profile = MinisterProfile.NONE,
                    resDie = resDieAfterModules,
                    fxDie = rateAdjustedFxDie,
                    currentReserves = state.currentReserves,
                    criticalThreshold = cfg.criticalReservesThreshold,
                    debtToReservesRatio = 0.0,
                    maturedDebtPaidOnTimeWithoutNewIssue = false
                )
            } else {
                MinisterPolicyEngine.applyPostDiceModifiers(
                    profile = cfg.activeMinister,
                    resDie = resDieAfterModules,
                    fxDie = rateAdjustedFxDie,
                    currentReserves = state.currentReserves,
                    criticalThreshold = cfg.criticalReservesThreshold,
                    debtToReservesRatio = state.totalDebt / state.currentReserves.coerceAtLeast(1.0),
                    maturedDebtPaidOnTimeWithoutNewIssue = false
                )
            }
            val resDie = ministerMods.adjustedResDie
            val fxDie = ministerMods.adjustedFxDie

            // 1. Die 1 impact on Reserves + Cepo loss shield + extra module reserves delta
            val unshieldedResDelta = when (cfg.impactMode) {
                ImpactMode.DIRECT -> resDie
                ImpactMode.PERCENTAGE -> state.currentReserves * (resDie / 100.0)
            }
            val cepoShieldUsd = if (!isSwap && unshieldedResDelta < 0.0 && cfg.cepoLevel != CepoLevel.OFF) {
                roundToTwoDecimals(abs(unshieldedResDelta) * cfg.cepoLevel.reservesLossShield)
            } else {
                0.0
            }
            val rawResDelta = unshieldedResDelta + cepoShieldUsd + (postModules?.extraReservesDelta ?: 0.0)
            val resAfterDie = (state.currentReserves + rawResDelta).coerceAtLeast(0.0)

            // 2. Gradual per-round debt amortization + Final Maturity Rollover / Cash Settlement
            val decrementedDebts = state.activeDebts.map { it.copy(remainingRolls = it.remainingRolls - 1) }
            val maturedDebts = decrementedDebts.filter { it.remainingRolls <= 0 }
            val ongoingDebtsRaw = decrementedDebts.filter { it.remainingRolls > 0 }
            val totalDueAtMaturity = roundToTwoDecimals(maturedDebts.sumOf { it.remainingDue })
            val totalInstallmentsDue = roundToTwoDecimals(
                ongoingDebtsRaw.sumOf { min(it.remainingDue, it.installmentPerRoll).coerceAtLeast(0.0) }
            )

            var rolloverAdhesionPct: Int? = null
            var rolloverRefinancedUsd = 0.0
            var rolloverIssuedTotalUsd = 0.0
            var maturityCashDue = totalDueAtMaturity
            var spawnedRolloverInstrument: DebtInstrument? = null

            if (maturedDebts.isNotEmpty() && !isSwap && cfg.autoRolloverEnabled && totalDueAtMaturity > 0.01) {
                val lowPct = min(cfg.adhesionMinPct, cfg.adhesionMaxPct).coerceIn(0, 100)
                val highPct = max(cfg.adhesionMinPct, cfg.adhesionMaxPct).coerceIn(lowPct, 100)
                val rawAdhesion = if (lowPct >= highPct) lowPct else Random.nextInt(lowPct, highPct + 1)
                val embiPenalty = MonetaryPolicyMath.adhesionEmbiPenaltyPct(state.currentEmbiBps)
                val effectiveAdhesion = (rawAdhesion + ministerMods.rolloverAdhesionBonusPct - embiPenalty).coerceIn(0, 100)
                rolloverAdhesionPct = effectiveAdhesion

                val refinancedPrincipal = roundToTwoDecimals(totalDueAtMaturity * (effectiveAdhesion / 100.0))
                maturityCashDue = roundToTwoDecimals((totalDueAtMaturity - refinancedPrincipal).coerceAtLeast(0.0))

                if (refinancedPrincipal > 0.05) {
                    val rolloverType = if (maturedDebts.any { it.type == DebtInstrumentType.BOND }) {
                        DebtInstrumentType.BOND
                    } else {
                        DebtInstrumentType.BILL
                    }
                    val rolloverQuote = MonetaryPolicyMath.quoteDebt(
                        type = rolloverType,
                        activeDebtCount = ongoingDebtsRaw.size,
                        totalActiveDebt = ongoingDebtsRaw.sumOf { it.remainingDue },
                        currentReserves = resAfterDie.coerceAtLeast(10.0),
                        interestRatePct = activeRatePct,
                        embiBps = state.currentEmbiBps,
                        customPrincipal = refinancedPrincipal,
                        customBaseDue = refinancedPrincipal * 1.05,
                        isRollover = true,
                        progressiveReliefFactor = ministerMods.debtSurchargeReliefFactor
                    )
                    val rolloverInstrument = DebtInstrument(
                        id = nextDebtId++,
                        type = rolloverType,
                        principal = rolloverQuote.principal,
                        totalDue = rolloverQuote.totalDue,
                        remainingDue = rolloverQuote.totalDue,
                        installmentPerRoll = rolloverQuote.installmentPerRoll,
                        remainingRolls = rolloverQuote.termRolls,
                        totalRolls = rolloverQuote.termRolls,
                        isRollover = true
                    )
                    spawnedRolloverInstrument = rolloverInstrument
                    rolloverRefinancedUsd = rolloverQuote.principal
                    rolloverIssuedTotalUsd = rolloverQuote.totalDue
                }
            }

            val totalCashDue = roundToTwoDecimals(totalInstallmentsDue + maturityCashDue)
            val debtPaymentShortfall = totalCashDue > 0.0 && (resAfterDie - totalCashDue) < -0.001
            val debtPaidNow = roundToTwoDecimals(min(resAfterDie, totalCashDue).coerceAtLeast(0.0))
            val paidRatio = if (totalCashDue > 0.001) (debtPaidNow / totalCashDue).coerceIn(0.0, 1.0) else 1.0
            val actualInstallmentsPaid = roundToTwoDecimals(totalInstallmentsDue * paidRatio)
            val actualMaturityCashPaid = roundToTwoDecimals((debtPaidNow - actualInstallmentsPaid).coerceAtLeast(0.0))

            val updatedOngoingDebts = ongoingDebtsRaw.map { debt ->
                val scheduledInstallment = min(debt.remainingDue, debt.installmentPerRoll).coerceAtLeast(0.0)
                val paidSlice = roundToTwoDecimals(scheduledInstallment * paidRatio)
                debt.copy(
                    remainingDue = roundToTwoDecimals((debt.remainingDue - paidSlice).coerceAtLeast(0.01))
                )
            }
            val remainingDebts = if (spawnedRolloverInstrument != null) {
                updatedOngoingDebts + spawnedRolloverInstrument
            } else {
                updatedOngoingDebts
            }
            var workingReserves = (resAfterDie - debtPaidNow).coerceAtLeast(0.0)

            // 2c. Active Regional Currency Swaps countdown & Bilateral Exit Die unwinding
            val decrementedSwaps = state.activeCurrencySwaps.map { it.copy(remainingRolls = it.remainingRolls - 1) }
            val maturedSwaps = decrementedSwaps.filter { it.remainingRolls <= 0 }
            val ongoingSwaps = decrementedSwaps.filter { it.remainingRolls > 0 }
            var swapUnwindCostTotal = 0.0
            var swapUnwindShortfall = false
            var latestExitBilateralDiePct: Double? = null
            var swapUnwindCurrencyCode: String? = null
            var swapUnwindNote: String? = null

            if (!isSwap && maturedSwaps.isNotEmpty()) {
                var requestedUnwindTotal = 0.0
                val exitNotes = mutableListOf<String>()
                maturedSwaps.forEach { swap ->
                    val partner = AmericasCurrencyCatalog.findById(swap.currencyId)
                    val exitDiePct = rollRandomOneDecimalRaw(partner.bilateralMinPct, partner.bilateralMaxPct)
                    val unwindMultiplier = if (exitDiePct >= 0.0) {
                        (1.0 + (swap.spreadPct / 100.0) - (exitDiePct * 0.004)).coerceAtLeast(0.75)
                    } else {
                        (1.0 + (swap.spreadPct / 100.0) + (abs(exitDiePct) * 0.005))
                    }
                    val costUsd = roundToTwoDecimals(swap.principalUsd * unwindMultiplier)
                    requestedUnwindTotal += costUsd
                    latestExitBilateralDiePct = exitDiePct
                    swapUnwindCurrencyCode = swap.isoCode
                    exitNotes += "${swap.isoCode} (${NumberFormatters.formatDieFace(exitDiePct)}% -> ${NumberFormatters.formatCurrency(costUsd)})"
                }
                requestedUnwindTotal = roundToTwoDecimals(requestedUnwindTotal)
                swapUnwindShortfall = requestedUnwindTotal > 0.0 && (workingReserves - requestedUnwindTotal) < -0.001
                swapUnwindCostTotal = roundToTwoDecimals(min(workingReserves, requestedUnwindTotal).coerceAtLeast(0.0))
                workingReserves = (workingReserves - swapUnwindCostTotal).coerceAtLeast(0.0)
                swapUnwindNote = "Cierre Swap ${exitNotes.joinToString(", ")}" +
                    if (swapUnwindShortfall) " (impago parcial -${NumberFormatters.formatCurrency(swapUnwindCostTotal)})" else ""
            }
            val remainingSwaps = if (isSwap) state.activeCurrencySwaps else ongoingSwaps

            // 3. Inverse coupling + Die 2 + Crawling Peg on Exchange Rate
            val prevResBase = state.currentReserves.coerceAtLeast(1.0)
            val resPctMove = (workingReserves - state.currentReserves) / prevResBase
            val couplingDelta = -resPctMove * cfg.couplingStrength.factor * state.currentExchangeRate

            val rawFxDieDelta = when (cfg.impactMode) {
                ImpactMode.DIRECT -> fxDie
                ImpactMode.PERCENTAGE -> state.currentExchangeRate * (fxDie / 100.0)
            }
            var rolledPegStep: Double? = null
            var crawlingPegRegimeTag: String? = null
            val effectivePegStep = if (!isSwap && cfg.crawlingPegMode == CrawlingPegMode.VARIABLE_DICE) {
                val (stepValue, regimeLabel) = rollVariableCrawlingPeg(
                    fxDie = fxDie,
                    minPeg = cfg.crawlingPegDieMin,
                    maxPeg = cfg.crawlingPegDieMax
                )
                rolledPegStep = stepValue
                crawlingPegRegimeTag = regimeLabel
                stepValue
            } else {
                cfg.crawlingPegStep
            }
            val crawlingPegDelta = if (isSwap) {
                0.0
            } else {
                when (cfg.impactMode) {
                    ImpactMode.DIRECT -> effectivePegStep
                    ImpactMode.PERCENTAGE -> state.currentExchangeRate * (effectivePegStep / 100.0)
                }
            }

            var workingExchange = (state.currentExchangeRate + rawFxDieDelta + couplingDelta + crawlingPegDelta + (postModules?.extraFxDelta ?: 0.0))
                .coerceAtLeast(0.01)
            val fxIntradayPeakOrTrough = workingExchange

            // 4. Exchange Band Defense (Floor & Ceiling), constrained by Liquidity Mini-Die
            var bandDefenseTag: String? = null
            var bandOvershootRepressed = 0.0
            if (!isSwap && cfg.exchangeBandEnabled && remainingLiquidityUsd > 0.01) {
                if (workingExchange > cfg.exchangeBandCeiling && workingReserves > 0.01) {
                    val overshoot = workingExchange - cfg.exchangeBandCeiling
                    val fxPerUsd = ((workingExchange / workingReserves.coerceAtLeast(1.0)) * 1.4).coerceAtLeast(0.35)
                    val neededUsd = overshoot / fxPerUsd
                    val soldForBand = min(min(workingReserves, remainingLiquidityUsd), neededUsd).coerceAtLeast(0.0)
                    if (soldForBand > 0.01) {
                        workingReserves = (workingReserves - soldForBand).coerceAtLeast(0.0)
                        remainingLiquidityUsd = (remainingLiquidityUsd - soldForBand).coerceAtLeast(0.0)
                        val fxReduction = soldForBand * fxPerUsd
                        bandOvershootRepressed = fxReduction
                        workingExchange = (workingExchange - fxReduction).coerceAtLeast(cfg.exchangeBandCeiling)
                        bandDefenseTag = "Def. Techo"
                    }
                } else if (workingExchange < cfg.exchangeBandFloor) {
                    val undershoot = cfg.exchangeBandFloor - workingExchange
                    val fxPerUsd = ((workingExchange.coerceAtLeast(1.0) / workingReserves.coerceAtLeast(1.0)) * 1.1).coerceAtLeast(0.30)
                    val neededUsd = undershoot / fxPerUsd
                    val boughtForBand = min(remainingLiquidityUsd, neededUsd).coerceAtLeast(0.0)
                    if (boughtForBand > 0.01) {
                        workingReserves += boughtForBand
                        remainingLiquidityUsd = (remainingLiquidityUsd - boughtForBand).coerceAtLeast(0.0)
                        workingExchange = (workingExchange + boughtForBand * fxPerUsd).coerceAtMost(cfg.exchangeBandFloor)
                        bandDefenseTag = "Def. Piso"
                    }
                }
            }

            // 5. Optional Auto Central Bank FX Intervention using remaining liquidity firepower
            var cbTag: String? = null
            if (!isSwap && cfg.autoCentralBankIntervention && remainingLiquidityUsd > 0.01) {
                if (fxDie >= 4.5 && workingReserves > 1.0) {
                    val sold = min(min(4.0, remainingLiquidityUsd), workingReserves)
                    if (sold > 0.01) {
                        val ratioApplied = (sold / 4.0).coerceIn(0.0, 1.0)
                        workingReserves = (workingReserves - sold).coerceAtLeast(0.0)
                        remainingLiquidityUsd = (remainingLiquidityUsd - sold).coerceAtLeast(0.0)
                        workingExchange = (workingExchange - (rawFxDieDelta * 0.5 * ratioApplied)).coerceAtLeast(0.01)
                        cbTag = "BCRA Venta"
                    }
                } else if (fxDie <= -4.5) {
                    val bought = min(4.0, remainingLiquidityUsd)
                    if (bought > 0.01) {
                        val ratioApplied = (bought / 4.0).coerceIn(0.0, 1.0)
                        workingReserves += bought
                        remainingLiquidityUsd = (remainingLiquidityUsd - bought).coerceAtLeast(0.0)
                        workingExchange = (workingExchange - (rawFxDieDelta * 0.5 * ratioApplied)).coerceAtLeast(0.01)
                        cbTag = "BCRA Compra"
                    }
                }
            }

            // 6. Disciplined BCRA Auto-Deuda: 3-roll cooldown + 120% debt/reserves cap + selective stress triggers
            var updatedDebts = remainingDebts
            var autoIssuedAmount = 0.0
            var autoIssueTag: String? = null
            var autoIssueNote: String? = null
            var nextAutoDebtCooldown = if (!isSwap && state.autoDebtCooldownRolls > 0) {
                state.autoDebtCooldownRolls - 1
            } else {
                state.autoDebtCooldownRolls
            }
            val currentDebtStock = remainingDebts.sumOf { it.remainingDue }
            val preAutoDebtRatio = currentDebtStock / workingReserves.coerceAtLeast(1.0)
            val canAutoIssue = !isSwap &&
                cfg.autoCentralBankDebt &&
                state.autoDebtCooldownRolls == 0 &&
                preAutoDebtRatio < MonetaryPolicyMath.AUTO_DEBT_MAX_DEBT_TO_RESERVES_RATIO

            if (canAutoIssue) {
                val needsBond = workingReserves < cfg.criticalReservesThreshold
                val needsBill = !needsBond && (
                    fxDie >= 5.5 && workingReserves < cfg.criticalReservesThreshold * 1.4
                    )
                val autoType = when {
                    needsBond -> DebtInstrumentType.BOND
                    needsBill -> DebtInstrumentType.BILL
                    else -> null
                }
                if (autoType != null) {
                    val quote = MonetaryPolicyMath.quoteDebt(
                        type = autoType,
                        activeDebtCount = remainingDebts.size,
                        totalActiveDebt = currentDebtStock,
                        currentReserves = workingReserves,
                        interestRatePct = activeRatePct,
                        embiBps = state.currentEmbiBps,
                        progressiveReliefFactor = ministerMods.debtSurchargeReliefFactor
                    )
                    val issuedInstrument = DebtInstrument(
                        id = nextDebtId++,
                        type = autoType,
                        principal = quote.principal,
                        totalDue = quote.totalDue,
                        remainingDue = quote.totalDue,
                        installmentPerRoll = quote.installmentPerRoll,
                        remainingRolls = quote.termRolls,
                        totalRolls = quote.termRolls
                    )
                    workingReserves += quote.principal
                    updatedDebts = remainingDebts + issuedInstrument
                    autoIssuedAmount = quote.principal
                    nextAutoDebtCooldown = MonetaryPolicyMath.AUTO_DEBT_COOLDOWN_ROLLS
                    autoIssueTag = "BCRA Auto-${autoType.label}"
                    autoIssueNote = "BCRA emitió ${autoType.label} #${issuedInstrument.id} (+${NumberFormatters.formatCurrency(quote.principal)} USD M · cuota ${NumberFormatters.formatCurrency(quote.installmentPerRoll)}/t en ${quote.termRolls}t)"
                }
            }

            // 6b. Automatic Regional Swap driven by D-SWAP mini-die, negative D1 streak, band ceiling breach, or critical stress
            var finalActiveSwaps = remainingSwaps
            var autoSwapActivatedUsd = 0.0
            var autoSwapTag: String? = null
            var autoSwapTriggerTag: String? = null
            var autoSwapEntryDiePct: Double? = null
            var autoSwapPartner = selectedPartner
            var autoSwapNote: String? = null
            var autoSwapEmbiShift = 0
            val nextNegResDieStreak = if (!isSwap && rawResDie < -0.005) {
                state.negativeReservesDieStreak + 1
            } else {
                0
            }
            val rolledSwapPowerFactor = if (!isSwap && cfg.autoRegionalSwap) {
                rollRandomDecimal(
                    MonetaryPolicyMath.SWAP_DIE_MIN_POWER,
                    MonetaryPolicyMath.SWAP_DIE_MAX_POWER
                )
            } else {
                null
            }
            var nextAutoSwapCooldown = if (!isSwap && state.autoSwapCooldownRolls > 0) {
                state.autoSwapCooldownRolls - 1
            } else {
                state.autoSwapCooldownRolls
            }
            val canAutoSwap = !isSwap &&
                cfg.autoRegionalSwap &&
                state.autoSwapCooldownRolls == 0 &&
                remainingSwaps.size < MonetaryPolicyMath.MAX_ACTIVE_REGIONAL_SWAPS

            if (canAutoSwap) {
                val bandTrigger = cfg.exchangeBandEnabled && workingExchange > cfg.exchangeBandCeiling + 0.01
                val streakTrigger = nextNegResDieStreak >= MonetaryPolicyMath.AUTO_SWAP_NEG_STREAK_TRIGGER
                val criticalOrShockTrigger = workingReserves < cfg.criticalReservesThreshold ||
                    rawResDie <= -4.5 ||
                    (fxDie >= 5.5 && workingReserves < cfg.criticalReservesThreshold * 1.5)
                val triggerKind = when {
                    bandTrigger -> "Banda"
                    streakTrigger -> "Racha"
                    criticalOrShockTrigger -> "Estrés"
                    else -> null
                }
                if (triggerKind != null) {
                    val regionPool = AmericasCurrencyCatalog.byRegion(cfg.selectedSwapRegion)
                    val candidates = if (regionPool.size > 1) {
                        regionPool.filter { it.id != state.selectedSwapCurrency.id }
                    } else {
                        regionPool
                    }
                    autoSwapPartner = candidates[Random.nextInt(candidates.size)]
                    val entryDie = rollRandomOneDecimalRaw(autoSwapPartner.bilateralMinPct, autoSwapPartner.bilateralMaxPct)
                    val powerFactor = rolledSwapPowerFactor ?: 1.0
                    val swapPrincipal = roundToTwoDecimals(
                        (MonetaryPolicyMath.REGIONAL_SWAP_BASE_USD * powerFactor * (1.0 + entryDie / 100.0)).coerceAtLeast(5.0)
                    )
                    val swapLine = ActiveCurrencySwap(
                        id = nextCurrencySwapId++,
                        currencyId = autoSwapPartner.id,
                        countryName = autoSwapPartner.countryName,
                        isoCode = autoSwapPartner.isoCode,
                        principalUsd = swapPrincipal,
                        entryBilateralDiePct = entryDie,
                        spreadPct = autoSwapPartner.baseSpreadPct,
                        remainingRolls = MonetaryPolicyMath.REGIONAL_SWAP_TERM_ROLLS,
                        totalRolls = MonetaryPolicyMath.REGIONAL_SWAP_TERM_ROLLS
                    )
                    workingReserves += swapPrincipal
                    finalActiveSwaps = remainingSwaps + swapLine
                    autoSwapActivatedUsd = swapPrincipal
                    autoSwapEntryDiePct = entryDie
                    autoSwapTriggerTag = triggerKind
                    autoSwapTag = "Auto-Swap $triggerKind ${autoSwapPartner.isoCode}"
                    nextAutoSwapCooldown = MonetaryPolicyMath.AUTO_SWAP_COOLDOWN_ROLLS

                    var swapBandNote = ""
                    if (triggerKind == "Banda" && workingExchange > cfg.exchangeBandCeiling + 0.01) {
                        val overshoot = workingExchange - cfg.exchangeBandCeiling
                        val fxPerUsd = ((workingExchange / workingReserves.coerceAtLeast(1.0)) * 1.4).coerceAtLeast(0.35)
                        val neededUsd = overshoot / fxPerUsd
                        val maxDefenseBudget = roundToTwoDecimals(swapPrincipal * 0.55)
                        val soldForCeiling = roundToTwoDecimals(
                            min(min(workingReserves, maxDefenseBudget), neededUsd).coerceAtLeast(0.0)
                        )
                        if (soldForCeiling > 0.01) {
                            workingReserves = (workingReserves - soldForCeiling).coerceAtLeast(0.0)
                            val fxCut = soldForCeiling * fxPerUsd
                            workingExchange = (workingExchange - fxCut).coerceAtLeast(cfg.exchangeBandCeiling)
                            bandDefenseTag = if (bandDefenseTag == null) "Swap Techo" else "$bandDefenseTag + Swap"
                            swapBandNote = " · Defensa techo -${NumberFormatters.formatCurrency(soldForCeiling)}"
                        }
                    }

                    autoSwapEmbiShift = when {
                        autoSwapPartner.tier == CurrencyVolatilityTier.RESERVE_STRONG -> -autoSwapPartner.embiReliefBps
                        entryDie >= 5.0 -> -autoSwapPartner.embiReliefBps
                        autoSwapPartner.tier == CurrencyVolatilityTier.HIGH_VOLATILITY && entryDie < -5.0 -> 15
                        else -> 0
                    }
                    autoSwapNote = "Auto-Swap [$triggerKind] ${autoSwapPartner.countryName} (${autoSwapPartner.isoCode}) #${swapLine.id}: D-SWAP ${NumberFormatters.formatEditableDecimal(powerFactor)}× · bil. ${NumberFormatters.formatDieFace(entryDie)}% -> +${NumberFormatters.formatCurrency(swapPrincipal)} USD M$swapBandNote"
                }
            }

            val unclampedRes = state.currentReserves + (workingReserves - state.currentReserves)
            val resHitFloor = workingReserves <= 0.0 && (resAfterDie - debtPaidNow) <= 0.0
            val newReserves = unclampedRes.coerceAtLeast(0.0)
            val actualResDelta = newReserves - state.currentReserves

            val fxHitFloor = workingExchange <= 0.01
            val newExchange = workingExchange.coerceAtLeast(0.01)
            val actualFxDelta = newExchange - state.currentExchangeRate

            // 7. Parallel Dollar & FX Gap (Brecha %) driven by Cepo, repressed shocks, and CCL Arbitrage Die
            val prevGap = (state.currentParallelExchangeRate - state.currentExchangeRate).coerceAtLeast(0.0)
            val cclDelta = if (!isSwap && postModules != null && abs(postModules.cclGapDeltaPct) > 0.001) {
                newExchange * (postModules.cclGapDeltaPct / 100.0)
            } else {
                0.0
            }
            val newParallel = if (cfg.cepoLevel != CepoLevel.OFF) {
                val extraGap = (cepoShieldUsd * cfg.cepoLevel.gapLeakRatio * 0.14) +
                    (newExchange * (cfg.cepoLevel.baseDriftPct + ministerMods.parallelExtraDriftPct)) +
                    (bandOvershootRepressed * 0.45) +
                    cclDelta
                roundToTwoDecimals((newExchange + prevGap + extraGap).coerceAtLeast(newExchange))
            } else if (cfg.diceModules.cclArbitrageEnabled && abs(cclDelta) > 0.001) {
                val baseParallel = (newExchange + (prevGap * 0.70 * ministerMods.parallelGapCompressionFactor) + cclDelta).coerceAtLeast(newExchange)
                roundToTwoDecimals(baseParallel)
            } else {
                val compressedGap = if (prevGap < 0.05) 0.0 else prevGap * 0.55 * ministerMods.parallelGapCompressionFactor
                roundToTwoDecimals((newExchange + compressedGap).coerceAtLeast(newExchange))
            }
            val newGapPct = roundToTwoDecimals(((newParallel - newExchange) / newExchange.coerceAtLeast(0.01)) * 100.0)

            // 8. Country Risk (EMBI) tied to common dice, timely maturity cash repayments, swaps, and defaults
            val baseEmbiBps = computeUpdatedEmbi(
                prevEmbiBps = state.currentEmbiBps,
                isSwap = isSwap,
                rawResDie = rawResDie,
                rawFxDie = rawFxDie,
                debtPaymentShortfall = debtPaymentShortfall,
                timelyCashPaidUsd = if (!debtPaymentShortfall && maturedDebts.isNotEmpty()) actualMaturityCashPaid else 0.0,
                newReserves = newReserves,
                config = cfg
            )
            val swapEmbiAdj = when {
                isSwap -> -(selectedPartner.embiReliefBps / 2)
                swapUnwindShortfall -> 120
                !isSwap && maturedSwaps.isNotEmpty() -> -25
                else -> 0
            } + autoSwapEmbiShift
            val timelyPaidNoNewIssue = !isSwap && !debtPaymentShortfall && maturedDebts.isNotEmpty() && autoIssuedAmount <= 0.01
            val ministerEmbiAdj = if (isSwap) {
                0
            } else {
                MinisterPolicyEngine.computeEmbiShiftBps(
                    profile = cfg.activeMinister,
                    newReserves = newReserves,
                    criticalThreshold = cfg.criticalReservesThreshold,
                    maturedDebtPaidOnTimeWithoutNewIssue = timelyPaidNoNewIssue
                )
            }
            val newEmbiBps = MonetaryPolicyMath.clampEmbi(baseEmbiBps + swapEmbiAdj + ministerEmbiAdj)
            val embiDelta = newEmbiBps - state.currentEmbiBps

            val nextStep = state.stats.totalRolls + 1
            val newTotalDebt = roundToTwoDecimals(updatedDebts.sumOf { it.remainingDue })
            val finalDebtRatio = newTotalDebt / newReserves.coerceAtLeast(1.0)
            val (nextResBias, nextFxBias) = computeDebtBiases(newTotalDebt, cfg)

            val swapActivatedThisRound = roundToTwoDecimals(
                (if (isSwap) rawResDelta else 0.0) + autoSwapActivatedUsd
            )
            val activeSwapBalance = roundToTwoDecimals(finalActiveSwaps.sumOf { it.principalUsd })
            if (isSwap) {
                recordSwapCountryUsage(selectedPartner, rawResDelta)
            }
            if (autoSwapActivatedUsd > 0.01) {
                recordSwapCountryUsage(autoSwapPartner, autoSwapActivatedUsd)
            }
            val updatedTopCountries = currentTopSwapCountries()

            reservesSeries.add(newReserves)
            exchangeSeries.add(newExchange)
            reservesDeltas.add(actualResDelta)
            exchangeDeltas.add(actualFxDelta)

            val maturityNote = when {
                maturedDebts.isNotEmpty() -> {
                    val names = maturedDebts.joinToString(", ") { "${if (it.isRollover) "Canje" else it.type.label} #${it.id}" }
                    when {
                        rolloverAdhesionPct != null && rolloverRefinancedUsd > 0.01 -> {
                            val baseNote = "Canje ($names) Adhesión $rolloverAdhesionPct%: refinancia ${NumberFormatters.formatCurrency(rolloverRefinancedUsd)} a ${spawnedRolloverInstrument?.totalRolls ?: 6}t · efec. venc. -${NumberFormatters.formatCurrency(actualMaturityCashPaid)}"
                            if (debtPaymentShortfall) "$baseNote (impago parcial)" else baseNote
                        }
                        debtPaymentShortfall -> {
                            "Vencimiento ($names): pago parcial por reservas insuficientes (-${NumberFormatters.formatCurrency(debtPaidNow)})"
                        }
                        else -> {
                            "Pago vencimiento ($names): -${NumberFormatters.formatCurrency(actualMaturityCashPaid)} USD M"
                        }
                    }
                }
                actualInstallmentsPaid > 0.01 -> {
                    if (debtPaymentShortfall) {
                        "Cuota de deuda: pago parcial (-${NumberFormatters.formatCurrency(debtPaidNow)} USD M)"
                    } else {
                        "Amortización de deuda: -${NumberFormatters.formatCurrency(actualInstallmentsPaid)} USD M"
                    }
                }
                else -> null
            }

            val combinedEventLabel = listOfNotNull(
                if (maturedDebts.isNotEmpty()) {
                    if (rolloverAdhesionPct != null && rolloverRefinancedUsd > 0.01) "Canje $rolloverAdhesionPct%" else "Vencimiento"
                } else {
                    null
                },
                if (swapUnwindCurrencyCode != null) "Cierre Swap $swapUnwindCurrencyCode" else null,
                if (isSwap) "Rescate ${selectedPartner.isoCode}" else null,
                autoSwapTag,
                autoIssueTag
            ).joinToString(" + ").ifEmpty { null }

            val combinedDebtNote = listOfNotNull(maturityNote, autoIssueNote)
                .joinToString(" · ")
                .ifEmpty { null }

            val recordSwapCode = when {
                isSwap -> selectedPartner.isoCode
                autoSwapActivatedUsd > 0.01 -> autoSwapPartner.isoCode
                swapUnwindCurrencyCode != null -> swapUnwindCurrencyCode
                else -> null
            }
            val recordSwapBilateralPct = rescueBilateralDiePct ?: autoSwapEntryDiePct ?: latestExitBilateralDiePct

            val record = RollRecord(
                id = nextRecordId++,
                step = nextStep,
                reservesDieValue = resDie,
                exchangeDieValue = fxDie,
                liquidityFactor = liquidityFactor,
                liquidityCapUsd = liquidityCapUsd,
                appliedInterestRatePct = activeRatePct,
                embiBps = newEmbiBps,
                embiDelta = embiDelta,
                rolloverAdhesionPct = rolloverAdhesionPct,
                rolloverRefinancedAmount = rolloverRefinancedUsd,
                rolloverCashPaidAmount = if (maturedDebts.isNotEmpty()) actualMaturityCashPaid else 0.0,
                reservesDelta = actualResDelta,
                exchangeDelta = actualFxDelta,
                exchangeCouplingDelta = couplingDelta,
                crawlingPegDelta = crawlingPegDelta,
                crawlingPegRegimeTag = crawlingPegRegimeTag,
                debtIssuedAmount = autoIssuedAmount + rolloverRefinancedUsd,
                debtPaidAmount = debtPaidNow,
                debtInstallmentPaidAmount = actualInstallmentsPaid,
                debtMaturedPaidAmount = actualMaturityCashPaid,
                debtPaymentShortfall = debtPaymentShortfall,
                debtBiasReserves = debtResBias,
                debtBiasExchange = debtFxBias,
                centralBankTag = cbTag,
                bandDefenseTag = bandDefenseTag,
                cepoShieldAmount = cepoShieldUsd,
                eventLabel = combinedEventLabel,
                newReserves = newReserves,
                newExchangeRate = newExchange,
                newParallelExchangeRate = newParallel,
                exchangeGapPct = newGapPct,
                reservesHitFloor = resHitFloor,
                exchangeHitFloor = fxHitFloor,
                isSwapRoll = isSwap,
                swapCurrencyCode = recordSwapCode,
                swapBilateralDiePct = recordSwapBilateralPct,
                swapPowerFactor = rolledSwapPowerFactor,
                autoSwapTriggerTag = autoSwapTriggerTag,
                swapActivatedAmount = swapActivatedThisRound,
                swapUnwindCostUsd = swapUnwindCostTotal,
                moduleBadges = postModules?.triggeredBadges ?: emptyList(),
                ministerTag = if (isSwap) null else ministerMods.badgeTag,
                timestampText = NumberFormatters.currentTimestamp()
            )

            val updatedPoints = (state.chartPoints + ChartPoint(nextStep, newReserves, newExchange, newParallel))
                .takeLast(80)
            val nextMemory = postModules?.updatedMemory ?: state.diceModulesMemory
            val badgesForRoll = postModules?.triggeredBadges ?: emptyList()
            val carryUnwindNow = badgesForRoll.any { it.contains("CARRY") && (it.contains("DESARME") || it.contains("SALIDA")) }
            val primaryAnalyticsBadge = badgesForRoll.firstOrNull {
                it.contains("CISNE") || it.contains("DESARME") || it.contains("REVERSIÓN") || it.contains("ROFEX") || it.contains("BLANQUEO")
            } ?: combinedEventLabel ?: bandDefenseTag ?: cbTag
            val updatedAnalyticsPoints = appendAnalyticsPoint(
                previousList = state.analyticsChartPoints,
                step = nextStep,
                fxOpen = state.currentExchangeRate,
                fxIntraday = fxIntradayPeakOrTrough,
                fxClose = newExchange,
                parallelFx = newParallel,
                gapPct = newGapPct,
                liquidTotalUsd = newReserves,
                swapsUsd = activeSwapBalance,
                transitoryUsd = if (cfg.diceModules.netVsGrossQualityEnabled) nextMemory.transitoryReservesUsd else 0.0,
                goldSdrUsd = if (cfg.diceModules.goldSdrEnabled) nextMemory.goldSdrHoldingsUsd else 0.0,
                totalDebtUsd = newTotalDebt,
                interestRatePct = activeRatePct,
                initialExchangeRate = cfg.initialExchangeRate,
                remExpectedFxDie = if (cfg.diceModules.remExpectationsEnabled) {
                    preRollContext?.remExpectedFxDie ?: state.diceModulesMemory.remExpectedFxDie
                } else {
                    0.0
                },
                actualFxDie = fxDie,
                passThroughPct = if (cfg.diceModules.passThroughEnabled) nextMemory.lastPassThroughPct else null,
                rofexAnchorFx = nextMemory.activeFuturesAnchorFx,
                carryUnwindTriggered = carryUnwindNow,
                carryAccumulatedGain = state.diceModulesMemory.carryAccumulatedGain,
                eventBadge = primaryAnalyticsBadge
            )
            val updatedDebtPoints = (state.debtChartPoints + DebtChartPoint(
                step = nextStep,
                totalDebt = newTotalDebt,
                issuedAmount = autoIssuedAmount + rolloverRefinancedUsd,
                paidAmount = debtPaidNow
            )).takeLast(80)
            val updatedSwapPoints = (state.swapChartPoints + SwapChartPoint(
                step = nextStep,
                activatedUsd = swapActivatedThisRound,
                paidOffUsd = swapUnwindCostTotal,
                activeSwapBalanceUsd = activeSwapBalance
            )).takeLast(80)

            val baseRes = cfg.initialReserves.coerceAtLeast(0.01)
            val baseFx = cfg.initialExchangeRate.coerceAtLeast(0.01)

            val positiveResCount = reservesDeltas.count { it > 0.0001 }
            val resStreak = updateStreak(state.stats.reservesStreak, actualResDelta)
            val fxStreak = updateStreak(state.stats.exchangeStreak, actualFxDelta)

            val updatedStats = SessionStats(
                totalRolls = nextStep,
                minReserves = min(state.stats.minReserves, newReserves),
                maxReserves = max(state.stats.maxReserves, newReserves),
                minExchange = min(state.stats.minExchange, newExchange),
                maxExchange = max(state.stats.maxExchange, newExchange),
                netReservesPct = ((newReserves - baseRes) / baseRes) * 100.0,
                netExchangePct = ((newExchange - baseFx) / baseFx) * 100.0,
                avgReserves = reservesSeries.average(),
                avgExchange = exchangeSeries.average(),
                reservesVolatility = computeStdDev(reservesDeltas),
                exchangeVolatility = computeStdDev(exchangeDeltas),
                reservesPositiveRatePct = (positiveResCount.toDouble() / nextStep.toDouble()) * 100.0,
                reservesStreak = resStreak,
                exchangeStreak = fxStreak,
                observedCorrelation = computePearsonCorrelation(reservesDeltas, exchangeDeltas)
            )

            val (nextBillQuote, nextBondQuote) = refreshDebtQuotes(
                debts = updatedDebts,
                reserves = newReserves,
                ratePct = activeRatePct,
                embiBps = newEmbiBps,
                minister = cfg.activeMinister
            )

            val updatedMinisterSession = if (!isSwap && state.ministerSession.isActive) {
                val nextCompleted = state.ministerSession.rollsCompletedInTerm + 1
                val nextRemaining = (state.ministerSession.rollsRemainingInTerm - 1).coerceAtLeast(0)
                state.ministerSession.copy(
                    rollsCompletedInTerm = nextCompleted,
                    rollsRemainingInTerm = nextRemaining,
                    isReelectionPromptOpen = nextRemaining == 0,
                    lastRegulatoryTag = ministerMods.badgeTag,
                    lastRegulatoryNote = ministerMods.regulatoryNote
                )
            } else {
                state.ministerSession
            }

            val updatedSwapNote = when {
                isSwap -> "Swap Rescate ${selectedPartner.countryName} (${selectedPartner.isoCode}): dado bilateral ${NumberFormatters.formatDieFace(rescueBilateralDiePct ?: 0.0)}% -> +${NumberFormatters.formatCurrency(rawResDelta)} USD M"
                autoSwapNote != null && swapUnwindNote != null -> "$swapUnwindNote · $autoSwapNote"
                autoSwapNote != null -> autoSwapNote
                swapUnwindNote != null -> swapUnwindNote
                else -> state.lastCurrencySwapNote
            }

            state.copy(
                currentReserves = newReserves,
                currentExchangeRate = newExchange,
                currentParallelExchangeRate = newParallel,
                currentExchangeGapPct = newGapPct,
                currentLiquidityFactor = liquidityFactor,
                currentLiquidityCapUsd = liquidityCapUsd,
                previewLiquidityFactor = null,
                currentInterestRatePct = activeRatePct,
                previewRateDieValue = null,
                lastRateDieValue = rolledRateDie ?: state.lastRateDieValue,
                currentEmbiBps = newEmbiBps,
                lastEmbiDelta = embiDelta,
                lastAdhesionPct = rolloverAdhesionPct ?: state.lastAdhesionPct,
                lastRolloverRefinancedUsd = if (rolloverAdhesionPct != null) rolloverRefinancedUsd else state.lastRolloverRefinancedUsd,
                lastRolloverCashPaidUsd = if (rolloverAdhesionPct != null) actualMaturityCashPaid else state.lastRolloverCashPaidUsd,
                lastReservesDelta = actualResDelta,
                lastExchangeDelta = actualFxDelta,
                lastExchangeCouplingDelta = couplingDelta,
                lastCrawlingPegDelta = crawlingPegDelta,
                previewCrawlingPegDieValue = null,
                lastCrawlingPegDieValue = rolledPegStep ?: state.lastCrawlingPegDieValue,
                lastCrawlingPegRegime = crawlingPegRegimeTag ?: state.lastCrawlingPegRegime,
                lastRollWasSwap = isSwap,
                lastReservesDieValue = resDie,
                lastExchangeDieValue = fxDie,
                previewReservesDieValue = null,
                previewExchangeDieValue = null,
                reservesHitFloor = resHitFloor,
                exchangeHitFloor = fxHitFloor,
                isCriticalReserves = newReserves < cfg.criticalReservesThreshold,
                swapsRemaining = if (isSwap) (state.swapsRemaining - 1).coerceAtLeast(0) else state.swapsRemaining,
                activeDebts = updatedDebts,
                totalDebt = newTotalDebt,
                totalDebtIssued = state.totalDebtIssued + autoIssuedAmount + rolloverRefinancedUsd,
                totalDebtPaid = state.totalDebtPaid + debtPaidNow,
                autoDebtCooldownRolls = nextAutoDebtCooldown,
                debtToReservesRatioPct = roundToTwoDecimals(finalDebtRatio * 100.0),
                isAutoDebtAtRatioCap = finalDebtRatio >= MonetaryPolicyMath.AUTO_DEBT_MAX_DEBT_TO_RESERVES_RATIO,
                currentDebtReservesBias = nextResBias,
                currentDebtExchangeBias = nextFxBias,
                currentBillQuote = nextBillQuote,
                currentBondQuote = nextBondQuote,
                debtChartPoints = updatedDebtPoints,
                lastDebtEventNote = combinedDebtNote ?: state.lastDebtEventNote,
                selectedSwapCurrency = if (autoSwapActivatedUsd > 0.01) autoSwapPartner else state.selectedSwapCurrency,
                activeCurrencySwaps = finalActiveSwaps,
                autoSwapCooldownRolls = nextAutoSwapCooldown,
                activeSwapReservesUsd = activeSwapBalance,
                totalSwapActivatedUsd = roundToTwoDecimals(state.totalSwapActivatedUsd + swapActivatedThisRound),
                totalSwapPaidOffUsd = roundToTwoDecimals(state.totalSwapPaidOffUsd + swapUnwindCostTotal),
                swapChartPoints = updatedSwapPoints,
                topSwapCountries = updatedTopCountries,
                lastBilateralDiePct = recordSwapBilateralPct ?: state.lastBilateralDiePct,
                previewSwapPowerFactor = null,
                lastSwapPowerFactor = rolledSwapPowerFactor ?: state.lastSwapPowerFactor,
                negativeReservesDieStreak = nextNegResDieStreak,
                lastAutoSwapTriggerTag = autoSwapTriggerTag ?: state.lastAutoSwapTriggerTag,
                lastSwapCountryLabel = when {
                    isSwap -> "${selectedPartner.countryName} (${selectedPartner.isoCode})"
                    autoSwapActivatedUsd > 0.01 -> "${autoSwapPartner.countryName} (${autoSwapPartner.isoCode})"
                    else -> state.lastSwapCountryLabel
                },
                lastCurrencySwapNote = updatedSwapNote,
                isRolling = false,
                chartPoints = updatedPoints,
                analyticsChartPoints = updatedAnalyticsPoints,
                rollHistory = (listOf(record) + state.rollHistory).take(100),
                stats = updatedStats,
                diceModulesMemory = nextMemory,
                monteCarlo = state.monteCarlo.copy(isStale = state.monteCarlo.result != null),
                ministerSession = updatedMinisterSession
            )
        }
    }

    private fun applyInterestRateToFxDie(biasedFxDie: Double, ratePct: Double): Double {
        return if (ratePct >= 0.0) {
            val dampening = MonetaryPolicyMath.rateFxDampening(ratePct)
            if (biasedFxDie > 0.0) roundToTwoDecimals(biasedFxDie * (1.0 - dampening)) else biasedFxDie
        } else {
            val (additivePush, positiveAmplify) = MonetaryPolicyMath.rateNegativeFxPush(ratePct)
            val amplified = if (biasedFxDie > 0.0) biasedFxDie * (1.0 + positiveAmplify) else biasedFxDie
            roundToTwoDecimals(amplified + additivePush)
        }
    }

    private fun computeAutoInterestRate(
        currentRate: Double,
        rawResDie: Double,
        rawFxDie: Double,
        currentReserves: Double,
        currentExchange: Double,
        exchangeGapPct: Double,
        config: DiceConfig
    ): Double {
        var adjustment = 0.0
        if (rawFxDie > 2.0) {
            adjustment += (rawFxDie - 2.0) * 1.8
        }
        if (currentReserves < config.criticalReservesThreshold) {
            adjustment += 4.5
        } else if (rawResDie < -4.0) {
            adjustment += 2.5
        }
        if (config.exchangeBandEnabled && currentExchange >= config.exchangeBandCeiling * 0.96) {
            adjustment += 4.0
        }
        if (exchangeGapPct > 15.0) {
            adjustment += 2.0
        }

        if (rawFxDie <= 0.0 && currentReserves >= config.criticalReservesThreshold * 1.15) {
            adjustment -= 2.5
        }
        if (config.exchangeBandEnabled && currentExchange <= config.exchangeBandFloor * 1.05 && rawFxDie <= 1.0) {
            adjustment -= 3.5
        }
        if (rawResDie >= 4.0 && rawFxDie <= 1.0) {
            adjustment -= 2.0
        }

        return MonetaryPolicyMath.clampInterestRate(currentRate + adjustment)
    }

    private fun computeUpdatedEmbi(
        prevEmbiBps: Int,
        isSwap: Boolean,
        rawResDie: Double,
        rawFxDie: Double,
        debtPaymentShortfall: Boolean,
        timelyCashPaidUsd: Double,
        newReserves: Double,
        config: DiceConfig
    ): Int {
        var delta = 0
        if (isSwap) {
            delta -= 80
        } else {
            if (rawResDie < -0.01) {
                delta += (abs(rawResDie) * 6.0).roundToInt()
            } else if (rawResDie > 0.01) {
                delta -= (rawResDie * 5.0).roundToInt()
            }
            if (rawFxDie > 0.01) {
                delta += (rawFxDie * 5.0).roundToInt()
            } else if (rawFxDie < -0.01) {
                delta -= (abs(rawFxDie) * 4.0).roundToInt()
            }
            if (debtPaymentShortfall) {
                delta += 350
            } else if (timelyCashPaidUsd > 0.01) {
                delta -= 45
            }
            if (newReserves < config.criticalReservesThreshold) {
                delta += 35
            }
            if (config.cepoLevel == CepoLevel.STRICT) {
                delta += 15
            }
        }
        return MonetaryPolicyMath.clampEmbi(prevEmbiBps + delta)
    }

    private fun refreshDebtQuotes(
        debts: List<DebtInstrument>,
        reserves: Double,
        ratePct: Double,
        embiBps: Int,
        minister: MinisterProfile = MinisterProfile.NONE
    ): Pair<DebtQuote, DebtQuote> {
        val count = debts.size
        val total = debts.sumOf { it.remainingDue }
        val relief = MinisterPolicyEngine.quoteReliefFactor(minister)
        val billQ = MonetaryPolicyMath.quoteDebt(
            type = DebtInstrumentType.BILL,
            activeDebtCount = count,
            totalActiveDebt = total,
            currentReserves = reserves,
            interestRatePct = ratePct,
            embiBps = embiBps,
            progressiveReliefFactor = relief
        )
        val bondQ = MonetaryPolicyMath.quoteDebt(
            type = DebtInstrumentType.BOND,
            activeDebtCount = count,
            totalActiveDebt = total,
            currentReserves = reserves,
            interestRatePct = ratePct,
            embiBps = embiBps,
            progressiveReliefFactor = relief
        )
        return billQ to bondQ
    }

    private fun computeDebtBiases(totalDebt: Double, config: DiceConfig): Pair<Double, Double> {
        if (totalDebt <= 0.01) return 0.0 to 0.0
        val baseRes = config.initialReserves.coerceAtLeast(10.0)
        val rawRatio = (totalDebt / baseRes).coerceAtLeast(0.0)
        val resBias = -roundToTwoDecimals((rawRatio * 0.45).coerceAtMost(1.80))
        val fxBias = roundToTwoDecimals((rawRatio * 0.40).coerceAtMost(1.60))
        return resBias to fxBias
    }

    private fun roundToTwoDecimals(value: Double): Double {
        return (value * 100.0).roundToInt() / 100.0
    }

    private fun computeSwapBounds(config: DiceConfig): Pair<Double, Double> {
        val high = max(14.0, abs(config.reservesMax) * 1.4)
        val low = max(4.0, high * 0.35)
        return low to high
    }

    private fun updateStreak(previousStreak: Int, delta: Double): Int {
        return when {
            delta > 0.0001 -> if (previousStreak > 0) previousStreak + 1 else 1
            delta < -0.0001 -> if (previousStreak < 0) previousStreak - 1 else -1
            else -> 0
        }
    }

    private fun computeStdDev(values: List<Double>): Double {
        if (values.size < 2) return 0.0
        val mean = values.average()
        val variance = values.sumOf { (it - mean) * (it - mean) } / values.size.toDouble()
        return sqrt(variance)
    }

    private fun computePearsonCorrelation(x: List<Double>, y: List<Double>): Double? {
        if (x.size < 2 || y.size < 2 || x.size != y.size) return null
        val meanX = x.average()
        val meanY = y.average()
        var num = 0.0
        var sumSqX = 0.0
        var sumSqY = 0.0
        for (i in x.indices) {
            val dx = x[i] - meanX
            val dy = y[i] - meanY
            num += dx * dy
            sumSqX += dx * dx
            sumSqY += dy * dy
        }
        val denom = sqrt(sumSqX) * sqrt(sumSqY)
        if (denom < 1e-9) return null
        return (num / denom).coerceIn(-1.0, 1.0)
    }

    private fun rollRandomDecimal(minVal: Double, maxVal: Double): Double {
        val lowCents = (min(minVal, maxVal) * 100.0).roundToInt()
        val highCents = (max(minVal, maxVal) * 100.0).roundToInt()
        if (lowCents >= highCents) return lowCents / 100.0
        val randomCents = Random.nextInt(lowCents, highCents + 1)
        return randomCents / 100.0
    }

    private fun rollRandomOneDecimal(minVal: Double, maxVal: Double): Double {
        val lowTenths = (min(minVal, maxVal) * 10.0).roundToInt()
        val highTenths = (max(minVal, maxVal) * 10.0).roundToInt()
        if (lowTenths >= highTenths) return MonetaryPolicyMath.clampInterestRate(lowTenths / 10.0)
        val randomTenths = Random.nextInt(lowTenths, highTenths + 1)
        return MonetaryPolicyMath.clampInterestRate(randomTenths / 10.0)
    }

    private fun rollRandomOneDecimalRaw(minVal: Double, maxVal: Double): Double {
        val lowTenths = (min(minVal, maxVal) * 10.0).roundToInt()
        val highTenths = (max(minVal, maxVal) * 10.0).roundToInt()
        if (lowTenths >= highTenths) return lowTenths / 10.0
        val randomTenths = Random.nextInt(lowTenths, highTenths + 1)
        return randomTenths / 10.0
    }

    private fun rollVariableCrawlingPeg(
        fxDie: Double,
        minPeg: Double,
        maxPeg: Double
    ): Pair<Double, String> {
        val pegLow = min(minPeg, maxPeg).coerceIn(0.0, 10.0)
        val pegHigh = max(minPeg, maxPeg).coerceIn(pegLow, 10.0)
        val span = (pegHigh - pegLow).coerceAtLeast(0.0)
        val baseDraw = rollRandomDecimal(pegLow, pegHigh)
        val d2Bias = when {
            fxDie >= 3.0 -> ((fxDie - 2.0) / 8.0).coerceIn(0.0, 1.0) * span * 0.65
            fxDie <= -2.0 -> -((abs(fxDie) - 1.0) / 8.0).coerceIn(0.0, 1.0) * span * 0.75
            else -> -span * 0.15
        }
        val finalPeg = roundToTwoDecimals((baseDraw + d2Bias).coerceIn(pegLow, pegHigh))
        val regime = when {
            finalPeg <= pegLow + 0.02 || finalPeg <= 0.02 -> "Congela"
            span < 0.01 || finalPeg < pegLow + span * 0.55 -> "Frena"
            else -> "Acelera"
        }
        return finalPeg to regime
    }

    private fun recordSwapCountryUsage(
        partner: com.example.model.AmericasCurrency,
        usdAmount: Double
    ): List<SwapCountryUsage> {
        val prev = swapCountryUsageMap[partner.id]
        val next = if (prev == null) {
            SwapCountryUsage(
                currencyId = partner.id,
                countryName = partner.countryName,
                isoCode = partner.isoCode,
                requestCount = 1,
                totalUsdRequested = roundToTwoDecimals(usdAmount)
            )
        } else {
            prev.copy(
                requestCount = prev.requestCount + 1,
                totalUsdRequested = roundToTwoDecimals(prev.totalUsdRequested + usdAmount)
            )
        }
        swapCountryUsageMap[partner.id] = next
        return currentTopSwapCountries()
    }

    private fun currentTopSwapCountries(): List<SwapCountryUsage> {
        return swapCountryUsageMap.values
            .sortedWith(
                compareByDescending<SwapCountryUsage> { it.requestCount }
                    .thenByDescending { it.totalUsdRequested }
                    .thenBy { it.countryName }
            )
            .take(5)
    }

    private fun buildResetState(rawConfig: DiceConfig, chartMode: ChartSeriesMode): SimulatorUiState {
        reservesSeries.clear()
        exchangeSeries.clear()
        reservesDeltas.clear()
        exchangeDeltas.clear()
        swapCountryUsageMap.clear()
        nextDebtId = 1
        nextCurrencySwapId = 1
        val config = MinisterPolicyEngine.enforceLockedConfig(
            config = rawConfig,
            profile = rawConfig.activeMinister,
            anchorExchangeRate = rawConfig.initialExchangeRate
        )
        val initialRate = MinisterPolicyEngine.enforceInterestRateFloor(
            config.activeMinister,
            MonetaryPolicyMath.clampInterestRate(config.interestRatePct)
        )
        val initialEmbi = MonetaryPolicyMath.BASE_EMBI_BPS
        val (billQ, bondQ) = refreshDebtQuotes(
            debts = emptyList(),
            reserves = config.initialReserves,
            ratePct = initialRate,
            embiBps = initialEmbi,
            minister = config.activeMinister
        )
        val selectedPartner = AmericasCurrencyCatalog.findById(config.selectedSwapCurrencyId)
        val initialSession = if (config.activeMinister == MinisterProfile.NONE) {
            MinisterSessionState(termLengthRounds = config.ministerTermRounds)
        } else {
            MinisterSessionState(
                profile = config.activeMinister,
                termLengthRounds = config.ministerTermRounds,
                rollsCompletedInTerm = 0,
                rollsRemainingInTerm = config.ministerTermRounds,
                termNumber = 1,
                termStartReserves = config.initialReserves,
                termStartExchangeRate = config.initialExchangeRate,
                termStartGapPct = 0.0,
                termStartEmbiBps = initialEmbi,
                lastRegulatoryTag = "${config.activeMinister.shortName} Activo",
                lastRegulatoryNote = config.activeMinister.lockSummary
            )
        }

        return SimulatorUiState(
            config = config,
            selectedSwapCurrency = selectedPartner,
            activeCurrencySwaps = emptyList(),
            autoSwapCooldownRolls = 0,
            activeSwapReservesUsd = 0.0,
            totalSwapActivatedUsd = 0.0,
            totalSwapPaidOffUsd = 0.0,
            swapChartPoints = listOf(SwapChartPoint(0, 0.0, 0.0, 0.0)),
            topSwapCountries = emptyList(),
            lastBilateralDiePct = null,
            previewSwapPowerFactor = null,
            lastSwapPowerFactor = null,
            negativeReservesDieStreak = 0,
            lastAutoSwapTriggerTag = null,
            lastSwapCountryLabel = null,
            lastCurrencySwapNote = null,
            isCurrencyPickerOpen = false,
            currentReserves = config.initialReserves,
            currentExchangeRate = config.initialExchangeRate,
            currentParallelExchangeRate = config.initialExchangeRate,
            currentExchangeGapPct = 0.0,
            currentLiquidityFactor = 1.0,
            currentLiquidityCapUsd = 5.0,
            currentInterestRatePct = initialRate,
            currentEmbiBps = initialEmbi,
            lastEmbiDelta = 0,
            lastAdhesionPct = null,
            lastRolloverRefinancedUsd = 0.0,
            lastRolloverCashPaidUsd = 0.0,
            previewCrawlingPegDieValue = null,
            lastCrawlingPegDieValue = null,
            lastCrawlingPegRegime = null,
            isCriticalReserves = config.initialReserves < config.criticalReservesThreshold,
            swapsRemaining = 3,
            activeDebts = emptyList(),
            totalDebt = 0.0,
            totalDebtIssued = 0.0,
            totalDebtPaid = 0.0,
            autoDebtCooldownRolls = 0,
            debtToReservesRatioPct = 0.0,
            isAutoDebtAtRatioCap = false,
            currentBillQuote = billQ,
            currentBondQuote = bondQ,
            debtChartPoints = listOf(DebtChartPoint(0, 0.0, 0.0, 0.0)),
            lastDebtEventNote = null,
            chartMode = chartMode,
            chartPoints = listOf(
                ChartPoint(
                    step = 0,
                    reserves = config.initialReserves,
                    exchangeRate = config.initialExchangeRate,
                    parallelExchangeRate = config.initialExchangeRate
                )
            ),
            analyticsChartPoints = listOf(
                AnalyticsMath.createInitialPoint(config, DiceModulesMemoryState())
            ),
            stats = SessionStats(
                totalRolls = 0,
                minReserves = config.initialReserves,
                maxReserves = config.initialReserves,
                minExchange = config.initialExchangeRate,
                maxExchange = config.initialExchangeRate,
                netReservesPct = 0.0,
                netExchangePct = 0.0,
                avgReserves = config.initialReserves,
                avgExchange = config.initialExchangeRate
            ),
            diceModulesMemory = DiceModulesMemoryState(),
            monteCarlo = MonteCarloUiState(),
            ministerSession = initialSession
        )
    }

    private fun appendAnalyticsPoint(
        previousList: List<AnalyticsChartPoint>,
        step: Int,
        fxOpen: Double,
        fxIntraday: Double,
        fxClose: Double,
        parallelFx: Double,
        gapPct: Double,
        liquidTotalUsd: Double,
        swapsUsd: Double,
        transitoryUsd: Double,
        goldSdrUsd: Double,
        totalDebtUsd: Double,
        interestRatePct: Double,
        initialExchangeRate: Double,
        remExpectedFxDie: Double,
        actualFxDie: Double,
        passThroughPct: Int?,
        rofexAnchorFx: Double?,
        carryUnwindTriggered: Boolean,
        carryAccumulatedGain: Double,
        eventBadge: String?
    ): List<AnalyticsChartPoint> {
        val prev = previousList.lastOrNull() ?: AnalyticsChartPoint(
            step = 0,
            fxOpen = fxOpen,
            fxHigh = fxOpen,
            fxLow = fxOpen,
            fxClose = fxOpen,
            parallelFx = fxOpen,
            gapPct = 0.0,
            liquidTotalUsd = liquidTotalUsd,
            ownNetLiquidUsd = liquidTotalUsd,
            swapsUsd = 0.0,
            transitoryUsd = 0.0,
            goldSdrUsd = goldSdrUsd,
            totalDebtUsd = 0.0,
            interestRatePct = interestRatePct,
            carryIndex = 100.0,
            inflationIndex = 100.0,
            realExchangeIndex = 100.0,
            remExpectedFxDie = 0.0,
            actualFxDie = 0.0
        )
        val (nextCarry, nextInflation, nextRealFx) = AnalyticsMath.nextMacroIndices(
            previous = prev,
            newExchangeRate = fxClose,
            initialExchangeRate = initialExchangeRate,
            interestRatePct = interestRatePct,
            actualFxDelta = fxClose - fxOpen,
            gapPct = gapPct,
            passThroughPct = passThroughPct,
            carryUnwindTriggered = carryUnwindTriggered,
            carryAccumulatedGain = carryAccumulatedGain
        )
        val ownNet = (liquidTotalUsd - swapsUsd - transitoryUsd).coerceAtLeast(0.0)
        val high = max(fxOpen, max(fxIntraday, fxClose))
        val low = min(fxOpen, min(fxIntraday, fxClose)).coerceAtLeast(0.01)
        val point = AnalyticsChartPoint(
            step = step,
            fxOpen = roundToTwoDecimals(fxOpen),
            fxHigh = roundToTwoDecimals(high),
            fxLow = roundToTwoDecimals(low),
            fxClose = roundToTwoDecimals(fxClose),
            parallelFx = roundToTwoDecimals(parallelFx),
            gapPct = roundToTwoDecimals(gapPct),
            rofexAnchorFx = rofexAnchorFx,
            liquidTotalUsd = roundToTwoDecimals(liquidTotalUsd),
            ownNetLiquidUsd = roundToTwoDecimals(ownNet),
            swapsUsd = roundToTwoDecimals(swapsUsd),
            transitoryUsd = roundToTwoDecimals(transitoryUsd),
            goldSdrUsd = roundToTwoDecimals(goldSdrUsd),
            totalDebtUsd = roundToTwoDecimals(totalDebtUsd),
            interestRatePct = interestRatePct,
            carryIndex = nextCarry,
            inflationIndex = nextInflation,
            realExchangeIndex = nextRealFx,
            remExpectedFxDie = remExpectedFxDie,
            actualFxDie = actualFxDie,
            eventBadge = eventBadge
        )
        return (previousList + point).takeLast(120)
    }

    override fun onCleared() {
        super.onCleared()
        autoRollJob?.cancel()
        singleRollJob?.cancel()
        monteCarloJob?.cancel()
    }

    class Factory(private val repository: PreferencesRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SimulatorViewModel(repository) as T
        }
    }
}
