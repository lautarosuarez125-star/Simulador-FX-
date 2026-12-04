package com.example.model

enum class PolicyLever(val label: String) {
    INTEREST_RATE_MODE("Modo de tasa"),
    INTEREST_RATE_VALUE("Valor de tasa"),
    CEPO("Cepo cambiario"),
    CRAWLING_PEG("Crawling Peg"),
    EXCHANGE_BAND_TOGGLE("Bandas cambiarias"),
    EXCHANGE_BAND_BOUNDS("Límites de banda"),
    AUTO_CB_INTERVENTION("Intervención BCRA Auto"),
    AUTO_CB_DEBT("Auto-Deuda BCRA")
}

enum class MinisterTermLength(val rounds: Int, val label: String) {
    SHORT(8, "8t"),
    STANDARD(12, "12t"),
    EXTENDED(16, "16t")
}

enum class MinisterProfile(
    val id: String,
    val displayName: String,
    val shortName: String,
    val periodLabel: String,
    val doctrineTitle: String,
    val summary: String,
    val lockSummary: String,
    val statSummary: String,
    val lockedLevers: Set<PolicyLever>
) {
    NONE(
        id = "none",
        displayName = "Gestión Libre",
        shortName = "Libre",
        periodLabel = "Sin Ministro",
        doctrineTitle = "Control Manual Total",
        summary = "Todas las palancas monetarias, cambiarias y de deuda quedan bajo decisión directa del usuario.",
        lockSummary = "Sin bloqueos regulatorios",
        statSummary = "0 modificadores estadísticos",
        lockedLevers = emptySet()
    ),
    CEREIJO(
        id = "cereijo",
        displayName = "Ramón Cereijo",
        shortName = "Cereijo",
        periodLabel = "1946–1952",
        doctrineTitle = "Control Cambiario, Crédito e IAPI",
        summary = "Prioriza crédito real negativo y fuerte control cambiario para sostener la industria interna.",
        lockSummary = "Cepo Fuerte · Tasa -5% fija · Bandas ON · Auto-Deuda OFF",
        statSummary = "+15% D1+ · -20% D2 · +1,2% deriva paralelo · +12 pb EMBI",
        lockedLevers = setOf(
            PolicyLever.CEPO,
            PolicyLever.INTEREST_RATE_MODE,
            PolicyLever.INTEREST_RATE_VALUE,
            PolicyLever.EXCHANGE_BAND_TOGGLE,
            PolicyLever.AUTO_CB_DEBT
        )
    ),
    MARTINEZ_DE_HOZ(
        id = "martinez_de_hoz",
        displayName = "J. A. Martínez de Hoz",
        shortName = "M. de Hoz",
        periodLabel = "1976–1981",
        doctrineTitle = "Tablita Cambiaria y Apertura",
        summary = "Combina pauta devaluatoria preanunciada, apertura cambiaria total, tasa real elevada y financiamiento externo.",
        lockSummary = "Cepo Libre · Peg Fijo 0,35 · Tasa Auto (≥28%) · Auto-Deuda ON",
        statSummary = "-25% D2 · +8% adhesión canje · -10% D1 si deuda > 60% · -25% si D1 < 0 bajo crítico",
        lockedLevers = setOf(
            PolicyLever.CEPO,
            PolicyLever.CRAWLING_PEG,
            PolicyLever.INTEREST_RATE_MODE,
            PolicyLever.AUTO_CB_DEBT
        )
    ),
    CAVALLO(
        id = "cavallo",
        displayName = "Domingo Cavallo",
        shortName = "Cavallo",
        periodLabel = "1991–1996",
        doctrineTitle = "Convertibilidad 1 a 1",
        summary = "Fija una banda cambiaria ultraestrecha sin cepo y con intervención obligatoria, subordinando las reservas a la paridad.",
        lockSummary = "Cepo Libre · Peg 0 · Banda ±2% ON · BCRA Auto ON · Tasa Auto",
        statSummary = "-55% D2 · Brecha → 0% · -22 pb EMBI (+45 pb bajo crítico) · +25% choque D1-",
        lockedLevers = setOf(
            PolicyLever.CEPO,
            PolicyLever.CRAWLING_PEG,
            PolicyLever.EXCHANGE_BAND_TOGGLE,
            PolicyLever.EXCHANGE_BAND_BOUNDS,
            PolicyLever.AUTO_CB_INTERVENTION,
            PolicyLever.INTEREST_RATE_MODE
        )
    ),
    LAVAGNA(
        id = "lavagna",
        displayName = "Roberto Lavagna",
        shortName = "Lavagna",
        periodLabel = "2002–2005",
        doctrineTitle = "Dólar Competitivo y Desendeudamiento",
        summary = "Acumula reservas con compras activas, regula ingresos de corto plazo y reduce el peso progresivo de la deuda.",
        lockSummary = "Cepo Suave · Peg Dado Var. · Auto-Deuda OFF · BCRA Auto ON",
        statSummary = "+1,25 D1 · -25% apreciación D2 · -15% recargo deuda · -18 pb EMBI al pagar",
        lockedLevers = setOf(
            PolicyLever.CEPO,
            PolicyLever.CRAWLING_PEG,
            PolicyLever.AUTO_CB_DEBT,
            PolicyLever.AUTO_CB_INTERVENTION
        )
    );

    companion object {
        fun fromId(id: String?): MinisterProfile {
            if (id.isNullOrBlank()) return NONE
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
                ?: NONE
        }
    }
}

data class MinisterSessionState(
    val profile: MinisterProfile = MinisterProfile.NONE,
    val termLengthRounds: Int = MinisterTermLength.STANDARD.rounds,
    val rollsCompletedInTerm: Int = 0,
    val rollsRemainingInTerm: Int = 0,
    val termNumber: Int = 0,
    val termStartReserves: Double = 100.0,
    val termStartExchangeRate: Double = 20.0,
    val termStartGapPct: Double = 0.0,
    val termStartEmbiBps: Int = MonetaryPolicyMath.BASE_EMBI_BPS,
    val isManagementSheetOpen: Boolean = false,
    val isReelectionPromptOpen: Boolean = false,
    val lastRegulatoryTag: String? = null,
    val lastRegulatoryNote: String? = null
) {
    val isActive: Boolean
        get() = profile != MinisterProfile.NONE

    fun isLeverLocked(lever: PolicyLever): Boolean = profile.lockedLevers.contains(lever)

    fun lockedCount(): Int = profile.lockedLevers.size
}

data class MinisterStatAdjustments(
    val adjustedResDie: Double,
    val adjustedFxDie: Double,
    val parallelExtraDriftPct: Double = 0.0,
    val parallelGapCompressionFactor: Double = 1.0,
    val embiShiftBps: Int = 0,
    val rolloverAdhesionBonusPct: Int = 0,
    val debtSurchargeReliefFactor: Double = 1.0,
    val badgeTag: String? = null,
    val regulatoryNote: String? = null
)
