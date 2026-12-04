package com.example.model

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object MinisterPolicyEngine {

    fun enforceLockedConfig(
        config: DiceConfig,
        profile: MinisterProfile = config.activeMinister,
        anchorExchangeRate: Double = config.initialExchangeRate
    ): DiceConfig {
        return when (profile) {
            MinisterProfile.NONE -> config.copy(activeMinister = MinisterProfile.NONE)

            MinisterProfile.CEREIJO -> config.copy(
                activeMinister = MinisterProfile.CEREIJO,
                cepoLevel = CepoLevel.STRICT,
                interestRateMode = InterestRateMode.MANUAL,
                interestRatePct = -5.0,
                exchangeBandEnabled = true,
                autoCentralBankDebt = false
            )

            MinisterProfile.MARTINEZ_DE_HOZ -> config.copy(
                activeMinister = MinisterProfile.MARTINEZ_DE_HOZ,
                cepoLevel = CepoLevel.OFF,
                crawlingPegMode = CrawlingPegMode.FIXED,
                crawlingPegStep = 0.35,
                interestRateMode = InterestRateMode.AUTO,
                autoCentralBankDebt = true
            )

            MinisterProfile.CAVALLO -> {
                val safeAnchor = anchorExchangeRate.coerceAtLeast(0.50)
                val bandFloor = round2((safeAnchor * 0.98).coerceAtLeast(0.01))
                val bandCeiling = round2((safeAnchor * 1.02).coerceAtLeast(bandFloor + 0.05))
                config.copy(
                    activeMinister = MinisterProfile.CAVALLO,
                    cepoLevel = CepoLevel.OFF,
                    crawlingPegMode = CrawlingPegMode.FIXED,
                    crawlingPegStep = 0.0,
                    exchangeBandEnabled = true,
                    exchangeBandFloor = bandFloor,
                    exchangeBandCeiling = bandCeiling,
                    autoCentralBankIntervention = true,
                    interestRateMode = InterestRateMode.AUTO
                )
            }

            MinisterProfile.LAVAGNA -> config.copy(
                activeMinister = MinisterProfile.LAVAGNA,
                cepoLevel = CepoLevel.SOFT,
                crawlingPegMode = CrawlingPegMode.VARIABLE_DICE,
                autoCentralBankDebt = false,
                autoCentralBankIntervention = true
            )
        }
    }

    fun enforceInterestRateFloor(profile: MinisterProfile, activeRatePct: Double): Double {
        return when (profile) {
            MinisterProfile.MARTINEZ_DE_HOZ -> MonetaryPolicyMath.clampInterestRate(max(activeRatePct, 28.0))
            MinisterProfile.CAVALLO -> MonetaryPolicyMath.clampInterestRate(max(activeRatePct, 8.0))
            MinisterProfile.CEREIJO -> -5.0
            else -> activeRatePct
        }
    }

    fun quoteReliefFactor(profile: MinisterProfile): Double {
        return when (profile) {
            MinisterProfile.LAVAGNA -> 0.85
            else -> 1.0
        }
    }

    fun rolloverAdhesionBonus(profile: MinisterProfile): Int {
        return when (profile) {
            MinisterProfile.MARTINEZ_DE_HOZ -> 8
            MinisterProfile.LAVAGNA -> 5
            else -> 0
        }
    }

    fun applyPostDiceModifiers(
        profile: MinisterProfile,
        resDie: Double,
        fxDie: Double,
        currentReserves: Double,
        criticalThreshold: Double,
        debtToReservesRatio: Double,
        maturedDebtPaidOnTimeWithoutNewIssue: Boolean
    ): MinisterStatAdjustments {
        return when (profile) {
            MinisterProfile.NONE -> MinisterStatAdjustments(
                adjustedResDie = resDie,
                adjustedFxDie = fxDie
            )

            MinisterProfile.CEREIJO -> {
                val adjRes = if (resDie > 0.0) round2(resDie * 1.15) else resDie
                val adjFx = round2(fxDie * 0.80)
                MinisterStatAdjustments(
                    adjustedResDie = adjRes,
                    adjustedFxDie = adjFx,
                    parallelExtraDriftPct = 0.012,
                    parallelGapCompressionFactor = 1.0,
                    embiShiftBps = 12,
                    rolloverAdhesionBonusPct = 0,
                    debtSurchargeReliefFactor = 1.0,
                    badgeTag = "Cereijo · Control",
                    regulatoryNote = "IAPI +15% D1+ · D2 -20% · Tasa -5% · +1,2% paralelo"
                )
            }

            MinisterProfile.MARTINEZ_DE_HOZ -> {
                val afterDebtDrag = if (debtToReservesRatio > 0.60) {
                    round2(resDie - abs(resDie) * 0.10)
                } else {
                    resDie
                }
                val adjRes = if (afterDebtDrag < 0.0 && currentReserves < criticalThreshold) {
                    round2(afterDebtDrag * 1.25)
                } else {
                    afterDebtDrag
                }
                val adjFx = round2(fxDie * 0.75)
                val embiAdj = if (currentReserves >= criticalThreshold) -15 else 25
                MinisterStatAdjustments(
                    adjustedResDie = adjRes,
                    adjustedFxDie = adjFx,
                    parallelExtraDriftPct = 0.0,
                    parallelGapCompressionFactor = 1.0,
                    embiShiftBps = embiAdj,
                    rolloverAdhesionBonusPct = 8,
                    debtSurchargeReliefFactor = 1.0,
                    badgeTag = "M. de Hoz · Tablita",
                    regulatoryNote = "Tablita 0,35 · D2 -25% · Tasa ≥ 28% · EMBI ${if (embiAdj >= 0) "+$embiAdj" else "$embiAdj"} pb"
                )
            }

            MinisterProfile.CAVALLO -> {
                val adjRes = if (resDie < 0.0 && currentReserves < criticalThreshold * 1.2) {
                    round2(resDie * 1.25)
                } else {
                    resDie
                }
                val adjFx = round2(fxDie * 0.45)
                val embiAdj = if (currentReserves < criticalThreshold) 45 else -22
                MinisterStatAdjustments(
                    adjustedResDie = adjRes,
                    adjustedFxDie = adjFx,
                    parallelExtraDriftPct = 0.0,
                    parallelGapCompressionFactor = 0.25,
                    embiShiftBps = embiAdj,
                    rolloverAdhesionBonusPct = 0,
                    debtSurchargeReliefFactor = 1.0,
                    badgeTag = "Cavallo · 1 a 1",
                    regulatoryNote = "Ancla FX ±2% · D2 -55% · EMBI ${if (embiAdj >= 0) "+$embiAdj" else "$embiAdj"} pb"
                )
            }

            MinisterProfile.LAVAGNA -> {
                val adjRes = round2(resDie + 1.25)
                val adjFx = if (fxDie < 0.0) round2(fxDie * 0.75) else fxDie
                val embiAdj = if (maturedDebtPaidOnTimeWithoutNewIssue) -18 else -6
                MinisterStatAdjustments(
                    adjustedResDie = adjRes,
                    adjustedFxDie = adjFx,
                    parallelExtraDriftPct = 0.0,
                    parallelGapCompressionFactor = 1.0,
                    embiShiftBps = embiAdj,
                    rolloverAdhesionBonusPct = 5,
                    debtSurchargeReliefFactor = 0.85,
                    badgeTag = "Lavagna · Superávit",
                    regulatoryNote = "D1 +1,25 · Sostén D2↓ -25% · Desendeudamiento (${embiAdj} pb)"
                )
            }
        }
    }

    fun computeEmbiShiftBps(
        profile: MinisterProfile,
        newReserves: Double,
        criticalThreshold: Double,
        maturedDebtPaidOnTimeWithoutNewIssue: Boolean
    ): Int {
        return when (profile) {
            MinisterProfile.NONE -> 0
            MinisterProfile.CEREIJO -> 12
            MinisterProfile.MARTINEZ_DE_HOZ -> if (newReserves >= criticalThreshold) -15 else 25
            MinisterProfile.CAVALLO -> if (newReserves < criticalThreshold) 45 else -22
            MinisterProfile.LAVAGNA -> if (maturedDebtPaidOnTimeWithoutNewIssue) -18 else -6
        }
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
