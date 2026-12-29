package com.jihoon.saleratecalc.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jihoon.saleratecalc.R
import com.jihoon.saleratecalc.core.FxEngine
import com.jihoon.saleratecalc.core.MoneyFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalcTab(state: UiState, vm: MainViewModel) {
    val s = state
    val currency = s.currency(s.calcCurrency)
    val calc = computeCalcResult(s)
    val hasPrice = (MoneyFormat.parseAmount(s.calcPriceText) ?: 0.0) > 0.0
    val discountValue = (s.calcDiscountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0).toFloat()
    val extraValue = (s.calcExtraText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0).toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ① 통화 선택 — 왼쪽 위, 엄지 닿는 곳
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            s.activeCurrencies.forEach { c ->
                FilterChip(
                    selected = c.code == s.calcCurrency,
                    onClick = { vm.selectCalcCurrency(c.code) },
                    label = {
                        Text(c.shortLabel(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                )
            }
        }

        // ② 가격 입력
        OutlinedTextField(
            value = s.calcPriceText,
            onValueChange = vm::onCalcPriceChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.calc_price_label)) },
            placeholder = { Text(stringResource(R.string.calc_price_hint)) },
            prefix = {
                Text(
                    currency.symbol + " ",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            textStyle = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (currency.decimals == 0) KeyboardType.Number else KeyboardType.Decimal,
                imeAction = ImeAction.Done
            ),
            singleLine = true
        )

        // ③ 빠른 할인 칩 — 왼쪽부터
        Text(
            stringResource(R.string.calc_quick_discount),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(5, 10, 15, 20, 30, 50).forEach { p ->
                FilterChip(
                    selected = discountValue == p.toFloat(),
                    onClick = { vm.setCalcDiscountValue(p.toDouble()) },
                    label = { Text("$p%", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        // ④ 할인율 직접 입력 + 슬라이더
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = s.calcDiscountText,
                onValueChange = vm::onCalcDiscountChange,
                modifier = Modifier.width(150.dp),
                label = { Text(stringResource(R.string.calc_discount_label)) },
                suffix = { Text("%", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                textStyle = MaterialTheme.typography.titleLarge,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )
            Slider(
                value = discountValue,
                onValueChange = { vm.setCalcDiscountValue(it.toDouble()) },
                valueRange = 0f..100f,
                modifier = Modifier.weight(1f)
            )
        }

        // ⑤ + 추가 할인 (중복 할인)
        FilterChip(
            selected = s.calcExtraEnabled,
            onClick = { vm.toggleExtraDiscount() },
            label = {
                Text(
                    stringResource(R.string.calc_extra_toggle),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        )
        if (s.calcExtraEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = s.calcExtraText,
                    onValueChange = vm::onCalcExtraChange,
                    modifier = Modifier.width(170.dp),
                    label = { Text(stringResource(R.string.calc_extra_label)) },
                    suffix = { Text("%", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                    textStyle = MaterialTheme.typography.titleLarge,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Slider(
                    value = extraValue,
                    onValueChange = { vm.setCalcExtraValue(it.toDouble()) },
                    valueRange = 0f..100f,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                stringResource(
                    R.string.calc_effective_discount,
                    MoneyFormat.formatPercent(calc.effectiveDiscountPercent)
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // ⑥ 세금 알약 (세금 없음 / 8% / 10%) — 왼쪽 정렬
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(R.string.calc_tax_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            listOf(0, 8, 10).forEach { t ->
                FilterChip(
                    selected = s.calcTaxPercent == t,
                    onClick = { vm.setCalcTaxPercent(t) },
                    label = {
                        Text(
                            if (t == 0) stringResource(R.string.calc_tax_none) else "$t%",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                )
            }
        }

        // ⑦ 큰 결과 카드
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!hasPrice) {
                    Text(
                        stringResource(R.string.calc_result_final),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        stringResource(R.string.calc_need_price),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    Text(
                        stringResource(R.string.calc_result_final),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        MoneyFormat.format(calc.finalAmount, currency),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (calc.hasTax) {
                        Text(
                            stringResource(R.string.calc_result_discounted) + "  " +
                                MoneyFormat.format(calc.discountedAmount, currency),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.calc_result_saved),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            MoneyFormat.format(calc.savedAmount, currency),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (calc.hasTax) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(
                                    R.string.calc_result_tax,
                                    MoneyFormat.formatPercent(calc.taxPercent)
                                ),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                MoneyFormat.format(calc.taxAmount, currency),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    if (calc.hasDiscount) {
                        Text(
                            stringResource(
                                R.string.calc_effective_discount,
                                MoneyFormat.formatPercent(calc.effectiveDiscountPercent)
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (calc.hasTax) {
                        Text(
                            stringResource(R.string.calc_tax_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        // ⑧ 다른 통화로 바로 보기 (실시간 환율 환산)
        if (hasPrice) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.calc_convert_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    s.activeCurrencies.filter { it.code != s.calcCurrency }.forEach { target ->
                        val converted = FxEngine.convert(
                            calc.finalAmount,
                            s.calcCurrency,
                            target.code,
                            s.rates
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(target.shortLabel(), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (converted != null) "≈ " + MoneyFormat.format(converted, target)
                                else stringResource(R.string.calc_rate_unavailable),
                                style = if (converted != null) MaterialTheme.typography.titleMedium
                                else MaterialTheme.typography.bodyMedium,
                                color = if (converted != null) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // ⑨ 왼쪽 정렬 1탭 저장 + 선택 메모
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { vm.saveCalc() },
                enabled = hasPrice,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp)
            ) {
                Text("💾 " + stringResource(R.string.calc_save), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = s.calcMemo,
                onValueChange = vm::onCalcMemoChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.calc_memo_hint), fontSize = 15.sp) },
                textStyle = MaterialTheme.typography.bodyLarge,
                singleLine = true
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
