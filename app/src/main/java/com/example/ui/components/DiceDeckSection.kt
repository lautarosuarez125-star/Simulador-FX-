package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AutoSpeed
import com.example.model.CrawlingPegMode
import com.example.model.ImpactMode
import com.example.model.PolicyLever
import com.example.model.SimulatorUiState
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
import com.example.ui.theme.TerminalSurfaceHighlight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters
import kotlin.math.abs

@Composable
fun DiceDeckSection(
    state: SimulatorUiState,
    onRollOnce: () -> Unit,
    onTriggerSwap: () -> Unit,
    onCentralBankIntervene: (Boolean) -> Unit,
    onToggleAutoCentralBank: () -> Unit,
    onToggleAuto: () -> Unit,
    onSelectSpeed: (AutoSpeed) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayedResDie = state.previewReservesDieValue ?: state.lastReservesDieValue
    val displayedFxDie = state.previewExchangeDieValue ?: state.lastExchangeDieValue
    val displayedLiqFactor = state.previewLiquidityFactor ?: state.currentLiquidityFactor
    val displayedLiqCap = ((5.0 * displayedLiqFactor) * 100.0).toInt() / 100.0

    val displayedPegDie = state.previewCrawlingPegDieValue ?: state.lastCrawlingPegDieValue
    val pegSuffix = if (state.config.impactMode == ImpactMode.PERCENTAGE) "%" else ""
    val pegLabel = when (state.config.crawlingPegMode) {
        CrawlingPegMode.FIXED -> if (abs(state.config.crawlingPegStep) >= 0.005) {
            "Peg ${NumberFormatters.formatDieFace(state.config.crawlingPegStep)}$pegSuffix"
        } else {
            null
        }
        CrawlingPegMode.VARIABLE_DICE -> if (displayedPegDie != null) {
            "Peg ${NumberFormatters.formatDieFace(displayedPegDie)}$pegSuffix"
        } else {
            "Peg Var."
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = TerminalSurface,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Pre-roll Bank Liquidity Mini-Die strip
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("liquidity_mini_die"),
                shape = RoundedCornerShape(10.dp),
                color = TerminalObsidian,
                border = BorderStroke(
                    1.dp,
                    if (state.isRolling) ExchangeCyan else TerminalBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ExchangeCyanContainer
                        ) {
                            Text(
                                text = "LIQ ${NumberFormatters.formatEditableDecimal(displayedLiqFactor)}×",
                                style = MonoSmallStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = ExchangeCyan,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "Dado Liquidez Bancaria",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "Tope ${NumberFormatters.formatCurrency(displayedLiqCap)} USD M",
                        style = MonoSmallStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        color = if (displayedLiqFactor < 0.6) LossCrimson else GainEmerald
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinancialDieCard(
                    label = stringResource(R.string.die_reserves_label),
                    accentColor = ReservesGold,
                    displayedValue = displayedResDie,
                    isRolling = state.isRolling,
                    minVal = state.config.reservesMin,
                    maxVal = state.config.reservesMax,
                    impactMode = state.config.impactMode,
                    badgeTag = if (state.lastRollWasSwap && !state.isRolling) "SWAP" else "RND",
                    subFooterLabel = if (state.isCriticalReserves) "Swaps: ${state.swapsRemaining}/3" else null,
                    rotationDirection = 1f,
                    testTag = "die_reserves_card",
                    modifier = Modifier.weight(1f)
                )

                FinancialDieCard(
                    label = stringResource(R.string.die_exchange_label),
                    accentColor = ExchangeCyan,
                    displayedValue = displayedFxDie,
                    isRolling = state.isRolling,
                    minVal = state.config.exchangeMin,
                    maxVal = state.config.exchangeMax,
                    impactMode = state.config.impactMode,
                    badgeTag = "RND",
                    subFooterLabel = pegLabel,
                    rotationDirection = -1f,
                    testTag = "die_exchange_card",
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(
                visible = state.config.crawlingPegMode == CrawlingPegMode.VARIABLE_DICE,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                CrawlingPegMiniDieCard(
                    displayedValue = displayedPegDie,
                    regimeLabel = if (state.isRolling) "Girando" else state.lastCrawlingPegRegime,
                    minVal = state.config.crawlingPegDieMin,
                    maxVal = state.config.crawlingPegDieMax,
                    impactMode = state.config.impactMode,
                    isRolling = state.isRolling,
                    lastFxDie = displayedFxDie
                )
            }

            AnimatedVisibility(
                visible = state.totalDebt > 0.01,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_dice_pressure_banner"),
                    shape = RoundedCornerShape(10.dp),
                    color = DebtVioletContainer.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, DebtViolet.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sesgo Deuda en Dados:",
                            style = MaterialTheme.typography.labelMedium,
                            color = DebtViolet,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Res ${NumberFormatters.formatDieFace(state.currentDebtReservesBias)}$pegSuffix",
                                style = MonoSmallStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = LossCrimson
                            )
                            Text(
                                text = "FX ${NumberFormatters.formatDieFace(state.currentDebtExchangeBias)}$pegSuffix",
                                style = MonoSmallStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = ExchangeCyan
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRollOnce,
                    enabled = !state.isRolling && !state.isAutoRolling,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GainEmerald,
                        contentColor = TerminalObsidian,
                        disabledContainerColor = TerminalSurfaceHighlight,
                        disabledContentColor = TextMuted
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(52.dp)
                        .testTag("roll_dice_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.isRolling) {
                            stringResource(R.string.action_rolling)
                        } else {
                            stringResource(R.string.action_roll_dice)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onToggleAuto,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (state.isAutoRolling) LossCrimsonContainer else TerminalSurfaceElevated,
                        contentColor = if (state.isAutoRolling) LossCrimson else ExchangeCyan
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (state.isAutoRolling) LossCrimson.copy(alpha = 0.7f) else ExchangeCyan.copy(alpha = 0.55f)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("auto_roll_button")
                ) {
                    Icon(
                        imageVector = if (state.isAutoRolling) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isAutoRolling) {
                            stringResource(R.string.action_auto_pause)
                        } else {
                            stringResource(R.string.action_auto_start)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }

            AnimatedVisibility(
                visible = state.isCriticalReserves,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                OutlinedButton(
                    onClick = onTriggerSwap,
                    enabled = !state.isRolling && state.swapsRemaining > 0,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ReservesGoldContainer,
                        contentColor = ReservesGold,
                        disabledContainerColor = TerminalSurfaceElevated,
                        disabledContentColor = TextMuted
                    ),
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = if (state.swapsRemaining > 0) ReservesGold else TerminalBorder
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("swap_rescue_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.swapsRemaining > 0) {
                            "Activar Swap ${state.selectedSwapCurrency.isoCode} (${state.swapsRemaining}/3 disponibles)"
                        } else {
                            "Rescates Swap agotados en esta sesión (0/3)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = TerminalBorder.copy(alpha = 0.6f))

            // Central Bank FX Intervention controls
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = ExchangeCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Intervención Banco Central",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary
                        )
                    }

                    val autoCb = state.config.autoCentralBankIntervention
                    val autoCbLocked = state.ministerSession.isLeverLocked(PolicyLever.AUTO_CB_INTERVENTION)
                    val ministerAccent = ministerAccentColor(state.ministerSession.profile)
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !autoCbLocked, onClick = onToggleAutoCentralBank)
                            .testTag("cb_auto_toggle"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (autoCb) ExchangeCyanContainer else TerminalSurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (autoCbLocked) ministerAccent.copy(alpha = 0.65f) else if (autoCb) ExchangeCyan else TerminalBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (autoCbLocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Bloqueado por ministro",
                                    tint = ministerAccent,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = if (autoCb) "BCRA Auto: ON" else "BCRA Auto: OFF",
                                style = MonoSmallStyle.copy(fontSize = 11.sp),
                                color = if (autoCb) ExchangeCyan else TextMuted
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCentralBankIntervene(true) },
                        enabled = state.currentReserves > 0.01 && !state.isRolling,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = TerminalObsidian,
                            contentColor = ExchangeCyan,
                            disabledContentColor = TextMuted
                        ),
                        border = BorderStroke(1.dp, TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cb_sell_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Vender (${NumberFormatters.formatEditableDecimal(state.currentLiquidityCapUsd)})",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { onCentralBankIntervene(false) },
                        enabled = !state.isRolling,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = TerminalObsidian,
                            contentColor = ReservesGold,
                            disabledContentColor = TextMuted
                        ),
                        border = BorderStroke(1.dp, TerminalBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cb_buy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Comprar (${NumberFormatters.formatEditableDecimal(state.currentLiquidityCapUsd)})",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Cadencia automática:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AutoSpeed.entries.forEach { speed ->
                        val selected = state.config.autoSpeed == speed
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectSpeed(speed) }
                                .testTag("speed_chip_${speed.name.lowercase()}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) ExchangeCyan.copy(alpha = 0.16f) else TerminalSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) ExchangeCyan else TerminalBorder
                            )
                        ) {
                            Text(
                                text = speed.label,
                                style = MonoSmallStyle,
                                color = if (selected) ExchangeCyan else TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinancialDieCard(
    label: String,
    accentColor: Color,
    displayedValue: Double?,
    isRolling: Boolean,
    minVal: Double,
    maxVal: Double,
    impactMode: ImpactMode,
    badgeTag: String,
    subFooterLabel: String?,
    rotationDirection: Float,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isRolling) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dieScale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (isRolling) 6f * rotationDirection else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dieTilt"
    )

    val valueColor by animateColorAsState(
        targetValue = when {
            displayedValue == null -> NeutralSlate
            displayedValue > 0.0001 -> GainEmerald
            displayedValue < -0.0001 -> LossCrimson
            else -> NeutralSlate
        },
        label = "dieValueColor"
    )

    val cubeBg = when {
        displayedValue == null -> TerminalSurfaceElevated
        displayedValue > 0.0001 -> GainEmeraldContainer.copy(alpha = 0.65f)
        displayedValue < -0.0001 -> LossCrimsonContainer.copy(alpha = 0.65f)
        else -> TerminalSurfaceElevated
    }

    Column(
        modifier = modifier.testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = tilt
                },
            shape = RoundedCornerShape(18.dp),
            color = cubeBg,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isRolling) accentColor else accentColor.copy(alpha = 0.5f)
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
                    .padding(10.dp)
            ) {
                Text(
                    text = badgeTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (badgeTag == "SWAP") ReservesGold else TextMuted,
                    modifier = Modifier.align(Alignment.TopStart)
                )

                Text(
                    text = if (impactMode == ImpactMode.PERCENTAGE) "%" else "±u",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.TopEnd)
                )

                val suffix = if (impactMode == ImpactMode.PERCENTAGE && displayedValue != null) "%" else ""
                val textValue = if (displayedValue != null) {
                    NumberFormatters.formatDieFace(displayedValue) + suffix
                } else {
                    "—"
                }

                Text(
                    text = textValue,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = valueColor,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(7.dp),
            color = TerminalObsidian,
            border = BorderStroke(0.8.dp, TerminalBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "[${NumberFormatters.formatDieFace(minVal)} ; ${NumberFormatters.formatDieFace(maxVal)}]",
                    style = MonoSmallStyle.copy(fontSize = 10.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subFooterLabel != null) {
                    Text(
                        text = " · $subFooterLabel",
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CrawlingPegMiniDieCard(
    displayedValue: Double?,
    regimeLabel: String?,
    minVal: Double,
    maxVal: Double,
    impactMode: ImpactMode,
    isRolling: Boolean,
    lastFxDie: Double?,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isRolling) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pegMiniDieScale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (isRolling) 6f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pegMiniDieTilt"
    )

    val regimeAccent = when (regimeLabel) {
        "Congela" -> GainEmerald
        "Frena" -> ExchangeCyan
        "Acelera" -> ParallelAmber
        else -> ExchangeCyan
    }
    val regimeBg = when (regimeLabel) {
        "Congela" -> GainEmeraldContainer
        "Frena" -> ExchangeCyanContainer
        "Acelera" -> ParallelAmberContainer
        else -> TerminalSurfaceElevated
    }
    val cubeBg = when {
        displayedValue == null -> TerminalSurfaceElevated
        regimeLabel == "Congela" -> GainEmeraldContainer.copy(alpha = 0.65f)
        regimeLabel == "Acelera" -> ParallelAmberContainer.copy(alpha = 0.65f)
        else -> ExchangeCyanContainer.copy(alpha = 0.55f)
    }

    val biasHint = when {
        lastFxDie == null -> "Sesgo según D2"
        lastFxDie >= 3.0 -> "D2 ≥ +3,0 → Acelera"
        lastFxDie <= -2.0 -> "D2 ≤ -2,0 → Congela"
        else -> "D2 neutro → Modera"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("crawling_peg_mini_die"),
        shape = RoundedCornerShape(12.dp),
        color = TerminalObsidian,
        border = BorderStroke(
            width = 1.dp,
            color = if (isRolling) regimeAccent else TerminalBorder
        )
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
                    .testTag("crawling_peg_mini_cube"),
                shape = RoundedCornerShape(14.dp),
                color = cubeBg,
                border = BorderStroke(
                    width = 1.4.dp,
                    color = if (isRolling) regimeAccent else regimeAccent.copy(alpha = 0.55f)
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
                        text = "D-PEG",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = TextMuted,
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                    Text(
                        text = if (impactMode == ImpactMode.PERCENTAGE) "%" else "±u",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = regimeAccent.copy(alpha = 0.85f),
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                    val suffix = if (impactMode == ImpactMode.PERCENTAGE && displayedValue != null) "%" else ""
                    val valueText = if (displayedValue != null) {
                        NumberFormatters.formatDieFace(displayedValue) + suffix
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
                        color = if (displayedValue == null) NeutralSlate else regimeAccent,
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
                        text = "Crawling Peg Var.",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = regimeBg,
                        border = BorderStroke(0.8.dp, regimeAccent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = regimeLabel ?: "Listo",
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = regimeAccent,
                            modifier = Modifier
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                .testTag("crawling_peg_regime_badge")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "[${NumberFormatters.formatEditableDecimal(minVal)} ; ${NumberFormatters.formatEditableDecimal(maxVal)}]",
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = TextSecondary
                    )
                    Text(
                        text = biasHint,
                        style = MonoSmallStyle.copy(fontSize = 10.sp),
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

