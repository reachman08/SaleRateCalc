package com.jihoon.saleratecalc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jihoon.saleratecalc.R
import com.jihoon.saleratecalc.core.FxEngine
import com.jihoon.saleratecalc.core.KeypadExpression
import com.jihoon.saleratecalc.core.MoneyFormat

/**
 * 환율 탭 — 참고 스크린샷과 같은 내장 키패드 환율 변환기.
 * 위: 보내는 통화 / 받는 통화 (통화 버튼 + 숫자 상자, 소프트 키보드 없음)
 * 아래: 기준 시각 · 1단위 환율 줄 + 큰 4×4 숫자 키패드
 */
@Composable
fun FxTab(state: UiState, vm: MainViewModel) {
    val s = state
    var pickerTarget by remember { mutableStateOf<FxField?>(null) }
    val fromCurrency = s.currency(s.fxFrom)
    val toCurrency = s.currency(s.fxTo)
    val activeCurrency = if (s.fxActiveField == FxField.FROM) fromCurrency else toCurrency

    Column(Modifier.fillMaxSize()) {
        // 윗줄 제목 + ↻ 환율 새로고침
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.fx_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { vm.refreshRates() }, enabled = !s.fxRefreshing) {
                if (s.fxRefreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                } else {
                    Text(
                        "↻",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 가운데: 두 통화 줄 + 기준 시각/환율 정보
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(R.string.fx_from_currency),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CurrencyPickerButton(
                    currency = fromCurrency,
                    language = s.language,
                    onClick = { pickerTarget = FxField.FROM },
                    modifier = Modifier.weight(1f)
                )
                ValueBox(
                    text = KeypadExpression.formatDisplay(s.fxFromText),
                    placeholder = "0",
                    active = s.fxActiveField == FxField.FROM,
                    onClick = { vm.setFxActiveField(FxField.FROM) },
                    prefix = fromCurrency.symbol,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(2.dp))

            Text(
                stringResource(R.string.fx_to_currency),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CurrencyPickerButton(
                    currency = toCurrency,
                    language = s.language,
                    onClick = { pickerTarget = FxField.TO },
                    modifier = Modifier.weight(1f)
                )
                ValueBox(
                    text = KeypadExpression.formatDisplay(s.fxToText),
                    placeholder = "0",
                    active = s.fxActiveField == FxField.TO,
                    onClick = { vm.setFxActiveField(FxField.TO) },
                    prefix = toCurrency.symbol,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.weight(1f))

            // 정보 줄 — 오른쪽 정렬: 기준 시각(오프라인이면 점 표시) + * 1 JPY = 8.19 KRW
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val ts = s.fxFetchedAtMs?.let { formatTimestampDot(it) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (s.fxFetchedAtMs != null && !s.fxSessionOnline) {
                        Text("●", fontSize = 11.sp, color = MaterialTheme.colorScheme.tertiary)
                        Text(
                            stringResource(R.string.fx_offline_short),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Text(
                        if (ts != null) stringResource(R.string.fx_as_of, ts)
                        else stringResource(R.string.fx_rate_missing),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val rate = FxEngine.rate(s.fxFrom, s.fxTo, s.rates)
                Text(
                    if (rate != null) {
                        stringResource(
                            R.string.fx_pair_rate,
                            s.fxFrom,
                            MoneyFormat.formatRatePlain(rate),
                            s.fxTo
                        )
                    } else {
                        stringResource(R.string.fx_rate_missing)
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // ＋－×÷＝ 연산 기호 줄 (필요할 때만 펼침)
        if (s.fxShowOps) {
            OperatorStrip(
                onOperator = vm::onFxOperator,
                onEquals = vm::onFxEquals,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // 큰 4×4 내장 숫자 키패드
        NumericKeypad4x4(
            dotEnabled = activeCurrency.decimals > 0,
            operatorStripOpen = s.fxShowOps,
            row2Text = "⇅",
            row2Desc = stringResource(R.string.fx_swap_desc),
            row3Desc = stringResource(R.string.keypad_operators),
            onDigit = vm::onFxDigit,
            onDoubleZero = vm::onFxDoubleZero,
            onDot = vm::onFxDot,
            onBackspace = vm::onFxBackspace,
            onClear = vm::onFxClear,
            onRow2 = vm::swapFx,
            onRow3 = vm::toggleFxOps
        )
    }

    val target = pickerTarget
    if (target != null) {
        CurrencyPickerDialog(
            title = stringResource(
                if (target == FxField.FROM) R.string.fx_from_currency else R.string.fx_to_currency
            ),
            currencies = s.allCurrencies,
            favoriteCodes = s.activeCodes,
            selectedCode = if (target == FxField.FROM) s.fxFrom else s.fxTo,
            language = s.language,
            onSelect = { code ->
                if (target == FxField.FROM) vm.setFxFrom(code) else vm.setFxTo(code)
                pickerTarget = null
            },
            onToggleFavorite = vm::toggleActiveCurrency,
            onDismiss = { pickerTarget = null }
        )
    }
}
