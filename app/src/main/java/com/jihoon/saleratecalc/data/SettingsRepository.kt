package com.jihoon.saleratecalc.data

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jihoon.saleratecalc.core.BuiltInCurrencies
import com.jihoon.saleratecalc.core.Currency
import com.jihoon.saleratecalc.core.CurrencyJson
import com.jihoon.saleratecalc.core.FxEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.util.Locale

private val Context.saleRateDataStore by preferencesDataStore(name = "salerate_settings")

/** DataStore 에 저장된 사용자 설정 묶음 */
data class AppSettings(
    val language: String = "ko",
    val activeCurrencyCodes: List<String> = BuiltInCurrencies.DEFAULT_ACTIVE,
    val defaultTaxPercent: Int = 10,
    val extraCurrencies: List<Currency> = emptyList(),
    val fxRates: Map<String, Double> = emptyMap(),
    val fxUpdatedAtEpochSec: Long? = null,
    val fxFetchedAtMs: Long? = null
)

class SettingsRepository(context: Context) {
    private val ds = context.applicationContext.saleRateDataStore

    val settings: Flow<AppSettings> = ds.data.map { p ->
        val lang = p[Keys.LANGUAGE]?.takeIf { it in SUPPORTED_LANGS } ?: "ko"
        val active = p[Keys.ACTIVE_CURRENCIES]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.length == 3 }
            ?.distinct()
            ?.takeIf { it.size >= 2 }
            ?: BuiltInCurrencies.DEFAULT_ACTIVE
        val tax = p[Keys.TAX_MODE]?.takeIf { it == 0 || it == 8 || it == 10 } ?: 10
        val extra = CurrencyJson.extrasOnly(CurrencyJson.parse(p[Keys.EXTRA_CURRENCIES_JSON]))
        val rates = FxEngine.deserializeRates(p[Keys.FX_RATES_JSON])
        AppSettings(
            language = lang,
            activeCurrencyCodes = active,
            defaultTaxPercent = tax,
            extraCurrencies = extra,
            fxRates = rates,
            fxUpdatedAtEpochSec = p[Keys.FX_UPDATED_AT]?.takeIf { it > 0L },
            fxFetchedAtMs = p[Keys.FX_FETCHED_AT]?.takeIf { it > 0L }
        )
    }

    suspend fun setLanguage(language: String) {
        ds.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setActiveCurrencyCodes(codes: List<String>) {
        ds.edit { it[Keys.ACTIVE_CURRENCIES] = codes.joinToString(",") }
    }

    suspend fun setDefaultTaxPercent(percent: Int) {
        ds.edit { it[Keys.TAX_MODE] = percent }
    }

    suspend fun saveExtraCurrenciesJson(json: String) {
        ds.edit { it[Keys.EXTRA_CURRENCIES_JSON] = json }
    }

    suspend fun saveFxRates(rates: Map<String, Double>, updatedAtEpochSec: Long?, fetchedAtMs: Long) {
        ds.edit {
            it[Keys.FX_RATES_JSON] = FxEngine.serializeRates(rates)
            it[Keys.FX_UPDATED_AT] = updatedAtEpochSec ?: 0L
            it[Keys.FX_FETCHED_AT] = fetchedAtMs
        }
    }

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val ACTIVE_CURRENCIES = stringPreferencesKey("active_currencies")
        val TAX_MODE = intPreferencesKey("default_tax_mode")
        val EXTRA_CURRENCIES_JSON = stringPreferencesKey("extra_currencies_json")
        val FX_RATES_JSON = stringPreferencesKey("fx_rates_json")
        val FX_UPDATED_AT = longPreferencesKey("fx_updated_at_unix")
        val FX_FETCHED_AT = longPreferencesKey("fx_fetched_at_ms")
    }

    companion object {
        val SUPPORTED_LANGS = setOf("ko", "ja", "en")

        /**
         * MainActivity.attachBaseContext 에서 화면을 만들기 전에 언어를 동기로 읽는다.
         * 저장된 값이 없거나 실패하면 기본값 "ko".
         */
        fun readLanguageBlocking(context: Context): String = try {
            val app = context.applicationContext ?: context
            val ds = app.saleRateDataStore
            runBlocking { ds.data.first()[Keys.LANGUAGE] }
                ?.takeIf { it in SUPPORTED_LANGS } ?: "ko"
        } catch (_: Throwable) {
            "ko"
        }

        /** 선택한 언어로 리소스(문자열)를 읽을 수 있는 Context 를 만든다. */
        fun wrapLocale(base: Context, language: String): Context {
            val tag = when (language) {
                "ja" -> "ja-JP"
                "en" -> "en-US"
                else -> "ko-KR"
            }
            val locale = Locale.forLanguageTag(tag)
            Locale.setDefault(locale)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            return base.createConfigurationContext(config)
        }
    }
}
