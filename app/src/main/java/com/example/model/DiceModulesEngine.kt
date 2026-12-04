package com.example.model

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

data class PreRollDiceAdjustment(
    val effectiveResMin: Double,
    val effectiveResMax: Double,
    val effectiveFxMin: Double,
    val effectiveFxMax: Double,
    val resBias: Double,
    val fxBias: Double,
    val fxVolatilityScale: Double,
    val preReservesDelta: Double,
    val energyShockUsd: Double,
    val marketDepthFactor: Double,
    val globalDxyDie: Double?,
    val remExpectedFxDie: Double,
    val isPreEventWindow: Boolean,
    val overshootingAdj: Double,
    val badges: List<String>
)

data class PostDiceAdjustmentResult(
    val adjustedResDie: Double,
    val adjustedFxDie: Double,
    val extraReservesDelta: Double,
    val extraFxDelta: Double,
    val cclGapDeltaPct: Double,
    val updatedMemory: DiceModulesMemoryState,
    val triggeredBadges: List<String>,
    val eventNote: String?
)

object DiceModulesEngine {

    fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    fun rollDecimal(minVal: Double, maxVal: Double, random: Random = Random): Double {
        val low = (min(minVal, maxVal) * 100.0).roundToInt()
        val high = (max(minVal, maxVal) * 100.0).roundToInt()
        if (low >= high) return low / 100.0
        return random.nextInt(low, high + 1) / 100.0
    }

    fun preparePreRollContext(
        config: DiceConfig,
        modules: DiceModulesConfig,
        memory: DiceModulesMemoryState,
        currentReserves: Double,
        currentExchangeRate: Double,
        random: Random = Random
    ): PreRollDiceAdjustment {
        val badges = mutableListOf<String>()
        var resMin = config.reservesMin
        var resMax = config.reservesMax
        var fxMin = config.exchangeMin
        var fxMax = config.exchangeMax
        var resBias = 0.0
        var fxBias = 0.0
        var preReservesDelta = 0.0

        // 10. Mulligan reputational ceiling penalty
        if (modules.sovereignMulliganEnabled && memory.mulliganPenaltyRounds > 0 && resMax > 0.0) {
            resMax = round2(max(resMin + 0.5, resMax * 0.65))
            badges += "MULLIGAN -35% techo"
        }

        // 1. Harvest Seasonality (4 phases)
        if (modules.harvestSeasonalityEnabled) {
            resBias += memory.harvestPhase.dieBias
            badges += "COSECHA ${memory.harvestPhase.shortTag}"
        }

        // 6. Energy / Climate external die
        var energyShockUsd = 0.0
        if (modules.energyClimateEnabled) {
            val commodityDie = rollDecimal(-1.0, 1.0, random)
            energyShockUsd = when {
                commodityDie < -0.15 -> round2(-1.5 + (commodityDie * 2.0))
                commodityDie > 0.15 -> round2(1.0 + (commodityDie * 2.0))
                else -> 0.0
            }
            preReservesDelta += energyShockUsd
            if (abs(energyShockUsd) >= 0.05) {
                val sign = if (energyShockUsd > 0) "+" else ""
                badges += "ENERGÍA $sign${round2(energyShockUsd)}"
            }
        }

        // 11. Overshooting mean-reversion die
        var overshootingAdj = 0.0
        if (modules.overshootingReversionEnabled && memory.overshootingReversionRounds > 0) {
            overshootingAdj = rollDecimal(-4.0, -1.5, random)
            fxBias += overshootingAdj
            badges += "REVERSIÓN ${round2(overshootingAdj)}"
        }

        // 12. REM Consensus Anchor & Surprise Volatility
        val remAnchor = if (modules.remExpectationsEnabled) {
            memory.remExpectedFxDie
        } else {
            0.0
        }
        val fxVolScale = if (modules.remExpectationsEnabled) {
            memory.remVolatilityMultiplier.coerceIn(0.75, 1.50)
        } else {
            1.0
        }

        // 15. Pass-through accumulated real exchange rate floor bias
        if (modules.passThroughEnabled && memory.passThroughFxBias > 0.01) {
            fxBias += memory.passThroughFxBias
        }

        // 16. Market Depth / Slippage Die
        val marketDepth = if (modules.marketDepthEnabled) {
            rollDecimal(0.50, 1.50, random)
        } else {
            1.0
        }
        if (modules.marketDepthEnabled) {
            when {
                marketDepth < 0.75 -> badges += "RUEDA SECA ×1.45"
                marketDepth > 1.25 -> badges += "PROFUNDA ×0.70"
            }
        }

        // 18. Pre-Event Dollarization Cycle (rounds 7 & 8 of 8-roll cycle)
        val isPreEventWindow = modules.preEventCycleEnabled && memory.preEventCycleStep >= 7
        if (isPreEventWindow) {
            fxMin = round2(fxMin * 0.5)
            fxBias += 1.75
            badges += "PRE-EVENTO"
        }

        // 19. Global DXY / Trade Partners Basket Die
        val dxyDie = if (modules.globalDxyEnabled) {
            rollDecimal(-2.0, 2.5, random)
        } else {
            null
        }
        if (dxyDie != null && abs(dxyDie) >= 0.5) {
            fxBias += round2(dxyDie * 0.6)
            val sign = if (dxyDie > 0) "+" else ""
            badges += "DXY $sign$dxyDie"
        }

        // 20. Float Spring Asymmetry in extremes (±22% from initial FX)
        if (modules.floatSpringEnabled) {
            val deviationRatio = (currentExchangeRate - config.initialExchangeRate) / config.initialExchangeRate.coerceAtLeast(1.0)
            if (deviationRatio >= 0.22) {
                fxMax = round2(max(fxMin + 0.5, fxMax * 0.45))
                fxBias -= 1.80
                badges += "RESORTE ↓"
            } else if (deviationRatio <= -0.22) {
                fxMin = round2(min(fxMax - 0.5, fxMin * 0.45))
                fxBias += 1.80
                badges += "RESORTE ↑"
            }
        }

        return PreRollDiceAdjustment(
            effectiveResMin = min(resMin, resMax),
            effectiveResMax = max(resMin, resMax),
            effectiveFxMin = min(fxMin, fxMax),
            effectiveFxMax = max(fxMin, fxMax),
            resBias = round2(resBias),
            fxBias = round2(fxBias),
            fxVolatilityScale = fxVolScale,
            preReservesDelta = round2(preReservesDelta),
            energyShockUsd = energyShockUsd,
            marketDepthFactor = marketDepth,
            globalDxyDie = dxyDie,
            remExpectedFxDie = remAnchor,
            isPreEventWindow = isPreEventWindow,
            overshootingAdj = overshootingAdj,
            badges = badges
        )
    }

    fun applyDiceModules(
        config: DiceConfig,
        modules: DiceModulesConfig,
        memory: DiceModulesMemoryState,
        preRoll: PreRollDiceAdjustment,
        rawResDie: Double,
        rawFxDie: Double,
        currentReserves: Double,
        currentExchangeRate: Double,
        activeInterestRatePct: Double,
        debtToReservesRatio: Double,
        negReservesStreakBeforeRoll: Int,
        random: Random = Random
    ): PostDiceAdjustmentResult {
        val badges = preRoll.badges.toMutableList()
        val notes = mutableListOf<String>()

        var workingResDie = rawResDie
        var workingFxDie = rawFxDie
        var extraReservesDelta = preRoll.preReservesDelta
        var extraFxDelta = 0.0

        // 2. Snowball Run multiplier on negative D1 during stress or streaks
        var snowballMult = 1.0
        if (modules.snowballRunEnabled && workingResDie < -0.05) {
            val isCritical = currentReserves < config.criticalReservesThreshold
            snowballMult = when {
                negReservesStreakBeforeRoll >= 3 -> 2.10
                negReservesStreakBeforeRoll == 2 -> 1.60
                negReservesStreakBeforeRoll == 1 || isCritical -> 1.25
                else -> 1.0
            }
            if (snowballMult > 1.01) {
                workingResDie = round2(workingResDie * snowballMult)
                badges += "SNOWBALL ×$snowballMult"
            }
        }

        // 4. Dollar Reserve Requirement Confidence Die [10%..40%]
        var reserveReqPct: Int? = memory.lastReserveReqPct
        if (modules.dollarReserveReqEnabled) {
            val rolledReq = random.nextInt(10, 41)
            reserveReqPct = rolledReq
            if (workingResDie < -0.05) {
                if (rolledReq < 20) {
                    workingResDie = round2(workingResDie * 1.25)
                    badges += "ENCAJE $rolledReq% (Fuga)"
                } else if (rolledReq >= 30) {
                    workingResDie = round2(workingResDie * 0.80)
                    badges += "ENCAJE $rolledReq% (Colchón)"
                }
            }
        }

        // 16. Market Depth / Slippage multiplier on D2
        if (modules.marketDepthEnabled) {
            val depthMult = when {
                preRoll.marketDepthFactor < 0.75 -> 1.45
                preRoll.marketDepthFactor > 1.25 -> 0.70
                else -> 1.0
            }
            workingFxDie = round2(workingFxDie * depthMult)
        }

        // 12. REM Volatility Scaling
        if (modules.remExpectationsEnabled) {
            workingFxDie = round2(workingFxDie * preRoll.fxVolatilityScale)
        }

        // 3. Gold & SDR valuation die
        var nextGoldHoldings = memory.goldSdrHoldingsUsd
        var goldRevalPct: Double? = memory.lastGoldRevalPct
        if (modules.goldSdrEnabled && nextGoldHoldings > 0.05) {
            val reval = rollDecimal(-2.5, 3.5, random)
            goldRevalPct = reval
            nextGoldHoldings = round2((nextGoldHoldings * (1.0 + reval / 100.0)).coerceAtLeast(0.0))
            if (abs(reval) >= 1.5) {
                val sign = if (reval > 0) "+" else ""
                badges += "ORO $sign$reval%"
            }
        }

        // 5. Conditional Repatriation / Blanqueo Die
        val isStableRound = abs(workingResDie) <= 3.5 && abs(workingFxDie) <= 3.5
        var nextStableStreak = if (isStableRound) memory.stableRollsStreak + 1 else 0
        var repatriationUsd = 0.0
        if (modules.conditionalRepatriationEnabled && nextStableStreak >= 3) {
            repatriationUsd = rollDecimal(4.0, 14.0, random)
            extraReservesDelta += repatriationUsd
            nextStableStreak = 0
            badges += "BLANQUEO +$repatriationUsd"
            notes += "Blanqueo desbloqueado: +$repatriationUsd USD M"
        }

        // 8. Net vs Gross Reserves Quality Die
        var nextTransitoryUsd = memory.transitoryReservesUsd
        var genuinePct: Int? = memory.lastGenuineQualityPct
        if (modules.netVsGrossQualityEnabled) {
            // Unwind 15% of previous transitory reserves each roll
            if (nextTransitoryUsd > 0.1) {
                val unwind = round2(nextTransitoryUsd * 0.15)
                extraReservesDelta -= unwind
                nextTransitoryUsd = round2((nextTransitoryUsd - unwind).coerceAtLeast(0.0))
            }
            if (workingResDie > 0.5) {
                val rolledGenuine = random.nextInt(30, 96)
                genuinePct = rolledGenuine
                val rawPositiveUsd = when (config.impactMode) {
                    ImpactMode.DIRECT -> workingResDie
                    ImpactMode.PERCENTAGE -> currentReserves * (workingResDie / 100.0)
                }
                val transitorySlice = round2(rawPositiveUsd * ((100 - rolledGenuine) / 100.0))
                nextTransitoryUsd = round2(nextTransitoryUsd + transitorySlice)
                badges += "CALIDAD $rolledGenuine%"
            }
        }

        // 9. Weighted 12-face Black Swan Die
        var blackSwanUsd = 0.0
        if (modules.weightedBlackSwanEnabled) {
            val stressScore = (if (activeInterestRatePct < 0.0) 1 else 0) +
                (if (config.cepoLevel == CepoLevel.STRICT) 1 else 0) +
                (if (debtToReservesRatio > 0.9) 1 else 0)
            // Base 2-in-12 (~16.7%) chance; stress increases negative swan odds
            val face = random.nextInt(1, 13)
            val negThreshold = (1 + stressScore).coerceAtMost(4) // 1..negThreshold = negative swan
            when {
                face <= negThreshold -> {
                    blackSwanUsd = -18.0
                    extraReservesDelta += blackSwanUsd
                    badges += "CISNE -18.0"
                    notes += "Cisne Negro D12: choque extremo -18,00 USD M"
                }
                face == 12 -> {
                    blackSwanUsd = 18.0
                    extraReservesDelta += blackSwanUsd
                    badges += "CISNE +18.0"
                    notes += "Cisne Positivo D12: ingreso extraordinario +18,00 USD M"
                }
            }
        }

        // 7. Accumulation Target 5t & Audit Disbursement Die
        var nextTargetProgress = memory.targetProgressUsd
        var nextTargetRolls = memory.targetRollsRemaining
        var targetNote: String? = memory.lastTargetAuditNote
        if (modules.targetAuditEnabled) {
            val resStepDelta = when (config.impactMode) {
                ImpactMode.DIRECT -> workingResDie
                ImpactMode.PERCENTAGE -> currentReserves * (workingResDie / 100.0)
            } + extraReservesDelta
            nextTargetProgress = round2(nextTargetProgress + resStepDelta)
            nextTargetRolls -= 1
            if (nextTargetRolls <= 0) {
                val metGoal = nextTargetProgress >= memory.targetGoalUsd
                val auditPassProb = if (metGoal) 80 else 25
                val auditRoll = random.nextInt(1, 101)
                if (auditRoll <= auditPassProb) {
                    val tranche = if (metGoal) rollDecimal(8.0, 16.0, random) else rollDecimal(2.0, 5.0, random)
                    extraReservesDelta += tranche
                    badges += "META OK +$tranche"
                    targetNote = "Auditoría aprobada: desembolso +$tranche USD M"
                } else {
                    badges += "META FALLO"
                    targetNote = "Meta incumplida (${round2(nextTargetProgress)}/${memory.targetGoalUsd}): sin desembolso"
                }
                notes += targetNote
                nextTargetProgress = 0.0
                nextTargetRolls = 5
            }
        }

        // 13. Carry Trade ("Stairs and Elevator")
        var nextCarryGain = memory.carryAccumulatedGain
        var carryEventTag: String? = memory.lastCarryEventTag
        if (modules.carryTradeEnabled) {
            if (activeInterestRatePct >= 10.0) {
                val riskFace = random.nextInt(1, 9) // 1 in 8 unwinds!
                if (riskFace == 8 && nextCarryGain > 0.25) {
                    val unwindJump = round2(nextCarryGain * 1.45)
                    extraFxDelta += unwindJump
                    badges += "DESARME CARRY +$unwindJump"
                    carryEventTag = "Desarme +$unwindJump"
                    notes += "Desarme súbito de Carry Trade: salto FX +$unwindJump"
                    nextCarryGain = 0.0
                } else {
                    val stepAppreciation = rollDecimal(0.25, 0.85, random)
                    extraFxDelta -= stepAppreciation
                    nextCarryGain = round2((nextCarryGain + stepAppreciation).coerceAtMost(6.0))
                    badges += "CARRY -$stepAppreciation"
                    carryEventTag = "Acum. ${nextCarryGain}"
                }
            } else if (nextCarryGain > 0.25) {
                // Low rate triggers orderly unwind
                val unwindJump = round2(nextCarryGain * 0.85)
                extraFxDelta += unwindJump
                badges += "SALIDA CARRY +$unwindJump"
                carryEventTag = "Salida +$unwindJump"
                nextCarryGain = 0.0
            }
        }

        // 11. Arm Overshooting Mean-Reversion if D2 spikes strongly
        var nextOvershootRounds = if (memory.overshootingReversionRounds > 0) memory.overshootingReversionRounds - 1 else 0
        if (modules.overshootingReversionEnabled && workingFxDie >= max(4.0, config.exchangeMax * 0.65)) {
            nextOvershootRounds = 2
            badges += "PICO → REVERSIÓN 2t"
        }

        // 12. Evaluate REM Surprise for next roll & generate next anchor
        var nextRemVol = 1.0
        var nextRemTag = memory.lastRemSurpriseTag
        if (modules.remExpectationsEnabled) {
            val surprise = workingFxDie - preRoll.remExpectedFxDie
            when {
                surprise > 1.5 -> {
                    nextRemVol = 1.35
                    nextRemTag = "Sorpresa +${round2(surprise)}"
                    badges += "REM SORPRESA"
                }
                surprise < -1.0 -> {
                    nextRemVol = 0.80
                    nextRemTag = "Calma ${round2(surprise)}"
                    badges += "REM CALMA"
                }
                else -> {
                    nextRemVol = 1.0
                    nextRemTag = "En línea"
                }
            }
        }
        val nextRemAnchor = if (modules.remExpectationsEnabled) {
            rollDecimal(config.exchangeMin * 0.5, config.exchangeMax * 0.6, random)
        } else {
            0.0
        }

        // 14. CCL & Bond Arbitrage Gap Die
        var cclGapDeltaPct = 0.0
        if (modules.cclArbitrageEnabled) {
            val stressBias = (debtToReservesRatio * 1.5).coerceAtMost(2.0)
            cclGapDeltaPct = round2(rollDecimal(-1.5, 3.5, random) + stressBias)
            if (abs(cclGapDeltaPct) >= 0.5) {
                val sign = if (cclGapDeltaPct > 0) "+" else ""
                badges += "CCL $sign$cclGapDeltaPct%"
            }
        }

        // 15. Pass-Through to Prices Die
        var nextPassThruPct = memory.lastPassThroughPct
        var nextPassThruBias = (memory.passThroughFxBias * 0.7).let { if (it < 0.05) 0.0 else round2(it) }
        if (modules.passThroughEnabled && workingFxDie > 0.5) {
            val ptPct = random.nextInt(15, 56)
            nextPassThruPct = ptPct
            val drag = round2((workingFxDie * (ptPct / 100.0) * 0.28).coerceAtMost(1.8))
            nextPassThruBias = round2((nextPassThruBias + drag).coerceAtMost(2.5))
            badges += "PASS-THRU $ptPct%"
        }

        // 17. Futures ROFEX 3-round countdown & settlement
        var nextFuturesAnchor = memory.activeFuturesAnchorFx
        var nextFuturesRounds = memory.activeFuturesRoundsLeft
        var futuresNote = memory.lastFuturesSettlementNote
        if (modules.futuresRofexEnabled && nextFuturesAnchor != null && nextFuturesRounds > 0) {
            nextFuturesRounds -= 1
            if (nextFuturesRounds <= 0) {
                val projectedFx = (currentExchangeRate + workingFxDie + extraFxDelta).coerceAtLeast(0.01)
                val diff = projectedFx - nextFuturesAnchor
                if (diff > 0.25) {
                    val cushion = round2(diff * 0.50)
                    extraFxDelta -= cushion
                    badges += "ROFEX -$cushion"
                    futuresNote = "Vence Futuro (${round2(nextFuturesAnchor)}): amortigua FX -$cushion"
                } else {
                    badges += "ROFEX CUBIERTO"
                    futuresNote = "Vence Futuro (${round2(nextFuturesAnchor)}): cobertura estable"
                }
                notes += futuresNote
                nextFuturesAnchor = null
                nextFuturesRounds = 0
            }
        }

        // 18. Pre-Event cycle advance (1..8)
        val nextPreEventStep = if (memory.preEventCycleStep >= 8) 1 else memory.preEventCycleStep + 1

        // 1. Harvest cycle advance
        val nextHarvestPhase = if (modules.harvestSeasonalityEnabled) memory.harvestPhase.next() else memory.harvestPhase

        // 10. Mulligan countdown & availability
        val nextMulliganPenalty = if (memory.mulliganPenaltyRounds > 0) memory.mulliganPenaltyRounds - 1 else 0
        val canUseMulliganNow = modules.sovereignMulliganEnabled && workingResDie < -0.05

        val updatedMemory = memory.copy(
            harvestPhase = nextHarvestPhase,
            lastSnowballMultiplier = snowballMult,
            goldSdrHoldingsUsd = nextGoldHoldings,
            lastGoldRevalPct = goldRevalPct,
            lastReserveReqPct = reserveReqPct,
            stableRollsStreak = nextStableStreak,
            lastRepatriationUsd = repatriationUsd,
            lastEnergyShockUsd = preRoll.energyShockUsd,
            targetRollsRemaining = nextTargetRolls,
            targetProgressUsd = nextTargetProgress,
            lastTargetAuditNote = targetNote,
            transitoryReservesUsd = nextTransitoryUsd,
            lastGenuineQualityPct = genuinePct,
            lastBlackSwanUsd = blackSwanUsd,
            canUseMulligan = canUseMulliganNow,
            mulliganPenaltyRounds = nextMulliganPenalty,
            lastPreMulliganResDie = if (canUseMulliganNow) workingResDie else null,
            lastPreMulliganReserves = if (canUseMulliganNow) currentReserves else null,
            overshootingReversionRounds = nextOvershootRounds,
            lastOvershootingAdj = preRoll.overshootingAdj,
            remExpectedFxDie = nextRemAnchor,
            remVolatilityMultiplier = nextRemVol,
            lastRemSurpriseTag = nextRemTag,
            carryAccumulatedGain = nextCarryGain,
            lastCarryEventTag = carryEventTag,
            lastCclGapDeltaPct = cclGapDeltaPct,
            lastPassThroughPct = nextPassThruPct,
            passThroughFxBias = nextPassThruBias,
            lastMarketDepthFactor = preRoll.marketDepthFactor,
            activeFuturesAnchorFx = nextFuturesAnchor,
            activeFuturesRoundsLeft = nextFuturesRounds,
            lastFuturesSettlementNote = futuresNote,
            preEventCycleStep = nextPreEventStep,
            isPreEventActive = nextPreEventStep >= 7,
            lastGlobalDxyDie = preRoll.globalDxyDie,
            lastFloatSpringAdj = 0.0,
            lastTriggeredBadges = badges.distinct()
        )

        return PostDiceAdjustmentResult(
            adjustedResDie = workingResDie,
            adjustedFxDie = workingFxDie,
            extraReservesDelta = round2(extraReservesDelta),
            extraFxDelta = round2(extraFxDelta),
            cclGapDeltaPct = cclGapDeltaPct,
            updatedMemory = updatedMemory,
            triggeredBadges = badges.distinct(),
            eventNote = notes.joinToString(" · ").ifEmpty { null }
        )
    }
}
