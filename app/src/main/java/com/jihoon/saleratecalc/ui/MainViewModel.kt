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
    // 계산 탭
    val calcCurrency: String = "JPY",
    val calcPriceText: String = "",
    val calcDiscountText: String = "0",
    val calcExtraEnabled: Boolean = false,
    val calcExtraText: String = "0",
    val calcTaxPercent: Int = 10,
    val calcMemo: String = "",
    // 환율 탭 (양방향 변환기)
    val fxFrom: String = "JPY",
    val fxTo: String = "KRW",
    val fxFromText: String = "1000",
    val fxToText: String = "",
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

/** 화면과 테스트에서 함께 쓰는 계산 도우미: 현재 입력값으로 할인·세금 결과를 낸다. */
fun computeCalcResult(s: UiState): CalcResult {
    val price = MoneyFormat.parseAmount(s.calcPriceText) ?: 0.0
    val d1 = s.calcDiscountText.toDoubleOrNull() ?: 0.0
    val d2 = if (s.calcExtraEnabled) (s.calcExtraText.toDoubleOrNull() ?: 0.0) else 0.0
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

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { s ->
                val all = CurrencyJson.mergeWithBuiltIn(s.extraCurrencies)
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

    // ───────────── 계산 탭 ─────────────

    fun selectCalcCurrency(code: String) {
        if (code !in _state.value.activeCodes) return
        _state.update { it.copy(calcCurrency = code, calcPriceText = InputSanitizer.sanitizeAmount(it.calcPriceText, maxDecimals = _state.value.currency(code).decimals)) }
    }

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
        _state.update { it.copy(calcDiscountText = MoneyFormat.formatPercent(value.coerceIn(0.0, 100.0))) }
    }

    fun toggleExtraDiscount() {
        _state.update { s ->
            val next = !s.calcExtraEnabled
            s.copy(
                calcExtraEnabled = next,
                calcExtraText = if (next && s.calcExtraText.isBlank()) "0" else s.calcExtraText
            )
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
        val price = MoneyFormat.parseAmount(s.calcPriceText) ?: return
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
            _state.update { it.copy(calcMemo = "") }
            _events.tryEmit(UiEvent.ToastRes(R.string.calc_saved_done))
        }
    }

    // ───────────── 환율 탭 ─────────────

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
                recomputeFxForward()
            } else {
                _state.update { it.copy(fxRefreshing = false, fxSessionOnline = false, fxError = true) }
                if (!silent) _events.tryEmit(UiEvent.ToastRes(R.string.fx_rate_error))
            }
        }
    }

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
        if (code !in s.activeCodes || code == s.fxFrom) return
        if (code == s.fxTo) {
            _state.update { it.copy(fxFrom = code, fxTo = s.fxFrom, fxFromText = s.fxToText, fxToText = s.fxFromText) }
        } else {
            _state.update { it.copy(fxFrom = code) }
        }
        recomputeFxForward()
    }

    fun setFxTo(code: String) {
        val s = _state.value
        if (code !in s.activeCodes || code == s.fxTo) return
        if (code == s.fxFrom) {
            _state.update { it.copy(fxTo = code, fxFrom = s.fxTo, fxFromText = s.fxToText, fxToText = s.fxFromText) }
        } else {
            _state.update { it.copy(fxTo = code) }
        }
        recomputeFxForward()
    }

    fun swapFx() {
        _state.update { s ->
            s.copy(fxFrom = s.fxTo, fxTo = s.fxFrom, fxFromText = s.fxToText, fxToText = s.fxFromText)
        }
        recomputeFxForward()
    }

    private fun recomputeFxForward() {
        _state.update { s ->
            val amount = MoneyFormat.parseAmount(s.fxFromText) ?: 0.0
            val converted = FxEngine.convert(amount, s.fxFrom, s.fxTo, s.rates)
            val text = converted?.let { MoneyFormat.formatNumber(it, s.currency(s.fxTo).decimals) } ?: ""
            s.copy(fxToText = text)
        }
    }

    private fun recomputeFxBackward() {
        _state.update { s ->
            val amount = MoneyFormat.parseAmount(s.fxToText) ?: 0.0
            val converted = FxEngine.convert(amount, s.fxTo, s.fxFrom, s.rates)
            val text = converted?.let { MoneyFormat.formatNumber(it, s.currency(s.fxFrom).decimals) } ?: ""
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
        _state.update { cur -> normalizeSelections(cur.copy(activeCodes = ordered)) }
        viewModelScope.launch { settingsRepo.setActiveCurrencyCodes(ordered) }
    }

    private fun normalizeSelections(s: UiState): UiState {
        val active = s.activeCodes
        if (active.size < 2) return s
        var calcCur = s.calcCurrency
        if (calcCur !in active) calcCur = active.first()
        var fxFrom = s.fxFrom
        var fxTo = s.fxTo
        if (fxFrom !in active) fxFrom = active.first()
        if (fxTo !in active || fxTo == fxFrom) fxTo = active.firstOrNull { it != fxFrom } ?: fxFrom
        if (calcCur == s.calcCurrency && fxFrom == s.fxFrom && fxTo == s.fxTo) return s
        return s.copy(calcCurrency = calcCur, fxFrom = fxFrom, fxTo = fxTo)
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
