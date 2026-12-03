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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AmericasCurrency
import com.example.model.AmericasCurrencyCatalog
import com.example.model.AmericasRegion
import com.example.model.CurrencyVolatilityTier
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
fun CurrencyPickerSheet(
    selectedCurrencyId: String,
    onSelectCurrency: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }

    val filteredByRegion = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        AmericasRegion.entries.mapNotNull { region ->
            val items = AmericasCurrencyCatalog.All.filter { currency ->
                currency.region == region && (
                    q.isEmpty() ||
                        currency.countryName.lowercase().contains(q) ||
                        currency.currencyName.lowercase().contains(q) ||
                        currency.isoCode.lowercase().contains(q)
                    )
            }
            if (items.isEmpty()) null else region to items
        }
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
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = ExchangeCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Monedas Nacionales (${AmericasCurrencyCatalog.All.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = TextMuted
                    )
                },
                placeholder = {
                    Text("Buscar país, moneda o código (EUR, CHF, BRL, TRY...)")
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = TerminalObsidian,
                    unfocusedContainerColor = TerminalObsidian,
                    focusedBorderColor = ExchangeCyan,
                    unfocusedBorderColor = TerminalBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("currency_picker_search")
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filteredByRegion.forEach { (region, currencies) ->
                    item(key = "header_${region.name}") {
                        Text(
                            text = "${region.label} (${currencies.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = ReservesGold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(
                        items = currencies,
                        key = { it.id }
                    ) { currency ->
                        CurrencyPickerRow(
                            currency = currency,
                            selected = currency.id == selectedCurrencyId,
                            onClick = { onSelectCurrency(currency.id) }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun CurrencyPickerRow(
    currency: AmericasCurrency,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tierAccent = when (currency.tier) {
        CurrencyVolatilityTier.RESERVE_STRONG -> GainEmerald
        CurrencyVolatilityTier.REGIONAL_STABLE -> ExchangeCyan
        CurrencyVolatilityTier.EMERGING_MIXED -> ParallelAmber
        CurrencyVolatilityTier.HIGH_VOLATILITY -> LossCrimson
    }
    val tierBg = when (currency.tier) {
        CurrencyVolatilityTier.RESERVE_STRONG -> GainEmeraldContainer
        CurrencyVolatilityTier.REGIONAL_STABLE -> ExchangeCyanContainer
        CurrencyVolatilityTier.EMERGING_MIXED -> ParallelAmberContainer
        CurrencyVolatilityTier.HIGH_VOLATILITY -> LossCrimsonContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("currency_option_${currency.id}"),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ExchangeCyanContainer.copy(alpha = 0.5f) else TerminalObsidian,
        border = BorderStroke(1.dp, if (selected) ExchangeCyan else TerminalBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = currency.countryName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = TerminalSurfaceElevated
                    ) {
                        Text(
                            text = currency.isoCode,
                            style = MonoSmallStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = ReservesGold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = "${currency.currencyName} · Dado [${NumberFormatters.formatDieFace(currency.bilateralMinPct)}% ; ${NumberFormatters.formatDieFace(currency.bilateralMaxPct)}%]",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tierBg
                ) {
                    Text(
                        text = currency.tier.label,
                        style = MonoSmallStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = tierAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Moneda seleccionada",
                        tint = ExchangeCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
