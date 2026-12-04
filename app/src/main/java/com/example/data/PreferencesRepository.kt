package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AmericasCurrencyCatalog
import com.example.model.AmericasRegionFilter
import com.example.model.AutoSpeed
import com.example.model.CepoLevel
import com.example.model.CouplingStrength
import com.example.model.CrawlingPegMode
import com.example.model.DiceConfig
import com.example.model.DiceModulesConfig
import com.example.model.ImpactMode
import com.example.model.InterestRateMode
import com.example.model.MinisterPolicyEngine
import com.example.model.MinisterProfile
import com.example.model.MinisterTermLength
import com.example.model.MonetaryPolicyMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.simulatorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "simulator_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val RESERVES_MIN = doublePreferencesKey("reserves_min")
        val RESERVES_MAX = doublePreferencesKey("reserves_max")
        val EXCHANGE_MIN = doublePreferencesKey("exchange_min")
        val EXCHANGE_MAX = doublePreferencesKey("exchange_max")
        val INITIAL_RESERVES = doublePreferencesKey("initial_reserves")
        val INITIAL_EXCHANGE = doublePreferencesKey("initial_exchange")
        val IMPACT_MODE = stringPreferencesKey("impact_mode")
        val AUTO_SPEED = stringPreferencesKey("auto_speed")
        val COUPLING_STRENGTH = stringPreferencesKey("coupling_strength")
        val CRITICAL_RESERVES_THRESHOLD = doublePreferencesKey("critical_reserves_threshold")
        val CRAWLING_PEG_STEP = doublePreferencesKey("crawling_peg_step")
        val CRAWLING_PEG_MODE = stringPreferencesKey("crawling_peg_mode")
        val CRAWLING_PEG_DIE_MIN = doublePreferencesKey("crawling_peg_die_min")
        val CRAWLING_PEG_DIE_MAX = doublePreferencesKey("crawling_peg_die_max")
        val AUTO_CB_INTERVENTION = booleanPreferencesKey("auto_cb_intervention")
        val AUTO_CB_DEBT = booleanPreferencesKey("auto_cb_debt")
        val AUTO_ROLLOVER_ENABLED = booleanPreferencesKey("auto_rollover_enabled")
        val INTEREST_RATE_TIER = stringPreferencesKey("interest_rate_tier")
        val INTEREST_RATE_MODE = stringPreferencesKey("interest_rate_mode")
        val INTEREST_RATE_PCT = doublePreferencesKey("interest_rate_pct")
        val RATE_DIE_MIN = doublePreferencesKey("rate_die_min")
        val RATE_DIE_MAX = doublePreferencesKey("rate_die_max")
        val CEPO_LEVEL = stringPreferencesKey("cepo_level")
        val EXCHANGE_BAND_ENABLED = booleanPreferencesKey("exchange_band_enabled")
        val EXCHANGE_BAND_FLOOR = doublePreferencesKey("exchange_band_floor")
        val EXCHANGE_BAND_CEILING = doublePreferencesKey("exchange_band_ceiling")
        val SELECTED_SWAP_REGION = stringPreferencesKey("selected_swap_region")
        val SELECTED_SWAP_CURRENCY_ID = stringPreferencesKey("selected_swap_currency_id")
        val AUTO_REGIONAL_SWAP = booleanPreferencesKey("auto_regional_swap")
        val DICE_MODULES_FLAGS = stringPreferencesKey("dice_modules_flags")
        val ACTIVE_MINISTER = stringPreferencesKey("active_minister")
        val MINISTER_TERM_ROUNDS = intPreferencesKey("minister_term_rounds")
    }

    val configFlow: Flow<DiceConfig> = context.simulatorDataStore.data.map { prefs ->
        val default = DiceConfig()
        val rawResMin = prefs[Keys.RESERVES_MIN] ?: default.reservesMin
        val rawResMax = prefs[Keys.RESERVES_MAX] ?: default.reservesMax
        val rawFxMin = prefs[Keys.EXCHANGE_MIN] ?: default.exchangeMin
        val rawFxMax = prefs[Keys.EXCHANGE_MAX] ?: default.exchangeMax

        val resMin = minOf(rawResMin, rawResMax)
        val resMax = maxOf(rawResMin, rawResMax)
        val fxMin = minOf(rawFxMin, rawFxMax)
        val fxMax = maxOf(rawFxMin, rawFxMax)

        val initialReserves = (prefs[Keys.INITIAL_RESERVES] ?: default.initialReserves).coerceAtLeast(1.0)
        val initialExchange = (prefs[Keys.INITIAL_EXCHANGE] ?: default.initialExchangeRate).coerceAtLeast(0.01)
        val impactMode = prefs[Keys.IMPACT_MODE]?.let {
            runCatching { ImpactMode.valueOf(it) }.getOrNull()
        } ?: default.impactMode
        val autoSpeed = prefs[Keys.AUTO_SPEED]?.let {
            runCatching { AutoSpeed.valueOf(it) }.getOrNull()
        } ?: default.autoSpeed
        val couplingStrength = prefs[Keys.COUPLING_STRENGTH]?.let {
            runCatching { CouplingStrength.valueOf(it) }.getOrNull()
        } ?: default.couplingStrength
        val criticalThreshold = (prefs[Keys.CRITICAL_RESERVES_THRESHOLD] ?: default.criticalReservesThreshold)
            .coerceAtLeast(0.0)
        val crawlingPeg = prefs[Keys.CRAWLING_PEG_STEP] ?: default.crawlingPegStep
        val crawlingPegMode = prefs[Keys.CRAWLING_PEG_MODE]?.let {
            runCatching { CrawlingPegMode.valueOf(it) }.getOrNull()
        } ?: default.crawlingPegMode
        val rawPegDieMin = (prefs[Keys.CRAWLING_PEG_DIE_MIN] ?: default.crawlingPegDieMin).coerceIn(0.0, 10.0)
        val rawPegDieMax = (prefs[Keys.CRAWLING_PEG_DIE_MAX] ?: default.crawlingPegDieMax).coerceIn(0.0, 10.0)
        val pegDieMin = minOf(rawPegDieMin, rawPegDieMax)
        val pegDieMax = maxOf(rawPegDieMin, rawPegDieMax)
        val autoCb = prefs[Keys.AUTO_CB_INTERVENTION] ?: default.autoCentralBankIntervention
        val autoCbDebt = prefs[Keys.AUTO_CB_DEBT] ?: default.autoCentralBankDebt
        val autoRollover = prefs[Keys.AUTO_ROLLOVER_ENABLED] ?: default.autoRolloverEnabled
        val rateMode = prefs[Keys.INTEREST_RATE_MODE]?.let {
            runCatching { InterestRateMode.valueOf(it) }.getOrNull()
        } ?: default.interestRateMode
        val legacyRate = when (prefs[Keys.INTEREST_RATE_TIER]) {
            "LOW_0" -> 0.0
            "NEUTRAL_15" -> 15.0
            "TIGHT_35" -> 35.0
            "CRISIS_60" -> 60.0
            else -> default.interestRatePct
        }
        val ratePct = MonetaryPolicyMath.clampInterestRate(prefs[Keys.INTEREST_RATE_PCT] ?: legacyRate)
        val rawRateDieMin = MonetaryPolicyMath.clampInterestRate(prefs[Keys.RATE_DIE_MIN] ?: default.rateDieMin)
        val rawRateDieMax = MonetaryPolicyMath.clampInterestRate(prefs[Keys.RATE_DIE_MAX] ?: default.rateDieMax)
        val rateDieMin = minOf(rawRateDieMin, rawRateDieMax)
        val rateDieMax = maxOf(rawRateDieMin, rawRateDieMax)
        val cepoLevel = prefs[Keys.CEPO_LEVEL]?.let {
            runCatching { CepoLevel.valueOf(it) }.getOrNull()
        } ?: default.cepoLevel
        val bandEnabled = prefs[Keys.EXCHANGE_BAND_ENABLED] ?: default.exchangeBandEnabled
        val rawBandFloor = (prefs[Keys.EXCHANGE_BAND_FLOOR] ?: default.exchangeBandFloor).coerceAtLeast(0.01)
        val rawBandCeiling = (prefs[Keys.EXCHANGE_BAND_CEILING] ?: default.exchangeBandCeiling).coerceAtLeast(0.02)
        val bandFloor = minOf(rawBandFloor, rawBandCeiling)
        val bandCeiling = maxOf(rawBandFloor, rawBandCeiling)
        val swapRegion = prefs[Keys.SELECTED_SWAP_REGION]?.let {
            runCatching { AmericasRegionFilter.valueOf(it) }.getOrNull()
        } ?: default.selectedSwapRegion
        val swapCurrencyId = prefs[Keys.SELECTED_SWAP_CURRENCY_ID]
            ?.let { AmericasCurrencyCatalog.findById(it).id }
            ?: default.selectedSwapCurrencyId
        val autoRegionalSwap = prefs[Keys.AUTO_REGIONAL_SWAP] ?: default.autoRegionalSwap
        val diceModules = DiceModulesConfig.decodeFlags(prefs[Keys.DICE_MODULES_FLAGS])
        val activeMinister = MinisterProfile.fromId(prefs[Keys.ACTIVE_MINISTER])
        val ministerTermRounds = (prefs[Keys.MINISTER_TERM_ROUNDS] ?: default.ministerTermRounds)
            .coerceIn(MinisterTermLength.SHORT.rounds, 30)

        val baseConfig = DiceConfig(
            reservesMin = resMin,
            reservesMax = resMax,
            exchangeMin = fxMin,
            exchangeMax = fxMax,
            initialReserves = initialReserves,
            initialExchangeRate = initialExchange,
            impactMode = impactMode,
            autoSpeed = autoSpeed,
            couplingStrength = couplingStrength,
            criticalReservesThreshold = criticalThreshold,
            crawlingPegStep = crawlingPeg,
            crawlingPegMode = crawlingPegMode,
            crawlingPegDieMin = pegDieMin,
            crawlingPegDieMax = pegDieMax,
            autoCentralBankIntervention = autoCb,
            autoCentralBankDebt = autoCbDebt,
            autoRolloverEnabled = autoRollover,
            interestRateMode = rateMode,
            interestRatePct = ratePct,
            rateDieMin = rateDieMin,
            rateDieMax = rateDieMax,
            cepoLevel = cepoLevel,
            exchangeBandEnabled = bandEnabled,
            exchangeBandFloor = bandFloor,
            exchangeBandCeiling = bandCeiling,
            selectedSwapRegion = swapRegion,
            selectedSwapCurrencyId = swapCurrencyId,
            autoRegionalSwap = autoRegionalSwap,
            diceModules = diceModules,
            activeMinister = activeMinister,
            ministerTermRounds = ministerTermRounds
        )
        MinisterPolicyEngine.enforceLockedConfig(baseConfig, activeMinister, initialExchange)
    }

    suspend fun saveConfig(config: DiceConfig) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.RESERVES_MIN] = config.reservesMin
            prefs[Keys.RESERVES_MAX] = config.reservesMax
            prefs[Keys.EXCHANGE_MIN] = config.exchangeMin
            prefs[Keys.EXCHANGE_MAX] = config.exchangeMax
            prefs[Keys.INITIAL_RESERVES] = config.initialReserves
            prefs[Keys.INITIAL_EXCHANGE] = config.initialExchangeRate
            prefs[Keys.IMPACT_MODE] = config.impactMode.name
            prefs[Keys.AUTO_SPEED] = config.autoSpeed.name
            prefs[Keys.COUPLING_STRENGTH] = config.couplingStrength.name
            prefs[Keys.CRITICAL_RESERVES_THRESHOLD] = config.criticalReservesThreshold
            prefs[Keys.CRAWLING_PEG_STEP] = config.crawlingPegStep
            prefs[Keys.CRAWLING_PEG_MODE] = config.crawlingPegMode.name
            prefs[Keys.CRAWLING_PEG_DIE_MIN] = config.crawlingPegDieMin
            prefs[Keys.CRAWLING_PEG_DIE_MAX] = config.crawlingPegDieMax
            prefs[Keys.AUTO_CB_INTERVENTION] = config.autoCentralBankIntervention
            prefs[Keys.AUTO_CB_DEBT] = config.autoCentralBankDebt
            prefs[Keys.AUTO_ROLLOVER_ENABLED] = config.autoRolloverEnabled
            prefs[Keys.INTEREST_RATE_MODE] = config.interestRateMode.name
            prefs[Keys.INTEREST_RATE_PCT] = config.interestRatePct
            prefs[Keys.RATE_DIE_MIN] = config.rateDieMin
            prefs[Keys.RATE_DIE_MAX] = config.rateDieMax
            prefs[Keys.CEPO_LEVEL] = config.cepoLevel.name
            prefs[Keys.EXCHANGE_BAND_ENABLED] = config.exchangeBandEnabled
            prefs[Keys.EXCHANGE_BAND_FLOOR] = config.exchangeBandFloor
            prefs[Keys.EXCHANGE_BAND_CEILING] = config.exchangeBandCeiling
            prefs[Keys.SELECTED_SWAP_REGION] = config.selectedSwapRegion.name
            prefs[Keys.SELECTED_SWAP_CURRENCY_ID] = config.selectedSwapCurrencyId
            prefs[Keys.AUTO_REGIONAL_SWAP] = config.autoRegionalSwap
            prefs[Keys.DICE_MODULES_FLAGS] = config.diceModules.encodeFlags()
            prefs[Keys.ACTIVE_MINISTER] = config.activeMinister.id
            prefs[Keys.MINISTER_TERM_ROUNDS] = config.ministerTermRounds
        }
    }

    suspend fun updateAutoSpeed(speed: AutoSpeed) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.AUTO_SPEED] = speed.name
        }
    }

    suspend fun updateAutoCentralBank(enabled: Boolean) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.AUTO_CB_INTERVENTION] = enabled
        }
    }

    suspend fun updateAutoCentralBankDebt(enabled: Boolean) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.AUTO_CB_DEBT] = enabled
        }
    }

    suspend fun updateAutoRolloverEnabled(enabled: Boolean) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.AUTO_ROLLOVER_ENABLED] = enabled
        }
    }

    suspend fun updateInterestRateMode(mode: InterestRateMode) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.INTEREST_RATE_MODE] = mode.name
        }
    }

    suspend fun updateInterestRatePct(ratePct: Double) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.INTEREST_RATE_PCT] = MonetaryPolicyMath.clampInterestRate(ratePct)
        }
    }

    suspend fun updateCepoLevel(level: CepoLevel) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.CEPO_LEVEL] = level.name
        }
    }

    suspend fun updateExchangeBandEnabled(enabled: Boolean) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.EXCHANGE_BAND_ENABLED] = enabled
        }
    }

    suspend fun updateSelectedSwapRegion(region: AmericasRegionFilter) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.SELECTED_SWAP_REGION] = region.name
        }
    }

    suspend fun updateSelectedSwapCurrencyId(currencyId: String) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.SELECTED_SWAP_CURRENCY_ID] = currencyId
        }
    }

    suspend fun updateAutoRegionalSwap(enabled: Boolean) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.AUTO_REGIONAL_SWAP] = enabled
        }
    }

    suspend fun updateCrawlingPegMode(mode: CrawlingPegMode) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.CRAWLING_PEG_MODE] = mode.name
        }
    }

    suspend fun updateDiceModules(modules: DiceModulesConfig) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.DICE_MODULES_FLAGS] = modules.encodeFlags()
        }
    }

    suspend fun updateActiveMinister(profile: MinisterProfile, termRounds: Int) {
        context.simulatorDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_MINISTER] = profile.id
            prefs[Keys.MINISTER_TERM_ROUNDS] = termRounds
        }
    }
}
