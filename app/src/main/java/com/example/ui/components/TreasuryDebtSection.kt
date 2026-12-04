package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DebtInstrument
import com.example.model.DebtInstrumentType
import com.example.model.DebtQuote
import com.example.model.ImpactMode
import com.example.model.MonetaryPolicyMath
import com.example.model.PolicyLever
import com.example.model.SimulatorUiState
import com.example.ui.theme.DebtViolet
import com.example.ui.theme.DebtVioletContainer
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.ExchangeCyanContainer
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.GainEmeraldContainer
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.ParallelAmber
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

@Composable
fun TreasuryDebtSection(
    state: SimulatorUiState,
    onIssueDebt: (DebtInstrumentType) -> Unit,
    onToggleAutoCentralBankDebt: () -> Unit,
    onToggleAutoRollover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val autoDebt = state.config.autoCentralBankDebt
    val autoRollover = state.config.autoRolloverEnabled
    val biasSuffix = if (state.config.impactMode == ImpactMode.PERCENTAGE) "%" else ""
    val billQuote = state.currentBillQuote
    val bondQuote = state.currentBondQuote
    val embiPenaltyPct = MonetaryPolicyMath.adhesionEmbiPenaltyPct(state.currentEmbiBps)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("treasury_debt_section"),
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
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = DebtViolet,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Tesoro: Bonos y Letras",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    modifier = Modifier.testTag("active_debt_count_badge"),
                    shape = RoundedCornerShape(8.dp),
                    color = DebtVioletContainer
                ) {
                    Text(
                        text = "${state.activeDebts.size} activos",
                        style = MonoSmallStyle,
                        color = DebtViolet,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Automation & Rollover toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val autoDebtLocked = state.ministerSession.isLeverLocked(PolicyLever.AUTO_CB_DEBT)
                val ministerAccent = ministerAccentColor(state.ministerSession.profile)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(enabled = !autoDebtLocked, onClick = onToggleAutoCentralBankDebt)
                        .testTag("cb_auto_debt_toggle"),
                    shape = RoundedCornerShape(9.dp),
                    color = if (autoDebt) ExchangeCyanContainer else TerminalSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (autoDebtLocked) ministerAccent.copy(alpha = 0.65f) else if (autoDebt) ExchangeCyan else TerminalBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (autoDebtLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Bloqueado por ministro",
                                tint = ministerAccent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = if (autoDebt) "BCRA Auto: ON" else "BCRA Auto: OFF",
                            style = MonoSmallStyle.copy(fontSize = 11.sp),
                            color = if (autoDebt) ExchangeCyan else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onToggleAutoRollover)
                        .testTag("auto_rollover_toggle"),
                    shape = RoundedCornerShape(9.dp),
                    color = if (autoRollover) GainEmeraldContainer else TerminalSurfaceElevated,
                    border = BorderStroke(1.dp, if (autoRollover) GainEmerald else TerminalBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Autorenew,
                            contentDescription = null,
                            tint = if (autoRollover) GainEmerald else TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (autoRollover) "Canje: ON" else "Canje: OFF",
                            style = MonoSmallStyle.copy(fontSize = 11.sp),
                            color = if (autoRollover) GainEmerald else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Adhesion Rollover status strip
            if (autoRollover) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rollover_adhesion_banner"),
                    shape = RoundedCornerShape(9.dp),
                    color = TerminalObsidian,
                    border = BorderStroke(1.dp, TerminalBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (state.lastAdhesionPct != null) {
                                "Últ. canje ${state.lastAdhesionPct}% · Refin. ${NumberFormatters.formatCurrency(state.lastRolloverRefinancedUsd)} · Efec. ${NumberFormatters.formatCurrency(state.lastRolloverCashPaidUsd)}"
                            } else {
                                "Al vencer: tira Dado de Adhesión (0%–100%)"
                            },
                            style = MonoSmallStyle.copy(fontSize = 10.sp),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (embiPenaltyPct > 0) {
                            Text(
                                text = " -$embiPenaltyPct% EMBI",
                                style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = ParallelAmber
                            )
                        }
                    }
                }
            }

            // Auto-Deuda discipline strip (cooldown & 120% debt/reserves cap)
            if (autoDebt || state.totalDebt > 0.01) {
                val disciplineText = when {
                    state.isAutoDebtAtRatioCap && autoDebt -> "BCRA Auto en pausa: Deuda/Res ${NumberFormatters.formatEditableDecimal(state.debtToReservesRatioPct)}% (tope 120%)"
                    state.autoDebtCooldownRolls > 0 && autoDebt -> "Cooldown Auto-Deuda: ${state.autoDebtCooldownRolls} tirada${if (state.autoDebtCooldownRolls == 1) "" else "s"} · Ratio ${NumberFormatters.formatEditableDecimal(state.debtToReservesRatioPct)}%"
                    autoDebt -> "BCRA Auto lista · Deuda/Res ${NumberFormatters.formatEditableDecimal(state.debtToReservesRatioPct)}% / 120%"
                    else -> "Ratio Deuda/Res: ${NumberFormatters.formatEditableDecimal(state.debtToReservesRatioPct)}%"
                }
                val disciplineColor = when {
                    state.isAutoDebtAtRatioCap -> LossCrimson
                    state.autoDebtCooldownRolls > 0 -> ParallelAmber
                    else -> TextSecondary
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_debt_discipline_banner"),
                    shape = RoundedCornerShape(9.dp),
                    color = TerminalObsidian,
                    border = BorderStroke(1.dp, TerminalBorder)
                ) {
                    Text(
                        text = disciplineText,
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = disciplineColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (state.totalDebt > 0.01) {
                        "Sesgo suave de deuda: Res ${NumberFormatters.formatDieFace(state.currentDebtReservesBias)}$biasSuffix · FX ${NumberFormatters.formatDieFace(state.currentDebtExchangeBias)}$biasSuffix"
                    } else if (autoDebt) {
                        "Auto-Deuda disciplinada: cooldown de 3 tiradas, tope 120% reservas y cuotas graduales."
                    } else {
                        "Emisión manual: amortiza 60% en cuotas graduales y 40% al vencimiento."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.totalDebt > 0.01) DebtViolet else TextMuted
                )

                if (billQuote.progressiveSurchargePct > 0.05 ||
                    kotlin.math.abs(billQuote.rateSurchargePct) > 0.05 ||
                    billQuote.embiSurchargePct > 0.05
                ) {
                    Text(
                        text = "Exigencia: riesgo +${NumberFormatters.formatEditableOneDecimal(billQuote.progressiveSurchargePct)}% · tasa ${NumberFormatters.formatRatePercent(billQuote.rateSurchargePct)} · EMBI +${NumberFormatters.formatEditableOneDecimal(billQuote.embiSurchargePct)}% · ${billQuote.termRolls}t/${bondQuote.termRolls}t",
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = if (billQuote.progressiveSurchargePct + billQuote.embiSurchargePct >= 30.0) LossCrimson else ReservesGold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IssueDebtButton(
                    quote = billQuote,
                    onClick = { onIssueDebt(DebtInstrumentType.BILL) },
                    testTag = "issue_bill_button",
                    modifier = Modifier.weight(1f)
                )
                IssueDebtButton(
                    quote = bondQuote,
                    onClick = { onIssueDebt(DebtInstrumentType.BOND) },
                    testTag = "issue_bond_button",
                    modifier = Modifier.weight(1f)
                )
            }

            if (state.lastDebtEventNote != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TerminalObsidian,
                    border = BorderStroke(1.dp, TerminalBorder)
                ) {
                    Text(
                        text = state.lastDebtEventNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            if (state.activeDebts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.activeDebts.forEach { debt ->
                        ActiveDebtRow(debt = debt)
                    }
                }
            }
        }
    }
}

@Composable
private fun IssueDebtButton(
    quote: DebtQuote,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isBill = quote.type == DebtInstrumentType.BILL
    val accent = if (isBill) ReservesGold else DebtViolet
    val container = if (isBill) ReservesGoldContainer else DebtVioletContainer

    OutlinedButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = container,
            contentColor = accent
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        modifier = modifier
            .height(60.dp)
            .testTag(testTag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AddCard,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "${quote.type.label} +${NumberFormatters.formatEditableDecimal(quote.principal)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    maxLines = 1
                )
            }
            Text(
                text = "${NumberFormatters.formatEditableDecimal(quote.totalDue)} (${NumberFormatters.formatEditableDecimal(quote.installmentPerRoll)}/t · ${quote.termRolls}t)",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActiveDebtRow(debt: DebtInstrument) {
    val elapsed = (debt.totalRolls - debt.remainingRolls).coerceAtLeast(0)
    val progress = elapsed.toFloat() / debt.totalRolls.coerceAtLeast(1).toFloat()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_debt_${debt.id}"),
        shape = RoundedCornerShape(10.dp),
        color = TerminalObsidian,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = TerminalSurfaceElevated
                    ) {
                        val badgeTitle = if (debt.isRollover) {
                            "Canje #${debt.id} (${debt.type.label})"
                        } else {
                            "${debt.type.label} #${debt.id}"
                        }
                        Text(
                            text = badgeTitle,
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            color = if (debt.isRollover) GainEmerald else DebtViolet,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "Saldo: ${NumberFormatters.formatCurrency(debt.remainingDue)}",
                        style = MonoSmallStyle.copy(fontSize = 11.sp),
                        color = TextPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (debt.remainingRolls == 1) ReservesGold else TextMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    val scheduleText = if (debt.remainingRolls > 1 && debt.installmentPerRoll > 0.01) {
                        "${NumberFormatters.formatEditableDecimal(debt.installmentPerRoll)}/t · ${debt.remainingRolls}t"
                    } else {
                        "${debt.remainingRolls} tirada${if (debt.remainingRolls == 1) "" else "s"}"
                    }
                    Text(
                        text = scheduleText,
                        style = MonoSmallStyle.copy(fontSize = 11.sp),
                        color = if (debt.remainingRolls == 1) ReservesGold else TextSecondary
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = if (debt.isRollover) GainEmerald else DebtViolet,
                trackColor = TerminalSurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}
