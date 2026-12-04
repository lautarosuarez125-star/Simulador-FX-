package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CepoLevel
import com.example.model.CrawlingPegMode
import com.example.model.ImpactMode
import com.example.model.InterestRateMode
import com.example.model.MonetaryPolicyMath
import com.example.model.PolicyLever
import com.example.model.SimulatorUiState
import com.example.ui.theme.DebtViolet
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.ExchangeCyanContainer
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.GainEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.LossCrimsonContainer
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ParallelAmber
import com.example.ui.theme.ParallelAmberContainer
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters
import kotlin.math.roundToInt

@Composable
fun MonetaryPolicySection(
    state: SimulatorUiState,
    onSelectInterestRateMode: (InterestRateMode) -> Unit,
    onSetManualInterestRate: (Double) -> Unit,
    onSelectCrawlingPegMode: (CrawlingPegMode) -> Unit,
    onSelectCepoLevel: (CepoLevel) -> Unit,
    onToggleExchangeBand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rateMode = state.config.interestRateMode
    val displayedRate = if (rateMode == InterestRateMode.DICE && state.previewRateDieValue != null) {
        state.previewRateDieValue
    } else if (rateMode == InterestRateMode.MANUAL) {
        state.config.interestRatePct
    } else {
        state.currentInterestRatePct
    }
    val cepo = state.config.cepoLevel
    val bandOn = state.config.exchangeBandEnabled
    val session = state.ministerSession
    val ministerAccent = ministerAccentColor(session.profile)
    val bandLocked = session.isLeverLocked(PolicyLever.EXCHANGE_BAND_TOGGLE)
    val rateModeLocked = session.isLeverLocked(PolicyLever.INTEREST_RATE_MODE)
    val rateValueLocked = rateModeLocked || session.isLeverLocked(PolicyLever.INTEREST_RATE_VALUE)
    val pegLocked = session.isLeverLocked(PolicyLever.CRAWLING_PEG)
    val cepoLocked = session.isLeverLocked(PolicyLever.CEPO)
    val focusManager = LocalFocusManager.current

    var manualRateInput by remember(state.config.interestRatePct) {
        mutableStateOf(NumberFormatters.formatEditableOneDecimal(state.config.interestRatePct))
    }

    LaunchedEffect(state.config.interestRatePct) {
        val parsedCurrent = NumberFormatters.parseDecimalInput(manualRateInput)
        if (parsedCurrent == null || kotlin.math.abs(parsedCurrent - state.config.interestRatePct) > 0.05) {
            manualRateInput = NumberFormatters.formatEditableOneDecimal(state.config.interestRatePct)
        }
    }

    val rateAccent = when {
        displayedRate < -0.05 -> LossCrimson
        displayedRate < 5.0 -> TextSecondary
        else -> ExchangeCyan
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monetary_policy_section"),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = null,
                        tint = ExchangeCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Política Monetaria",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !bandLocked, onClick = onToggleExchangeBand)
                        .testTag("exchange_band_toggle"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (bandOn) GainEmeraldContainer else TerminalSurfaceElevated,
                    border = BorderStroke(1.dp, if (bandLocked) ministerAccent.copy(alpha = 0.65f) else if (bandOn) GainEmerald else TerminalBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (bandLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Banda bloqueada",
                                tint = ministerAccent,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = if (bandOn) {
                                "Bandas ${NumberFormatters.formatEditableDecimal(state.config.exchangeBandFloor)}–${NumberFormatters.formatEditableDecimal(state.config.exchangeBandCeiling)}"
                            } else {
                                "Bandas: OFF"
                            },
                            style = MonoSmallStyle.copy(fontSize = 11.sp),
                            color = if (bandOn) GainEmerald else TextMuted
                        )
                    }
                }
            }

            // Interest Rate (-10.0% .. 60.0%) with Manual / Auto / Dice mode selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Percent,
                            contentDescription = null,
                            tint = rateAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Tasa (${MonetaryPolicyMath.rateTitle(displayedRate)})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (rateModeLocked) {
                            MinisterLockBadge(
                                ministerShortName = session.profile.shortName,
                                accentColor = ministerAccent
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (displayedRate < -0.05) LossCrimsonContainer else ExchangeCyanContainer,
                        border = BorderStroke(1.dp, rateAccent.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = NumberFormatters.formatRatePercent(displayedRate),
                            style = MonoSmallStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = rateAccent,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("active_interest_rate_badge")
                        )
                    }
                }

                val fxEffectText = if (displayedRate >= 0.0) {
                    val dampPct = (MonetaryPolicyMath.rateFxDampening(displayedRate) * 100.0).roundToInt()
                    "-$dampPct% D2 ↑"
                } else {
                    val pushUsd = MonetaryPolicyMath.rateNegativeFxPush(displayedRate).first
                    "+${NumberFormatters.formatEditableDecimal(pushUsd)} D2 ↑ (estímulo FX)"
                }
                val debtRatePct = (MonetaryPolicyMath.rateDebtSurcharge(displayedRate) * 100.0).roundToInt()
                val debtEffectText = if (debtRatePct >= 0) "+$debtRatePct% Deuda" else "$debtRatePct% Deuda"
                Text(
                    text = "$fxEffectText · $debtEffectText",
                    style = MonoSmallStyle.copy(fontSize = 10.sp),
                    color = if (displayedRate < -0.05) LossCrimson else DebtViolet
                )

                // Mode selector: Manual / Auto / Dado
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InterestRateMode.entries.forEach { mode ->
                        val selected = rateMode == mode
                        val icon = when (mode) {
                            InterestRateMode.MANUAL -> Icons.Rounded.Tune
                            InterestRateMode.AUTO -> Icons.Rounded.AutoMode
                            InterestRateMode.DICE -> Icons.Rounded.Casino
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable(enabled = !rateModeLocked) { onSelectInterestRateMode(mode) }
                                .testTag("rate_mode_${mode.name.lowercase()}"),
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) ExchangeCyanContainer else TerminalSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) ExchangeCyan else TerminalBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) ExchangeCyan else TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = " ${mode.label}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) ExchangeCyan else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                when (rateMode) {
                    InterestRateMode.MANUAL -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Slider(
                                    value = state.config.interestRatePct.toFloat(),
                                    enabled = !rateValueLocked,
                                    onValueChange = { rawFloat ->
                                        val rounded = MonetaryPolicyMath.clampInterestRate(rawFloat.toDouble())
                                        manualRateInput = NumberFormatters.formatEditableOneDecimal(rounded)
                                        onSetManualInterestRate(rounded)
                                    },
                                    valueRange = MonetaryPolicyMath.MIN_INTEREST_RATE.toFloat()..MonetaryPolicyMath.MAX_INTEREST_RATE.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = rateAccent,
                                        activeTrackColor = rateAccent,
                                        inactiveTrackColor = TerminalSurfaceElevated
                                    ),
                                    modifier = Modifier.testTag("rate_manual_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "-10,0%",
                                        style = MonoSmallStyle.copy(fontSize = 9.sp),
                                        color = LossCrimson
                                    )
                                    Text(
                                        text = "0%",
                                        style = MonoSmallStyle.copy(fontSize = 9.sp),
                                        color = TextMuted
                                    )
                                    Text(
                                        text = "+60,0%",
                                        style = MonoSmallStyle.copy(fontSize = 9.sp),
                                        color = ExchangeCyan
                                    )
                                }
                            }

                            val parsedInput = NumberFormatters.parseDecimalInput(manualRateInput)
                            val isInvalidInput = parsedInput == null ||
                                parsedInput < MonetaryPolicyMath.MIN_INTEREST_RATE - 0.05 ||
                                parsedInput > MonetaryPolicyMath.MAX_INTEREST_RATE + 0.05

                            OutlinedTextField(
                                value = manualRateInput,
                                enabled = !rateValueLocked,
                                onValueChange = { nextText ->
                                    manualRateInput = nextText
                                    val parsed = NumberFormatters.parseDecimalInput(nextText)
                                    if (parsed != null &&
                                        parsed in MonetaryPolicyMath.MIN_INTEREST_RATE..MonetaryPolicyMath.MAX_INTEREST_RATE
                                    ) {
                                        onSetManualInterestRate(parsed)
                                    }
                                },
                                label = { Text("Tasa %", maxLines = 1, fontSize = 10.sp) },
                                singleLine = true,
                                isError = isInvalidInput,
                                textStyle = MonoMediumStyle.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.End
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        val parsed = NumberFormatters.parseDecimalInput(manualRateInput)
                                        val finalRate = MonetaryPolicyMath.clampInterestRate(
                                            parsed ?: state.config.interestRatePct
                                        )
                                        manualRateInput = NumberFormatters.formatEditableOneDecimal(finalRate)
                                        onSetManualInterestRate(finalRate)
                                        focusManager.clearFocus()
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = rateAccent,
                                    unfocusedBorderColor = TerminalBorder,
                                    errorBorderColor = LossCrimson,
                                    focusedLabelColor = rateAccent,
                                    unfocusedLabelColor = TextMuted,
                                    focusedContainerColor = TerminalObsidian,
                                    unfocusedContainerColor = TerminalObsidian,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .width(96.dp)
                                    .testTag("rate_manual_input")
                            )
                        }
                    }

                    InterestRateMode.AUTO -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rate_auto_banner"),
                            shape = RoundedCornerShape(10.dp),
                            color = TerminalObsidian,
                            border = BorderStroke(1.dp, ExchangeCyan.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "BCRA ajusta automáticamente entre -10% y 60% según presión FX y reservas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = NumberFormatters.formatRatePercent(state.currentInterestRatePct),
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = rateAccent,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }

                    InterestRateMode.DICE -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rate_mini_die"),
                            shape = RoundedCornerShape(10.dp),
                            color = TerminalObsidian,
                            border = BorderStroke(
                                1.dp,
                                if (state.isRolling) rateAccent else TerminalBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (displayedRate < -0.05) LossCrimsonContainer else ExchangeCyanContainer
                                    ) {
                                        Text(
                                            text = "D-TASA ${NumberFormatters.formatRatePercent(displayedRate)}",
                                            style = MonoSmallStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                            color = rateAccent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "Dado de Tasa en cada tirada",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = "[${NumberFormatters.formatEditableOneDecimal(state.config.rateDieMin)}% ; ${NumberFormatters.formatEditableOneDecimal(state.config.rateDieMax)}%]",
                                    style = MonoSmallStyle.copy(fontSize = 10.sp),
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = TerminalBorder.copy(alpha = 0.6f))

            // Crawling Peg selector: Fijo vs Dado Variable
            val pegMode = state.config.crawlingPegMode
            val pegSuffix = if (state.config.impactMode == ImpactMode.PERCENTAGE) "%" else ""
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = ExchangeCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Crawling Peg",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (pegLocked) {
                            MinisterLockBadge(
                                ministerShortName = session.profile.shortName,
                                accentColor = ministerAccent
                            )
                        }
                    }

                    val badgeText = when (pegMode) {
                        CrawlingPegMode.FIXED ->
                            "Fijo ${NumberFormatters.formatDieFace(state.config.crawlingPegStep)}$pegSuffix"
                        CrawlingPegMode.VARIABLE_DICE -> {
                            val rangeText = "[${NumberFormatters.formatEditableDecimal(state.config.crawlingPegDieMin)}–${NumberFormatters.formatEditableDecimal(state.config.crawlingPegDieMax)}]$pegSuffix"
                            val regimeSuffix = state.lastCrawlingPegRegime?.let { " · $it" } ?: ""
                            "$rangeText$regimeSuffix"
                        }
                    }
                    Text(
                        text = badgeText,
                        style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (pegMode == CrawlingPegMode.VARIABLE_DICE) ExchangeCyan else TextMuted,
                        modifier = Modifier.testTag("crawling_peg_policy_badge")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CrawlingPegMode.entries.forEach { mode ->
                        val selected = pegMode == mode
                        val icon = when (mode) {
                            CrawlingPegMode.FIXED -> Icons.Rounded.Tune
                            CrawlingPegMode.VARIABLE_DICE -> Icons.Rounded.Casino
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable(enabled = !pegLocked) { onSelectCrawlingPegMode(mode) }
                                .testTag("peg_mode_${mode.name.lowercase()}"),
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) ExchangeCyanContainer else TerminalSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) ExchangeCyan else TerminalBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) ExchangeCyan else TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = " ${mode.label}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) ExchangeCyan else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (pegMode == CrawlingPegMode.VARIABLE_DICE) {
                        "Dado acotado sesgado por D2: Congela (D2≤-2), Frena o Acelera (D2≥+3)."
                    } else {
                        "Deslizamiento constante por ronda (ajustable en ⚙)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            HorizontalDivider(color = TerminalBorder.copy(alpha = 0.6f))

            // Dynamic Cepo quick chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = ParallelAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Cepo Cambiario",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary
                        )
                        if (cepoLocked) {
                            MinisterLockBadge(
                                ministerShortName = session.profile.shortName,
                                accentColor = ministerAccent
                            )
                        }
                    }
                    Text(
                        text = if (cepo == CepoLevel.OFF) {
                            "Sin recorte D1 · Brecha baja"
                        } else {
                            "-${(cepo.reservesLossShield * 100).toInt()}% caída D1 · +Brecha"
                        },
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = if (cepo == CepoLevel.OFF) TextMuted else ParallelAmber
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CepoLevel.entries.forEach { level ->
                        val selected = cepo == level
                        val accent = if (level == CepoLevel.OFF) GainEmerald else ParallelAmber
                        val bg = if (level == CepoLevel.OFF) GainEmeraldContainer else ParallelAmberContainer
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable(enabled = !cepoLocked) { onSelectCepoLevel(level) }
                                .testTag("cepo_chip_${level.name.lowercase()}"),
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) bg else TerminalSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) accent else TerminalBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = level.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) accent else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
