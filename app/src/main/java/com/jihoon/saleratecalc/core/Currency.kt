package com.jihoon.saleratecalc.core

/**
 * 통화 한 종류. symbol 은 표시 접두 기호(₩, $, ¥ …), decimals 는 소수 자릿수.
 */
data class Currency(
    val code: String,
    val symbol: String,
    val nameKo: String,
    val nameJa: String,
    val nameEn: String,
    val decimals: Int,
    val flag: String
) {
    fun name(lang: String): String = when (lang) {
        "ja" -> nameJa
        "en" -> nameEn
        else -> nameKo
    }

    fun label(lang: String): String =
        if (flag.isBlank()) "$code · ${name(lang)}" else "$flag $code · ${name(lang)}"

    fun shortLabel(): String = if (flag.isBlank()) code else "$flag $code"
}

/** 기본 내장 통화 3종 (KRW / USD / JPY). GitHub 에서 못 받아와도 항상 이 3개는 동작한다. */
object BuiltInCurrencies {
    val KRW = Currency("KRW", "₩", "대한민국 원", "韓国ウォン", "South Korean Won", 0, "🇰🇷")
    val USD = Currency("USD", "$", "미국 달러", "米ドル", "US Dollar", 2, "🇺🇸")
    val JPY = Currency("JPY", "¥", "일본 엔화", "日本円", "Japanese Yen", 0, "🇯🇵")

    val ALL: List<Currency> = listOf(KRW, USD, JPY)
    val DEFAULT_ACTIVE: List<String> = listOf("KRW", "USD", "JPY")

    fun find(code: String): Currency? = ALL.firstOrNull { it.code == code }

    /** 알 수 없는 코드는 코드 자체를 기호로 쓰는 안전한 대체 통화로 표시 */
    fun fallback(code: String): Currency =
        find(code) ?: Currency(code, code, code, code, code, 2, "")
}
