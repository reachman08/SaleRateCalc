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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jihoon.saleratecalc.R
import com.jihoon.saleratecalc.core.FxEngine
import com.jihoon.saleratecalc.core.KeypadExpression
import com.jihoon.saleratecalc.core.MoneyFormat

/**
 * 계산 탭 — 할인·세금 계산기. 환율 탭과 같은 내장 4×4 키패드를 쓴다 (소프트 키보드 없음).
 * ⇄ 키로 가격 → 할인율 → (추가 할인율) 입력 칸을 바꾸고, ＋－×÷＝ 로 여러 상품 가격을 합산한다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalcTab(state: UiState, vm: MainViewModel) {
    val s = state
    val currency = s.currency(s.calcCurrency)
    val calc = computeCalcResult(s)
    val priceValue = KeypadExpression.evaluateNumber(s.calcPriceText) ?: 0.0
    val hasPrice = priceValue > 0.0
    var showPicker by remember { mutableStateOf(false) }

    val priceActive = s.calcActiveField == CalcField.PRICE
    val discountActive = s.calcActiveField == CalcField.DISCOUNT
    val extraActive = s.calcActiveField == CalcField.EXTRA
    val dotEnabled = when (s.calcActiveField) {
        CalcField.PRICE -> currency.decimals > 0
        else -> true
    }
    val discountPercent = KeypadExpression.evaluateNumber(s.calcDiscountText) ?: 0.0

    Column(Modifier.fillMaxSize()) {
        // 위쪽: 컴팩트 입력·결과 (남는 높이에서 스크롤)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ① 통화 버튼 + 원래 가격 상자
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(Modifier.width(136.dp)) {
                    Text(
                        stringResource(R.string.calc_currency_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(3.dp))
                    CurrencyPickerButton(
                        currency = currency,
                        language = s.language,
                        onClick = { showPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        height = 60.dp
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.calc_price_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(3.dp))
                    ValueBox(
                        text = KeypadExpression.formatDisplay(s.calcPriceText),
                        placeholder = stringResource(R.string.calc_price_hint),
                        active = priceActive,
                        onClick = { vm.setCalcActiveField(CalcField.PRICE) },
                        prefix = currency.symbol,
                        modifier = Modifier.fillMaxWidth(),
                        height = 60.dp,
                        fontSize = 24.sp
                    )
                }
            }

            // ② 할인율 상자 + 빠른 칩(10·20·30·50%) + +추가할인 토글
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ValueBox(
                    text = KeypadExpression.formatDisplay(s.calcDiscountText),
                    placeholder = stringResource(R.string.calc_discount_label),
                    active = discountActive,
                    onClick = { vm.setCalcActiveField(CalcField.DISCOUNT) },
                    suffix = "%",
                    modifier = Modifier.width(88.dp),
                    height = 48.dp,
                    fontSize = 21.sp
                )
                listOf(10, 20, 30, 50).forEach { p ->
                    PillSlot(
                        text = "$p%",
                        selected = discountPercent == p.toDouble(),
                        onClick = { vm.setCalcDiscountValue(p.toDouble()) }
                    )
                }
                PillSlot(
                    text = stringResource(R.string.calc_extra_toggle_short),
                    selected = s.calcExtraEnabled,
                    onClick = { vm.toggleExtraDiscount() }
                )
            }

            // ②-b 추가 할인율 상자 (추가 할인 켰을 때만)
            if (s.calcExtraEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ValueBox(
                        text = KeypadExpression.formatDisplay(s.calcExtraText),
                        placeholder = stringResource(R.string.calc_extra_label),
                        active = extraActive,
                        onClick = { vm.setCalcActiveField(CalcField.EXTRA) },
                        suffix = "%",
                        modifier = Modifier.width(126.dp),
                        height = 46.dp,
                        fontSize = 20.sp
                    )
                    Text(
                        stringResource(
                            R.string.calc_effective_discount,
                            MoneyFormat.formatPercent(calc.effectiveDiscountPercent)
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // ③ 세금 알약 (없음 / 8% / 10%) — 왼쪽 정렬
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    stringResource(R.string.calc_tax_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(0, 8, 10).forEach { t ->
                    CompactPill(
                        text = if (t == 0) stringResource(R.string.calc_tax_none_short) else "$t%",
                        selected = s.calcTaxPercent == t,
                        onClick = { vm.setCalcTaxPercent(t) }
                    )
                }
            }

            // ④ 결과 스트립: 최종 금액(크게) + 아낀 금액 + 환산가 + 💾 저장(왼쪽)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val onColor = MaterialTheme.colorScheme.onPrimaryContainer
                    Text(
                        stringResource(R.string.calc_result_final),
                        style = MaterialTheme.typography.labelLarge,
                        color = onColor.copy(alpha = 0.85f)
                    )
                    if (!hasPrice) {
                        Text(
                            stringResource(R.string.calc_need_price),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onColor.copy(alpha = 0.85f)
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                            Button(
                                onClick = { vm.saveCalc() },
                                enabled = false,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    "💾 " + stringResource(R.string.calc_save),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Text(
                            MoneyFormat.format(calc.finalAmount, currency),
                            fontSize = 32.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = onColor
                        )
                        val metaParts = ArrayList<String>()
                        metaParts.add(
                            stringResource(R.string.calc_result_saved) + " " +
                                MoneyFormat.format(calc.savedAmount, currency)
                        )
                        if (calc.hasDiscount) {
                            metaParts.add(
                                stringResource(
                                    R.string.calc_effective_discount,
                                    MoneyFormat.formatPercent(calc.effectiveDiscountPercent)
                                )
                            )
                        }
                        Text(
                            metaParts.joinToString(" · "),
                            fontSize = 14.sp,
                            color = onColor.copy(alpha = 0.9f)
                        )
                        if (calc.hasTax) {
                            val taxLine = stringResource(R.string.calc_result_discounted) + " " +
                                MoneyFormat.format(calc.discountedAmount, currency) + " · " +
                                stringResource(
                                    R.string.calc_result_tax,
                                    MoneyFormat.formatPercent(calc.taxPercent)
                                ) + " " + MoneyFormat.format(calc.taxAmount, currency)
                            Text(taxLine, fontSize = 14.sp, color = onColor.copy(alpha = 0.9f))
                        }
                        val converted = conversionText(s, calc.finalAmount)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { vm.saveCalc() },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    "💾 " + stringResource(R.string.calc_save),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (converted.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.calc_convert_line, converted),
                                    fontSize = 14.sp,
                                    color = onColor.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ＋－×÷＝ 연산 기호 줄 (필요할 때만 펼침)
        if (s.calcShowOps) {
            OperatorStrip(
                onOperator = vm::onCalcOperator,
                onEquals = vm::onCalcEquals,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // 환율 탭과 같은 공용 4×4 내장 숫자 키패드
        NumericKeypad4x4(
            dotEnabled = dotEnabled,
            operatorStripOpen = s.calcShowOps,
            row2Text = "⇄",
            row2Desc = stringResource(R.string.keypad_cycle),
            row3Desc = stringResource(R.string.keypad_operators),
            onDigit = vm::onCalcDigit,
            onDoubleZero = vm::onCalcDoubleZero,
            onDot = vm::onCalcDot,
            onBackspace = vm::onCalcBackspace,
            onClear = vm::onCalcClear,
            onRow2 = vm::cycleCalcField,
            onRow3 = vm::toggleCalcOps
        )
    }

    if (showPicker) {
        CurrencyPickerDialog(
            title = stringResource(R.string.currency_picker_title),
            currencies = s.allCurrencies,
            favoriteCodes = s.activeCodes,
            selectedCode = s.calcCurrency,
            language = s.language,
            onSelect = { code ->
                vm.selectCalcCurrency(code)
                showPicker = false
            },
            onToggleFavorite = vm::toggleActiveCurrency,
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
private fun PillSlot(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
        CompactPill(text = text, selected = selected, onClick = onClick)
    }
}

/** 계산 탭 결과 스트립의 환산가 줄: 즐겨찾기 통화로 바꾼 금액을 "₩81,900 · $57.20" 처럼 */
private fun conversionText(s: UiState, finalAmount: Double): String {
    val parts = ArrayList<String>()
    for (c in s.activeCurrencies) {
        if (c.code == s.calcCurrency) continue
        val converted = FxEngine.convert(finalAmount, s.calcCurrency, c.code, s.rates) ?: continue
        parts.add(MoneyFormat.format(converted, c))
    }
    return parts.joinToString(" · ")
}
