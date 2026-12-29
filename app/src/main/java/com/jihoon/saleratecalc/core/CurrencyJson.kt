package com.jihoon.saleratecalc.core

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/**
 * GitHub `releases/currencies.json` 파싱 (순수 Kotlin).
 *
 * 허용 형식:
 *   { "version": 1, "currencies": [ { code, symbol, nameKo, nameJa, nameEn, decimals, flag }, ... ] }
 * 또는 최상위 배열 `[ { ... } ]`.
 *
 * 잘못된 항목(코드 형식 오류, symbol 없음, decimals 범위 밖)은 조용히 건너뛰고,
 * 남는 통화가 없으면 null 을 반환해 호출자가 내장 통화로 대체하게 한다.
 */
object CurrencyJson {
    private val CODE_REGEX = Regex("^[A-Z]{3}$")

    fun parse(json: String?): List<Currency>? {
        val trimmed = json?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return try {
            val root = JSONTokener(trimmed).nextValue()
            val array: JSONArray = when (root) {
                is JSONObject -> root.optJSONArray("currencies") ?: return null
                is JSONArray -> root
                else -> return null
            }
            val out = LinkedHashMap<String, Currency>()
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val c = parseOne(o) ?: continue
                if (!out.containsKey(c.code)) out[c.code] = c
            }
            if (out.isEmpty()) null else out.values.toList()
        } catch (_: Throwable) {
            null
        }
    }

    private fun parseOne(o: JSONObject): Currency? {
        val code = o.optString("code", "").trim()
        if (!CODE_REGEX.matches(code)) return null
        val symbol = o.optString("symbol", "").trim().take(4)
        if (symbol.isEmpty()) return null
        val decimals = o.optInt("decimals", -1)
        if (decimals !in 0..3) return null
        val nameKo = o.optString("nameKo", "").trim().take(40).ifEmpty { code }
        val nameJa = o.optString("nameJa", "").trim().take(40).ifEmpty { nameKo }
        val nameEn = o.optString("nameEn", "").trim().take(40).ifEmpty { code }
        val flag = o.optString("flag", "").trim().take(16)
        return Currency(code, symbol, nameKo, nameJa, nameEn, decimals, flag)
    }

    /** 내장 통화(KRW/USD/JPY)를 앞에 두고, 겹치지 않는 원격 통화를 뒤에 붙인다. */
    fun mergeWithBuiltIn(remote: List<Currency>?): List<Currency> {
        val out = ArrayList<Currency>(BuiltInCurrencies.ALL)
        val seen = BuiltInCurrencies.ALL.map { it.code }.toMutableSet()
        remote?.forEach { c -> if (seen.add(c.code)) out.add(c) }
        return out
    }

    /** 내장 통화를 제외한 '추가 통화'만 (중복 코드 제거) */
    fun extrasOnly(remote: List<Currency>?): List<Currency> {
        val builtIn = BuiltInCurrencies.ALL.map { it.code }.toSet()
        return remote?.filter { it.code !in builtIn }?.distinctBy { it.code } ?: emptyList()
    }
}
