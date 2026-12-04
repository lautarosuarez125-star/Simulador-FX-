package com.example.model

enum class MonteCarloHorizon(val label: String, val rounds: Int) {
    TEN("10t", 10),
    TWENTY("20t", 20),
    THIRTY("30t", 30)
}

enum class MonteCarloSimCount(val label: String, val count: Int) {
    N100("100×", 100),
    N250("250×", 250),
    N500("500×", 500)
}

enum class MonteCarloFocusSeries(val label: String) {
    RESERVES("Reservas"),
    EXCHANGE_RATE("Tipo de Cambio")
}

data class MonteCarloStepStats(
    val stepOffset: Int,
    val resP10: Double,
    val resP50: Double,
    val resP90: Double,
    val fxP10: Double,
    val fxP50: Double,
    val fxP90: Double
)

data class MonteCarloSamplePath(
    val reserves: List<Double>,
    val exchange: List<Double>
)

data class MonteCarloResult(
    val horizonRounds: Int,
    val simCount: Int,
    val generatedAtRollStep: Int,
    val steps: List<MonteCarloStepStats>,
    val samplePaths: List<MonteCarloSamplePath>,
    val criticalReservesProbPct: Double,
    val zeroReservesProbPct: Double,
    val bandCeilingBreachProbPct: Double,
    val medianEmbiBps: Int
)

data class MonteCarloUiState(
    val horizon: MonteCarloHorizon = MonteCarloHorizon.TWENTY,
    val simCount: MonteCarloSimCount = MonteCarloSimCount.N250,
    val focusSeries: MonteCarloFocusSeries = MonteCarloFocusSeries.RESERVES,
    val isRunning: Boolean = false,
    val isStale: Boolean = false,
    val result: MonteCarloResult? = null
)
