package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CouplingStrength
import com.example.model.ImpactMode
import com.example.model.MonetaryPolicyMath
import com.example.model.SimulatorUiState
import com.example.ui.theme.DebtViolet
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.GainEmeraldContainer
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.LossCrimsonContainer
import com.example.ui.theme.MonoLargeStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.NeutralSlate
import com.example.ui.theme.ParallelAmber
import com.example.ui.theme.ParallelAmberContainer
import com.example.ui.theme.ReservesGold
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters
import kotlin.math.abs

@Composable
fun KpiHeaderSection(
    state: SimulatorUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stackVertically = maxWidth < 330.dp
            if (stackVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReservesKpiCard(state = state, modifier = Modifier.fillMaxWidth())
                    ExchangeKpiCard(state = state, modifier = Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReservesKpiCard(state = state, modifier = Modifier.weight(1f))
                    ExchangeKpiCard(state = state, modifier = Modifier.weight(1f))
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("kpi_debt_strip"),
            shape = RoundedCornerShape(12.dp),
            color = TerminalSurface,
            border = BorderStroke(1.dp, TerminalBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(DebtViolet)
                    )
                    Text(
                        text = "Deuda Exigible:",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "${NumberFormatters.formatCurrency(state.totalDebt)} USD M",
                        style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = DebtViolet
                    )
                }

                Text(
                    text = "${state.activeDebts.size} instr. · Pagado ${NumberFormatters.formatCurrency(state.totalDebtPaid)}",
                    style = MonoSmallStyle.copy(fontSize = 11.sp),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("kpi_parallel_gap_strip"),
            shape = RoundedCornerShape(12.dp),
            color = TerminalSurface,
            border = BorderStroke(
                1.dp,
                if (state.currentExchangeGapPct >= 5.0) ParallelAmber.copy(alpha = 0.6f) else TerminalBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ParallelAmber)
                    )
                    Text(
                        text = "Paralelo:",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = NumberFormatters.formatCurrency(state.currentParallelExchangeRate),
                        style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = ParallelAmber
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ParallelAmberContainer
                    ) {
                        Text(
                            text = "Brecha +${NumberFormatters.formatEditableDecimal(state.currentExchangeGapPct)}%",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = ParallelAmber,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = if (state.config.exchangeBandEnabled) {
                        "Banda ${NumberFormatters.formatEditableDecimal(state.config.exchangeBandFloor)}–${NumberFormatters.formatEditableDecimal(state.config.exchangeBandCeiling)}"
                    } else {
                        "Flotación libre"
                    },
                    style = MonoSmallStyle.copy(fontSize = 11.sp),
                    color = if (state.config.exchangeBandEnabled) ExchangeCyan else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val embiColor = when {
            state.currentEmbiBps >= 1200 -> LossCrimson
            state.currentEmbiBps >= 500 -> ParallelAmber
            else -> GainEmerald
        }
        val embiBg = when {
            state.currentEmbiBps >= 1200 -> LossCrimsonContainer
            state.currentEmbiBps >= 500 -> ParallelAmberContainer
            else -> GainEmeraldContainer
        }
        val embiSurchargePct = state.currentBillQuote.embiSurchargePct
        val embiPenaltyPct = MonetaryPolicyMath.adhesionEmbiPenaltyPct(state.currentEmbiBps)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("kpi_embi_strip"),
            shape = RoundedCornerShape(12.dp),
            color = TerminalSurface,
            border = BorderStroke(
                1.dp,
                if (state.currentEmbiBps >= 1200) LossCrimson.copy(alpha = 0.7f) else TerminalBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(embiColor)
                    )
                    Text(
                        text = "Riesgo País (EMBI):",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "${state.currentEmbiBps} pb",
                        style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = embiColor
                    )
                    if (state.lastEmbiDelta != 0) {
                        val deltaSign = if (state.lastEmbiDelta > 0) "+" else ""
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = embiBg
                        ) {
                            Text(
                                text = "$deltaSign${state.lastEmbiDelta}",
                                style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = embiColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (embiSurchargePct > 0.05) {
                        "+${NumberFormatters.formatEditableOneDecimal(embiSurchargePct)}% deuda · -$embiPenaltyPct% canje"
                    } else {
                        "Prima base 0,0%"
                    },
                    style = MonoSmallStyle.copy(fontSize = 10.sp),
                    color = if (embiSurchargePct > 0.05) embiColor else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ReservesKpiCard(
    state: SimulatorUiState,
    modifier: Modifier = Modifier
) {
    val alertLabel = if (state.isCriticalReserves) {
        "CRÍTICO < ${NumberFormatters.formatEditableDecimal(state.config.criticalReservesThreshold)}"
    } else {
        null
    }

    KpiMetricCard(
        title = stringResource(R.string.kpi_reserves_title),
        unit = stringResource(R.string.kpi_reserves_unit),
        currentValue = state.currentReserves,
        baseValue = state.config.initialReserves,
        lastDelta = state.lastReservesDelta,
        netPct = state.stats.netReservesPct,
        hasRolls = state.stats.totalRolls > 0,
        hitFloor = state.reservesHitFloor,
        isCriticalAlert = state.isCriticalReserves,
        secondaryBadge = alertLabel,
        secondaryBadgeColor = LossCrimson,
        accentColor = ReservesGold,
        icon = Icons.Rounded.AccountBalance,
        testTag = "kpi_reserves_card",
        modifier = modifier
    )
}

@Composable
private fun ExchangeKpiCard(
    state: SimulatorUiState,
    modifier: Modifier = Modifier
) {
    val pegSuffix = if (state.config.impactMode == ImpactMode.PERCENTAGE) "%" else ""
    val pegText = if (abs(state.config.crawlingPegStep) >= 0.005) {
        "Peg ${NumberFormatters.formatDieFace(state.config.crawlingPegStep)}$pegSuffix"
    } else {
        null
    }

    val couplingText = if (
        state.stats.totalRolls > 0 &&
        state.config.couplingStrength != CouplingStrength.OFF &&
        abs(state.lastExchangeCouplingDelta) >= 0.005
    ) {
        "Ac ${NumberFormatters.formatSignedDelta(state.lastExchangeCouplingDelta)}"
    } else {
        null
    }

    val combinedBadge = listOfNotNull(couplingText, pegText).joinToString(" · ").ifEmpty { null }

    KpiMetricCard(
        title = stringResource(R.string.kpi_exchange_title),
        unit = stringResource(R.string.kpi_exchange_unit),
        currentValue = state.currentExchangeRate,
        baseValue = state.config.initialExchangeRate,
        lastDelta = state.lastExchangeDelta,
        netPct = state.stats.netExchangePct,
        hasRolls = state.stats.totalRolls > 0,
        hitFloor = state.exchangeHitFloor,
        isCriticalAlert = false,
        secondaryBadge = combinedBadge,
        secondaryBadgeColor = ExchangeCyan,
        accentColor = ExchangeCyan,
        icon = Icons.Rounded.CurrencyExchange,
        testTag = "kpi_exchange_card",
        modifier = modifier
    )
}

@Composable
private fun KpiMetricCard(
    title: String,
    unit: String,
    currentValue: Double,
    baseValue: Double,
    lastDelta: Double,
    netPct: Double,
    hasRolls: Boolean,
    hitFloor: Boolean,
    isCriticalAlert: Boolean,
    secondaryBadge: String?,
    secondaryBadgeColor: Color,
    accentColor: Color,
    icon: ImageVector,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val deltaColor by animateColorAsState(
        targetValue = when {
            !hasRolls -> NeutralSlate
            lastDelta > 0.0001 -> GainEmerald
            lastDelta < -0.0001 -> LossCrimson
            else -> NeutralSlate
        },
        label = "deltaColor"
    )
    val deltaBg by animateColorAsState(
        targetValue = when {
            !hasRolls -> TerminalSurfaceElevated
            lastDelta > 0.0001 -> GainEmeraldContainer
            lastDelta < -0.0001 -> LossCrimsonContainer
            else -> TerminalSurfaceElevated
        },
        label = "deltaBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isCriticalAlert) LossCrimson else TerminalBorder,
        label = "kpiBorder"
    )
    val trendIcon = when {
        !hasRolls -> Icons.Rounded.TrendingFlat
        lastDelta > 0.0001 -> Icons.Rounded.TrendingUp
        lastDelta < -0.0001 -> Icons.Rounded.TrendingDown
        else -> Icons.Rounded.TrendingFlat
    }

    Surface(
        modifier = modifier.testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(if (isCriticalAlert) 1.5.dp else 1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            (if (isCriticalAlert) LossCrimson else accentColor).copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isCriticalAlert) LossCrimson else accentColor)
                        )
                        Icon(
                            imageVector = if (isCriticalAlert) Icons.Rounded.WarningAmber else icon,
                            contentDescription = null,
                            tint = if (isCriticalAlert) LossCrimson else accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = TerminalSurfaceElevated
                    ) {
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = NumberFormatters.formatCurrency(currentValue),
                    style = MonoLargeStyle.copy(fontSize = 23.sp),
                    color = if (isCriticalAlert) LossCrimson else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = deltaBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = trendIcon,
                                contentDescription = null,
                                tint = deltaColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (hasRolls) NumberFormatters.formatSignedDelta(lastDelta) else "0,00",
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = deltaColor
                            )
                        }
                    }

                    val netColor = when {
                        !hasRolls -> TextMuted
                        netPct > 0.0001 -> GainEmerald
                        netPct < -0.0001 -> LossCrimson
                        else -> TextMuted
                    }
                    Text(
                        text = if (hasRolls) NumberFormatters.formatSignedPercent(netPct) else "0,00%",
                        style = MonoSmallStyle,
                        color = netColor
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${stringResource(R.string.kpi_initial_prefix)} ${NumberFormatters.formatCurrency(baseValue)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hitFloor) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.floor_alert_reserves),
                            style = MaterialTheme.typography.labelSmall,
                            color = LossCrimson
                        )
                    } else if (secondaryBadge != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = secondaryBadge,
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = secondaryBadgeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
