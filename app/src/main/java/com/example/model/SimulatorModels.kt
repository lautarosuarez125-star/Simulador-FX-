package com.example.model

enum class ImpactMode {
    DIRECT,
    PERCENTAGE
}

enum class ChartSeriesMode {
    BOTH,
    RESERVES,
    EXCHANGE_RATE
}

enum class AutoSpeed(val label: String, val intervalMs: Long) {
    FAST("0.5s", 500L),
    NORMAL("1s", 1000L),
    SLOW("2s", 2000L),
    RELAXED("4s", 4000L)
}

enum class CouplingStrength(val label: String, val factor: Double) {
    OFF("0%", 0.0),
    MILD("25%", 0.25),
    MODERATE("50%", 0.50),
    STRONG("85%", 0.85)
}

enum class InterestRateMode(val label: String) {
    MANUAL("Manual"),
    AUTO("Auto"),
    DICE("Dado")
}

enum class CrawlingPegMode(val label: String) {
    FIXED("Fijo"),
    VARIABLE_DICE("Dado Var.")
}

enum class CepoLevel(
    val label: String,
    val reservesLossShield: Double,
    val gapLeakRatio: Double,
    val baseDriftPct: Double
) {
    OFF("Libre", 0.0, 0.0, 0.0),
    SOFT("Suave", 0.35, 0.85, 0.02),
    STRICT("Fuerte", 0.65, 1.40, 0.045)
}

enum class DebtInstrumentType(
    val label: String,
    val principal: Double,
    val totalDue: Double,
    val termRolls: Int
) {
    BILL(
        label = "Letra",
        principal = 15.0,
        totalDue = 16.50,
        termRolls = 4
    ),
    BOND(
        label = "Bono",
        principal = 30.0,
        totalDue = 36.0,
        termRolls = 8
    )
}

data class DebtQuote(
    val type: DebtInstrumentType,
    val principal: Double,
    val totalDue: Double,
    val installmentPerRoll: Double = 0.0,
    val termRolls: Int,
    val rateSurchargePct: Double,
    val progressiveSurchargePct: Double,
    val embiSurchargePct: Double = 0.0,
    val isRollover: Boolean = false
)

object MonetaryPolicyMath {
    const val MIN_INTEREST_RATE = -10.0
    const val MAX_INTEREST_RATE = 60.0
    const val BASE_EMBI_BPS = 450
    const val MIN_EMBI_BPS = 100
    const val MAX_EMBI_BPS = 3500
    const val AUTO_DEBT_COOLDOWN_ROLLS = 3
    const val AUTO_DEBT_MAX_DEBT_TO_RESERVES_RATIO = 1.20
    const val MAX_PROGRESSIVE_SURCHARGE = 0.45
    const val AMORTIZATION_SHARE = 0.60
    const val REGIONAL_SWAP_BASE_USD = 18.0
    const val REGIONAL_SWAP_TERM_ROLLS = 5
    const val MAX_ACTIVE_REGIONAL_SWAPS = 5
    const val AUTO_SWAP_COOLDOWN_ROLLS = 2
    const val SWAP_DIE_MIN_POWER = 0.75
    const val SWAP_DIE_MAX_POWER = 1.65
    const val AUTO_SWAP_NEG_STREAK_TRIGGER = 2

    fun clampInterestRate(rate: Double): Double {
        val clamped = rate.coerceIn(MIN_INTEREST_RATE, MAX_INTEREST_RATE)
        return kotlin.math.round(clamped * 10.0) / 10.0
    }

    fun clampEmbi(bps: Int): Int = bps.coerceIn(MIN_EMBI_BPS, MAX_EMBI_BPS)

    fun rateFxDampening(ratePct: Double): Double {
        if (ratePct <= 0.0) return 0.0
        return (ratePct / MAX_INTEREST_RATE).coerceIn(0.0, 1.0) * 0.45
    }

    fun rateNegativeFxPush(ratePct: Double): Pair<Double, Double> {
        if (ratePct >= 0.0) return 0.0 to 0.0
        val intensity = (kotlin.math.abs(ratePct) / kotlin.math.abs(MIN_INTEREST_RATE)).coerceIn(0.0, 1.0)
        val additivePush = kotlin.math.round(intensity * 1.25 * 100.0) / 100.0
        val positiveAmplify = intensity * 0.20
        return additivePush to positiveAmplify
    }

    fun rateDebtSurcharge(ratePct: Double): Double {
        return if (ratePct >= 0.0) {
            (ratePct / MAX_INTEREST_RATE).coerceIn(0.0, 1.0) * 0.22
        } else {
            -(kotlin.math.abs(ratePct) / kotlin.math.abs(MIN_INTEREST_RATE)).coerceIn(0.0, 1.0) * 0.08
        }
    }

    fun embiDebtSurcharge(embiBps: Int): Double {
        if (embiBps <= BASE_EMBI_BPS) return 0.0
        return ((embiBps - BASE_EMBI_BPS).toDouble() / 1000.0) * 0.25
    }

    fun adhesionEmbiPenaltyPct(embiBps: Int): Int {
        if (embiBps <= BASE_EMBI_BPS) return 0
        return kotlin.math.round(((embiBps - BASE_EMBI_BPS).toDouble() / 1500.0) * 45.0)
            .toInt()
            .coerceIn(0, 45)
    }

    fun rateTitle(ratePct: Double): String {
        return when {
            ratePct < -0.05 -> "Expansiva (-)"
            ratePct < 5.0 -> "Laxa"
            ratePct < 25.0 -> "Neutral"
            ratePct < 45.0 -> "Restrictiva"
            else -> "Súper Tasa"
        }
    }

    fun computeInstallmentPerRoll(totalDue: Double, termRolls: Int): Double {
        if (termRolls <= 1) return 0.0
        val preMaturityRolls = (termRolls - 1).coerceAtLeast(1)
        val amortizedSlice = totalDue * AMORTIZATION_SHARE
        return kotlin.math.round((amortizedSlice / preMaturityRolls.toDouble()) * 100.0) / 100.0
    }

    fun quoteDebt(
        type: DebtInstrumentType,
        activeDebtCount: Int,
        totalActiveDebt: Double,
        currentReserves: Double,
        interestRatePct: Double,
        embiBps: Int = BASE_EMBI_BPS,
        customPrincipal: Double? = null,
        customBaseDue: Double? = null,
        isRollover: Boolean = false,
        progressiveReliefFactor: Double = 1.0
    ): DebtQuote {
        val principal = kotlin.math.round((customPrincipal ?: type.principal) * 100.0) / 100.0
        val baseDue = customBaseDue ?: type.totalDue
        val debtToReservesRatio = (totalActiveDebt / currentReserves.coerceAtLeast(10.0)).coerceAtLeast(0.0)
        val rawProgressiveSurcharge = if (isRollover) {
            ((activeDebtCount * 0.03) + (debtToReservesRatio * 0.08)).coerceAtMost(0.25)
        } else {
            ((activeDebtCount * 0.05) + (debtToReservesRatio * 0.12)).coerceAtMost(MAX_PROGRESSIVE_SURCHARGE)
        }
        val progressiveSurcharge = rawProgressiveSurcharge * progressiveReliefFactor.coerceIn(0.5, 1.5)
        val rateSurcharge = rateDebtSurcharge(interestRatePct)
        val embiSurcharge = embiDebtSurcharge(embiBps)
        val multiplier = (1.0 + rateSurcharge + progressiveSurcharge + embiSurcharge).coerceAtLeast(0.92)
        val totalDue = kotlin.math.round(baseDue * multiplier * 100.0) / 100.0

        val termRolls = if (isRollover) {
            when (type) {
                DebtInstrumentType.BILL -> 6
                DebtInstrumentType.BOND -> 10
            }
        } else {
            when (type) {
                DebtInstrumentType.BILL -> kotlin.math.max(3, type.termRolls - (activeDebtCount / 4))
                DebtInstrumentType.BOND -> kotlin.math.max(5, type.termRolls - (activeDebtCount / 3))
            }
        }
        val installment = computeInstallmentPerRoll(totalDue, termRolls)

        return DebtQuote(
            type = type,
            principal = principal,
            totalDue = totalDue,
            installmentPerRoll = installment,
            termRolls = termRolls,
            rateSurchargePct = kotlin.math.round(rateSurcharge * 1000.0) / 10.0,
            progressiveSurchargePct = kotlin.math.round(progressiveSurcharge * 1000.0) / 10.0,
            embiSurchargePct = kotlin.math.round(embiSurcharge * 1000.0) / 10.0,
            isRollover = isRollover
        )
    }
}

data class DebtInstrument(
    val id: Int,
    val type: DebtInstrumentType,
    val principal: Double,
    val totalDue: Double,
    val remainingDue: Double = totalDue,
    val installmentPerRoll: Double = 0.0,
    val remainingRolls: Int,
    val totalRolls: Int,
    val isRollover: Boolean = false
)

data class ActiveCurrencySwap(
    val id: Int,
    val currencyId: String,
    val countryName: String,
    val isoCode: String,
    val principalUsd: Double,
    val entryBilateralDiePct: Double,
    val spreadPct: Double,
    val remainingRolls: Int,
    val totalRolls: Int = MonetaryPolicyMath.REGIONAL_SWAP_TERM_ROLLS
)

data class DebtChartPoint(
    val step: Int,
    val totalDebt: Double,
    val issuedAmount: Double,
    val paidAmount: Double
)

data class SwapChartPoint(
    val step: Int,
    val activatedUsd: Double,
    val paidOffUsd: Double,
    val activeSwapBalanceUsd: Double
)

data class SwapCountryUsage(
    val currencyId: String,
    val countryName: String,
    val isoCode: String,
    val requestCount: Int,
    val totalUsdRequested: Double
)

data class DicePreset(
    val id: String,
    val name: String,
    val reservesMin: Double,
    val reservesMax: Double,
    val exchangeMin: Double,
    val exchangeMax: Double,
    val impactMode: ImpactMode = ImpactMode.DIRECT,
    val criticalReservesThreshold: Double = 50.0,
    val crawlingPegStep: Double = 0.25,
    val exchangeBandFloor: Double = 16.0,
    val exchangeBandCeiling: Double = 26.0
)

object DicePresets {
    val Standard = DicePreset(
        id = "standard",
        name = "Estándar (-10 a +10)",
        reservesMin = -10.0,
        reservesMax = 10.0,
        exchangeMin = -10.0,
        exchangeMax = 10.0,
        impactMode = ImpactMode.DIRECT,
        criticalReservesThreshold = 50.0,
        crawlingPegStep = 0.25,
        exchangeBandFloor = 16.0,
        exchangeBandCeiling = 26.0
    )

    val HighVolatility = DicePreset(
        id = "volatility",
        name = "Alta Volatilidad",
        reservesMin = -18.0,
        reservesMax = 18.0,
        exchangeMin = -18.0,
        exchangeMax = 18.0,
        impactMode = ImpactMode.PERCENTAGE,
        criticalReservesThreshold = 55.0,
        crawlingPegStep = 0.50,
        exchangeBandFloor = 15.0,
        exchangeBandCeiling = 28.0
    )

    val CurrencyStress = DicePreset(
        id = "stress",
        name = "Estrés Cambiario",
        reservesMin = -12.0,
        reservesMax = 3.5,
        exchangeMin = -1.5,
        exchangeMax = 12.0,
        impactMode = ImpactMode.PERCENTAGE,
        criticalReservesThreshold = 60.0,
        crawlingPegStep = 0.75,
        exchangeBandFloor = 18.0,
        exchangeBandCeiling = 25.0
    )

    val ExportBoom = DicePreset(
        id = "boom",
        name = "Auge Exportador",
        reservesMin = -2.0,
        reservesMax = 14.0,
        exchangeMin = -8.0,
        exchangeMax = 2.5,
        impactMode = ImpactMode.DIRECT,
        criticalReservesThreshold = 40.0,
        crawlingPegStep = 0.0,
        exchangeBandFloor = 14.0,
        exchangeBandCeiling = 24.0
    )

    val All = listOf(Standard, HighVolatility, CurrencyStress, ExportBoom)
}

data class DiceConfig(
    val reservesMin: Double = DicePresets.Standard.reservesMin,
    val reservesMax: Double = DicePresets.Standard.reservesMax,
    val exchangeMin: Double = DicePresets.Standard.exchangeMin,
    val exchangeMax: Double = DicePresets.Standard.exchangeMax,
    val initialReserves: Double = 100.0,
    val initialExchangeRate: Double = 20.0,
    val impactMode: ImpactMode = ImpactMode.DIRECT,
    val autoSpeed: AutoSpeed = AutoSpeed.NORMAL,
    val couplingStrength: CouplingStrength = CouplingStrength.MODERATE,
    val criticalReservesThreshold: Double = 50.0,
    val crawlingPegStep: Double = 0.25,
    val crawlingPegMode: CrawlingPegMode = CrawlingPegMode.FIXED,
    val crawlingPegDieMin: Double = 0.0,
    val crawlingPegDieMax: Double = 0.75,
    val autoCentralBankIntervention: Boolean = false,
    val autoCentralBankDebt: Boolean = true,
    val autoRolloverEnabled: Boolean = true,
    val interestRateMode: InterestRateMode = InterestRateMode.MANUAL,
    val interestRatePct: Double = 15.0,
    val rateDieMin: Double = MonetaryPolicyMath.MIN_INTEREST_RATE,
    val rateDieMax: Double = MonetaryPolicyMath.MAX_INTEREST_RATE,
    val cepoLevel: CepoLevel = CepoLevel.OFF,
    val exchangeBandEnabled: Boolean = true,
    val exchangeBandFloor: Double = 16.0,
    val exchangeBandCeiling: Double = 26.0,
    val liquidityMinFactor: Double = 0.25,
    val liquidityMaxFactor: Double = 1.50,
    val adhesionMinPct: Int = 0,
    val adhesionMaxPct: Int = 100,
    val selectedSwapRegion: AmericasRegionFilter = AmericasRegionFilter.ALL,
    val selectedSwapCurrencyId: String = "us_usd",
    val autoRegionalSwap: Boolean = false,
    val diceModules: DiceModulesConfig = DiceModulesConfig.AllOff,
    val activeMinister: MinisterProfile = MinisterProfile.NONE,
    val ministerTermRounds: Int = MinisterTermLength.STANDARD.rounds
)

data class ChartPoint(
    val step: Int,
    val reserves: Double,
    val exchangeRate: Double,
    val parallelExchangeRate: Double = exchangeRate
)

data class RollRecord(
    val id: Long,
    val step: Int,
    val reservesDieValue: Double,
    val exchangeDieValue: Double,
    val liquidityFactor: Double = 1.0,
    val liquidityCapUsd: Double = 5.0,
    val appliedInterestRatePct: Double = 15.0,
    val embiBps: Int = MonetaryPolicyMath.BASE_EMBI_BPS,
    val embiDelta: Int = 0,
    val rolloverAdhesionPct: Int? = null,
    val rolloverRefinancedAmount: Double = 0.0,
    val rolloverCashPaidAmount: Double = 0.0,
    val reservesDelta: Double,
    val exchangeDelta: Double,
    val exchangeCouplingDelta: Double,
    val crawlingPegDelta: Double,
    val crawlingPegRegimeTag: String? = null,
    val debtIssuedAmount: Double = 0.0,
    val debtPaidAmount: Double = 0.0,
    val debtInstallmentPaidAmount: Double = 0.0,
    val debtMaturedPaidAmount: Double = 0.0,
    val debtPaymentShortfall: Boolean = false,
    val debtBiasReserves: Double = 0.0,
    val debtBiasExchange: Double = 0.0,
    val centralBankTag: String? = null,
    val bandDefenseTag: String? = null,
    val cepoShieldAmount: Double = 0.0,
    val eventLabel: String? = null,
    val newReserves: Double,
    val newExchangeRate: Double,
    val newParallelExchangeRate: Double = newExchangeRate,
    val exchangeGapPct: Double = 0.0,
    val reservesHitFloor: Boolean,
    val exchangeHitFloor: Boolean,
    val isSwapRoll: Boolean,
    val swapCurrencyCode: String? = null,
    val swapBilateralDiePct: Double? = null,
    val swapPowerFactor: Double? = null,
    val autoSwapTriggerTag: String? = null,
    val swapActivatedAmount: Double = 0.0,
    val swapUnwindCostUsd: Double = 0.0,
    val moduleBadges: List<String> = emptyList(),
    val ministerTag: String? = null,
    val timestampText: String
)

data class SessionStats(
    val totalRolls: Int = 0,
    val minReserves: Double = 100.0,
    val maxReserves: Double = 100.0,
    val minExchange: Double = 20.0,
    val maxExchange: Double = 20.0,
    val netReservesPct: Double = 0.0,
    val netExchangePct: Double = 0.0,
    val avgReserves: Double = 100.0,
    val avgExchange: Double = 20.0,
    val reservesVolatility: Double = 0.0,
    val exchangeVolatility: Double = 0.0,
    val reservesPositiveRatePct: Double = 0.0,
    val reservesStreak: Int = 0,
    val exchangeStreak: Int = 0,
    val observedCorrelation: Double? = null
)

data class SimulatorUiState(
    val config: DiceConfig = DiceConfig(),
    val currentReserves: Double = 100.0,
    val currentExchangeRate: Double = 20.0,
    val currentParallelExchangeRate: Double = 20.0,
    val currentExchangeGapPct: Double = 0.0,
    val currentLiquidityFactor: Double = 1.0,
    val currentLiquidityCapUsd: Double = 5.0,
    val previewLiquidityFactor: Double? = null,
    val currentInterestRatePct: Double = 15.0,
    val previewRateDieValue: Double? = null,
    val lastRateDieValue: Double? = null,
    val currentEmbiBps: Int = MonetaryPolicyMath.BASE_EMBI_BPS,
    val lastEmbiDelta: Int = 0,
    val lastAdhesionPct: Int? = null,
    val lastRolloverRefinancedUsd: Double = 0.0,
    val lastRolloverCashPaidUsd: Double = 0.0,
    val lastReservesDelta: Double = 0.0,
    val lastExchangeDelta: Double = 0.0,
    val lastExchangeCouplingDelta: Double = 0.0,
    val lastCrawlingPegDelta: Double = 0.0,
    val previewCrawlingPegDieValue: Double? = null,
    val lastCrawlingPegDieValue: Double? = null,
    val lastCrawlingPegRegime: String? = null,
    val lastRollWasSwap: Boolean = false,
    val lastReservesDieValue: Double? = null,
    val lastExchangeDieValue: Double? = null,
    val previewReservesDieValue: Double? = null,
    val previewExchangeDieValue: Double? = null,
    val reservesHitFloor: Boolean = false,
    val exchangeHitFloor: Boolean = false,
    val isCriticalReserves: Boolean = false,
    val swapsRemaining: Int = 3,
    val activeDebts: List<DebtInstrument> = emptyList(),
    val totalDebt: Double = 0.0,
    val totalDebtIssued: Double = 0.0,
    val totalDebtPaid: Double = 0.0,
    val autoDebtCooldownRolls: Int = 0,
    val debtToReservesRatioPct: Double = 0.0,
    val isAutoDebtAtRatioCap: Boolean = false,
    val currentDebtReservesBias: Double = 0.0,
    val currentDebtExchangeBias: Double = 0.0,
    val currentBillQuote: DebtQuote = MonetaryPolicyMath.quoteDebt(
        type = DebtInstrumentType.BILL,
        activeDebtCount = 0,
        totalActiveDebt = 0.0,
        currentReserves = 100.0,
        interestRatePct = 15.0,
        embiBps = MonetaryPolicyMath.BASE_EMBI_BPS
    ),
    val currentBondQuote: DebtQuote = MonetaryPolicyMath.quoteDebt(
        type = DebtInstrumentType.BOND,
        activeDebtCount = 0,
        totalActiveDebt = 0.0,
        currentReserves = 100.0,
        interestRatePct = 15.0,
        embiBps = MonetaryPolicyMath.BASE_EMBI_BPS
    ),
    val debtChartPoints: List<DebtChartPoint> = listOf(DebtChartPoint(0, 0.0, 0.0, 0.0)),
    val lastDebtEventNote: String? = null,
    val selectedSwapCurrency: AmericasCurrency = AmericasCurrencyCatalog.defaultCurrency,
    val activeCurrencySwaps: List<ActiveCurrencySwap> = emptyList(),
    val autoSwapCooldownRolls: Int = 0,
    val activeSwapReservesUsd: Double = 0.0,
    val totalSwapActivatedUsd: Double = 0.0,
    val totalSwapPaidOffUsd: Double = 0.0,
    val swapChartPoints: List<SwapChartPoint> = listOf(SwapChartPoint(0, 0.0, 0.0, 0.0)),
    val topSwapCountries: List<SwapCountryUsage> = emptyList(),
    val lastBilateralDiePct: Double? = null,
    val previewSwapPowerFactor: Double? = null,
    val lastSwapPowerFactor: Double? = null,
    val negativeReservesDieStreak: Int = 0,
    val lastAutoSwapTriggerTag: String? = null,
    val lastSwapCountryLabel: String? = null,
    val lastCurrencySwapNote: String? = null,
    val isCurrencyPickerOpen: Boolean = false,
    val isRolling: Boolean = false,
    val isAutoRolling: Boolean = false,
    val chartMode: ChartSeriesMode = ChartSeriesMode.BOTH,
    val chartPoints: List<ChartPoint> = listOf(ChartPoint(0, 100.0, 20.0, 20.0)),
    val analyticsChartPoints: List<AnalyticsChartPoint> = listOf(
        AnalyticsMath.createInitialPoint(DiceConfig(), DiceModulesMemoryState())
    ),
    val rollHistory: List<RollRecord> = emptyList(),
    val stats: SessionStats = SessionStats(),
    val isConfigSheetOpen: Boolean = false,
    val diceModulesMemory: DiceModulesMemoryState = DiceModulesMemoryState(),
    val monteCarlo: MonteCarloUiState = MonteCarloUiState(),
    val ministerSession: MinisterSessionState = MinisterSessionState()
)
