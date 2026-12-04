package com.example.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MinisterProfile
import com.example.model.MinisterTermLength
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
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters

fun ministerAccentColor(profile: MinisterProfile): Color = when (profile) {
    MinisterProfile.NONE -> TextSecondary
    MinisterProfile.CEREIJO -> ParallelAmber
    MinisterProfile.MARTINEZ_DE_HOZ -> DebtViolet
    MinisterProfile.CAVALLO -> ExchangeCyan
    MinisterProfile.LAVAGNA -> GainEmerald
}

fun ministerContainerColor(profile: MinisterProfile): Color = when (profile) {
    MinisterProfile.NONE -> TerminalSurfaceElevated
    MinisterProfile.CEREIJO -> ParallelAmberContainer
    MinisterProfile.MARTINEZ_DE_HOZ -> DebtVioletContainer
    MinisterProfile.CAVALLO -> ExchangeCyanContainer
    MinisterProfile.LAVAGNA -> GainEmeraldContainer
}

fun ministerIcon(profile: MinisterProfile): ImageVector = when (profile) {
    MinisterProfile.NONE -> Icons.Rounded.Tune
    MinisterProfile.CEREIJO -> Icons.Rounded.Lock
    MinisterProfile.MARTINEZ_DE_HOZ -> Icons.AutoMirrored.Rounded.TrendingUp
    MinisterProfile.CAVALLO -> Icons.Rounded.Shield
    MinisterProfile.LAVAGNA -> Icons.Rounded.AccountBalance
}

@Composable
fun MinisterLockBadge(
    ministerShortName: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Bloqueado por $ministerShortName",
                tint = accentColor,
                modifier = Modifier.size(10.dp)
            )
            Text(
                text = ministerShortName,
                style = MonoSmallStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MinisterHeaderChip(
    state: SimulatorUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val session = state.ministerSession
    val profile = session.profile
    val accent = ministerAccentColor(profile)
    val container = ministerContainerColor(profile)
    val needsReelection = session.isActive && session.rollsRemainingInTerm == 0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("minister_header_chip"),
        shape = RoundedCornerShape(12.dp),
        color = TerminalSurface,
        border = BorderStroke(
            width = if (needsReelection || session.isActive) 1.2.dp else 1.dp,
            color = if (needsReelection) ParallelAmber else if (session.isActive) accent.copy(alpha = 0.65f) else TerminalBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ministerIcon(profile),
                        contentDescription = "Ministro activo: ${profile.displayName}",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (session.isActive) {
                                "${profile.displayName} (${profile.periodLabel})"
                            } else {
                                "Gestión Libre · Sin Ministro"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (session.isActive) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (session.isActive) {
                            session.lastRegulatoryNote ?: profile.doctrineTitle
                        } else {
                            "Toca para designar regulador económico"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = if (session.isActive) accent else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (session.isActive) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (needsReelection) ParallelAmberContainer else container,
                        border = BorderStroke(1.dp, (if (needsReelection) ParallelAmber else accent).copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (needsReelection) {
                                "Reelección"
                            } else {
                                "T ${session.rollsRemainingInTerm}/${session.termLengthRounds}"
                            },
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (needsReelection) ParallelAmber else accent,
                            modifier = Modifier
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                                .testTag("minister_term_badge")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = TerminalObsidian,
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${session.lockedCount()}",
                                style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = TerminalSurfaceElevated,
                        border = BorderStroke(1.dp, TerminalBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gavel,
                                contentDescription = null,
                                tint = ExchangeCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Designar",
                                style = MaterialTheme.typography.labelSmall,
                                color = ExchangeCyan
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinisterReelectionSheet(
    state: SimulatorUiState,
    onReelect: (Int) -> Unit,
    onSwitchMinister: () -> Unit,
    onReleaseToFree: () -> Unit,
    onDismiss: () -> Unit
) {
    val session = state.ministerSession
    val profile = session.profile
    val accent = ministerAccentColor(profile)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTermRounds by remember(session.termLengthRounds) {
        mutableIntStateOf(session.termLengthRounds)
    }

    val deltaRes = state.currentReserves - session.termStartReserves
    val deltaFx = state.currentExchangeRate - session.termStartExchangeRate
    val deltaGap = state.currentExchangeGapPct - session.termStartGapPct
    val deltaEmbi = state.currentEmbiBps - session.termStartEmbiBps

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
                .padding(bottom = 20.dp)
                .testTag("minister_reelection_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ministerContainerColor(profile)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ministerIcon(profile),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Fin de Mandato #${session.termNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                    Text(
                        text = "${profile.displayName} (${profile.periodLabel})",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
            }

            Text(
                text = "Balance tras completar ${session.rollsCompletedInTerm} tiradas bajo ${profile.doctrineTitle}:",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TermDeltaCard(
                    label = "Reservas",
                    beforeAfter = "${NumberFormatters.formatCurrency(session.termStartReserves)} → ${NumberFormatters.formatCurrency(state.currentReserves)}",
                    deltaText = NumberFormatters.formatSignedDelta(deltaRes),
                    isGood = deltaRes >= 0.0,
                    modifier = Modifier.weight(1f)
                )
                TermDeltaCard(
                    label = "FX Oficial",
                    beforeAfter = "${NumberFormatters.formatCurrency(session.termStartExchangeRate)} → ${NumberFormatters.formatCurrency(state.currentExchangeRate)}",
                    deltaText = NumberFormatters.formatSignedDelta(deltaFx),
                    isGood = deltaFx <= 0.25,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TermDeltaCard(
                    label = "Brecha",
                    beforeAfter = "${NumberFormatters.formatEditableDecimal(session.termStartGapPct)}% → ${NumberFormatters.formatEditableDecimal(state.currentExchangeGapPct)}%",
                    deltaText = "${NumberFormatters.formatSignedDelta(deltaGap)}%",
                    isGood = deltaGap <= 1.0,
                    modifier = Modifier.weight(1f)
                )
                TermDeltaCard(
                    label = "EMBI",
                    beforeAfter = "${session.termStartEmbiBps} → ${state.currentEmbiBps} pb",
                    deltaText = "${if (deltaEmbi > 0) "+" else ""}$deltaEmbi pb",
                    isGood = deltaEmbi <= 0,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Duración de renovación",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MinisterTermLength.entries.forEach { termOpt ->
                        val selected = selectedTermRounds == termOpt.rounds
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { selectedTermRounds = termOpt.rounds },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) ministerContainerColor(profile) else TerminalSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) accent else TerminalBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = termOpt.label,
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) accent else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onReelect(selectedTermRounds) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = TerminalObsidian
                ),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("minister_reelect_button")
            ) {
                Text(
                    text = "Reelegir a ${profile.shortName} (+${selectedTermRounds}t)",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSwitchMinister,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ExchangeCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("minister_switch_button")
                ) {
                    Text(
                        text = "Cambiar Ministro",
                        color = ExchangeCyan,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                OutlinedButton(
                    onClick = onReleaseToFree,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TerminalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("minister_release_button")
                ) {
                    Text(
                        text = "Volver a Libre",
                        color = TextSecondary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun TermDeltaCard(
    label: String,
    beforeAfter: String,
    deltaText: String,
    isGood: Boolean,
    modifier: Modifier = Modifier
) {
    val deltaColor = if (isGood) GainEmerald else LossCrimson
    val bgColor = if (isGood) GainEmeraldContainer else LossCrimsonContainer
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = TerminalObsidian,
        border = BorderStroke(1.dp, TerminalBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = bgColor
                ) {
                    Text(
                        text = deltaText,
                        style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = deltaColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = beforeAfter,
                style = MonoSmallStyle.copy(fontSize = 11.sp),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
