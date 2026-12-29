package com.jihoon.saleratecalc.core

/**
 * 할인 + 세금 계산 결과.
 * - discountedAmount : 할인만 적용한 금액
 * - savedAmount      : 할인으로 아낀 금액 (원래 가격 - 할인 후 금액)
 * - taxAmount        : 할인 후 금액에 더하는 세금
 * - finalAmount      : 최종 금액 (할인 후 금액 + 세금)
 * - effectiveDiscountPercent : 중복 할인을 합친 실제 총 할인율
 */
data class CalcResult(
    val original: Double,
    val discountPercent: Double,
    val extraDiscountPercent: Double,
    val effectiveDiscountPercent: Double,
    val discountedAmount: Double,
    val savedAmount: Double,
    val taxPercent: Double,
    val taxAmount: Double,
    val finalAmount: Double
) {
    val hasTax: Boolean get() = taxPercent > 0.0
    val hasDiscount: Boolean get() = effectiveDiscountPercent > 0.0
}

object CalcEngine {
    /**
     * 중복 할인은 순서대로 곱한다: 20% 다음 추가 10% → 남는 비율 0.8 × 0.9 = 0.72 → 총 28% 할인.
     * 세금은 할인 후 금액에 더한다 (taxPercent 0이면 세금 없음).
     */
    fun compute(
        price: Double,
        discountPercent: Double,
        extraDiscountPercent: Double = 0.0,
        taxPercent: Double = 0.0
    ): CalcResult {
        val p = if (price.isFinite() && price > 0.0) price else 0.0
        val d1 = clampPercent(discountPercent)
        val d2 = clampPercent(extraDiscountPercent)
        val tax = clampPercent(taxPercent)

        val remaining = (1.0 - d1 / 100.0) * (1.0 - d2 / 100.0)
        val discounted = p * remaining
        val saved = p - discounted
        val taxAmount = discounted * tax / 100.0
        val finalAmount = discounted + taxAmount
        val effective = if (p > 0.0) (saved / p) * 100.0 else (1.0 - remaining) * 100.0

        return CalcResult(
            original = p,
            discountPercent = d1,
            extraDiscountPercent = d2,
            effectiveDiscountPercent = effective,
            discountedAmount = discounted,
            savedAmount = saved,
            taxPercent = tax,
            taxAmount = taxAmount,
            finalAmount = finalAmount
        )
    }

    fun clampPercent(value: Double): Double =
        if (!value.isFinite()) 0.0 else value.coerceIn(0.0, 100.0)
}
