package com.jihoon.saleratecalc.core

import org.json.JSONObject

/** open.er-api.com 응답을 정리한 환율표. rates 는 "1 USD = rates[코드]" 기준. */
data class FxRates(
    val base: String,
    val rates: Map<String, Double>,
    val updatedAtEpochSec: Long? = null,
    val timeNextUpdateEpochSec: Long? = null
)

object FxEngine {
    const val OPEN_ER_API_URL = "https://open.er-api.com/v6/latest/USD"

    /** USD 기준 rates 로 fromCode → toCode 변환. 필요한 환율이 없으면 null. */
    fun convert(
        amount: Double,
        fromCode: String,
        toCode: String,
        rates: Map<String, Double>
    ): Double? {
        if (!amount.isFinite()) return null
        if (fromCode == toCode) return amount
        val rFrom = rates[fromCode] ?: return null
        val rTo = rates[toCode] ?: return null
        if (!rFrom.isFinite() || !rTo.isFinite() || rFrom <= 0.0 || rTo <= 0.0) return null
        return amount / rFrom * rTo
    }

    fun rate(fromCode: String, toCode: String, rates: Map<String, Double>): Double? =
        convert(1.0, fromCode, toCode, rates)

    /** 환율 문장에 쓰는 기준 금액: 엔화는 100엔, 나머지는 1단위 */
    fun baseAmountFor(fromCode: String): Double = if (fromCode == "JPY") 100.0 else 1.0

    /** https://open.er-api.com/v6/latest/USD 응답 파싱. 실패 시 null. */
    fun parseOpenErApi(json: String?): FxRates? {
        val text = json?.trim().orEmpty()
        if (text.isEmpty()) return null
        return try {
            val root = JSONObject(text)
            if (!root.optString("result").equals("success", ignoreCase = true)) return null
            val base = root.optString("base_code", "USD").ifBlank { "USD" }
            val ratesObj = root.optJSONObject("rates") ?: return null
            val map = LinkedHashMap<String, Double>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = ratesObj.optDouble(k, Double.NaN)
                if (v.isFinite() && v > 0.0) map[k] = v
            }
            if (map.isEmpty()) return null
            val updated = root.optLong("time_last_update_unix", 0L).takeIf { it > 0L }
            val next = root.optLong("time_next_update_unix", 0L).takeIf { it > 0L }
            FxRates(base, map, updated, next)
        } catch (_: Throwable) {
            null
        }
    }

    /** DataStore 캐시 저장용 JSON 문자열 */
    fun serializeRates(rates: Map<String, Double>): String {
        val o = JSONObject()
        for ((k, v) in rates) {
            if (v.isFinite() && v > 0.0) o.put(k, v)
        }
        return o.toString()
    }

    fun deserializeRates(json: String?): Map<String, Double> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val o = JSONObject(json)
            val out = LinkedHashMap<String, Double>()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = o.optDouble(k, Double.NaN)
                if (v.isFinite() && v > 0.0) out[k] = v
            }
            out
        } catch (_: Throwable) {
            emptyMap()
        }
    }
}
