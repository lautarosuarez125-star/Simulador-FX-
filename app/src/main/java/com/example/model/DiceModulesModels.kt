package com.example.model

enum class HarvestPhase(val label: String, val shortTag: String, val dieBias: Double) {
    GROSS_HARVEST("Cosecha Gruesa", "Gruesa", 2.50),
    FINE_HARVEST("Cosecha Fina", "Fina", 1.00),
    BRIDGE("Trim. Puente", "Puente", -1.25),
    DROUGHT("Sequía / Estrés", "Sequía", -2.75);

    fun next(): HarvestPhase {
        val entries = entries
        return entries[(ordinal + 1) % entries.size]
    }
}

enum class DiceModuleDomain(val label: String) {
    RESERVES("Reservas Internacionales"),
    EXCHANGE("Tipo de Cambio")
}

enum class DiceModuleId(
    val domain: DiceModuleDomain,
    val title: String,
    val diceMechanismSummary: String,
    val shortBadge: String
) {
    // 10 Reserves Dice Mechanics
    HARVEST_SEASONALITY(
        DiceModuleDomain.RESERVES,
        "1. Cosecha y Estacionalidad (4 Fases)",
        "Dado 1 rota por Gruesa, Fina, Puente y Sequía ajustando su sesgo.",
        "COSECHA"
    ),
    SNOWBALL_RUN(
        DiceModuleDomain.RESERVES,
        "2. Bola de Nieve por Corrida",
        "Rachas negativas o umbral crítico mutan D1 a multiplicadores ×1,25–×2,1.",
        "SNOWBALL"
    ),
    GOLD_SDR_MONETIZATION(
        DiceModuleDomain.RESERVES,
        "3. Dado de Oro y DEG",
        "Mini-dado revalúa tenencia no líquida; puedes monetizarla con un dado.",
        "ORO/DEG"
    ),
    DOLLAR_RESERVE_REQ(
        DiceModuleDomain.RESERVES,
        "4. Encaje Bancario en USD",
        "Dado de confianza [10%–40%] amortigua caídas o amplifica retiros.",
        "ENCAJE"
    ),
    CONDITIONAL_REPATRIATION(
        DiceModuleDomain.RESERVES,
        "5. Blanqueo Condicional",
        "Tras 3 tiradas estables, desbloquea dado extraordinario de ingresos.",
        "BLANQUEO"
    ),
    ENERGY_CLIMATE_BALANCE(
        DiceModuleDomain.RESERVES,
        "6. Balanza Energética y Clima",
        "Dado externo de commodities suma o drena divisas antes de D1.",
        "ENERGÍA"
    ),
    TARGET_AUDIT_DISBURSEMENT(
        DiceModuleDomain.RESERVES,
        "7. Meta 5t y Dado de Auditoría",
        "Fija meta de acumulación; al 5° tiro lanza dado de desembolso.",
        "META 5T"
    ),
    NET_VS_GROSS_QUALITY(
        DiceModuleDomain.RESERVES,
        "8. Dual Netas vs. Brutas",
        "Dado de calidad separa cada ingreso en % genuino y % transitorio.",
        "CALIDAD"
    ),
    WEIGHTED_BLACK_SWAN(
        DiceModuleDomain.RESERVES,
        "9. Cisne Negro Ponderado (D12)",
        "Dado de 12 caras con 2 extremos (±18); el desequilibrio eleva el riesgo.",
        "CISNE D12"
    ),
    SOVEREIGN_MULLIGAN(
        DiceModuleDomain.RESERVES,
        "10. Mulligan Soberano (Re-tiro D1)",
        "Permite relanzar un D1 negativo pagando recorte de techo por 3 rondas.",
        "MULLIGAN"
    ),

    // 10 FX Dice Mechanics
    OVERSHOOTING_REVERSION(
        DiceModuleDomain.EXCHANGE,
        "11. Overshooting y Reversión",
        "Saltos extremos de D2 activan 2 rondas de dado corrector inverso.",
        "REVERSIÓN"
    ),
    REM_EXPECTATIONS_ANCHOR(
        DiceModuleDomain.EXCHANGE,
        "12. Consenso REM y Sorpresa",
        "Dado previo fija expectativa; sorprenderla amplifica volatilidad futura.",
        "REM"
    ),
    CARRY_TRADE_ELEVATOR(
        DiceModuleDomain.EXCHANGE,
        "13. Carry Trade (Escalera/Ascensor)",
        "Tasa alta aprecia suave; dado 1/8 puede desarmar todo de golpe.",
        "CARRY"
    ),
    CCL_BOND_ARBITRAGE(
        DiceModuleDomain.EXCHANGE,
        "14. Arbitraje CCL y Bonos",
        "Dado exclusivo de brecha financiera según riesgo país y liquidez.",
        "CCL"
    ),
    PASS_THROUGH_PRICES(
        DiceModuleDomain.EXCHANGE,
        "15. Pass-Through a Precios (TCR)",
        "Dado traslada subas a inflación creando sesgo mínimo de competitividad.",
        "PASS-THRU"
    ),
    MARKET_DEPTH_SLIPPAGE(
        DiceModuleDomain.EXCHANGE,
        "16. Profundidad de Rueda",
        "Dado de volumen [0,5×–1,5×]: rueda seca multiplica saltos de D2.",
        "PROFUND."
    ),
    FUTURES_ROFEX_HEDGE(
        DiceModuleDomain.EXCHANGE,
        "17. Futuros ROFEX (Cobertura 3t)",
        "Lanza dado futuro a 3 rondas que compensa desvíos spot al vencer.",
        "ROFEX"
    ),
    PRE_EVENT_DOLLARIZATION(
        DiceModuleDomain.EXCHANGE,
        "18. Dolarización Pre-Evento (8t)",
        "En rondas 7–8 de cada ciclo, duplica peso alcista y comprime bajas.",
        "PRE-EVENTO"
    ),
    GLOBAL_DXY_BASKET(
        DiceModuleDomain.EXCHANGE,
        "19. Canasta Global DXY / Socios",
        "Dado exógeno del dólar global presiona a D2 sin importar reservas.",
        "DXY"
    ),
    FLOAT_SPRING_ASYMMETRY(
        DiceModuleDomain.EXCHANGE,
        "20. Resorte de Flotación",
        "En extremos ±22% elimina caras neutras y rebota fuerte al centro.",
        "RESORTE"
    )
}

data class DiceModulesConfig(
    // 10 Reserves
    val harvestSeasonalityEnabled: Boolean = false,
    val snowballRunEnabled: Boolean = false,
    val goldSdrEnabled: Boolean = false,
    val dollarReserveReqEnabled: Boolean = false,
    val conditionalRepatriationEnabled: Boolean = false,
    val energyClimateEnabled: Boolean = false,
    val targetAuditEnabled: Boolean = false,
    val netVsGrossQualityEnabled: Boolean = false,
    val weightedBlackSwanEnabled: Boolean = false,
    val sovereignMulliganEnabled: Boolean = false,
    // 10 FX
    val overshootingReversionEnabled: Boolean = false,
    val remExpectationsEnabled: Boolean = false,
    val carryTradeEnabled: Boolean = false,
    val cclArbitrageEnabled: Boolean = false,
    val passThroughEnabled: Boolean = false,
    val marketDepthEnabled: Boolean = false,
    val futuresRofexEnabled: Boolean = false,
    val preEventCycleEnabled: Boolean = false,
    val globalDxyEnabled: Boolean = false,
    val floatSpringEnabled: Boolean = false
) {
    fun isEnabled(id: DiceModuleId): Boolean = when (id) {
        DiceModuleId.HARVEST_SEASONALITY -> harvestSeasonalityEnabled
        DiceModuleId.SNOWBALL_RUN -> snowballRunEnabled
        DiceModuleId.GOLD_SDR_MONETIZATION -> goldSdrEnabled
        DiceModuleId.DOLLAR_RESERVE_REQ -> dollarReserveReqEnabled
        DiceModuleId.CONDITIONAL_REPATRIATION -> conditionalRepatriationEnabled
        DiceModuleId.ENERGY_CLIMATE_BALANCE -> energyClimateEnabled
        DiceModuleId.TARGET_AUDIT_DISBURSEMENT -> targetAuditEnabled
        DiceModuleId.NET_VS_GROSS_QUALITY -> netVsGrossQualityEnabled
        DiceModuleId.WEIGHTED_BLACK_SWAN -> weightedBlackSwanEnabled
        DiceModuleId.SOVEREIGN_MULLIGAN -> sovereignMulliganEnabled
        DiceModuleId.OVERSHOOTING_REVERSION -> overshootingReversionEnabled
        DiceModuleId.REM_EXPECTATIONS_ANCHOR -> remExpectationsEnabled
        DiceModuleId.CARRY_TRADE_ELEVATOR -> carryTradeEnabled
        DiceModuleId.CCL_BOND_ARBITRAGE -> cclArbitrageEnabled
        DiceModuleId.PASS_THROUGH_PRICES -> passThroughEnabled
        DiceModuleId.MARKET_DEPTH_SLIPPAGE -> marketDepthEnabled
        DiceModuleId.FUTURES_ROFEX_HEDGE -> futuresRofexEnabled
        DiceModuleId.PRE_EVENT_DOLLARIZATION -> preEventCycleEnabled
        DiceModuleId.GLOBAL_DXY_BASKET -> globalDxyEnabled
        DiceModuleId.FLOAT_SPRING_ASYMMETRY -> floatSpringEnabled
    }

    fun withModule(id: DiceModuleId, enabled: Boolean): DiceModulesConfig = when (id) {
        DiceModuleId.HARVEST_SEASONALITY -> copy(harvestSeasonalityEnabled = enabled)
        DiceModuleId.SNOWBALL_RUN -> copy(snowballRunEnabled = enabled)
        DiceModuleId.GOLD_SDR_MONETIZATION -> copy(goldSdrEnabled = enabled)
        DiceModuleId.DOLLAR_RESERVE_REQ -> copy(dollarReserveReqEnabled = enabled)
        DiceModuleId.CONDITIONAL_REPATRIATION -> copy(conditionalRepatriationEnabled = enabled)
        DiceModuleId.ENERGY_CLIMATE_BALANCE -> copy(energyClimateEnabled = enabled)
        DiceModuleId.TARGET_AUDIT_DISBURSEMENT -> copy(targetAuditEnabled = enabled)
        DiceModuleId.NET_VS_GROSS_QUALITY -> copy(netVsGrossQualityEnabled = enabled)
        DiceModuleId.WEIGHTED_BLACK_SWAN -> copy(weightedBlackSwanEnabled = enabled)
        DiceModuleId.SOVEREIGN_MULLIGAN -> copy(sovereignMulliganEnabled = enabled)
        DiceModuleId.OVERSHOOTING_REVERSION -> copy(overshootingReversionEnabled = enabled)
        DiceModuleId.REM_EXPECTATIONS_ANCHOR -> copy(remExpectationsEnabled = enabled)
        DiceModuleId.CARRY_TRADE_ELEVATOR -> copy(carryTradeEnabled = enabled)
        DiceModuleId.CCL_BOND_ARBITRAGE -> copy(cclArbitrageEnabled = enabled)
        DiceModuleId.PASS_THROUGH_PRICES -> copy(passThroughEnabled = enabled)
        DiceModuleId.MARKET_DEPTH_SLIPPAGE -> copy(marketDepthEnabled = enabled)
        DiceModuleId.FUTURES_ROFEX_HEDGE -> copy(futuresRofexEnabled = enabled)
        DiceModuleId.PRE_EVENT_DOLLARIZATION -> copy(preEventCycleEnabled = enabled)
        DiceModuleId.GLOBAL_DXY_BASKET -> copy(globalDxyEnabled = enabled)
        DiceModuleId.FLOAT_SPRING_ASYMMETRY -> copy(floatSpringEnabled = enabled)
    }

    fun activeCount(): Int = DiceModuleId.entries.count { isEnabled(it) }

    fun activeReservesCount(): Int = DiceModuleId.entries.count {
        it.domain == DiceModuleDomain.RESERVES && isEnabled(it)
    }

    fun activeExchangeCount(): Int = DiceModuleId.entries.count {
        it.domain == DiceModuleDomain.EXCHANGE && isEnabled(it)
    }

    fun encodeFlags(): String = DiceModuleId.entries.joinToString(",") {
        "${it.name}:${if (isEnabled(it)) 1 else 0}"
    }

    companion object {
        val AllOff = DiceModulesConfig()

        val AllOn = DiceModulesConfig(
            harvestSeasonalityEnabled = true,
            snowballRunEnabled = true,
            goldSdrEnabled = true,
            dollarReserveReqEnabled = true,
            conditionalRepatriationEnabled = true,
            energyClimateEnabled = true,
            targetAuditEnabled = true,
            netVsGrossQualityEnabled = true,
            weightedBlackSwanEnabled = true,
            sovereignMulliganEnabled = true,
            overshootingReversionEnabled = true,
            remExpectationsEnabled = true,
            carryTradeEnabled = true,
            cclArbitrageEnabled = true,
            passThroughEnabled = true,
            marketDepthEnabled = true,
            futuresRofexEnabled = true,
            preEventCycleEnabled = true,
            globalDxyEnabled = true,
            floatSpringEnabled = true
        )

        val CoreWave = DiceModulesConfig(
            harvestSeasonalityEnabled = true,
            snowballRunEnabled = true,
            goldSdrEnabled = true,
            overshootingReversionEnabled = true,
            carryTradeEnabled = true,
            marketDepthEnabled = true
        )

        val RunCrisisPack = DiceModulesConfig(
            harvestSeasonalityEnabled = true,
            snowballRunEnabled = true,
            dollarReserveReqEnabled = true,
            weightedBlackSwanEnabled = true,
            sovereignMulliganEnabled = true,
            overshootingReversionEnabled = true,
            cclArbitrageEnabled = true,
            preEventCycleEnabled = true
        )

        val CarryMarketPack = DiceModulesConfig(
            goldSdrEnabled = true,
            conditionalRepatriationEnabled = true,
            targetAuditEnabled = true,
            netVsGrossQualityEnabled = true,
            remExpectationsEnabled = true,
            carryTradeEnabled = true,
            passThroughEnabled = true,
            marketDepthEnabled = true,
            futuresRofexEnabled = true,
            globalDxyEnabled = true,
            floatSpringEnabled = true
        )

        fun decodeFlags(encoded: String?): DiceModulesConfig {
            if (encoded.isNullOrBlank()) return AllOff
            var cfg = AllOff
            encoded.split(",").forEach { token ->
                val parts = token.split(":")
                if (parts.size == 2) {
                    val id = runCatching { DiceModuleId.valueOf(parts[0].trim()) }.getOrNull()
                    if (id != null) {
                        cfg = cfg.withModule(id, parts[1].trim() == "1")
                    }
                }
            }
            return cfg
        }
    }
}

data class DiceModulesMemoryState(
    val harvestPhase: HarvestPhase = HarvestPhase.GROSS_HARVEST,
    val lastSnowballMultiplier: Double = 1.0,
    val goldSdrHoldingsUsd: Double = 25.0,
    val lastGoldRevalPct: Double? = null,
    val lastReserveReqPct: Int? = null,
    val stableRollsStreak: Int = 0,
    val lastRepatriationUsd: Double = 0.0,
    val lastEnergyShockUsd: Double = 0.0,
    val targetGoalUsd: Double = 10.0,
    val targetRollsRemaining: Int = 5,
    val targetProgressUsd: Double = 0.0,
    val lastTargetAuditNote: String? = null,
    val transitoryReservesUsd: Double = 0.0,
    val lastGenuineQualityPct: Int? = null,
    val lastBlackSwanUsd: Double = 0.0,
    val canUseMulligan: Boolean = false,
    val mulliganPenaltyRounds: Int = 0,
    val lastPreMulliganResDie: Double? = null,
    val lastPreMulliganReserves: Double? = null,
    val overshootingReversionRounds: Int = 0,
    val lastOvershootingAdj: Double = 0.0,
    val remExpectedFxDie: Double = 0.0,
    val remVolatilityMultiplier: Double = 1.0,
    val lastRemSurpriseTag: String? = null,
    val carryAccumulatedGain: Double = 0.0,
    val lastCarryEventTag: String? = null,
    val lastCclGapDeltaPct: Double = 0.0,
    val lastPassThroughPct: Int? = null,
    val passThroughFxBias: Double = 0.0,
    val lastMarketDepthFactor: Double = 1.0,
    val activeFuturesAnchorFx: Double? = null,
    val activeFuturesRoundsLeft: Int = 0,
    val lastFuturesSettlementNote: String? = null,
    val preEventCycleStep: Int = 1,
    val isPreEventActive: Boolean = false,
    val lastGlobalDxyDie: Double? = null,
    val lastFloatSpringAdj: Double = 0.0,
    val lastTriggeredBadges: List<String> = emptyList()
)
