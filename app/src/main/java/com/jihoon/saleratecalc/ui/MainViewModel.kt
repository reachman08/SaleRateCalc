package com.jihoon.saleratecalc.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jihoon.saleratecalc.BuildConfig
import com.jihoon.saleratecalc.CrashLogger
import com.jihoon.saleratecalc.R
import com.jihoon.saleratecalc.core.BuiltInCurrencies
import com.jihoon.saleratecalc.core.CalcEngine
import com.jihoon.saleratecalc.core.CalcResult
import com.jihoon.saleratecalc.core.Currency
import com.jihoon.saleratecalc.core.CurrencyJson
import com.jihoon.saleratecalc.core.FxEngine
import com.jihoon.saleratecalc.core.InputSanitizer
import com.jihoon.saleratecalc.core.KeypadExpression
import com.jihoon.saleratecalc.core.MoneyFormat
import com.jihoon.saleratecalc.core.UpdateSecurity
import com.jihoon.saleratecalc.data.FxApi
import com.jihoon.saleratecalc.data.GithubSync
import com.jihoon.saleratecalc.data.HistoryEntity
import com.jihoon.saleratecalc.data.HistoryRepository
import com.jihoon.saleratecalc.data.NetworkState
import com.jihoon.saleratecalc.data.SettingsRepository
import com.jihoon.saleratecalc.update.AppUpdateManager
import com.jihoon.saleratecalc.update.UpdateInfo
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CurrencyUpdateStatus {
    data object Idle : CurrencyUpdateStatus
    data object Updating : CurrencyUpdateStatus
    data class Success(val count: Int) : CurrencyUpdateStatus
    data object Error : CurrencyUpdateStatus
}

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object Latest : UpdateStatus
    data object CheckError : UpdateStatus
    data class Available(
        val info: UpdateInfo,
        val downloading: Boolean = false,
        val progress: Int = 0,
        val downloadError: String? = null,
        @StringRes val noticeRes: Int? = null
    ) : UpdateStatus
}

sealed interface UiEvent {
    data class ToastRes(@StringRes val resId: Int) : UiEvent
}

/** 환율 탭에서 지금 입력 중인 칸 */
enum class FxField { FROM, TO }

/** 계산 탭에서 지금 입력 중인 칸 */
enum class CalcField { PRICE, DISCOUNT, EXTRA }

/** 화면 전체가 구독하는 상태 한 묶음 */
data class UiState(
    val loaded: Boolean = false,
    val language: String = "ko",
    val allCurrencies: List<Currency> = BuiltInCurrencies.ALL,
    val extraCurrencies: List<Currency> = emptyList(),
    val activeCodes: List<String> = BuiltInCurrencies.DEFAULT_ACTIVE,
    val defaultTaxPercent: Int = 10,
    val rates: Map<String, Double> = emptyMap(),
    val fxUpdatedAtEpochSec: Long? = null,
    val fxFetchedAtMs: Long? = null,
    val fxSessionOnline: Boolean = false,
    val fxRefreshing: Boolean = false,
    val fxError: Boolean = false,
    // 계산 탭 (내장 키패드)
    val calcCurrency: String = "JPY",
    val calcPriceText: String = "",
    val calcDiscountText: String = "0",
    val calcExtraEnabled: Boolean = false,
    val calcExtraText: String = "0",
    val calcTaxPercent: Int = 10,
    val calcMemo: String = "",
    val calcActiveField: CalcField = CalcField.PRICE,
    val calcShowOps: Boolean = false,
    val calcReplaceOnNextDigit: Boolean = true,
    // 환율 탭 (내장 키패드 변환기)
    val fxFrom: String = "JPY",
    val fxTo: String = "KRW",
    val fxFromText: String = "1000",
    val fxToText: String = "",
    val fxActiveField: FxField = FxField.FROM,
    val fxShowOps: Boolean = false,
    val fxReplaceOnNextDigit: Boolean = true,
    // 설정 탭 상태
    val currencyUpdate: CurrencyUpdateStatus = CurrencyUpdateStatus.Idle,
    val crashLogText: String? = null,
    val updateStatus: UpdateStatus = UpdateStatus.Idle,
    // 기록 탭 (Room DB)
    val history: List<HistoryEntity> = emptyList()
) {
    fun currency(code: String): Currency =
        allCurrencies.firstOrNull { it.code == code } ?: BuiltInCurrencies.fallback(code)

    val activeCurrencies: List<Currency> get() = activeCodes.map { currency(it) }
}

/** 화면과 테스트에서 함께 쓰는 계산 도우미: 현재 입력값(수식 가능)으로 할인·세금 결과를 낸다. */
fun computeCalcResult(s: UiState): CalcResult {
    val price = KeypadExpression.evaluateNumber(s.calcPriceText) ?: 0.0
    val d1 = (KeypadExpression.evaluateNumber(s.calcDiscountText) ?: 0.0).coerceIn(0.0, 100.0)
    val d2 = if (s.calcExtraEnabled) {
        (KeypadExpression.evaluateNumber(s.calcExtraText) ?: 0.0).coerceIn(0.0, 100.0)
    } else 0.0
    return CalcEngine.compute(price, d1, d2, s.calcTaxPercent.toDouble())
}

class MainViewModel(
    app: Application,
    private val settingsRepo: SettingsRepository,
    private val historyRepo: HistoryRepository
) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var defaultsApplied = false
    private var autoRefreshTried = false

    /** 앱에 내장된 전체 통화 목록 (ISO 4217 166개, 오프라인에서도 즉시 사용) */
    private val bundledCurrencies: List<Currency> by lazy {
        try {
            getApplication<Application>().assets.open("currencies.json").bufferedReader(Charsets.UTF_8).use { reader ->
                CurrencyJson.parse(reader.readText())
            }.orEmpty()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { s ->
                val bundled = bundledCurrencies
                // GitHub 에서 새로 받은 통화가 있으면 내장 목록보다 우선하고, 나머지는 내장 목록으로 채운다.
                val all = CurrencyJson.mergeWithBuiltIn(s.extraCurrencies + bundled)
                val validActive = s.activeCurrencyCodes.filter { code -> all.any { it.code == code } }
                val active = if (validActive.size >= 2) validActive else BuiltInCurrencies.DEFAULT_ACTIVE
                _state.update { cur ->
                    cur.copy(
                        loaded = true,
                        language = s.language,
                        extraCurrencies = s.extraCurrencies,
                        allCurrencies = all,
                        activeCodes = active,
                        defaultTaxPercent = s.defaultTaxPercent,
                        rates = s.fxRates,
                        fxUpdatedAtEpochSec = s.fxUpdatedAtEpochSec,
                        fxFetchedAtMs = s.fxFetchedAtMs
                    )
                }
                if (!defaultsApplied) {
                    defaultsApplied = true
                    applyFirstLoadDefaults()
                }
                if (!autoRefreshTried) {
                    autoRefreshTried = true
                    maybeAutoRefresh()
                }
            }
        }
        viewModelScope.launch {
            historyRepo.observeAll().collect { list -> _state.update { it.copy(history = list) } }
        }
    }

    private fun applyFirstLoadDefaults() {
        _state.update { s ->
            val active = s.activeCodes
            val calcCur = when {
                "JPY" in active -> "JPY"
                else -> active.first()
            }
            val fxFrom = when {
                "JPY" in active -> "JPY"
                else -> active.first()
            }
            val fxTo = active.firstOrNull { it != fxFrom } ?: fxFrom
            s.copy(
                calcCurrency = calcCur,
                calcTaxPercent = s.defaultTaxPercent,
                fxFrom = fxFrom,
                fxTo = fxTo
            )
        }
        recomputeFxForward()
    }

    private fun maybeAutoRefresh() {
        val s = _state.value
        val stale = s.fxFetchedAtMs == null || (System.currentTimeMillis() - s.fxFetchedAtMs) > STALE_MS
        if (stale && NetworkState.isOnline(getApplication())) {
            refreshRates(silent = true)
        }
    }

    // ───────────── 계산 탭 (내장 키패드) ─────────────

    fun selectCalcCurrency(code: String) {
        val s = _state.value
        if (s.allCurrencies.none { it.code == code }) return
        val maxDec = s.currency(code).decimals
        _state.update {
            it.copy(
                calcCurrency = code,
                calcPriceText = KeypadExpression.applyMaxDecimals(it.calcPriceText, maxDec)
            )
        }
    }

    fun setCalcActiveField(field: CalcField) {
        if (field == CalcField.EXTRA && !_state.value.calcExtraEnabled) return
        _state.update { s ->
            if (s.calcActiveField == field) s
            else s.copy(calcActiveField = field, calcReplaceOnNextDigit = true)
        }
    }

    /** ⇄ 키: 가격 → 할인율 → (추가 할인율) → 가격 순서로 입력 칸을 바꾼다 */
    fun cycleCalcField() {
        _state.update { s ->
            val next = when (s.calcActiveField) {
                CalcField.PRICE -> CalcField.DISCOUNT
                CalcField.DISCOUNT -> if (s.calcExtraEnabled) CalcField.EXTRA else CalcField.PRICE
                CalcField.EXTRA -> CalcField.PRICE
            }
            s.copy(
                calcActiveField = next,
                calcReplaceOnNextDigit = true,
                calcShowOps = if (next == CalcField.PRICE) s.calcShowOps else false
            )
        }
    }

    private fun calcMaxDecimals(s: UiState, field: CalcField): Int = when (field) {
        CalcField.PRICE -> s.currency(s.calcCurrency).decimals
        CalcField.DISCOUNT, CalcField.EXTRA -> 1
    }

    private fun currentCalcExpr(s: UiState, field: CalcField): String = when (field) {
        CalcField.PRICE -> s.calcPriceText
        CalcField.DISCOUNT -> s.calcDiscountText
        CalcField.EXTRA -> s.calcExtraText
    }

    private fun applyCalcExpr(field: CalcField, expr: String, replaceArmed: Boolean) {
        _state.update { s ->
            when (field) {
                CalcField.PRICE -> s.copy(calcPriceText = expr, calcReplaceOnNextDigit = replaceArmed)
                CalcField.DISCOUNT -> s.copy(calcDiscountText = expr, calcReplaceOnNextDigit = replaceArmed)
                CalcField.EXTRA -> s.copy(calcExtraText = expr, calcReplaceOnNextDigit = replaceArmed)
            }
        }
    }

    private fun clampForField(field: CalcField, expr: String): String =
        if (field == CalcField.PRICE) expr else KeypadExpression.clampToMax(expr, 100.0)

    fun onCalcDigit(digit: Char) {
        val s = _state.value
        val field = s.calcActiveField
        val base = if (s.calcReplaceOnNextDigit) "" else currentCalcExpr(s, field)
        val next = KeypadExpression.appendDigit(base, digit, calcMaxDecimals(s, field))
        applyCalcExpr(field, clampForField(field, next), replaceArmed = false)
    }

    fun onCalcDoubleZero() {
        val s = _state.value
        val field = s.calcActiveField
        val base = if (s.calcReplaceOnNextDigit) "" else currentCalcExpr(s, field)
        val next = KeypadExpression.appendDoubleZero(base, calcMaxDecimals(s, field))
        applyCalcExpr(field, clampForField(field, next), replaceArmed = false)
    }

    fun onCalcDot() {
        val s = _state.value
        val field = s.calcActiveField
        val base = if (s.calcReplaceOnNextDigit) "" else currentCalcExpr(s, field)
        val next = KeypadExpression.appendDecimal(base, calcMaxDecimals(s, field))
        applyCalcExpr(field, clampForField(field, next), replaceArmed = false)
    }

    fun onCalcBackspace() {
        val s = _state.value
        val field = s.calcActiveField
        val next = KeypadExpression.backspace(currentCalcExpr(s, field))
        applyCalcExpr(field, clampForField(field, next), replaceArmed = false)
    }

    fun onCalcClear() {
        val s = _state.value
        applyCalcExpr(s.calcActiveField, "", replaceArmed = false)
    }

    /** ＋－×÷＝ 키: 연산 기호 줄을 여닫고, 할인율 칸에 있었다면 가격 칸으로 옮긴다. */
    fun toggleCalcOps() {
        _state.update { s ->
            val opening = !s.calcShowOps
            if (opening && s.calcActiveField != CalcField.PRICE) {
                s.copy(calcShowOps = true, calcActiveField = CalcField.PRICE, calcReplaceOnNextDigit = true)
            } else {
                s.copy(calcShowOps = opening)
            }
        }
    }

    /** 연산 기호는 가격 칸에서만 쓴다 (1200 + 800 처럼 여러 상품 가격 합산) */
    fun onCalcOperator(op: Char) {
        val s = _state.value
        // ‘=’ 로 결과가 나온 뒤에도 그 값에 이어서 계산할 수 있게, 지금 보이는 값을 그대로 이어 붙인다.
        val expr = KeypadExpression.appendOperator(s.calcPriceText, op)
        if (expr.isEmpty()) return
        _state.update {
            it.copy(
                calcPriceText = expr,
                calcActiveField = CalcField.PRICE,
                calcShowOps = true,
                calcReplaceOnNextDigit = false
            )
        }
    }

    fun onCalcEquals() {
        val s = _state.value
        if (s.calcActiveField != CalcField.PRICE) {
            _state.update { it.copy(calcShowOps = false) }
            return
        }
        when (val result = KeypadExpression.evaluate(s.calcPriceText)) {
            is KeypadExpression.EvalResult.Value -> {
                val maxDec = s.currency(s.calcCurrency).decimals
                val text = KeypadExpression.applyMaxDecimals(
                    KeypadExpression.formatPlain(result.value, maxOf(2, maxDec)),
                    maxDec
                )
                _state.update {
                    it.copy(
                        calcPriceText = text,
                        calcShowOps = false,
                        calcReplaceOnNextDigit = true
                    )
                }
            }
            KeypadExpression.EvalResult.DivisionByZero ->
                _events.tryEmit(UiEvent.ToastRes(R.string.keypad_div_zero))
            else -> _state.update { it.copy(calcShowOps = false) }
        }
    }

    // 기존 입력 API(직접 입력용) — 남겨 두어도 무해하며 필요하면 그대로 동작한다.
    fun onCalcPriceChange(raw: String) {
        val s = _state.value
        val maxDec = s.currency(s.calcCurrency).decimals
        val clean = InputSanitizer.sanitizeAmount(raw, maxDecimals = maxDec)
        _state.update { it.copy(calcPriceText = clean) }
    }

    fun onCalcDiscountChange(raw: String) {
        _state.update { it.copy(calcDiscountText = InputSanitizer.sanitizePercent(raw, maxDecimals = 1)) }
    }

    fun setCalcDiscountValue(value: Double) {
        _state.update {
            it.copy(
                calcDiscountText = MoneyFormat.formatPercent(value.coerceIn(0.0, 100.0)),
                calcReplaceOnNextDigit = if (it.calcActiveField == CalcField.DISCOUNT) true else it.calcReplaceOnNextDigit
            )
        }
    }

    fun toggleExtraDiscount() {
        _state.update { s ->
            val next = !s.calcExtraEnabled
            if (next) {
                s.copy(
                    calcExtraEnabled = true,
                    calcExtraText = if (s.calcExtraText.isBlank()) "0" else s.calcExtraText,
                    calcActiveField = CalcField.EXTRA,
                    calcReplaceOnNextDigit = true,
                    calcShowOps = false
                )
            } else {
                s.copy(
                    calcExtraEnabled = false,
                    calcActiveField = if (s.calcActiveField == CalcField.EXTRA) CalcField.PRICE else s.calcActiveField,
                    calcReplaceOnNextDigit = true
                )
            }
        }
    }

    fun onCalcExtraChange(raw: String) {
        _state.update { it.copy(calcExtraText = InputSanitizer.sanitizePercent(raw, maxDecimals = 1)) }
    }

    fun setCalcExtraValue(value: Double) {
        _state.update { it.copy(calcExtraText = MoneyFormat.formatPercent(value.coerceIn(0.0, 100.0))) }
    }

    fun setCalcTaxPercent(percent: Int) {
        _state.update { it.copy(calcTaxPercent = percent) }
    }

    fun onCalcMemoChange(text: String) {
        _state.update { it.copy(calcMemo = text.take(80)) }
    }

    /** 1탭 저장: 메모가 비어 있으면 자동 라벨로 기록에 저장한다. */
    fun saveCalc() {
        val s = _state.value
        val price = KeypadExpression.evaluateNumber(s.calcPriceText) ?: return
        if (price <= 0.0) return
        val result = computeCalcResult(s)
        val cur = s.currency(s.calcCurrency)
        val conversions = LinkedHashMap<String, Double>()
        for (code in s.activeCodes) {
            if (code == s.calcCurrency) continue
            FxEngine.convert(result.finalAmount, s.calcCurrency, code, s.rates)?.let { conversions[code] = it }
        }
        val autoLabel = "${cur.shortLabel()} ${MoneyFormat.format(result.original, cur)} → ${MoneyFormat.format(result.finalAmount, cur)}"
        val label = s.calcMemo.trim().ifEmpty { autoLabel }
        viewModelScope.launch {
            historyRepo.save(label, System.currentTimeMillis(), s.calcCurrency, result, conversions)
            _state.update { it.copy(calcMemo = "", calcReplaceOnNextDigit = true) }
            _events.tryEmit(UiEvent.ToastRes(R.string.calc_saved_done))
        }
    }

    // ───────────── 환율 탭 (내장 키패드 변환기) ─────────────

    fun refreshRates(silent: Boolean = false) {
        if (_state.value.fxRefreshing) return
        _state.update { it.copy(fxRefreshing = true) }
        viewModelScope.launch {
            val online = NetworkState.isOnline(getApplication())
            val fetched = if (online) FxApi.fetchUsdRates() else null
            if (fetched != null && fetched.rates.isNotEmpty()) {
                val now = System.currentTimeMillis()
                settingsRepo.saveFxRates(fetched.rates, fetched.updatedAtEpochSec, now)
                _state.update {
                    it.copy(
                        rates = fetched.rates,
                        fxUpdatedAtEpochSec = fetched.updatedAtEpochSec,
                        fxFetchedAtMs = now,
                        fxSessionOnline = true,
                        fxRefreshing = false,
                        fxError = false
                    )
                }
                recomputeFxActive()
            } else {
                _state.update { it.copy(fxRefreshing = false, fxSessionOnline = false, fxError = true) }
                if (!silent) _events.tryEmit(UiEvent.ToastRes(R.string.fx_rate_error))
            }
        }
    }

    fun setFxActiveField(field: FxField) {
        _state.update { s ->
            if (s.fxActiveField == field) s
            else s.copy(fxActiveField = field, fxReplaceOnNextDigit = true)
        }
    }

    private fun fxMaxDecimals(s: UiState, field: FxField): Int =
        s.currency(if (field == FxField.FROM) s.fxFrom else s.fxTo).decimals

    private fun currentFxExpr(s: UiState, field: FxField): String =
        if (field == FxField.FROM) s.fxFromText else s.fxToText

    private fun applyFxExpr(field: FxField, expr: String, replaceArmed: Boolean) {
        _state.update { s ->
            if (field == FxField.FROM) s.copy(fxFromText = expr, fxReplaceOnNextDigit = replaceArmed)
            else s.copy(fxToText = expr, fxReplaceOnNextDigit = replaceArmed)
        }
        if (field == FxField.FROM) recomputeFxForward() else recomputeFxBackward()
    }

    fun onFxDigit(digit: Char) {
        val s = _state.value
        val field = s.fxActiveField
        val base = if (s.fxReplaceOnNextDigit) "" else currentFxExpr(s, field)
        applyFxExpr(field, KeypadExpression.appendDigit(base, digit, fxMaxDecimals(s, field)), replaceArmed = false)
    }

    fun onFxDoubleZero() {
        val s = _state.value
        val field = s.fxActiveField
        val base = if (s.fxReplaceOnNextDigit) "" else currentFxExpr(s, field)
        applyFxExpr(field, KeypadExpression.appendDoubleZero(base, fxMaxDecimals(s, field)), replaceArmed = false)
    }

    fun onFxDot() {
        val s = _state.value
        val field = s.fxActiveField
        val base = if (s.fxReplaceOnNextDigit) "" else currentFxExpr(s, field)
        applyFxExpr(field, KeypadExpression.appendDecimal(base, fxMaxDecimals(s, field)), replaceArmed = false)
    }

    fun onFxBackspace() {
        val s = _state.value
        val field = s.fxActiveField
        applyFxExpr(field, KeypadExpression.backspace(currentFxExpr(s, field)), replaceArmed = false)
    }

    fun onFxClear() {
        val s = _state.value
        applyFxExpr(s.fxActiveField, "", replaceArmed = false)
    }

    fun toggleFxOps() {
        _state.update { it.copy(fxShowOps = !it.fxShowOps) }
    }

    fun onFxOperator(op: Char) {
        val s = _state.value
        val field = s.fxActiveField
        val expr = KeypadExpression.appendOperator(currentFxExpr(s, field), op)
        if (expr.isEmpty()) return
        applyFxExpr(field, expr, replaceArmed = false)
    }

    fun onFxEquals() {
        val s = _state.value
        val field = s.fxActiveField
        when (val result = KeypadExpression.evaluate(currentFxExpr(s, field))) {
            is KeypadExpression.EvalResult.Value -> {
                val maxDec = fxMaxDecimals(s, field)
                val text = KeypadExpression.applyMaxDecimals(
                    KeypadExpression.formatPlain(result.value, maxOf(2, maxDec)),
                    maxDec
                )
                _state.update { it.copy(fxShowOps = false) }
                applyFxExpr(field, text, replaceArmed = true)
            }
            KeypadExpression.EvalResult.DivisionByZero ->
                _events.tryEmit(UiEvent.ToastRes(R.string.keypad_div_zero))
            else -> _state.update { it.copy(fxShowOps = false) }
        }
    }

    // 기존 직접 입력 API (호환용)
    fun onFxFromChange(raw: String) {
        val s = _state.value
        val dec = s.currency(s.fxFrom).decimals
        val clean = InputSanitizer.sanitizeAmount(raw, maxDecimals = dec)
        _state.update { it.copy(fxFromText = clean) }
        recomputeFxForward()
    }

    fun onFxToChange(raw: String) {
        val s = _state.value
        val dec = s.currency(s.fxTo).decimals
        val clean = InputSanitizer.sanitizeAmount(raw, maxDecimals = dec)
        _state.update { it.copy(fxToText = clean) }
        recomputeFxBackward()
    }

    fun setFxFrom(code: String) {
        val s = _state.value
        if (s.allCurrencies.none { it.code == code } || code == s.fxFrom) return
        if (code == s.fxTo) {
            _state.update {
                it.copy(
                    fxFrom = code,
                    fxTo = s.fxFrom,
                    fxFromText = s.fxToText,
                    fxToText = s.fxFromText,
                    fxReplaceOnNextDigit = true
                )
            }
        } else {
            val maxDec = s.currency(code).decimals
            _state.update {
                it.copy(
                    fxFrom = code,
                    fxFromText = KeypadExpression.applyMaxDecimals(s.fxFromText, maxDec)
                )
            }
        }
        recomputeFxActive()
    }

    fun setFxTo(code: String) {
        val s = _state.value
        if (s.allCurrencies.none { it.code == code } || code == s.fxTo) return
        if (code == s.fxFrom) {
            _state.update {
                it.copy(
                    fxTo = code,
                    fxFrom = s.fxTo,
                    fxFromText = s.fxToText,
                    fxToText = s.fxFromText,
                    fxReplaceOnNextDigit = true
                )
            }
        } else {
            val maxDec = s.currency(code).decimals
            _state.update {
                it.copy(
                    fxTo = code,
                    fxToText = KeypadExpression.applyMaxDecimals(s.fxToText, maxDec)
                )
            }
        }
        recomputeFxActive()
    }

    fun swapFx() {
        _state.update { s ->
            s.copy(
                fxFrom = s.fxTo,
                fxTo = s.fxFrom,
                fxFromText = s.fxToText,
                fxToText = s.fxFromText,
                fxReplaceOnNextDigit = true
            )
        }
        recomputeFxActive()
    }

    private fun recomputeFxActive() {
        if (_state.value.fxActiveField == FxField.FROM) recomputeFxForward() else recomputeFxBackward()
    }

    private fun recomputeFxForward() {
        _state.update { s ->
            val amount = KeypadExpression.evaluateNumber(s.fxFromText)
            val text = if (amount == null) "" else {
                FxEngine.convert(amount, s.fxFrom, s.fxTo, s.rates)
                    ?.let { MoneyFormat.formatNumber(it, s.currency(s.fxTo).decimals).replace(",", "") }
                    ?: ""
            }
            s.copy(fxToText = text)
        }
    }

    private fun recomputeFxBackward() {
        _state.update { s ->
            val amount = KeypadExpression.evaluateNumber(s.fxToText)
            val text = if (amount == null) "" else {
                FxEngine.convert(amount, s.fxTo, s.fxFrom, s.rates)
                    ?.let { MoneyFormat.formatNumber(it, s.currency(s.fxFrom).decimals).replace(",", "") }
                    ?: ""
            }
            s.copy(fxFromText = text)
        }
    }

    // ───────────── 기록 탭 ─────────────

    fun deleteHistory(id: Long) {
        viewModelScope.launch {
            historyRepo.delete(id)
            _events.tryEmit(UiEvent.ToastRes(R.string.history_deleted))
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepo.clearAll()
            _events.tryEmit(UiEvent.ToastRes(R.string.history_cleared))
        }
    }

    // ───────────── 설정 탭 ─────────────

    /** 언어를 DataStore 에 저장한 뒤(완료 후) onDone 으로 Activity.recreate() 를 부른다. */
    fun setLanguage(code: String, onDone: () -> Unit) {
        if (code !in SettingsRepository.SUPPORTED_LANGS) return
        viewModelScope.launch {
            settingsRepo.setLanguage(code)
            onDone()
        }
    }

    fun setDefaultTaxPercent(percent: Int) {
        if (percent != 0 && percent != 8 && percent != 10) return
        _state.update { it.copy(defaultTaxPercent = percent, calcTaxPercent = percent) }
        viewModelScope.launch { settingsRepo.setDefaultTaxPercent(percent) }
    }

    /** 통화 선택 창의 ‘목록 편집’·설정의 즐겨찾기: 통화를 고정/해제한다 (최소 2개 유지) */
    fun toggleActiveCurrency(code: String) {
        val s = _state.value
        if (s.allCurrencies.none { it.code == code }) return
        val next = s.activeCodes.toMutableSet()
        if (code in next) {
            if (next.size <= 2) {
                _events.tryEmit(UiEvent.ToastRes(R.string.settings_currency_min_two))
                return
            }
            next.remove(code)
        } else {
            next.add(code)
        }
        val ordered = s.allCurrencies.map { it.code }.filter { it in next }
        _state.update { cur -> cur.copy(activeCodes = ordered) }
        viewModelScope.launch { settingsRepo.setActiveCurrencyCodes(ordered) }
    }

    fun updateCurrencyList() {
        if (_state.value.currencyUpdate is CurrencyUpdateStatus.Updating) return
        _state.update { it.copy(currencyUpdate = CurrencyUpdateStatus.Updating) }
        viewModelScope.launch {
            val online = NetworkState.isOnline(getApplication())
            val body = if (online) GithubSync.fetchCurrenciesJson() else null
            val extras = CurrencyJson.extrasOnly(CurrencyJson.parse(body))
            if (body != null && extras.isNotEmpty()) {
                settingsRepo.saveExtraCurrenciesJson(body)
                _state.update { it.copy(currencyUpdate = CurrencyUpdateStatus.Success(extras.size)) }
            } else {
                _state.update { it.copy(currencyUpdate = CurrencyUpdateStatus.Error) }
            }
        }
    }

    fun refreshCrashLog() {
        _state.update { it.copy(crashLogText = CrashLogger.read(getApplication())) }
    }

    fun readCrashLogNow(): String? {
        val text = CrashLogger.read(getApplication())
        _state.update { it.copy(crashLogText = text) }
        return text
    }

    fun clearCrashLog() {
        CrashLogger.clear(getApplication())
        _state.update { it.copy(crashLogText = null) }
        _events.tryEmit(UiEvent.ToastRes(R.string.settings_error_cleared))
    }

    fun checkForUpdate() {
        if (_state.value.updateStatus is UpdateStatus.Checking) return
        _state.update { it.copy(updateStatus = UpdateStatus.Checking) }
        AppUpdateManager.check { info, err ->
            if (err != null || info == null) {
                _state.update { it.copy(updateStatus = UpdateStatus.CheckError) }
            } else if (UpdateSecurity.isNewerVersion(BuildConfig.VERSION_CODE, info.latestVersionCode)) {
                _state.update { it.copy(updateStatus = UpdateStatus.Available(info)) }
            } else {
                _state.update { it.copy(updateStatus = UpdateStatus.Latest) }
            }
        }
    }

    fun downloadUpdate() {
        val avail = _state.value.updateStatus as? UpdateStatus.Available ?: return
        if (avail.downloading) return
        _state.update { it.copy(updateStatus = avail.copy(downloading = true, progress = 0, downloadError = null, noticeRes = null)) }
        AppUpdateManager.download(
            getApplication(),
            avail.info,
            onProgress = { p ->
                _state.update { st ->
                    val a = st.updateStatus as? UpdateStatus.Available ?: return@update st
                    st.copy(updateStatus = a.copy(progress = p))
                }
            },
            onDone = { file, err ->
                if (file == null) {
                    _state.update { st ->
                        val a = st.updateStatus as? UpdateStatus.Available ?: return@update st
                        st.copy(updateStatus = a.copy(downloading = false, downloadError = err ?: "error"))
                    }
                } else {
                    val opened = AppUpdateManager.install(getApplication(), file)
                    _state.update { st ->
                        val a = st.updateStatus as? UpdateStatus.Available ?: return@update st
                        val notice = if (opened) R.string.settings_update_install_opened
                        else R.string.settings_install_permission_needed
                        st.copy(updateStatus = a.copy(downloading = false, progress = 100, noticeRes = notice))
                    }
                }
            }
        )
    }

    companion object {
        /** 캐시된 환율이 이보다 오래되면 앱을 열 때 조용히 새로 받아온다 (6시간) */
        const val STALE_MS = 6L * 60 * 60 * 1000

        /** 수동 DI(AppContainer)로 Repository 를 넣어 주는 ViewModelProvider.Factory */
        fun factory(app: Application, container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MainViewModel(app, container.settingsRepository, container.historyRepository)
            }
        }
    }
}
