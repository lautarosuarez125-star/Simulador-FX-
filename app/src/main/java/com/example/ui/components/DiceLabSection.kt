package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DiceModuleDomain
import com.example.model.DiceModuleId
import com.example.model.DiceModulesConfig
import com.example.model.SimulatorUiState
import com.example.ui.theme.DebtViolet
import com.example.ui.theme.DebtVioletContainer
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.ExchangeCyanContainer
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.GainEmeraldContainer
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.LossCrimsonContainer
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ParallelAmber
import com.example.ui.theme.ParallelAmberContainer
import com.example.ui.theme.ReservesGold
import com.example.ui.theme.ReservesGoldContainer
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiceLabSection(
    state: SimulatorUiState,
    onToggleModule: (DiceModuleId) -> Unit,
    onApplyPreset: (DiceModulesConfig) -> Unit,
    onUseMulligan: () -> Unit,
    onMonetizeGold: () -> Unit,
    onStartTarget: () -> Unit,
    onLockFutures: () -> Unit,
    modifier: Modifier = Modifier
) {
    val modules = state.config.diceModules
    val memory = state.diceModulesMemory
    val activeCount = modules.activeCount()
    var isCatalogExpanded by remember { mutableStateOf(false) }
    var selectedDomain by remember { mutableStateOf(DiceModuleDomain.RESERVES) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dice_lab_section"),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(
            1.dp,
            if (activeCount > 0) ReservesGold.copy(alpha = 0.45f) else TerminalBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ReservesGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Laboratorio de Dados (20)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (activeCount > 0) ReservesGoldContainer else TerminalSurfaceElevated
                ) {
                    Text(
                        text = "$activeCount/20 activos",
                        style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = if (activeCount > 0) ReservesGold else TextMuted,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("dice_lab_active_badge")
                    )
                }
            }

            // Quick presets for the 20 dice mechanics
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DiceLabPresetChip(
                    label = "Activar 20",
                    selected = activeCount == 20,
                    accent = GainEmerald,
                    onClick = { onApplyPreset(DiceModulesConfig.AllOn) },
                    testTag = "dice_preset_all_on"
                )
                DiceLabPresetChip(
                    label = "Core (6)",
                    selected = modules == DiceModulesConfig.CoreWave,
                    accent = ReservesGold,
                    onClick = { onApplyPreset(DiceModulesConfig.CoreWave) },
                    testTag = "dice_preset_core"
                )
                DiceLabPresetChip(
                    label = "Corrida Res.",
                    selected = modules == DiceModulesConfig.RunCrisisPack,
                    accent = LossCrimson,
                    onClick = { onApplyPreset(DiceModulesConfig.RunCrisisPack) },
                    testTag = "dice_preset_crisis"
                )
                DiceLabPresetChip(
                    label = "Carry & FX",
                    selected = modules == DiceModulesConfig.CarryMarketPack,
                    accent = ExchangeCyan,
                    onClick = { onApplyPreset(DiceModulesConfig.CarryMarketPack) },
                    testTag = "dice_preset_carry"
                )
                DiceLabPresetChip(
                    label = "Apagar",
                    selected = activeCount == 0,
                    accent = TextSecondary,
                    onClick = { onApplyPreset(DiceModulesConfig.AllOff) },
                    testTag = "dice_preset_off"
                )
            }

            // Live Dice Memory Telemetry Strip
            AnimatedVisibility(
                visible = activeCount > 0,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TerminalObsidian,
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (modules.harvestSeasonalityEnabled) {
                                TelemetryPill("Fase: ${memory.harvestPhase.shortTag}", ReservesGold, ReservesGoldContainer)
                            }
                            if (modules.snowballRunEnabled) {
                                TelemetryPill(
                                    "Snowball: ×${NumberFormatters.formatEditableDecimal(memory.lastSnowballMultiplier)}",
                                    if (memory.lastSnowballMultiplier > 1.05) LossCrimson else TextSecondary,
                                    if (memory.lastSnowballMultiplier > 1.05) LossCrimsonContainer else TerminalSurfaceElevated
                                )
                            }
                            if (modules.goldSdrEnabled) {
                                TelemetryPill(
                                    "Oro/DEG: ${NumberFormatters.formatCurrency(memory.goldSdrHoldingsUsd)}",
                                    ReservesGold,
                                    ReservesGoldContainer
                                )
                            }
                            if (modules.dollarReserveReqEnabled && memory.lastReserveReqPct != null) {
                                TelemetryPill("Encaje: ${memory.lastReserveReqPct}%", ExchangeCyan, ExchangeCyanContainer)
                            }
                            if (modules.conditionalRepatriationEnabled) {
                                TelemetryPill("Blanqueo: ${memory.stableRollsStreak}/3", GainEmerald, GainEmeraldContainer)
                            }
                            if (modules.targetAuditEnabled) {
                                TelemetryPill(
                                    "Meta: ${NumberFormatters.formatEditableDecimal(memory.targetProgressUsd)}/${NumberFormatters.formatEditableDecimal(memory.targetGoalUsd)} (${memory.targetRollsRemaining}t)",
                                    DebtViolet,
                                    DebtVioletContainer
                                )
                            }
                            if (modules.netVsGrossQualityEnabled) {
                                val netRes = (state.currentReserves - memory.transitoryReservesUsd).coerceAtLeast(0.0)
                                TelemetryPill(
                                    "Netas: ${NumberFormatters.formatCurrency(netRes)}",
                                    GainEmerald,
                                    GainEmeraldContainer
                                )
                            }
                            if (modules.sovereignMulliganEnabled && memory.mulliganPenaltyRounds > 0) {
                                TelemetryPill(
                                    "Penal. Mulligan: ${memory.mulliganPenaltyRounds}t",
                                    LossCrimson,
                                    LossCrimsonContainer
                                )
                            }
                            if (modules.overshootingReversionEnabled && memory.overshootingReversionRounds > 0) {
                                TelemetryPill(
                                    "Reversión: ${memory.overshootingReversionRounds}t",
                                    ExchangeCyan,
                                    ExchangeCyanContainer
                                )
                            }
                            if (modules.remExpectationsEnabled) {
                                TelemetryPill(
                                    "Ancla REM: ${NumberFormatters.formatDieFace(memory.remExpectedFxDie)}",
                                    ExchangeCyan,
                                    ExchangeCyanContainer
                                )
                            }
                            if (modules.carryTradeEnabled) {
                                TelemetryPill(
                                    "Carry Acum: ${NumberFormatters.formatEditableDecimal(memory.carryAccumulatedGain)}",
                                    ParallelAmber,
                                    ParallelAmberContainer
                                )
                            }
                            if (modules.passThroughEnabled && memory.passThroughFxBias > 0.01) {
                                TelemetryPill(
                                    "Sesgo TCR: +${NumberFormatters.formatEditableDecimal(memory.passThroughFxBias)}",
                                    ParallelAmber,
                                    ParallelAmberContainer
                                )
                            }
                            if (modules.marketDepthEnabled) {
                                TelemetryPill(
                                    "Rueda: ${NumberFormatters.formatEditableDecimal(memory.lastMarketDepthFactor)}×",
                                    ExchangeCyan,
                                    ExchangeCyanContainer
                                )
                            }
                            if (modules.futuresRofexEnabled && memory.activeFuturesAnchorFx != null) {
                                TelemetryPill(
                                    "ROFEX: ${NumberFormatters.formatCurrency(memory.activeFuturesAnchorFx)} (${memory.activeFuturesRoundsLeft}t)",
                                    GainEmerald,
                                    GainEmeraldContainer
                                )
                            }
                            if (modules.preEventCycleEnabled) {
                                TelemetryPill(
                                    if (memory.isPreEventActive) "Pre-Evento ACTIVO (${memory.preEventCycleStep}/8)" else "Ciclo Evento ${memory.preEventCycleStep}/8",
                                    if (memory.isPreEventActive) LossCrimson else TextSecondary,
                                    if (memory.isPreEventActive) LossCrimsonContainer else TerminalSurfaceElevated
                                )
                            }
                        }
                    }

                    // Tactical Action Buttons for interactive dice mechanics
                    val hasTacticalActions = modules.sovereignMulliganEnabled ||
                        modules.goldSdrEnabled ||
                        modules.targetAuditEnabled ||
                        modules.futuresRofexEnabled

                    if (hasTacticalActions) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (modules.sovereignMulliganEnabled) {
                                TacticalDiceButton(
                                    label = "Re-tirar D1",
                                    icon = Icons.Rounded.Refresh,
                                    enabled = memory.canUseMulligan && !state.isRolling,
                                    accent = LossCrimson,
                                    container = LossCrimsonContainer,
                                    onClick = onUseMulligan,
                                    testTag = "mulligan_button"
                                )
                            }
                            if (modules.goldSdrEnabled) {
                                TacticalDiceButton(
                                    label = "Monetizar Oro",
                                    icon = Icons.Rounded.MonetizationOn,
                                    enabled = memory.goldSdrHoldingsUsd >= 1.0 && !state.isRolling,
                                    accent = ReservesGold,
                                    container = ReservesGoldContainer,
                                    onClick = onMonetizeGold,
                                    testTag = "monetize_gold_button"
                                )
                            }
                            if (modules.targetAuditEnabled) {
                                TacticalDiceButton(
                                    label = "Nueva Meta 5t",
                                    icon = Icons.Rounded.Flag,
                                    enabled = !state.isRolling,
                                    accent = DebtViolet,
                                    container = DebtVioletContainer,
                                    onClick = onStartTarget,
                                    testTag = "new_target_button"
                                )
                            }
                            if (modules.futuresRofexEnabled) {
                                TacticalDiceButton(
                                    label = if (memory.activeFuturesRoundsLeft > 0) "ROFEX ${memory.activeFuturesRoundsLeft}t" else "Pactar Futuro 3t",
                                    icon = Icons.Rounded.Shield,
                                    enabled = memory.activeFuturesRoundsLeft == 0 && !state.isRolling,
                                    accent = ExchangeCyan,
                                    container = ExchangeCyanContainer,
                                    onClick = onLockFutures,
                                    testTag = "lock_futures_button"
                                )
                            }
                        }
                    }

                    val noteText = memory.lastTargetAuditNote ?: memory.lastFuturesSettlementNote
                    if (noteText != null) {
                        Text(
                            text = noteText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Expand / collapse 20-rule selector
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isCatalogExpanded = !isCatalogExpanded }
                    .testTag("toggle_dice_catalog_button"),
                shape = RoundedCornerShape(10.dp),
                color = TerminalSurfaceElevated,
                border = BorderStroke(1.dp, TerminalBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            tint = ExchangeCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isCatalogExpanded) {
                                "Ocultar catálogo (10 Res + 10 FX)"
                            } else {
                                "Elegir dados individuales (10 Res + 10 FX)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                    Icon(
                        imageVector = if (isCatalogExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = TextSecondary
                    )
                }
            }

            AnimatedVisibility(
                visible = isCatalogExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val resSelected = selectedDomain == DiceModuleDomain.RESERVES
                        val fxSelected = selectedDomain == DiceModuleDomain.EXCHANGE
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { selectedDomain = DiceModuleDomain.RESERVES }
                                .testTag("dice_tab_reserves"),
                            shape = RoundedCornerShape(9.dp),
                            color = if (resSelected) ReservesGoldContainer else TerminalSurfaceElevated,
                            border = BorderStroke(1.dp, if (resSelected) ReservesGold else TerminalBorder)
                        ) {
                            Text(
                                text = "Reservas (${modules.activeReservesCount()}/10)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (resSelected) ReservesGold else TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { selectedDomain = DiceModuleDomain.EXCHANGE }
                                .testTag("dice_tab_exchange"),
                            shape = RoundedCornerShape(9.dp),
                            color = if (fxSelected) ExchangeCyanContainer else TerminalSurfaceElevated,
                            border = BorderStroke(1.dp, if (fxSelected) ExchangeCyan else TerminalBorder)
                        ) {
                            Text(
                                text = "Tipo Cambio (${modules.activeExchangeCount()}/10)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (fxSelected) ExchangeCyan else TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                            )
                        }
                    }

                    val domainAccent = if (selectedDomain == DiceModuleDomain.RESERVES) ReservesGold else ExchangeCyan
                    val filteredModules = DiceModuleId.entries.filter { it.domain == selectedDomain }

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        filteredModules.forEach { moduleId ->
                            val enabled = modules.isEnabled(moduleId)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleModule(moduleId) }
                                    .testTag("dice_module_${moduleId.name.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                color = TerminalObsidian,
                                border = BorderStroke(
                                    1.dp,
                                    if (enabled) domainAccent.copy(alpha = 0.65f) else TerminalBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = moduleId.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                            color = if (enabled) domainAccent else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = moduleId.diceMechanismSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }

                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { onToggleModule(moduleId) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = TerminalObsidian,
                                            checkedTrackColor = domainAccent,
                                            uncheckedThumbColor = TextSecondary,
                                            uncheckedTrackColor = TerminalSurfaceElevated
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiceLabPresetChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else TerminalSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accent else TerminalBorder)
    ) {
        Text(
            text = label,
            style = MonoSmallStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = if (selected) accent else TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun TelemetryPill(
    text: String,
    accent: Color,
    container: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = container
    ) {
        Text(
            text = text,
            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = accent,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun TacticalDiceButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    testTag: String
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(9.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = container,
            contentColor = accent,
            disabledContainerColor = TerminalSurfaceElevated,
            disabledContentColor = TextMuted
        ),
        border = BorderStroke(1.dp, if (enabled) accent else TerminalBorder),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1
        )
    }
}
