package com.jihoon.saleratecalc.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * 통화 표준 표기 (천 단위 쉼표 + 통화별 소수 자릿수).
 *   KRW 10000 → "₩10,000", USD 10 → "$10.00", JPY 1000 → "¥1,000"
 * 계산은 Double 로 하되 표시 직전에 BigDecimal HALF_UP 반올림한다.
 */
object MoneyFormat {

    fun format(amount: Double, currency: Currency): String {
        val safe = if (amount.isFinite()) amount else 0.0
        val negative = safe < 0.0
        val abs = BigDecimal.valueOf(if (negative) -safe else safe)
            .setScale(currency.decimals, RoundingMode.HALF_UP)
        val body = currency.symbol + grouped(abs, currency.decimals)
        return if (negative && abs.signum() != 0) "-$body" else body
    }

    /** 기호 없이 숫자만 (예: "1,234.50") */
    fun formatNumber(amount: Double, decimals: Int): String {
        val safe = if (amount.isFinite()) amount else 0.0
        val negative = safe < 0.0
        val abs = BigDecimal.valueOf(if (negative) -safe else safe).setScale(decimals, RoundingMode.HALF_UP)
        val digits = grouped(abs, decimals)
        return if (negative && abs.signum() != 0) "-$digits" else digits
    }

    /** 환율 표시: 1 미만이면 소수 4자리, 그 이상은 통화 소수 자릿수 */
    fun formatRateValue(value: Double, currency: Currency): String {
        val safe = if (value.isFinite()) value else 0.0
        val decimals = if (safe != 0.0 && kotlin.math.abs(safe) < 1.0) 4 else currency.decimals
        return formatWithDecimals(safe, currency.symbol, decimals)
    }

    fun formatWithDecimals(amount: Double, symbol: String, decimals: Int): String {
        val safe = if (amount.isFinite()) amount else 0.0
        val negative = safe < 0.0
        val abs = BigDecimal.valueOf(if (negative) -safe else safe).setScale(decimals, RoundingMode.HALF_UP)
        val body = symbol + grouped(abs, decimals)
        return if (negative && abs.signum() != 0) "-$body" else body
    }

    /** 할인율 같은 퍼센트 숫자: 28.0 → "28", 19.25 → "19.25" (소수 둘째 자리까지) */
    fun formatPercent(value: Double): String {
        if (!value.isFinite()) return "0"
        val r = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        return if (r.signum() == 0) "0" else r.toPlainString()
    }

    /** 사용자가 친 금액 문자열 파싱: 쉼표·공백 무시, 숫자가 아니면 null */
    fun parseAmount(raw: String?): Double? {
        val cleaned = raw?.replace(",", "")?.trim().orEmpty()
        if (cleaned.isEmpty() || cleaned == ".") return null
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    private fun grouped(abs: BigDecimal, decimals: Int): String {
        val pattern = if (decimals > 0) "#,##0." + "0".repeat(decimals) else "#,##0"
        val df = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US))
        df.roundingMode = RoundingMode.HALF_UP
        return df.format(abs)
    }
}
