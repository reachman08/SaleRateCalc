package com.jihoon.saleratecalc.core

import org.json.JSONObject

/** 기록에 저장하는 "다른 통화 환산 금액" 맵을 JSON 문자열로 주고받는다. */
object ConversionCodec {
    fun encode(conversions: Map<String, Double>): String {
        val o = JSONObject()
        for ((code, value) in conversions) {
            if (value.isFinite()) o.put(code, value)
        }
        return o.toString()
    }

    fun decode(json: String?): Map<String, Double> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val o = JSONObject(json)
            val out = LinkedHashMap<String, Double>()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = o.optDouble(k, Double.NaN)
                if (v.isFinite()) out[k] = v
            }
            out
        } catch (_: Throwable) {
            emptyMap()
        }
    }
}
