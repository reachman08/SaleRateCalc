package com.jihoon.saleratecalc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jihoon.saleratecalc.R
import com.jihoon.saleratecalc.core.ConversionCodec
import com.jihoon.saleratecalc.core.MoneyFormat
import com.jihoon.saleratecalc.data.HistoryEntity

@Composable
fun HistoryTab(state: UiState, vm: MainViewModel) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        // 전체 삭제는 두 번 눌러 확인 (인라인 확인 — 별도 팝업 없음)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (confirmClear) {
                Text(
                    stringResource(R.string.history_confirm_all),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge
                )
                Button(onClick = {
                    confirmClear = false
                    vm.clearHistory()
                }) { Text(stringResource(R.string.history_confirm_yes)) }
                OutlinedButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.history_cancel))
                }
            } else {
                Text(
                    stringResource(R.string.history_count, state.history.size.toString()),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium
                )
                if (state.history.isNotEmpty()) {
                    OutlinedButton(onClick = { confirmClear = true }) {
                        Text(stringResource(R.string.history_delete_all))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (state.history.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(state.history, key = { it.id }) { item ->
                    HistoryCard(item, state, onDelete = { vm.deleteHistory(item.id) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryCard(item: HistoryEntity, state: UiState, onDelete: () -> Unit) {
    val cur = state.currency(item.currencyCode)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        formatTimestamp(item.createdAt),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onDelete) {
                    Text(
                        "🗑 " + stringResource(R.string.history_delete),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    stringResource(R.string.history_final),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    MoneyFormat.format(item.finalAmount, cur),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                stringResource(R.string.history_original, MoneyFormat.format(item.originalPrice, cur)),
                style = MaterialTheme.typography.bodyMedium
            )
            if (item.effectiveDiscountPercent > 0.0) {
                Text(
                    stringResource(
                        R.string.history_discount_line,
                        MoneyFormat.formatPercent(item.effectiveDiscountPercent)
                    ) + " · " + stringResource(
                        R.string.history_saved,
                        MoneyFormat.format(item.savedAmount, cur)
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (item.taxPercent > 0.0) {
                Text(
                    stringResource(
                        R.string.history_tax_line,
                        MoneyFormat.formatPercent(item.taxPercent),
                        MoneyFormat.format(item.taxAmount, cur)
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            val conversions = ConversionCodec.decode(item.conversionsJson)
            if (conversions.isNotEmpty()) {
                Text(
                    stringResource(R.string.history_conversions),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    conversions.forEach { (code, amount) ->
                        val target = state.currency(code)
                        Text(
                            "≈ " + MoneyFormat.format(amount, target),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}
