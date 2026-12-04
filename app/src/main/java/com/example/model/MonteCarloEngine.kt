package com.example.model

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object MonteCarloEngine {

    fun runProjection(
        snapshot: SimulatorUiState,
        horizonRounds: Int,
        simCount: Int,
        random: Random = Random.Default
    ): MonteCarloResult {
        val safeHorizon = horizonRounds.coerceIn(4, 40)
        val safeCount = simCount.coerceIn(20, 600)
        val activeMinister = snapshot.config.activeMinister
        val cfg = if (activeMinister != MinisterProfile.NONE) {
            MinisterPolicyEngine.enforceLockedConfig(
                config = snapshot.config,
                profile = activeMinister,
                anchorExchangeRate = snapshot.currentExchangeRate
            )
        } else {
            snapshot.config
        }
        val modulesActive = cfg.diceModules.activeCount() > 0
        val selectedPartner = snapshot.selectedSwapCurrency

        val resMatrix = Array(safeHorizon + 1) { DoubleArray(safeCount) }
        val fxMatrix = Array(safeHorizon + 1) { DoubleArray(safeCount) }
        val finalEmbi = IntArray(safeCount)

        var criticalHitPaths = 0
        var zeroHitPaths = 0
        var ceilingBreachPaths = 0

        val samplePaths = mutableListOf<MonteCarloSamplePath>()
        val sampleStride = max(1, safeCount / 4)

        for (simIdx in 0 until safeCount) {
            var curRes = snapshot.currentReserves.coerceAtLeast(0.0)
            var curFx = snapshot.currentExchangeRate.coerceAtLeast(0.01)
            var curGapPct = snapshot.currentExchangeGapPct
            var curRatePct = snapshot.currentInterestRatePct
            var curEmbi = snapshot.currentEmbiBps
            var curDebts = snapshot.activeDebts
            var curSwaps = snapshot.activeCurrencySwaps
            var autoDebtCooldown = snapshot.autoDebtCooldownRolls
            var autoSwapCooldown = snapshot.autoSwapCooldownRolls
            var negResStreak = snapshot.negativeReservesDieStreak
            var memory = snapshot.diceModulesMemory
            var simDebtId = 10_000
            var simSwapId = 10_000

            var hitCritical = curRes < cfg.criticalReservesThreshold
            var hitZero = curRes <= 0.01
            var hitCeiling = cfg.exchangeBandEnabled && curFx > cfg.exchangeBandCeiling + 0.01

            val trackSample = (simIdx % sampleStride == 0) && samplePaths.size < 4
            val sampleRes = if (trackSample) mutableListOf(round2(curRes)) else null
            val sampleFx = if (trackSample) mutableListOf(round2(curFx)) else null

            resMatrix[0][simIdx] = round2(curRes)
            fxMatrix[0][simIdx] = round2(curFx)

            for (step in 1..safeHorizon) {
                val liquidityFactor = rollDecimal(cfg.liquidityMinFactor, cfg.liquidityMaxFactor, random)
                var remainingLiquidityUsd = round2(5.0 * liquidityFactor)

                val totalDebtStock = curDebts.sumOf { it.remainingDue }
                val (debtResBias, debtFxBias) = computeDebtBiases(totalDebtStock, cfg)

                val preRoll = if (modulesActive) {
                    DiceModulesEngine.preparePreRollContext(
                        config = cfg,
                        modules = cfg.diceModules,
                        memory = memory,
                        currentReserves = curRes,
                        currentExchangeRate = curFx,
                        random = random
                    )
                } else {
                    null
                }

                val rawResDie = if (preRoll != null) {
                    rollDecimal(preRoll.effectiveResMin, preRoll.effectiveResMax, random)
                } else {
                    rollDecimal(cfg.reservesMin, cfg.reservesMax, random)
                }
                val rawFxDie = if (preRoll != null) {
                    rollDecimal(preRoll.effectiveFxMin, preRoll.effectiveFxMax, random)
                } else {
                    rollDecimal(cfg.exchangeMin, cfg.exchangeMax, random)
                }

                val rawRatePct = when (cfg.interestRateMode) {
                    InterestRateMode.MANUAL -> MonetaryPolicyMath.clampInterestRate(cfg.interestRatePct)
                    InterestRateMode.DICE -> rollOneDecimal(cfg.rateDieMin, cfg.rateDieMax, random)
                    InterestRateMode.AUTO -> computeAutoInterestRate(
                        currentRate = curRatePct,
                        rawResDie = rawResDie,
                        rawFxDie = rawFxDie,
                        currentReserves = curRes,
                        currentExchange = curFx,
                        exchangeGapPct = curGapPct,
                        config = cfg
                    )
                }
                curRatePct = MinisterPolicyEngine.enforceInterestRateFloor(activeMinister, rawRatePct)

                val preBiasedResDie = round2(rawResDie + debtResBias + (preRoll?.resBias ?: 0.0))
                val preBiasedFxDie = round2(rawFxDie + debtFxBias + (preRoll?.fxBias ?: 0.0))

                val postModules = if (preRoll != null) {
                    DiceModulesEngine.applyDiceModules(
                        config = cfg,
                        modules = cfg.diceModules,
                        memory = memory,
                        preRoll = preRoll,
                        rawResDie = preBiasedResDie,
                        rawFxDie = preBiasedFxDie,
                        currentReserves = curRes,
                        currentExchangeRate = curFx,
                        activeInterestRatePct = curRatePct,
                        debtToReservesRatio = totalDebtStock / curRes.coerceAtLeast(1.0),
                        negReservesStreakBeforeRoll = negResStreak,
                        random = random
                    )
                } else {
                    null
                }

                val baseResDie = postModules?.adjustedResDie ?: preBiasedResDie
                val biasedFxDie = postModules?.adjustedFxDie ?: preBiasedFxDie
                val rateAdjustedFxDie = applyInterestRateToFxDie(biasedFxDie, curRatePct)
                val ministerMods = MinisterPolicyEngine.applyPostDiceModifiers(
                    profile = activeMinister,
                    resDie = baseResDie,
                    fxDie = rateAdjustedFxDie,
                    currentReserves = curRes,
                    criticalThreshold = cfg.criticalReservesThreshold,
                    debtToReservesRatio = totalDebtStock / curRes.coerceAtLeast(1.0),
                    maturedDebtPaidOnTimeWithoutNewIssue = false
                )
                val resDie = ministerMods.adjustedResDie
                val fxDie = ministerMods.adjustedFxDie
                if (postModules != null) {
                    memory = postModules.updatedMemory
                }

                // 1. Reserves Die + Cepo shield + module extras
                val unshieldedResDelta = when (cfg.impactMode) {
                    ImpactMode.DIRECT -> resDie
                    ImpactMode.PERCENTAGE -> curRes * (resDie / 100.0)
                }
                val cepoShieldUsd = if (unshieldedResDelta < 0.0 && cfg.cepoLevel != CepoLevel.OFF) {
                    round2(abs(unshieldedResDelta) * cfg.cepoLevel.reservesLossShield)
                } else {
                    0.0
                }
                val resAfterDie = (curRes + unshieldedResDelta + cepoShieldUsd + (postModules?.extraReservesDelta ?: 0.0))
                    .coerceAtLeast(0.0)

                // 2. Debt amortization & rollover
                val decDebts = curDebts.map { it.copy(remainingRolls = it.remainingRolls - 1) }
                val maturedDebts = decDebts.filter { it.remainingRolls <= 0 }
                val ongoingDebtsRaw = decDebts.filter { it.remainingRolls > 0 }
                val totalDueMaturity = round2(maturedDebts.sumOf { it.remainingDue })
                val totalInstallments = round2(
                    ongoingDebtsRaw.sumOf { min(it.remainingDue, it.installmentPerRoll).coerceAtLeast(0.0) }
                )

                var maturityCashDue = totalDueMaturity
                var spawnedRollover: DebtInstrument? = null
                if (maturedDebts.isNotEmpty() && cfg.autoRolloverEnabled && totalDueMaturity > 0.01) {
                    val lowPct = min(cfg.adhesionMinPct, cfg.adhesionMaxPct).coerceIn(0, 100)
                    val highPct = max(cfg.adhesionMinPct, cfg.adhesionMaxPct).coerceIn(lowPct, 100)
                    val rawAdh = if (lowPct >= highPct) lowPct else random.nextInt(lowPct, highPct + 1)
                    val embiPenalty = MonetaryPolicyMath.adhesionEmbiPenaltyPct(curEmbi)
                    val effAdh = (rawAdh + ministerMods.rolloverAdhesionBonusPct - embiPenalty).coerceIn(0, 100)
                    val refinanced = round2(totalDueMaturity * (effAdh / 100.0))
                    maturityCashDue = round2((totalDueMaturity - refinanced).coerceAtLeast(0.0))
                    if (refinanced > 0.05) {
                        val rolloverType = if (maturedDebts.any { it.type == DebtInstrumentType.BOND }) {
                            DebtInstrumentType.BOND
                        } else {
                            DebtInstrumentType.BILL
                        }
                        val rq = MonetaryPolicyMath.quoteDebt(
                            type = rolloverType,
                            activeDebtCount = ongoingDebtsRaw.size,
                            totalActiveDebt = ongoingDebtsRaw.sumOf { it.remainingDue },
                            currentReserves = resAfterDie.coerceAtLeast(10.0),
                            interestRatePct = curRatePct,
                            embiBps = curEmbi,
                            customPrincipal = refinanced,
                            customBaseDue = refinanced * 1.05,
                            isRollover = true,
                            progressiveReliefFactor = ministerMods.debtSurchargeReliefFactor
                        )
                        spawnedRollover = DebtInstrument(
                            id = simDebtId++,
                            type = rolloverType,
                            principal = rq.principal,
                            totalDue = rq.totalDue,
                            remainingDue = rq.totalDue,
                            installmentPerRoll = rq.installmentPerRoll,
                            remainingRolls = rq.termRolls,
                            totalRolls = rq.termRolls,
                            isRollover = true
                        )
                    }
                }
                val totalCashDue = round2(totalInstallments + maturityCashDue)
                val debtShortfall = totalCashDue > 0.0 && (resAfterDie - totalCashDue) < -0.001
                val debtPaidNow = round2(min(resAfterDie, totalCashDue).coerceAtLeast(0.0))
                val paidRatio = if (totalCashDue > 0.001) (debtPaidNow / totalCashDue).coerceIn(0.0, 1.0) else 1.0
                val actualMaturityPaid = round2((debtPaidNow - totalInstallments * paidRatio).coerceAtLeast(0.0))

                val updatedOngoingDebts = ongoingDebtsRaw.map { d ->
                    val sched = min(d.remainingDue, d.installmentPerRoll).coerceAtLeast(0.0)
                    d.copy(remainingDue = round2((d.remainingDue - sched * paidRatio).coerceAtLeast(0.01)))
                }
                val remainingDebts = if (spawnedRollover != null) updatedOngoingDebts + spawnedRollover else updatedOngoingDebts
                var workingRes = (resAfterDie - debtPaidNow).coerceAtLeast(0.0)

                // 2b. Swaps countdown & unwind
                val decSwaps = curSwaps.map { it.copy(remainingRolls = it.remainingRolls - 1) }
                val maturedSwaps = decSwaps.filter { it.remainingRolls <= 0 }
                val ongoingSwaps = decSwaps.filter { it.remainingRolls > 0 }
                var swapUnwindShortfall = false
                if (maturedSwaps.isNotEmpty()) {
                    var unwindReq = 0.0
                    maturedSwaps.forEach { sw ->
                        val partner = AmericasCurrencyCatalog.findById(sw.currencyId)
                        val exitDiePct = rollOneDecimalRaw(partner.bilateralMinPct, partner.bilateralMaxPct, random)
                        val mult = if (exitDiePct >= 0.0) {
                            (1.0 + (sw.spreadPct / 100.0) - (exitDiePct * 0.004)).coerceAtLeast(0.75)
                        } else {
                            (1.0 + (sw.spreadPct / 100.0) + (abs(exitDiePct) * 0.005))
                        }
                        unwindReq += sw.principalUsd * mult
                    }
                    unwindReq = round2(unwindReq)
                    swapUnwindShortfall = unwindReq > 0.0 && (workingRes - unwindReq) < -0.001
                    val swapPaid = min(workingRes, unwindReq).coerceAtLeast(0.0)
                    workingRes = (workingRes - swapPaid).coerceAtLeast(0.0)
                }

                // 3. Coupling + D2 + Crawling Peg
                val resPctMove = (workingRes - curRes) / curRes.coerceAtLeast(1.0)
                val couplingDelta = -resPctMove * cfg.couplingStrength.factor * curFx
                val rawFxDieDelta = when (cfg.impactMode) {
                    ImpactMode.DIRECT -> fxDie
                    ImpactMode.PERCENTAGE -> curFx * (fxDie / 100.0)
                }
                val effPeg = if (cfg.crawlingPegMode == CrawlingPegMode.VARIABLE_DICE) {
                    rollVariableCrawlingPeg(fxDie, cfg.crawlingPegDieMin, cfg.crawlingPegDieMax, random)
                } else {
                    cfg.crawlingPegStep
                }
                val pegDelta = when (cfg.impactMode) {
                    ImpactMode.DIRECT -> effPeg
                    ImpactMode.PERCENTAGE -> curFx * (effPeg / 100.0)
                }
                var workingFx = (curFx + rawFxDieDelta + couplingDelta + pegDelta + (postModules?.extraFxDelta ?: 0.0))
                    .coerceAtLeast(0.01)

                if (cfg.exchangeBandEnabled && workingFx > cfg.exchangeBandCeiling + 0.01) {
                    hitCeiling = true
                }

                // 4. Band Defense
                if (cfg.exchangeBandEnabled && remainingLiquidityUsd > 0.01) {
                    if (workingFx > cfg.exchangeBandCeiling && workingRes > 0.01) {
                        val overshoot = workingFx - cfg.exchangeBandCeiling
                        val fxPerUsd = ((workingFx / workingRes.coerceAtLeast(1.0)) * 1.4).coerceAtLeast(0.35)
                        val sold = min(min(workingRes, remainingLiquidityUsd), overshoot / fxPerUsd).coerceAtLeast(0.0)
                        if (sold > 0.01) {
                            workingRes = (workingRes - sold).coerceAtLeast(0.0)
                            remainingLiquidityUsd = (remainingLiquidityUsd - sold).coerceAtLeast(0.0)
                            workingFx = (workingFx - sold * fxPerUsd).coerceAtLeast(cfg.exchangeBandCeiling)
                        }
                    } else if (workingFx < cfg.exchangeBandFloor) {
                        val undershoot = cfg.exchangeBandFloor - workingFx
                        val fxPerUsd = ((workingFx.coerceAtLeast(1.0) / workingRes.coerceAtLeast(1.0)) * 1.1).coerceAtLeast(0.30)
                        val bought = min(remainingLiquidityUsd, undershoot / fxPerUsd).coerceAtLeast(0.0)
                        if (bought > 0.01) {
                            workingRes += bought
                            remainingLiquidityUsd = (remainingLiquidityUsd - bought).coerceAtLeast(0.0)
                            workingFx = (workingFx + bought * fxPerUsd).coerceAtMost(cfg.exchangeBandFloor)
                        }
                    }
                }

                // 5. Auto-BCRA intervention
                if (cfg.autoCentralBankIntervention && remainingLiquidityUsd > 0.01) {
                    if (fxDie >= 4.5 && workingRes > 1.0) {
                        val sold = min(min(4.0, remainingLiquidityUsd), workingRes)
                        if (sold > 0.01) {
                            workingRes = (workingRes - sold).coerceAtLeast(0.0)
                            workingFx = (workingFx - (rawFxDieDelta * 0.5 * (sold / 4.0))).coerceAtLeast(0.01)
                        }
                    } else if (fxDie <= -4.5) {
                        val bought = min(4.0, remainingLiquidityUsd)
                        if (bought > 0.01) {
                            workingRes += bought
                            workingFx = (workingFx - (rawFxDieDelta * 0.5 * (bought / 4.0))).coerceAtLeast(0.01)
                        }
                    }
                }

                // 6. Auto-Debt
                var updatedDebts = remainingDebts
                if (autoDebtCooldown > 0) autoDebtCooldown--
                val stockNow = remainingDebts.sumOf { it.remainingDue }
                val ratioNow = stockNow / workingRes.coerceAtLeast(1.0)
                var autoIssuedThisStep = false
                if (cfg.autoCentralBankDebt && autoDebtCooldown == 0 && ratioNow < MonetaryPolicyMath.AUTO_DEBT_MAX_DEBT_TO_RESERVES_RATIO) {
                    val autoType = when {
                        workingRes < cfg.criticalReservesThreshold -> DebtInstrumentType.BOND
                        fxDie >= 5.5 && workingRes < cfg.criticalReservesThreshold * 1.4 -> DebtInstrumentType.BILL
                        else -> null
                    }
                    if (autoType != null) {
                        val q = MonetaryPolicyMath.quoteDebt(
                            type = autoType,
                            activeDebtCount = remainingDebts.size,
                            totalActiveDebt = stockNow,
                            currentReserves = workingRes,
                            interestRatePct = curRatePct,
                            embiBps = curEmbi,
                            progressiveReliefFactor = ministerMods.debtSurchargeReliefFactor
                        )
                        workingRes += q.principal
                        updatedDebts = remainingDebts + DebtInstrument(
                            id = simDebtId++,
                            type = autoType,
                            principal = q.principal,
                            totalDue = q.totalDue,
                            remainingDue = q.totalDue,
                            installmentPerRoll = q.installmentPerRoll,
                            remainingRolls = q.termRolls,
                            totalRolls = q.termRolls
                        )
                        autoIssuedThisStep = true
                        autoDebtCooldown = MonetaryPolicyMath.AUTO_DEBT_COOLDOWN_ROLLS
                    }
                }

                // 6b. Auto-Swap
                negResStreak = if (rawResDie < -0.005) negResStreak + 1 else 0
                if (autoSwapCooldown > 0) autoSwapCooldown--
                var updatedSwaps = ongoingSwaps
                var autoSwapEmbiShift = 0
                if (cfg.autoRegionalSwap && autoSwapCooldown == 0 && ongoingSwaps.size < MonetaryPolicyMath.MAX_ACTIVE_REGIONAL_SWAPS) {
                    val bandTrig = cfg.exchangeBandEnabled && workingFx > cfg.exchangeBandCeiling + 0.01
                    val streakTrig = negResStreak >= MonetaryPolicyMath.AUTO_SWAP_NEG_STREAK_TRIGGER
                    val stressTrig = workingRes < cfg.criticalReservesThreshold || rawResDie <= -4.5
                    if (bandTrig || streakTrig || stressTrig) {
                        val pool = AmericasCurrencyCatalog.byRegion(cfg.selectedSwapRegion)
                        val partner = pool[random.nextInt(pool.size)]
                        val entryDie = rollOneDecimalRaw(partner.bilateralMinPct, partner.bilateralMaxPct, random)
                        val power = rollDecimal(MonetaryPolicyMath.SWAP_DIE_MIN_POWER, MonetaryPolicyMath.SWAP_DIE_MAX_POWER, random)
                        val principal = round2((MonetaryPolicyMath.REGIONAL_SWAP_BASE_USD * power * (1.0 + entryDie / 100.0)).coerceAtLeast(5.0))
                        workingRes += principal
                        updatedSwaps = ongoingSwaps + ActiveCurrencySwap(
                            id = simSwapId++,
                            currencyId = partner.id,
                            countryName = partner.countryName,
                            isoCode = partner.isoCode,
                            principalUsd = principal,
                            entryBilateralDiePct = entryDie,
                            spreadPct = partner.baseSpreadPct,
                            remainingRolls = MonetaryPolicyMath.REGIONAL_SWAP_TERM_ROLLS
                        )
                        autoSwapCooldown = MonetaryPolicyMath.AUTO_SWAP_COOLDOWN_ROLLS
                        autoSwapEmbiShift = if (partner.tier == CurrencyVolatilityTier.RESERVE_STRONG || entryDie >= 5.0) -partner.embiReliefBps else 0
                    }
                }

                // 7. EMBI & State roll-forward
                val timelyPaidNoNewIssue = !debtShortfall && maturedDebts.isNotEmpty() && !autoIssuedThisStep
                val ministerEmbiShift = MinisterPolicyEngine.computeEmbiShiftBps(
                    profile = activeMinister,
                    newReserves = workingRes,
                    criticalThreshold = cfg.criticalReservesThreshold,
                    maturedDebtPaidOnTimeWithoutNewIssue = timelyPaidNoNewIssue
                )
                curEmbi = updateEmbi(
                    prevEmbi = curEmbi,
                    rawResDie = rawResDie,
                    rawFxDie = rawFxDie,
                    debtShortfall = debtShortfall,
                    timelyCash = if (!debtShortfall && maturedDebts.isNotEmpty()) actualMaturityPaid else 0.0,
                    newReserves = workingRes,
                    config = cfg
                ).let {
                    MonetaryPolicyMath.clampEmbi(
                        it + autoSwapEmbiShift + ministerEmbiShift + (if (swapUnwindShortfall) 120 else 0)
                    )
                }

                curRes = round2(workingRes.coerceAtLeast(0.0))
                curFx = round2(workingFx.coerceAtLeast(0.01))
                curDebts = updatedDebts
                curSwaps = updatedSwaps
                curGapPct = if (cfg.cepoLevel != CepoLevel.OFF) {
                    (curGapPct + (cfg.cepoLevel.baseDriftPct + ministerMods.parallelExtraDriftPct) * 100.0 * 0.25)
                        .coerceIn(0.0, 120.0)
                } else {
                    (curGapPct * ministerMods.parallelGapCompressionFactor * 0.7).coerceIn(0.0, 120.0)
                }

                if (curRes < cfg.criticalReservesThreshold) hitCritical = true
                if (curRes <= 0.01) hitZero = true
                if (cfg.exchangeBandEnabled && curFx > cfg.exchangeBandCeiling + 0.01) hitCeiling = true

                resMatrix[step][simIdx] = curRes
                fxMatrix[step][simIdx] = curFx
                sampleRes?.add(curRes)
                sampleFx?.add(curFx)
            }

            finalEmbi[simIdx] = curEmbi
            if (hitCritical) criticalHitPaths++
            if (hitZero) zeroHitPaths++
            if (hitCeiling) ceilingBreachPaths++
            if (sampleRes != null && sampleFx != null) {
                samplePaths.add(MonteCarloSamplePath(sampleRes, sampleFx))
            }
        }

        val stepStats = (0..safeHorizon).map { step ->
            val resArr = resMatrix[step].copyOf().apply { sort() }
            val fxArr = fxMatrix[step].copyOf().apply { sort() }
            MonteCarloStepStats(
                stepOffset = step,
                resP10 = percentile(resArr, 0.10),
                resP50 = percentile(resArr, 0.50),
                resP90 = percentile(resArr, 0.90),
                fxP10 = percentile(fxArr, 0.10),
                fxP50 = percentile(fxArr, 0.50),
                fxP90 = percentile(fxArr, 0.90)
            )
        }

        val sortedEmbi = finalEmbi.copyOf().apply { sort() }
        val medianEmbi = sortedEmbi[sortedEmbi.size / 2]

        return MonteCarloResult(
            horizonRounds = safeHorizon,
            simCount = safeCount,
            generatedAtRollStep = snapshot.stats.totalRolls,
            steps = stepStats,
            samplePaths = samplePaths,
            criticalReservesProbPct = round2((criticalHitPaths.toDouble() / safeCount) * 100.0),
            zeroReservesProbPct = round2((zeroHitPaths.toDouble() / safeCount) * 100.0),
            bandCeilingBreachProbPct = round2((ceilingBreachPaths.toDouble() / safeCount) * 100.0),
            medianEmbiBps = medianEmbi
        )
    }

    private fun percentile(sorted: DoubleArray, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        if (sorted.size == 1) return round2(sorted[0])
        val pos = p.coerceIn(0.0, 1.0) * (sorted.size - 1)
        val lo = pos.toInt()
        val hi = (lo + 1).coerceAtMost(sorted.lastIndex)
        val frac = pos - lo
        return round2(sorted[lo] + (sorted[hi] - sorted[lo]) * frac)
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    private fun rollDecimal(minVal: Double, maxVal: Double, random: Random): Double {
        val lo = (min(minVal, maxVal) * 100.0).roundToInt()
        val hi = (max(minVal, maxVal) * 100.0).roundToInt()
        if (lo >= hi) return lo / 100.0
        return random.nextInt(lo, hi + 1) / 100.0
    }

    private fun rollOneDecimal(minVal: Double, maxVal: Double, random: Random): Double {
        val lo = (min(minVal, maxVal) * 10.0).roundToInt()
        val hi = (max(minVal, maxVal) * 10.0).roundToInt()
        if (lo >= hi) return MonetaryPolicyMath.clampInterestRate(lo / 10.0)
        return MonetaryPolicyMath.clampInterestRate(random.nextInt(lo, hi + 1) / 10.0)
    }

    private fun rollOneDecimalRaw(minVal: Double, maxVal: Double, random: Random): Double {
        val lo = (min(minVal, maxVal) * 10.0).roundToInt()
        val hi = (max(minVal, maxVal) * 10.0).roundToInt()
        if (lo >= hi) return lo / 10.0
        return random.nextInt(lo, hi + 1) / 10.0
    }

    private fun computeDebtBiases(totalDebt: Double, cfg: DiceConfig): Pair<Double, Double> {
        if (totalDebt <= 0.01) return 0.0 to 0.0
        val baseRes = cfg.initialReserves.coerceAtLeast(10.0)
        val ratio = (totalDebt / baseRes).coerceAtLeast(0.0)
        return -round2((ratio * 0.45).coerceAtMost(1.80)) to round2((ratio * 0.40).coerceAtMost(1.60))
    }

    private fun applyInterestRateToFxDie(biasedFxDie: Double, ratePct: Double): Double {
        return if (ratePct >= 0.0) {
            val dampening = MonetaryPolicyMath.rateFxDampening(ratePct)
            if (biasedFxDie > 0.0) round2(biasedFxDie * (1.0 - dampening)) else biasedFxDie
        } else {
            val (addPush, posAmp) = MonetaryPolicyMath.rateNegativeFxPush(ratePct)
            val amp = if (biasedFxDie > 0.0) biasedFxDie * (1.0 + posAmp) else biasedFxDie
            round2(amp + addPush)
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
        var adj = 0.0
        if (rawFxDie > 2.0) adj += (rawFxDie - 2.0) * 1.8
        if (currentReserves < config.criticalReservesThreshold) adj += 4.5 else if (rawResDie < -4.0) adj += 2.5
        if (config.exchangeBandEnabled && currentExchange >= config.exchangeBandCeiling * 0.96) adj += 4.0
        if (exchangeGapPct > 15.0) adj += 2.0
        if (rawFxDie <= 0.0 && currentReserves >= config.criticalReservesThreshold * 1.15) adj -= 2.5
        if (config.exchangeBandEnabled && currentExchange <= config.exchangeBandFloor * 1.05 && rawFxDie <= 1.0) adj -= 3.5
        if (rawResDie >= 4.0 && rawFxDie <= 1.0) adj -= 2.0
        return MonetaryPolicyMath.clampInterestRate(currentRate + adj)
    }

    private fun rollVariableCrawlingPeg(fxDie: Double, minPeg: Double, maxPeg: Double, random: Random): Double {
        val lo = min(minPeg, maxPeg).coerceIn(0.0, 10.0)
        val hi = max(minPeg, maxPeg).coerceIn(lo, 10.0)
        val span = (hi - lo).coerceAtLeast(0.0)
        val baseDraw = rollDecimal(lo, hi, random)
        val bias = when {
            fxDie >= 3.0 -> ((fxDie - 2.0) / 8.0).coerceIn(0.0, 1.0) * span * 0.65
            fxDie <= -2.0 -> -((abs(fxDie) - 1.0) / 8.0).coerceIn(0.0, 1.0) * span * 0.75
            else -> -span * 0.15
        }
        return round2((baseDraw + bias).coerceIn(lo, hi))
    }

    private fun updateEmbi(
        prevEmbi: Int,
        rawResDie: Double,
        rawFxDie: Double,
        debtShortfall: Boolean,
        timelyCash: Double,
        newReserves: Double,
        config: DiceConfig
    ): Int {
        var delta = 0
        if (rawResDie < -0.01) delta += (abs(rawResDie) * 6.0).roundToInt() else if (rawResDie > 0.01) delta -= (rawResDie * 5.0).roundToInt()
        if (rawFxDie > 0.01) delta += (rawFxDie * 5.0).roundToInt() else if (rawFxDie < -0.01) delta -= (abs(rawFxDie) * 4.0).roundToInt()
        if (debtShortfall) delta += 350 else if (timelyCash > 0.01) delta -= 45
        if (newReserves < config.criticalReservesThreshold) delta += 35
        if (config.cepoLevel == CepoLevel.STRICT) delta += 15
        return MonetaryPolicyMath.clampEmbi(prevEmbi + delta)
    }
}
