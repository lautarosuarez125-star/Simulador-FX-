package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveCurrencySwap
import com.example.model.AmericasCurrencyCatalog
import com.example.model.AmericasRegionFilter
import com.example.model.CurrencyVolatilityTier
import com.example.model.MonetaryPolicyMath
import com.example.model.SimulatorUiState
import com.example.model.SwapCountryUsage
import com.example.ui.theme.DebtViolet
import com.example.ui.theme.DebtVioletContainer
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.ExchangeCyanContainer
import com.example.ui.theme.GainEmerald
import com.example.ui.theme.GainEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFamily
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CurrencySwapSection(
    state: SimulatorUiState,
    onSelectRegion: (AmericasRegionFilter) -> Unit,
    onRollRoulette: () -> Unit,
    onOpenPicker: () -> Unit,
    onActivateSwap: () -> Unit,
    onToggleAutoRegionalSwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = state.selectedSwapCurrency
    val canActivateSwap = !state.isRolling &&
        state.activeCurrencySwaps.size < MonetaryPolicyMath.MAX_ACTIVE_REGIONAL_SWAPS

    val tierAccent = when (currency.tier) {
        CurrencyVolatilityTier.RESERVE_STRONG -> GainEmerald
        CurrencyVolatilityTier.REGIONAL_STABLE -> ExchangeCyan
        CurrencyVolatilityTier.EMERGING_MIXED -> ParallelAmber
        CurrencyVolatilityTier.HIGH_VOLATILITY -> LossCrimson
    }
    val tierContainer = when (currency.tier) {
        CurrencyVolatilityTier.RESERVE_STRONG -> GainEmeraldContainer
        CurrencyVolatilityTier.REGIONAL_STABLE -> ExchangeCyanContainer
        CurrencyVolatilityTier.EMERGING_MIXED -> ParallelAmberContainer
        CurrencyVolatilityTier.HIGH_VOLATILITY -> LossCrimsonContainer
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("currency_swap_section"),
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
                        imageVector = Icons.Rounded.CurrencyExchange,
                        contentDescription = null,
                        tint = ExchangeCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Swap Regional (${AmericasCurrencyCatalog.All.size} Monedas)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ExchangeCyanContainer
                ) {
                    Text(
                        text = "${state.activeCurrencySwaps.size}/${MonetaryPolicyMath.MAX_ACTIVE_REGIONAL_SWAPS} líneas",
                        style = MonoSmallStyle,
                        color = ExchangeCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Auto-Swap toggle driven by dice & critical reserves
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = TerminalObsidian,
                border = BorderStroke(
                    1.dp,
                    if (state.config.autoRegionalSwap) ExchangeCyan.copy(alpha = 0.55f) else TerminalBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoMode,
                            contentDescription = null,
                            tint = if (state.config.autoRegionalSwap) ExchangeCyan else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Swap Auto (Dados · Máx. ${MonetaryPolicyMath.MAX_ACTIVE_REGIONAL_SWAPS})",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                            val autoSubtitle = when {
                                !state.config.autoRegionalSwap ->
                                    "Dispara por racha negativa D1 (≥2t), ruptura de techo o reservas críticas"
                                state.autoSwapCooldownRolls > 0 ->
                                    "Activo · Pausa ${state.autoSwapCooldownRolls}t antes del próximo disparo"
                                else ->
                                    "Activo · Listo (Racha D1 ≥2t / Def. Banda / Estrés)"
                            }
                            Text(
                                text = autoSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Switch(
                        checked = state.config.autoRegionalSwap,
                        onCheckedChange = { onToggleAutoRegionalSwap() },
                        modifier = Modifier.testTag("auto_swap_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TerminalObsidian,
                            checkedTrackColor = ExchangeCyan,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = TerminalSurfaceElevated
                        )
                    )
                }
            }

            AnimatedVisibility(
                visible = state.config.autoRegionalSwap,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val displayedSwapPower = state.previewSwapPowerFactor ?: state.lastSwapPowerFactor
                SwapPowerMiniDieCard(
                    displayedPower = displayedSwapPower,
                    triggerTag = if (state.isRolling) "Girando" else state.lastAutoSwapTriggerTag,
                    negStreak = state.negativeReservesDieStreak,
                    bandEnabled = state.config.exchangeBandEnabled,
                    cooldownRolls = state.autoSwapCooldownRolls,
                    isRolling = state.isRolling
                )
            }

            if (state.activeSwapReservesUsd > 0.01) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ReservesGoldContainer,
                    border = BorderStroke(1.dp, ReservesGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "Refuerzo temporal en reservas: +${NumberFormatters.formatCurrency(state.activeSwapReservesUsd)} USD M (vence en 5t)",
                        style = MonoSmallStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = ReservesGold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Region filter chips for dice roulette & quick scoping
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AmericasRegionFilter.entries.forEach { regionFilter ->
                    val selected = state.config.selectedSwapRegion == regionFilter
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectRegion(regionFilter) }
                            .testTag("swap_region_${regionFilter.name.lowercase()}"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) ExchangeCyanContainer else TerminalSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) ExchangeCyan else TerminalBorder)
                    ) {
                        Text(
                            text = regionFilter.label,
                            style = MonoSmallStyle.copy(fontSize = 11.sp),
                            color = if (selected) ExchangeCyan else TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Active partner currency card + Bilateral FX die profile
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("selected_swap_currency_card"),
                shape = RoundedCornerShape(10.dp),
                color = TerminalObsidian,
                border = BorderStroke(1.dp, tierAccent.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${currency.countryName} · ${currency.isoCode}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${currency.currencyName} (${currency.region.label})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tierContainer
                        ) {
                            Text(
                                text = currency.tier.label,
                                style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = tierAccent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dado bilateral: [${NumberFormatters.formatDieFace(currency.bilateralMinPct)}% ; ${NumberFormatters.formatDieFace(currency.bilateralMaxPct)}%]",
                            style = MonoSmallStyle.copy(fontSize = 11.sp),
                            color = ReservesGold
                        )
                        Text(
                            text = "Spread ${NumberFormatters.formatEditableOneDecimal(currency.baseSpreadPct)}%",
                            style = MonoSmallStyle.copy(fontSize = 11.sp),
                            color = TextMuted
                        )
                    }

                    if (state.lastBilateralDiePct != null) {
                        val dieColor = if (state.lastBilateralDiePct >= 0.0) GainEmerald else LossCrimson
                        Text(
                            text = "Último dado bilateral (${state.lastSwapCountryLabel ?: currency.isoCode}): ${NumberFormatters.formatDieFace(state.lastBilateralDiePct)}%",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = dieColor
                        )
                    }
                }
            }

            // Roulette Die + Manual Country Picker buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRollRoulette,
                    enabled = !state.isRolling,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ReservesGoldContainer,
                        contentColor = ReservesGold,
                        disabledContentColor = TextMuted
                    ),
                    border = BorderStroke(1.dp, ReservesGold.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("swap_roulette_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ruleta Dado",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onOpenPicker,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = TerminalSurfaceElevated,
                        contentColor = ExchangeCyan
                    ),
                    border = BorderStroke(1.dp, ExchangeCyan.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("swap_picker_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Elegir (${AmericasCurrencyCatalog.All.size})",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        maxLines = 1
                    )
                }
            }

            // Activate tactical Bilateral Swap line
            OutlinedButton(
                onClick = onActivateSwap,
                enabled = canActivateSwap,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ExchangeCyanContainer,
                    contentColor = ExchangeCyan,
                    disabledContainerColor = TerminalSurfaceElevated,
                    disabledContentColor = TextMuted
                ),
                border = BorderStroke(
                    1.dp,
                    if (canActivateSwap) ExchangeCyan else TerminalBorder
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("activate_currency_swap_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.activeCurrencySwaps.size >= MonetaryPolicyMath.MAX_ACTIVE_REGIONAL_SWAPS) {
                        "Máximo de ${MonetaryPolicyMath.MAX_ACTIVE_REGIONAL_SWAPS} Swaps bilaterales activos"
                    } else {
                        "Activar Swap ${currency.isoCode} (~18 USD M · 5t)"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (state.lastCurrencySwapNote != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TerminalObsidian,
                    border = BorderStroke(1.dp, TerminalBorder)
                ) {
                    Text(
                        text = state.lastCurrencySwapNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            if (state.activeCurrencySwaps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.activeCurrencySwaps.forEach { swap ->
                        ActiveCurrencySwapRow(swap = swap)
                    }
                }
            }

            TopSwapCountriesCard(topCountries = state.topSwapCountries)
        }
    }
}

@Composable
private fun TopSwapCountriesCard(
    topCountries: List<SwapCountryUsage>
) {
    val maxRequests = (topCountries.maxOfOrNull { it.requestCount } ?: 1).coerceAtLeast(1)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("top_swap_countries_card"),
        shape = RoundedCornerShape(10.dp),
        color = TerminalObsidian,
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = ReservesGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Top 5 Países Más Solicitados",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ReservesGoldContainer
                ) {
                    Text(
                        text = "Acumulativo",
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = ReservesGold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (topCountries.isEmpty()) {
                Text(
                    text = "Sin solicitudes aún. Activa swaps manuales o automáticos para construir el ranking regional.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            } else {
                topCountries.forEachIndexed { index, item ->
                    val rankColor = when (index) {
                        0 -> ReservesGold
                        1 -> ExchangeCyan
                        2 -> GainEmerald
                        else -> TextSecondary
                    }
                    val ratio = (item.requestCount.toFloat() / maxRequests.toFloat()).coerceIn(0.12f, 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("top_swap_country_${index + 1}"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                    color = rankColor
                                )
                                Text(
                                    text = item.countryName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = ExchangeCyanContainer
                                ) {
                                    Text(
                                        text = item.isoCode,
                                        style = MonoSmallStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = ExchangeCyan,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            Text(
                                text = "${item.requestCount} sol. · +${NumberFormatters.formatCurrency(item.totalUsdRequested)}",
                                style = MonoSmallStyle.copy(fontSize = 11.sp),
                                color = rankColor
                            )
                        }

                        LinearProgressIndicator(
                            progress = { ratio },
                            color = rankColor,
                            trackColor = TerminalSurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveCurrencySwapRow(swap: ActiveCurrencySwap) {
    val elapsed = (swap.totalRolls - swap.remainingRolls).coerceAtLeast(0)
    val progress = elapsed.toFloat() / swap.totalRolls.coerceAtLeast(1).toFloat()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_currency_swap_${swap.id}"),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ExchangeCyanContainer
                    ) {
                        Text(
                            text = "Swap ${swap.isoCode}",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            color = ExchangeCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${swap.countryName}: +${NumberFormatters.formatCurrency(swap.principalUsd)}",
                        style = MonoSmallStyle.copy(fontSize = 11.sp),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (swap.remainingRolls == 1) ReservesGold else TextMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${swap.remainingRolls}t · ${NumberFormatters.formatDieFace(swap.entryBilateralDiePct)}%",
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = if (swap.remainingRolls == 1) ReservesGold else TextSecondary
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = ExchangeCyan,
                trackColor = TerminalSurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
private fun SwapPowerMiniDieCard(
    displayedPower: Double?,
    triggerTag: String?,
    negStreak: Int,
    bandEnabled: Boolean,
    cooldownRolls: Int,
    isRolling: Boolean
) {
    val scale by animateFloatAsState(
        targetValue = if (isRolling) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swapPowerDieScale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (isRolling) -6f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swapPowerDieTilt"
    )

    val accentColor = when {
        triggerTag == "Banda" -> LossCrimson
        triggerTag == "Racha" -> ReservesGold
        displayedPower != null && displayedPower >= 1.25 -> ReservesGold
        else -> ExchangeCyan
    }
    val badgeBg = when (triggerTag) {
        "Banda" -> LossCrimsonContainer
        "Racha" -> ReservesGoldContainer
        "Estrés" -> ParallelAmberContainer
        else -> ExchangeCyanContainer
    }
    val cubeBg = when {
        displayedPower == null -> TerminalSurfaceElevated
        triggerTag == "Banda" -> LossCrimsonContainer.copy(alpha = 0.65f)
        displayedPower >= 1.25 -> ReservesGoldContainer.copy(alpha = 0.65f)
        else -> ExchangeCyanContainer.copy(alpha = 0.55f)
    }

    val statusHint = when {
        negStreak >= MonetaryPolicyMath.AUTO_SWAP_NEG_STREAK_TRIGGER ->
            "Racha D1: -${negStreak}t (disparo)"
        negStreak > 0 ->
            "Racha D1: -${negStreak}/${MonetaryPolicyMath.AUTO_SWAP_NEG_STREAK_TRIGGER}"
        cooldownRolls > 0 ->
            "Cooldown ${cooldownRolls}t"
        bandEnabled ->
            "Racha ≥2t · Def. Banda"
        else ->
            "Racha ≥2t · Estrés D1"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("swap_power_mini_die"),
        shape = RoundedCornerShape(12.dp),
        color = TerminalObsidian,
        border = BorderStroke(1.dp, if (isRolling) accentColor else TerminalBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .width(92.dp)
                    .height(58.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        rotationZ = tilt
                    }
                    .testTag("swap_power_mini_cube"),
                shape = RoundedCornerShape(14.dp),
                color = cubeBg,
                border = BorderStroke(
                    width = 1.4.dp,
                    color = if (isRolling) accentColor else accentColor.copy(alpha = 0.55f)
                )
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.06f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.22f)
                                )
                            )
                        )
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "D-SWAP",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = TextMuted,
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                    Text(
                        text = "×",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = accentColor.copy(alpha = 0.85f),
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                    val valueText = if (displayedPower != null) {
                        "${NumberFormatters.formatEditableDecimal(displayedPower)}×"
                    } else {
                        "—"
                    }
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (displayedPower == null) NeutralSlate else accentColor,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Potencia Swap Auto",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg,
                        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = triggerTag ?: "Listo",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = accentColor,
                            modifier = Modifier
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                .testTag("swap_trigger_badge")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "[${NumberFormatters.formatEditableDecimal(MonetaryPolicyMath.SWAP_DIE_MIN_POWER)}× ; ${NumberFormatters.formatEditableDecimal(MonetaryPolicyMath.SWAP_DIE_MAX_POWER)}×]",
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = TextSecondary
                    )
                    Text(
                        text = statusHint,
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = if (negStreak > 0) ReservesGold else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

