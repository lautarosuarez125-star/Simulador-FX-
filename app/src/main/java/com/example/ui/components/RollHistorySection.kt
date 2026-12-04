package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.RollRecord
import com.example.model.SessionStats
import com.example.ui.theme.DebtViolet
import com.example.ui.theme.DebtVioletContainer
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.ExchangeCyanContainer
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.GainEmeraldContainer
import com.example.ui.theme.LossCrimson
import com.example.ui.theme.LossCrimsonContainer
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.NeutralSlate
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
import kotlin.math.abs

@Composable
fun RollHistoryHeaderCard(
    stats: SessionStats,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_stats_header"),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = ReservesGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TerminalSurfaceElevated
                ) {
                    Text(
                        text = "${stats.totalRolls} tiradas",
                        style = MonoSmallStyle,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (stats.totalRolls > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        title = "Res. Mín / Máx",
                        value = "${NumberFormatters.formatCurrency(stats.minReserves)} – ${NumberFormatters.formatCurrency(stats.maxReserves)}",
                        accent = ReservesGold,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = "FX Mín / Máx",
                        value = "${NumberFormatters.formatCurrency(stats.minExchange)} – ${NumberFormatters.formatCurrency(stats.maxExchange)}",
                        accent = ExchangeCyan,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = TerminalBorder.copy(alpha = 0.6f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Analytics,
                        contentDescription = null,
                        tint = GainEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Estadísticas Avanzadas",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(
                        title = "Media (Res / FX)",
                        value = "${NumberFormatters.formatCurrency(stats.avgReserves)} / ${NumberFormatters.formatCurrency(stats.avgExchange)}",
                        accent = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = "Volatilidad σ (Res / FX)",
                        value = "±${NumberFormatters.formatEditableDecimal(stats.reservesVolatility)} / ±${NumberFormatters.formatEditableDecimal(stats.exchangeVolatility)}",
                        accent = ReservesGold,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val streakLabel = when {
                        stats.reservesStreak > 0 -> "+${stats.reservesStreak} alzas"
                        stats.reservesStreak < 0 -> "${stats.reservesStreak} bajas"
                        else -> "Neutra"
                    }
                    StatTile(
                        title = "Racha Res. / Positivas",
                        value = "$streakLabel (${NumberFormatters.formatEditableDecimal(stats.reservesPositiveRatePct)}%)",
                        accent = if (stats.reservesStreak >= 0) GainEmerald else LossCrimson,
                        modifier = Modifier.weight(1f)
                    )

                    val corrValue = stats.observedCorrelation
                    val corrText = if (corrValue == null) {
                        "—"
                    } else {
                        NumberFormatters.formatDieFace(corrValue)
                    }
                    val corrColor = when {
                        corrValue == null -> TextMuted
                        corrValue <= -0.2 -> ExchangeCyan
                        corrValue >= 0.2 -> ReservesGold
                        else -> TextSecondary
                    }
                    StatTile(
                        title = "Correlación obs. (r)",
                        value = corrText,
                        accent = corrColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = TerminalObsidian,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MonoSmallStyle.copy(fontSize = 11.sp),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RollHistoryEmptyCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_empty_state"),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = stringResource(R.string.history_empty_title),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = stringResource(R.string.history_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RollHistoryItemRow(
    record: RollRecord,
    modifier: Modifier = Modifier
) {
    val isPureManualEvent = (record.eventLabel?.startsWith("Emisión ") == true) ||
        (record.centralBankTag != null &&
            abs(record.reservesDieValue) < 0.0001 &&
            abs(record.exchangeDieValue) < 0.0001)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_row_${record.id}"),
        shape = RoundedCornerShape(12.dp),
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = TerminalSurfaceElevated
                    ) {
                        Text(
                            text = "#${record.step}",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = record.timestampText,
                        style = MonoSmallStyle.copy(fontSize = 11.sp),
                        color = TextMuted
                    )
                }

                if (record.isSwapRoll) {
                    val swapBadgeText = if (abs(record.reservesDieValue) >= 0.005) {
                        "SWAP ${NumberFormatters.formatDieFace(record.reservesDieValue)}"
                    } else {
                        "SWAP ${record.swapCurrencyCode ?: ""}".trim()
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ReservesGoldContainer
                    ) {
                        Text(
                            text = swapBadgeText,
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = ReservesGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (record.ministerTag != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ExchangeCyanContainer
                    ) {
                        Text(
                            text = record.ministerTag,
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = ExchangeCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (record.eventLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DebtVioletContainer
                    ) {
                        Text(
                            text = record.eventLabel,
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = DebtViolet,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (record.centralBankTag != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ExchangeCyanContainer
                    ) {
                        Text(
                            text = record.centralBankTag,
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = ExchangeCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (record.debtPaidAmount > 0.01) {
                    val paidLabel = when {
                        record.debtPaymentShortfall -> "Impago"
                        record.debtInstallmentPaidAmount > 0.01 && record.debtMaturedPaidAmount > 0.01 -> "Cuota+Venc"
                        record.debtInstallmentPaidAmount > 0.01 -> "Cuota"
                        else -> "Pago"
                    }
                    val isPureInstallment = !record.debtPaymentShortfall &&
                        record.debtInstallmentPaidAmount > 0.01 &&
                        record.debtMaturedPaidAmount <= 0.01
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isPureInstallment) ReservesGoldContainer else LossCrimsonContainer
                    ) {
                        Text(
                            text = "$paidLabel -${NumberFormatters.formatEditableDecimal(record.debtPaidAmount)}",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (isPureInstallment) ReservesGold else LossCrimson,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (!record.isSwapRoll && !isPureManualEvent) {
                    DieOutcomeChip(label = "D1", value = record.reservesDieValue)
                    DieOutcomeChip(label = "D2", value = record.exchangeDieValue)
                }
                if (abs(record.exchangeCouplingDelta) >= 0.005) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ExchangeCyanContainer
                    ) {
                        Text(
                            text = "Ac ${NumberFormatters.formatDieFace(record.exchangeCouplingDelta)}",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = ExchangeCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (record.bandDefenseTag != null) {
                    val isCeiling = record.bandDefenseTag.contains("Techo")
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isCeiling) LossCrimsonContainer else GainEmeraldContainer
                    ) {
                        Text(
                            text = record.bandDefenseTag,
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (isCeiling) LossCrimson else GainEmerald,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (record.cepoShieldAmount > 0.01) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ParallelAmberContainer
                    ) {
                        Text(
                            text = "Cepo +${NumberFormatters.formatEditableDecimal(record.cepoShieldAmount)}",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = ParallelAmber,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (!record.isSwapRoll && !isPureManualEvent) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = TerminalSurfaceElevated
                    ) {
                        Text(
                            text = "Liq ${NumberFormatters.formatEditableDecimal(record.liquidityFactor)}×",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (record.appliedInterestRatePct < -0.05) LossCrimsonContainer else ExchangeCyanContainer
                    ) {
                        Text(
                            text = "Tasa ${NumberFormatters.formatRatePercent(record.appliedInterestRatePct)}",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (record.appliedInterestRatePct < -0.05) LossCrimson else ExchangeCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    val embiChipColor = when {
                        record.embiBps >= 1200 -> LossCrimson
                        record.embiBps >= 500 -> ParallelAmber
                        else -> GainEmerald
                    }
                    val embiChipBg = when {
                        record.embiBps >= 1200 -> LossCrimsonContainer
                        record.embiBps >= 500 -> ParallelAmberContainer
                        else -> GainEmeraldContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = embiChipBg
                    ) {
                        val deltaSuffix = when {
                            record.embiDelta > 0 -> " (+${record.embiDelta})"
                            record.embiDelta < 0 -> " (${record.embiDelta})"
                            else -> ""
                        }
                        Text(
                            text = "EMBI ${record.embiBps}$deltaSuffix",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = embiChipColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    if (record.rolloverAdhesionPct != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GainEmeraldContainer
                        ) {
                            Text(
                                text = "Adhesión ${record.rolloverAdhesionPct}%",
                                style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = GainEmerald,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                if (record.swapCurrencyCode != null && record.swapBilateralDiePct != null) {
                    val diePositive = record.swapBilateralDiePct >= 0.0
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (diePositive) GainEmeraldContainer else LossCrimsonContainer
                    ) {
                        Text(
                            text = "${record.swapCurrencyCode} ${NumberFormatters.formatDieFace(record.swapBilateralDiePct)}%",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (diePositive) GainEmerald else LossCrimson,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (record.swapActivatedAmount > 0.01 && !record.isSwapRoll) {
                    val triggerPrefix = record.autoSwapTriggerTag?.let { " $it" } ?: ""
                    val powerSuffix = record.swapPowerFactor?.let { " · ${NumberFormatters.formatEditableDecimal(it)}×" } ?: ""
                    val chipColor = when (record.autoSwapTriggerTag) {
                        "Banda" -> LossCrimson
                        "Racha" -> ReservesGold
                        else -> ExchangeCyan
                    }
                    val chipBg = when (record.autoSwapTriggerTag) {
                        "Banda" -> LossCrimsonContainer
                        "Racha" -> ReservesGoldContainer
                        else -> ExchangeCyanContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = chipBg
                    ) {
                        Text(
                            text = "Swap$triggerPrefix +${NumberFormatters.formatEditableDecimal(record.swapActivatedAmount)}$powerSuffix",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = chipColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (record.swapUnwindCostUsd > 0.01) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = LossCrimsonContainer
                    ) {
                        Text(
                            text = "Dev. Swap -${NumberFormatters.formatEditableDecimal(record.swapUnwindCostUsd)}",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = LossCrimson,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (abs(record.debtBiasReserves) >= 0.005 || abs(record.debtBiasExchange) >= 0.005) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DebtVioletContainer
                    ) {
                        Text(
                            text = "Deuda ${NumberFormatters.formatDieFace(record.debtBiasReserves)}/${NumberFormatters.formatDieFace(record.debtBiasExchange)}",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = DebtViolet,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (abs(record.crawlingPegDelta) >= 0.005 || record.crawlingPegRegimeTag != null) {
                    val pegTagText = if (record.crawlingPegRegimeTag != null) {
                        "Peg ${NumberFormatters.formatDieFace(record.crawlingPegDelta)} · ${record.crawlingPegRegimeTag}"
                    } else {
                        "Peg ${NumberFormatters.formatDieFace(record.crawlingPegDelta)}"
                    }
                    val pegChipColor = when (record.crawlingPegRegimeTag) {
                        "Congela" -> GainEmerald
                        "Frena" -> ExchangeCyan
                        "Acelera" -> ParallelAmber
                        else -> TextSecondary
                    }
                    val pegChipBg = when (record.crawlingPegRegimeTag) {
                        "Congela" -> GainEmeraldContainer
                        "Frena" -> ExchangeCyanContainer
                        "Acelera" -> ParallelAmberContainer
                        else -> TerminalSurfaceElevated
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = pegChipBg
                    ) {
                        Text(
                            text = pegTagText,
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = pegChipColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                record.moduleBadges.forEach { badge ->
                    val isNegativeEvent = badge.contains("SNOWBALL") ||
                        badge.contains("CISNE -") ||
                        badge.contains("DESARME") ||
                        badge.contains("Fuga") ||
                        badge.contains("FALLO") ||
                        badge.contains("PRE-EVENTO") ||
                        badge.contains("MULLIGAN")
                    val isFxModule = badge.contains("REVERSIÓN") ||
                        badge.contains("REM") ||
                        badge.contains("CARRY") ||
                        badge.contains("CCL") ||
                        badge.contains("PASS-THRU") ||
                        badge.contains("RUEDA") ||
                        badge.contains("PROFUNDA") ||
                        badge.contains("ROFEX") ||
                        badge.contains("DXY") ||
                        badge.contains("RESORTE")
                    val chipColor = when {
                        isNegativeEvent -> LossCrimson
                        isFxModule -> ExchangeCyan
                        else -> ReservesGold
                    }
                    val chipBg = when {
                        isNegativeEvent -> LossCrimsonContainer
                        isFxModule -> ExchangeCyanContainer
                        else -> ReservesGoldContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = chipBg
                    ) {
                        Text(
                            text = badge,
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = chipColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = TerminalBorder.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Res:",
                        style = MaterialTheme.typography.bodySmall,
                        color = ReservesGold
                    )
                    Text(
                        text = NumberFormatters.formatCurrency(record.newReserves),
                        style = MonoSmallStyle,
                        color = TextPrimary
                    )
                    if (record.reservesHitFloor) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Límite mínimo alcanzado",
                            tint = LossCrimson,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "FX:",
                        style = MaterialTheme.typography.bodySmall,
                        color = ExchangeCyan
                    )
                    Text(
                        text = NumberFormatters.formatCurrency(record.newExchangeRate),
                        style = MonoSmallStyle,
                        color = TextPrimary
                    )
                    if (record.exchangeGapPct > 0.05) {
                        Text(
                            text = "· Par ${NumberFormatters.formatCurrency(record.newParallelExchangeRate)}",
                            style = MonoSmallStyle.copy(fontSize = 11.sp),
                            color = ParallelAmber
                        )
                    }
                    if (record.exchangeHitFloor) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Límite mínimo alcanzado",
                            tint = LossCrimson,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DieOutcomeChip(
    label: String,
    value: Double
) {
    val color = when {
        value > 0.0001 -> GainEmerald
        value < -0.0001 -> LossCrimson
        else -> NeutralSlate
    }
    val bg = when {
        value > 0.0001 -> GainEmeraldContainer
        value < -0.0001 -> LossCrimsonContainer
        else -> TerminalSurfaceElevated
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = "$label ${NumberFormatters.formatDieFace(value)}",
            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}
