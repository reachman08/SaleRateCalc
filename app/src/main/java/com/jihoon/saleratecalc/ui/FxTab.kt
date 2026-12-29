package com.jihoon.saleratecalc.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jihoon.saleratecalc.R
import com.jihoon.saleratecalc.core.Currency
import com.jihoon.saleratecalc.core.FxEngine
import com.jihoon.saleratecalc.core.MoneyFormat

@Composable
fun FxTab(state: UiState, vm: MainViewModel) {
    val s = state
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.fx_title), style = MaterialTheme.typography.headlineMedium)

        // 보내는 금액
        AmountCard(
            label = stringResource(R.string.fx_from),
            amount = s.fxFromText,
            onAmountChange = vm::onFxFromChange,
            currency = s.currency(s.fxFrom),
            active = s.activeCurrencies,
            selectedCode = s.fxFrom,
            onSelectCurrency = vm::setFxFrom
        )

        // ⇅ 방향 바꾸기 — 왼손이 닿는 왼쪽
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            FilledTonalButton(onClick = { vm.swapFx() }, shape = RoundedCornerShape(16.dp)) {
                Text(stringResource(R.string.fx_swap), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // 받는 금액 (양방향 입력)
        AmountCard(
            label = stringResource(R.string.fx_to),
            amount = s.fxToText,
            onAmountChange = vm::onFxToChange,
            currency = s.currency(s.fxTo),
            active = s.activeCurrencies,
            selectedCode = s.fxTo,
            onSelectCurrency = vm::setFxTo
        )

        // 오늘의 환율 카드
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(stringResource(R.string.fx_rates_title), style = MaterialTheme.typography.titleMedium)
                if (s.rates.isEmpty()) {
                    Text(
                        stringResource(R.string.fx_no_rates),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    rateLines(s).forEach { (base, target) ->
                        Text(
                            rateLineText(base, target, s),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    val ts = s.fxFetchedAtMs?.let { formatTimestamp(it) }
                    if (ts != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                stringResource(R.string.fx_updated_at, ts),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Badge(
                                containerColor = if (s.fxSessionOnline) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.tertiary,
                                contentColor = if (s.fxSessionOnline) MaterialTheme.colorScheme.onSecondary
                                else MaterialTheme.colorScheme.onTertiary
                            ) {
                                Text(
                                    stringResource(
                                        if (s.fxSessionOnline) R.string.fx_online
                                        else R.string.fx_offline_cached
                                    ),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ↻ 환율 새로고침 — 왼쪽
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Button(
                onClick = { vm.refreshRates() },
                enabled = !s.fxRefreshing,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    if (s.fxRefreshing) stringResource(R.string.fx_refreshing)
                    else stringResource(R.string.fx_refresh),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AmountCard(
    label: String,
    amount: String,
    onAmountChange: (String) -> Unit,
    currency: Currency,
    active: List<Currency>,
    selectedCode: String,
    onSelectCurrency: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = amount,
                onValueChange = onAmountChange,
                modifier = Modifier.fillMaxWidth(),
                prefix = {
                    Text(
                        currency.symbol + " ",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (currency.decimals == 0) KeyboardType.Number else KeyboardType.Decimal
                ),
                singleLine = true
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                active.forEach { c ->
                    FilterChip(
                        selected = c.code == selectedCode,
                        onClick = { onSelectCurrency(c.code) },
                        label = {
                            Text(c.shortLabel(), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    )
                }
            }
        }
    }
}

/** 환율 카드에 보여 줄 (기준 통화 → 대상 통화) 목록: 주요 쌍(엔·달러)을 먼저, 나머지 활성 통화 쌍도 포함 */
private fun rateLines(s: UiState): List<Pair<String, String>> {
    val out = ArrayList<Pair<String, String>>()
    fun add(base: String, target: String) {
        if (base != target && base in s.activeCodes && target in s.activeCodes && (base to target) !in out) {
            out.add(base to target)
        }
    }
    add(s.fxFrom, s.fxTo)
    for (base in listOf("JPY", "USD")) {
        if (base in s.activeCodes) {
            for (target in s.activeCodes) add(base, target)
        }
    }
    return out
}

/** "100엔 = ₩819", "1달러 = ₩1,432" 같은 환율 문장 */
@Composable
private fun rateLineText(baseCode: String, targetCode: String, s: UiState): String {
    val target = s.currency(targetCode)
    val base = s.currency(baseCode)
    val value = FxEngine.convert(
        FxEngine.baseAmountFor(baseCode),
        baseCode,
        targetCode,
        s.rates
    ) ?: return stringResource(R.string.fx_invalid)
    val formatted = MoneyFormat.formatRateValue(value, target)
    return when (baseCode) {
        "JPY" -> stringResource(R.string.fx_100_jpy, formatted)
        "USD" -> stringResource(R.string.fx_1_usd, formatted)
        else -> stringResource(R.string.fx_rate_generic, base.name(s.language), formatted)
    }
}
