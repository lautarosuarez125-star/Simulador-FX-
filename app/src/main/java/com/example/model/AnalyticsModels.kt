package com.example.model

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class AnalyticsTab(val shortLabel: String, val fullLabel: String) {
    FX_CANDLES("Velas FX", "Velas FX, Brecha y Volatilidad"),
    RESERVES_COMPOSITION("Netas/Brutas", "Composición de Reservas Netas vs. Brutas"),
    CARRY_INFLATION("Carry/TCR", "Carry Trade, REM e Inflación Pass-Through"),
    MONTE_CARLO("Monte C.", "Proyección Monte Carlo P10 / P50 / P90")
}

enum class AnalyticsWindow(val label: String, val maxPoints: Int) {
    LAST_15("15t", 15),
    LAST_30("30t", 30),
    ALL("Todo", Int.MAX_VALUE)
}

enum class CandleGrouping(val label: String, val size: Int) {
    ONE("1t", 1),
    THREE("3t", 3),
    FIVE("5t", 5)
}

data class AnalyticsChartPoint(
    val step: Int,
    // 1. FX OHLC & Volatility
    val fxOpen: Double,
    val fxHigh: Double,
    val fxLow: Double,
    val fxClose: Double,
    val parallelFx: Double,
    val gapPct: Double,
    val rofexAnchorFx: Double? = null,
    // 2. Reserves Net vs Gross Breakdown
    val liquidTotalUsd: Double,
    val ownNetLiquidUsd: Double,
    val swapsUsd: Double,
    val transitoryUsd: Double,
    val goldSdrUsd: Double,
    val totalDebtUsd: Double,
    // 3. Carry Trade, REM & Pass-Through Inflation
    val interestRatePct: Double,
    val carryIndex: Double,
    val inflationIndex: Double,
    val realExchangeIndex: Double,
    val remExpectedFxDie: Double,
    val actualFxDie: Double,
    val eventBadge: String? = null
) {
    val grossReservesUsd: Double
        get() = AnalyticsMath.round2(liquidTotalUsd + goldSdrUsd)
}

data class OhlcCandle(
    val startStep: Int,
    val endStep: Int,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val parallelFx: Double,
    val gapPct: Double,
    val rofexAnchorFx: Double?,
    val rollingMean: Double,
    val bandUpper: Double,
    val bandLower: Double,
    val eventBadge: String?
)

data class SlicedAnalyticsSeries(
    val points: List<AnalyticsChartPoint>,
    val startIndex: Int,
    val totalCount: Int,
    val canPanBack: Boolean,
    val canPanForward: Boolean
)

object AnalyticsMath {

    fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    fun createInitialPoint(config: DiceConfig, memory: DiceModulesMemoryState): AnalyticsChartPoint {
        val fx = config.initialExchangeRate.coerceAtLeast(0.01)
        val res = config.initialReserves.coerceAtLeast(0.0)
        val gold = if (config.diceModules.goldSdrEnabled) memory.goldSdrHoldingsUsd else 0.0
        return AnalyticsChartPoint(
            step = 0,
            fxOpen = fx,
            fxHigh = fx,
            fxLow = fx,
            fxClose = fx,
            parallelFx = fx,
            gapPct = 0.0,
            rofexAnchorFx = memory.activeFuturesAnchorFx,
            liquidTotalUsd = round2(res),
            ownNetLiquidUsd = round2(res),
            swapsUsd = 0.0,
            transitoryUsd = 0.0,
            goldSdrUsd = round2(gold),
            totalDebtUsd = 0.0,
            interestRatePct = MonetaryPolicyMath.clampInterestRate(config.interestRatePct),
            carryIndex = 100.0,
            inflationIndex = 100.0,
            realExchangeIndex = 100.0,
            remExpectedFxDie = 0.0,
            actualFxDie = 0.0,
            eventBadge = null
        )
    }

    /**
     * Computes updated Carry Trade Index (USD return base 100),
     * Inflation Pass-Through Index (base 100), and Real Exchange Rate Index (TCR base 100).
     */
    fun nextMacroIndices(
        previous: AnalyticsChartPoint,
        newExchangeRate: Double,
        initialExchangeRate: Double,
        interestRatePct: Double,
        actualFxDelta: Double,
        gapPct: Double,
        passThroughPct: Int?,
        carryUnwindTriggered: Boolean,
        carryAccumulatedGain: Double
    ): Triple<Double, Double, Double> {
        val prevFx = previous.fxClose.coerceAtLeast(0.01)
        val fxPctMove = (newExchangeRate - prevFx) / prevFx

        // Effective per-round peso yield (~annualized rate scaled to simulation rounds)
        val roundYield = (interestRatePct / 100.0) * 0.08
        val carryReturnInUsd = if (carryUnwindTriggered) {
            roundYield - abs(fxPctMove) * 1.15 - (carryAccumulatedGain / prevFx).coerceAtMost(0.12)
        } else {
            roundYield - fxPctMove
        }
        val nextCarry = round2((previous.carryIndex * (1.0 + carryReturnInUsd)).coerceIn(20.0, 400.0))

        // Inflation pass-through reacts to official FX depreciation, gap pressure, and active pass-through die
        val ptShare = (passThroughPct ?: 28).coerceIn(10, 65) / 100.0
        val depreciationPush = if (fxPctMove > 0.0) fxPctMove * ptShare else fxPctMove * 0.08
        val gapDrift = (gapPct.coerceAtLeast(0.0) / 100.0) * 0.045
        val baseInertia = 0.004
        val inflationStep = (baseInertia + depreciationPush + gapDrift).coerceIn(-0.02, 0.25)
        val nextInflation = round2((previous.inflationIndex * (1.0 + inflationStep)).coerceIn(50.0, 600.0))

        val nominalFxIndex = (newExchangeRate / initialExchangeRate.coerceAtLeast(0.01)) * 100.0
        val nextRealFx = round2(((nominalFxIndex / nextInflation.coerceAtLeast(1.0)) * 100.0).coerceIn(20.0, 350.0))

        return Triple(nextCarry, nextInflation, nextRealFx)
    }

    fun sliceWindow(
        points: List<AnalyticsChartPoint>,
        window: AnalyticsWindow,
        zoomLevel: Float,
        panOffsetFraction: Float
    ): SlicedAnalyticsSeries {
        if (points.isEmpty()) {
            return SlicedAnalyticsSeries(
                points = emptyList(),
                startIndex = 0,
                totalCount = 0,
                canPanBack = false,
                canPanForward = false
            )
        }
        val baseWindowSize = min(points.size, window.maxPoints).coerceAtLeast(1)
        val clampedZoom = zoomLevel.coerceIn(1f, 4f)
        val visibleCount = (baseWindowSize / clampedZoom).roundToInt()
            .coerceIn(min(points.size, 4), points.size)

        val maxStart = (points.size - visibleCount).coerceAtLeast(0)
        // panOffsetFraction: 0f = pinned to newest right edge, 1f = oldest left edge
        val clampedPan = panOffsetFraction.coerceIn(0f, 1f)
        val startIdx = (maxStart * (1f - clampedPan)).roundToInt().coerceIn(0, maxStart)
        val endIdx = (startIdx + visibleCount).coerceAtMost(points.size)

        return SlicedAnalyticsSeries(
            points = points.subList(startIdx, endIdx),
            startIndex = startIdx,
            totalCount = points.size,
            canPanBack = startIdx > 0,
            canPanForward = endIdx < points.size
        )
    }

    fun buildOhlcCandles(
        points: List<AnalyticsChartPoint>,
        grouping: CandleGrouping
    ): List<OhlcCandle> {
        if (points.isEmpty()) return emptyList()
        val groupSize = grouping.size.coerceAtLeast(1)
        val chunks = if (groupSize == 1) {
            points.map { listOf(it) }
        } else {
            points.chunked(groupSize)
        }

        val rawCandles = chunks.map { chunk ->
            val first = chunk.first()
            val last = chunk.last()
            val high = chunk.maxOf { max(it.fxHigh, max(it.fxOpen, it.fxClose)) }
            val low = chunk.minOf { min(it.fxLow, min(it.fxOpen, it.fxClose)) }
            val badge = chunk.firstNotNullOfOrNull { it.eventBadge }
            OhlcCandle(
                startStep = first.step,
                endStep = last.step,
                open = first.fxOpen,
                high = high,
                low = low,
                close = last.fxClose,
                parallelFx = last.parallelFx,
                gapPct = last.gapPct,
                rofexAnchorFx = last.rofexAnchorFx,
                rollingMean = last.fxClose,
                bandUpper = last.fxClose,
                bandLower = last.fxClose,
                eventBadge = badge
            )
        }

        val lookback = 12
        return rawCandles.mapIndexed { idx, candle ->
            val from = (idx - lookback + 1).coerceAtLeast(0)
            val closes = rawCandles.subList(from, idx + 1).map { it.close }
            val mean = closes.average()
            val stdDev = if (closes.size >= 2) {
                val variance = closes.sumOf { (it - mean) * (it - mean) } / closes.size.toDouble()
                sqrt(variance)
            } else {
                candle.close * 0.02
            }
            val effectiveSigma = max(stdDev, candle.close * 0.008)
            candle.copy(
                rollingMean = round2(mean),
                bandUpper = round2(mean + effectiveSigma * 2.0),
                bandLower = round2((mean - effectiveSigma * 2.0).coerceAtLeast(0.01))
            )
        }
    }
}
