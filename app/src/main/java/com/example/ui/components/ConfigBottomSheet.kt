package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CouplingStrength
import com.example.model.CrawlingPegMode
import com.example.model.DiceConfig
import com.example.model.DicePresets
import com.example.model.ImpactMode
import com.example.model.MinisterSessionState
import com.example.model.MonetaryPolicyMath
import com.example.model.PolicyLever
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ReservesGold
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TerminalSurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConfigBottomSheet(
    currentConfig: DiceConfig,
    ministerSession: MinisterSessionState = MinisterSessionState(),
    onDismiss: () -> Unit,
    onSave: (DiceConfig, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pegLocked = ministerSession.isLeverLocked(PolicyLever.CRAWLING_PEG)
    val bandBoundsLocked = ministerSession.isLeverLocked(PolicyLever.EXCHANGE_BAND_BOUNDS)
    val ministerAccent = ministerAccentColor(ministerSession.profile)

    var resMinInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.reservesMin))
    }
    var resMaxInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.reservesMax))
    }
    var fxMinInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.exchangeMin))
    }
    var fxMaxInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.exchangeMax))
    }
    var initialResInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.initialReserves))
    }
    var initialFxInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.initialExchangeRate))
    }
    var criticalResInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.criticalReservesThreshold))
    }
    var crawlingPegInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.crawlingPegStep))
    }
    var selectedCrawlingPegMode by remember(currentConfig) {
        mutableStateOf(currentConfig.crawlingPegMode)
    }
    var pegDieMinInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.crawlingPegDieMin))
    }
    var pegDieMaxInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.crawlingPegDieMax))
    }
    var bandFloorInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.exchangeBandFloor))
    }
    var bandCeilingInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableDecimal(currentConfig.exchangeBandCeiling))
    }
    var rateDieMinInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableOneDecimal(currentConfig.rateDieMin))
    }
    var rateDieMaxInput by remember(currentConfig) {
        mutableStateOf(NumberFormatters.formatEditableOneDecimal(currentConfig.rateDieMax))
    }
    var selectedImpactMode by remember(currentConfig) {
        mutableStateOf(currentConfig.impactMode)
    }
    var selectedCoupling by remember(currentConfig) {
        mutableStateOf(currentConfig.couplingStrength)
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun validateAndBuild(): DiceConfig? {
        val resMin = NumberFormatters.parseDecimalInput(resMinInput)
        val resMax = NumberFormatters.parseDecimalInput(resMaxInput)
        val fxMin = NumberFormatters.parseDecimalInput(fxMinInput)
        val fxMax = NumberFormatters.parseDecimalInput(fxMaxInput)
        val parsedInitRes = NumberFormatters.parseDecimalInput(initialResInput)
        val parsedInitFx = NumberFormatters.parseDecimalInput(initialFxInput)
        val parsedCriticalRes = NumberFormatters.parseDecimalInput(criticalResInput)
        val parsedCrawlingPeg = NumberFormatters.parseDecimalInput(crawlingPegInput)
        val parsedPegDieMin = NumberFormatters.parseDecimalInput(pegDieMinInput)
        val parsedPegDieMax = NumberFormatters.parseDecimalInput(pegDieMaxInput)
        val parsedBandFloor = NumberFormatters.parseDecimalInput(bandFloorInput)
        val parsedBandCeiling = NumberFormatters.parseDecimalInput(bandCeilingInput)
        val parsedRateDieMin = NumberFormatters.parseDecimalInput(rateDieMinInput)
        val parsedRateDieMax = NumberFormatters.parseDecimalInput(rateDieMaxInput)

        if (resMin == null || resMax == null || fxMin == null || fxMax == null) {
            errorMessage = "Verifica los límites de los dados. Usa números válidos como -10,00 o 10,00."
            return null
        }
        if (resMin >= resMax) {
            errorMessage = "En Dado 1 (Reservas), el Mínimo debe ser menor que el Máximo."
            return null
        }
        if (fxMin >= fxMax) {
            errorMessage = "En Dado 2 (Tipo de Cambio), el Mínimo debe ser menor que el Máximo."
            return null
        }
        if (parsedInitRes == null || parsedInitRes < 1.0) {
            errorMessage = "Las reservas iniciales deben ser al menos 1,00."
            return null
        }
        if (parsedInitFx == null || parsedInitFx < 0.01) {
            errorMessage = "El tipo de cambio inicial debe ser mayor a 0,01."
            return null
        }
        if (parsedCriticalRes == null || parsedCriticalRes < 0.0) {
            errorMessage = "El umbral crítico de reservas debe ser 0,00 o mayor."
            return null
        }
        if (parsedCrawlingPeg == null) {
            errorMessage = "Ingresa un valor válido para el Crawling Peg (ej. 0,25 o 0,00)."
            return null
        }
        if (parsedPegDieMin == null || parsedPegDieMax == null ||
            parsedPegDieMin < 0.0 || parsedPegDieMax > 10.0 || parsedPegDieMin > parsedPegDieMax
        ) {
            errorMessage = "En Dado de Crawling Peg, el Mínimo y Máximo deben estar entre 0,00 y 10,00 (Mín ≤ Máx)."
            return null
        }
        if (parsedBandFloor == null || parsedBandCeiling == null || parsedBandFloor < 0.01 || parsedBandFloor >= parsedBandCeiling) {
            errorMessage = "En Bandas Cambiarias, el Piso debe ser ≥ 0,01 y menor que el Techo."
            return null
        }
        if (parsedRateDieMin == null || parsedRateDieMax == null ||
            parsedRateDieMin < MonetaryPolicyMath.MIN_INTEREST_RATE ||
            parsedRateDieMax > MonetaryPolicyMath.MAX_INTEREST_RATE ||
            parsedRateDieMin > parsedRateDieMax
        ) {
            errorMessage = "El Dado de Tasa debe estar entre -10,0% y 60,0% (Mín ≤ Máx)."
            return null
        }

        errorMessage = null
        return currentConfig.copy(
            reservesMin = resMin,
            reservesMax = resMax,
            exchangeMin = fxMin,
            exchangeMax = fxMax,
            initialReserves = parsedInitRes,
            initialExchangeRate = parsedInitFx,
            impactMode = selectedImpactMode,
            couplingStrength = selectedCoupling,
            criticalReservesThreshold = parsedCriticalRes,
            crawlingPegStep = parsedCrawlingPeg,
            crawlingPegMode = selectedCrawlingPegMode,
            crawlingPegDieMin = parsedPegDieMin,
            crawlingPegDieMax = parsedPegDieMax,
            rateDieMin = MonetaryPolicyMath.clampInterestRate(parsedRateDieMin),
            rateDieMax = MonetaryPolicyMath.clampInterestRate(parsedRateDieMax),
            exchangeBandFloor = parsedBandFloor,
            exchangeBandCeiling = parsedBandCeiling
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TerminalSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.config_title),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )

            if (ministerSession.isActive) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ministerContainerColor(ministerSession.profile),
                    border = BorderStroke(1.dp, ministerAccent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "Mandato activo: ${ministerSession.profile.displayName}. Las palancas de su doctrina (${ministerSession.profile.lockSummary}) permanecen bloqueadas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ministerAccent,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.config_presets_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DicePresets.All.forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable {
                                    resMinInput = NumberFormatters.formatEditableDecimal(preset.reservesMin)
                                    resMaxInput = NumberFormatters.formatEditableDecimal(preset.reservesMax)
                                    fxMinInput = NumberFormatters.formatEditableDecimal(preset.exchangeMin)
                                    fxMaxInput = NumberFormatters.formatEditableDecimal(preset.exchangeMax)
                                    criticalResInput = NumberFormatters.formatEditableDecimal(preset.criticalReservesThreshold)
                                    crawlingPegInput = NumberFormatters.formatEditableDecimal(preset.crawlingPegStep)
                                    bandFloorInput = NumberFormatters.formatEditableDecimal(preset.exchangeBandFloor)
                                    bandCeilingInput = NumberFormatters.formatEditableDecimal(preset.exchangeBandCeiling)
                                    selectedImpactMode = preset.impactMode
                                    errorMessage = null
                                }
                                .testTag("preset_${preset.id}"),
                            shape = RoundedCornerShape(9.dp),
                            color = TerminalSurfaceElevated,
                            border = BorderStroke(1.dp, TerminalBorder)
                        ) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Impact mode
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.config_impact_mode_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ImpactModeChip(
                        label = stringResource(R.string.config_impact_direct),
                        selected = selectedImpactMode == ImpactMode.DIRECT,
                        onClick = { selectedImpactMode = ImpactMode.DIRECT },
                        modifier = Modifier.weight(1f)
                    )
                    ImpactModeChip(
                        label = stringResource(R.string.config_impact_percentage),
                        selected = selectedImpactMode == ImpactMode.PERCENTAGE,
                        onClick = { selectedImpactMode = ImpactMode.PERCENTAGE },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Inverse coupling selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Correlación Inversa (Reservas → Dólar)",
                    style = MaterialTheme.typography.titleSmall,
                    color = ExchangeCyan
                )
                Text(
                    text = "Cuando caen las reservas, aumenta la presión alcista sobre el tipo de cambio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CouplingStrength.entries.forEach { strength ->
                        val selected = selectedCoupling == strength
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCoupling = strength }
                                .testTag("coupling_${strength.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) TerminalSurfaceHighlight else TerminalSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) ExchangeCyan else TerminalBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strength.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ExchangeCyan else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Initial values
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.config_initial_values_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DecimalField(
                        label = "Reservas (USD M)",
                        value = initialResInput,
                        onValueChange = { initialResInput = it },
                        accentColor = ReservesGold,
                        modifier = Modifier.weight(1f)
                    )
                    DecimalField(
                        label = "Tipo Cambio ($/USD)",
                        value = initialFxInput,
                        onValueChange = { initialFxInput = it },
                        accentColor = ExchangeCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Critical Threshold (Swap) + Crawling Peg
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Política Monetaria: Alerta Swap y Crawling Peg",
                        style = MaterialTheme.typography.titleSmall,
                        color = ReservesGold
                    )
                    if (pegLocked) {
                        MinisterLockBadge(
                            ministerShortName = ministerSession.profile.shortName,
                            accentColor = ministerAccent
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CrawlingPegMode.entries.forEach { mode ->
                        val selected = selectedCrawlingPegMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !pegLocked) { selectedCrawlingPegMode = mode }
                                .testTag("config_peg_mode_${mode.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) TerminalSurfaceHighlight else TerminalSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) ExchangeCyan else TerminalBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (mode == CrawlingPegMode.FIXED) "Peg Fijo" else "Dado Var.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ExchangeCyan else TextSecondary
                                )
                            }
                        }
                    }
                }
                if (selectedCrawlingPegMode == CrawlingPegMode.FIXED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DecimalField(
                            label = "Umbral Crítico Res.",
                            value = criticalResInput,
                            onValueChange = { criticalResInput = it },
                            accentColor = LossCrimson,
                            modifier = Modifier.weight(1f)
                        )
                        DecimalField(
                            label = "Crawling Peg / ronda",
                            value = crawlingPegInput,
                            onValueChange = { crawlingPegInput = it },
                            accentColor = ExchangeCyan,
                            enabled = !pegLocked,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0.0, 0.15, 0.25, 0.50).forEach { pegOption ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !pegLocked) {
                                        crawlingPegInput = NumberFormatters.formatEditableDecimal(pegOption)
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = TerminalSurfaceElevated,
                                border = BorderStroke(1.dp, TerminalBorder)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (pegOption == 0.0) "Peg 0" else "Peg ${NumberFormatters.formatDieFace(pegOption)}",
                                        style = MonoSmallStyle,
                                        color = if (pegLocked) TextMuted else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    DecimalField(
                        label = "Umbral Crítico Res.",
                        value = criticalResInput,
                        onValueChange = { criticalResInput = it },
                        accentColor = LossCrimson,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DecimalField(
                            label = "Peg Dado Mín",
                            value = pegDieMinInput,
                            onValueChange = { pegDieMinInput = it },
                            accentColor = GainEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        DecimalField(
                            label = "Peg Dado Máx",
                            value = pegDieMaxInput,
                            onValueChange = { pegDieMaxInput = it },
                            accentColor = ExchangeCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0.0 to 0.50, 0.0 to 0.75, 0.10 to 1.00).forEach { (minOpt, maxOpt) ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        pegDieMinInput = NumberFormatters.formatEditableDecimal(minOpt)
                                        pegDieMaxInput = NumberFormatters.formatEditableDecimal(maxOpt)
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = TerminalSurfaceElevated,
                                border = BorderStroke(1.dp, TerminalBorder)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${NumberFormatters.formatEditableDecimal(minOpt)}–${NumberFormatters.formatEditableDecimal(maxOpt)}",
                                        style = MonoSmallStyle,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Exchange Bands (Floor & Ceiling)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Bandas Cambiarias (Piso y Techo $/USD)",
                        style = MaterialTheme.typography.titleSmall,
                        color = ExchangeCyan
                    )
                    if (bandBoundsLocked) {
                        MinisterLockBadge(
                            ministerShortName = ministerSession.profile.shortName,
                            accentColor = ministerAccent
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DecimalField(
                        label = "Piso Banda",
                        value = bandFloorInput,
                        onValueChange = { bandFloorInput = it },
                        accentColor = GainEmerald,
                        enabled = !bandBoundsLocked,
                        modifier = Modifier.weight(1f)
                    )
                    DecimalField(
                        label = "Techo Banda",
                        value = bandCeilingInput,
                        onValueChange = { bandCeilingInput = it },
                        accentColor = LossCrimson,
                        enabled = !bandBoundsLocked,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Rate Die bounds (-10.0% .. 60.0%)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Dado de Tasa de Interés (-10,0% a 60,0%)",
                    style = MaterialTheme.typography.titleSmall,
                    color = ExchangeCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DecimalField(
                        label = "Tasa Mín (%)",
                        value = rateDieMinInput,
                        onValueChange = { rateDieMinInput = it },
                        accentColor = LossCrimson,
                        modifier = Modifier.weight(1f)
                    )
                    DecimalField(
                        label = "Tasa Máx (%)",
                        value = rateDieMaxInput,
                        onValueChange = { rateDieMaxInput = it },
                        accentColor = ExchangeCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Die 1 range
            DiceRangeEditorRow(
                title = "${stringResource(R.string.die_reserves_label)} · Rango aleatorio",
                accentColor = ReservesGold,
                minInput = resMinInput,
                maxInput = resMaxInput,
                onMinChange = { resMinInput = it },
                onMaxChange = { resMaxInput = it }
            )

            // Die 2 range
            DiceRangeEditorRow(
                title = "${stringResource(R.string.die_exchange_label)} · Rango aleatorio",
                accentColor = ExchangeCyan,
                minInput = fxMinInput,
                maxInput = fxMaxInput,
                onMinChange = { fxMinInput = it },
                onMaxChange = { fxMaxInput = it }
            )

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = LossCrimson.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LossCrimson.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = LossCrimson,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        validateAndBuild()?.let { onSave(it, false) }
                    },
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, TerminalBorder),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("config_save_button")
                ) {
                    Text(
                        text = stringResource(R.string.config_save_apply),
                        color = TextPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Button(
                    onClick = {
                        validateAndBuild()?.let { onSave(it, true) }
                    },
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GainEmerald,
                        contentColor = TerminalObsidian
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("config_save_reset_button")
                ) {
                    Text(
                        text = stringResource(R.string.config_save_reset),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ImpactModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) TerminalSurfaceHighlight else TerminalSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) GainEmerald else TerminalBorder)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) GainEmerald else TextSecondary
            )
        }
    }
}

@Composable
private fun DiceRangeEditorRow(
    title: String,
    accentColor: Color,
    minInput: String,
    maxInput: String,
    onMinChange: (String) -> Unit,
    onMaxChange: (String) -> Unit
) {
    val parsedMin = NumberFormatters.parseDecimalInput(minInput)
    val parsedMax = NumberFormatters.parseDecimalInput(maxInput)
    val invalidOrder = parsedMin != null && parsedMax != null && parsedMin >= parsedMax

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = accentColor
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DecimalField(
                label = "Mínimo",
                value = minInput,
                onValueChange = onMinChange,
                accentColor = if (parsedMin != null && parsedMin < 0) LossCrimson else accentColor,
                isError = parsedMin == null || invalidOrder,
                modifier = Modifier.weight(1f)
            )
            DecimalField(
                label = "Máximo",
                value = maxInput,
                onValueChange = onMaxChange,
                accentColor = if (parsedMax != null && parsedMax > 0) GainEmerald else accentColor,
                isError = parsedMax == null || invalidOrder,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DecimalField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    accentColor: Color,
    isError: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        enabled = enabled,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        isError = isError,
        textStyle = MonoMediumStyle.copy(fontFamily = JetBrainsMonoFamily),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accentColor,
            unfocusedBorderColor = TerminalBorder,
            errorBorderColor = LossCrimson,
            focusedLabelColor = accentColor,
            unfocusedLabelColor = TextMuted,
            focusedContainerColor = TerminalObsidian,
            unfocusedContainerColor = TerminalObsidian,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    )
}
