package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MinisterProfile
import com.example.model.MinisterTermLength
import com.example.model.SimulatorUiState
import com.example.ui.theme.ExchangeCyan
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TerminalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.NumberFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinisterManagementSheet(
    state: SimulatorUiState,
    onAppointMinister: (MinisterProfile, Int) -> Unit,
    onReleaseToFree: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val session = state.ministerSession
    var selectedTermRounds by remember(state.config.ministerTermRounds) {
        mutableIntStateOf(state.config.ministerTermRounds)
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
                .padding(bottom = 22.dp)
                .testTag("minister_management_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Gabinete Económico y Banco Central",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = "Designa un Ministro para imponer su doctrina regulatoria, bloquear palancas clave y aplicar sus modificadores estadísticos (en vivo y Monte Carlo).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (session.isActive) {
                val activeAccent = ministerAccentColor(session.profile)
                val progress = if (session.termLengthRounds > 0) {
                    (session.rollsCompletedInTerm.toFloat() / session.termLengthRounds.toFloat()).coerceIn(0f, 1f)
                } else {
                    1f
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TerminalObsidian,
                    border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "En funciones · Mandato #${session.termNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeAccent
                                )
                                Text(
                                    text = "${session.profile.displayName} (${session.profile.periodLabel})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "${session.rollsCompletedInTerm}/${session.termLengthRounds}t",
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = activeAccent
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            color = activeAccent,
                            trackColor = TerminalSurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val dRes = state.currentReserves - session.termStartReserves
                            val dFx = state.currentExchangeRate - session.termStartExchangeRate
                            val dEmbi = state.currentEmbiBps - session.termStartEmbiBps
                            Text(
                                text = "Δ Res ${NumberFormatters.formatSignedDelta(dRes)} · Δ FX ${NumberFormatters.formatSignedDelta(dFx)} · Δ EMBI ${if (dEmbi > 0) "+" else ""}$dEmbi pb",
                                style = MonoSmallStyle.copy(fontSize = 10.sp),
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onReleaseToFree,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, TerminalBorder),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("minister_release_to_free_button")
                        ) {
                            Text(
                                text = "Relevar cargo y volver a Gestión Libre",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Term length selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Duración de mandato fijo (con reelección al finalizar)",
                    style = MaterialTheme.typography.titleSmall,
                    color = ExchangeCyan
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
                                .clickable { selectedTermRounds = termOpt.rounds }
                                .testTag("minister_term_${termOpt.rounds}"),
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) TerminalObsidian else TerminalSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) ExchangeCyan else TerminalBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Mandato ${termOpt.label}",
                                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) ExchangeCyan else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = TerminalBorder.copy(alpha = 0.6f))

            MinisterProfile.entries.forEach { profile ->
                val isSelected = session.profile == profile
                val accent = ministerAccentColor(profile)
                val container = ministerContainerColor(profile)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAppointMinister(profile, selectedTermRounds) }
                        .testTag("appoint_minister_${profile.id}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) container.copy(alpha = 0.55f) else TerminalObsidian,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else TerminalBorder
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(container),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = ministerIcon(profile),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${profile.periodLabel} · ${profile.doctrineTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                            }

                            if (isSelected) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Ministro activo",
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Activo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = TerminalSurfaceElevated,
                                    border = BorderStroke(1.dp, TerminalBorder)
                                ) {
                                    Text(
                                        text = if (profile == MinisterProfile.NONE) "Liberar" else "Designar ${selectedTermRounds}t",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = profile.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = profile.lockSummary,
                                style = MonoSmallStyle.copy(fontSize = 10.sp),
                                color = TextPrimary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QueryStats,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = profile.statSummary,
                                style = MonoSmallStyle.copy(fontSize = 10.sp),
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
