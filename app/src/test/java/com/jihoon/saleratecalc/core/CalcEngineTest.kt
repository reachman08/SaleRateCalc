package com.jihoon.saleratecalc.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalcEngineTest {

    private val eps = 1e-6

    @Test
    fun noDiscount_noTax_keepsOriginal() {
        val r = CalcEngine.compute(price = 10000.0, discountPercent = 0.0)
        assertEquals(10000.0, r.finalAmount, eps)
        assertEquals(0.0, r.savedAmount, eps)
        assertEquals(0.0, r.taxAmount, eps)
        assertEquals(0.0, r.effectiveDiscountPercent, eps)
        assertFalse(r.hasTax)
        assertFalse(r.hasDiscount)
    }

    @Test
    fun singleDiscount_20Percent() {
        val r = CalcEngine.compute(price = 10000.0, discountPercent = 20.0)
        assertEquals(8000.0, r.discountedAmount, eps)
        assertEquals(2000.0, r.savedAmount, eps)
        assertEquals(20.0, r.effectiveDiscountPercent, eps)
        assertEquals(8000.0, r.finalAmount, eps)
    }

    @Test
    fun stackedDiscount_20Percent_thenExtra10Percent_is28PercentTotal() {
        val r = CalcEngine.compute(price = 10000.0, discountPercent = 20.0, extraDiscountPercent = 10.0)
        assertEquals(7200.0, r.discountedAmount, eps)
        assertEquals(2800.0, r.savedAmount, eps)
        assertEquals(28.0, r.effectiveDiscountPercent, eps)
        assertEquals(7200.0, r.finalAmount, eps)
    }

    @Test
    fun stackedDiscount_15and5_effectiveIs19_25() {
        val r = CalcEngine.compute(price = 10000.0, discountPercent = 15.0, extraDiscountPercent = 5.0)
        assertEquals(19.25, r.effectiveDiscountPercent, eps)
        assertEquals(1925.0, r.savedAmount, eps)
        assertEquals(8075.0, r.discountedAmount, eps)
    }

    @Test
    fun tax10_addedOnDiscountedPrice() {
        val r = CalcEngine.compute(price = 10000.0, discountPercent = 20.0, taxPercent = 10.0)
        assertEquals(8000.0, r.discountedAmount, eps)
        assertEquals(800.0, r.taxAmount, eps)
        assertEquals(8800.0, r.finalAmount, eps)
        assertEquals(2000.0, r.savedAmount, eps)
        assertTrue(r.hasTax)
    }

    @Test
    fun tax8_addedOnDiscountedPrice() {
        val r = CalcEngine.compute(price = 1000.0, discountPercent = 0.0, taxPercent = 8.0)
        assertEquals(80.0, r.taxAmount, eps)
        assertEquals(1080.0, r.finalAmount, eps)
    }

    @Test
    fun yenSale_30Percent_extra10Percent_tax10() {
        // 9,800엔 → 30% 할인 → 추가 10% 할인 → 10% 세금
        val r = CalcEngine.compute(price = 9800.0, discountPercent = 30.0, extraDiscountPercent = 10.0, taxPercent = 10.0)
        assertEquals(6174.0, r.discountedAmount, eps)
        assertEquals(3626.0, r.savedAmount, eps)
        assertEquals(617.4, r.taxAmount, eps)
        assertEquals(6791.4, r.finalAmount, eps)
        assertEquals(37.0, r.effectiveDiscountPercent, eps)
    }

    @Test
    fun decimalDiscount_12_5Percent() {
        val r = CalcEngine.compute(price = 2000.0, discountPercent = 12.5)
        assertEquals(1750.0, r.discountedAmount, eps)
        assertEquals(250.0, r.savedAmount, eps)
        assertEquals(12.5, r.effectiveDiscountPercent, eps)
    }

    @Test
    fun fullDiscount100_givesZero() {
        val r = CalcEngine.compute(price = 5000.0, discountPercent = 100.0, taxPercent = 10.0)
        assertEquals(0.0, r.discountedAmount, eps)
        assertEquals(0.0, r.taxAmount, eps)
        assertEquals(0.0, r.finalAmount, eps)
        assertEquals(5000.0, r.savedAmount, eps)
    }

    @Test
    fun extraZero_equalsSingleDiscount() {
        val a = CalcEngine.compute(price = 3000.0, discountPercent = 25.0)
        val b = CalcEngine.compute(price = 3000.0, discountPercent = 25.0, extraDiscountPercent = 0.0)
        assertEquals(a.finalAmount, b.finalAmount, eps)
        assertEquals(a.effectiveDiscountPercent, b.effectiveDiscountPercent, eps)
    }

    @Test
    fun invalidValues_areClampedSafely() {
        val r = CalcEngine.compute(price = -1000.0, discountPercent = 150.0, extraDiscountPercent = -5.0, taxPercent = Double.NaN)
        assertEquals(0.0, r.original, eps)
        assertEquals(100.0, r.discountPercent, eps)
        assertEquals(0.0, r.extraDiscountPercent, eps)
        assertEquals(0.0, r.taxPercent, eps)
        assertEquals(0.0, r.finalAmount, eps)
    }

    @Test
    fun taxWithNoPrice_keepsZero() {
        val r = CalcEngine.compute(price = 0.0, discountPercent = 20.0, taxPercent = 10.0)
        assertEquals(0.0, r.finalAmount, eps)
        assertEquals(20.0, r.effectiveDiscountPercent, eps)
    }
}
