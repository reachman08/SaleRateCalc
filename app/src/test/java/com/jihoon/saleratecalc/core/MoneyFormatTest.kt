package com.jihoon.saleratecalc.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatTest {

    private val krw = BuiltInCurrencies.KRW
    private val usd = BuiltInCurrencies.USD
    private val jpy = BuiltInCurrencies.JPY

    @Test
    fun krw_usesWonSign_andNoDecimalsWithGrouping() {
        assertEquals("₩10,000", MoneyFormat.format(10000.0, krw))
        assertEquals("₩1,234,567", MoneyFormat.format(1234567.0, krw))
        assertEquals("₩0", MoneyFormat.format(0.0, krw))
    }

    @Test
    fun usd_usesDollarSign_andTwoDecimals() {
        assertEquals("$10.00", MoneyFormat.format(10.0, usd))
        assertEquals("$1,234.57", MoneyFormat.format(1234.567, usd))
        assertEquals("$0.00", MoneyFormat.format(0.0, usd))
    }

    @Test
    fun jpy_usesYenSign_andNoDecimals() {
        assertEquals("¥1,000", MoneyFormat.format(1000.0, jpy))
        assertEquals("¥1,235", MoneyFormat.format(1234.6, jpy))
    }

    @Test
    fun negativeAmounts_putMinusBeforeSymbol() {
        assertEquals("-₩1,000", MoneyFormat.format(-1000.0, krw))
        assertEquals("-$10.00", MoneyFormat.format(-10.0, usd))
        // 반올림하면 0이 되는 아주 작은 음수는 부호 없이 0으로
        assertEquals("$0.00", MoneyFormat.format(-0.001, usd))
    }

    @Test
    fun rounding_isHalfUp() {
        assertEquals("$10.01", MoneyFormat.format(10.005, usd))
        assertEquals("¥2,000", MoneyFormat.format(1999.5, jpy))
    }

    @Test
    fun formatNumber_addsGroupingWithoutSymbol() {
        assertEquals("1,433", MoneyFormat.formatNumber(1432.7, 0))
        assertEquals("1,234.50", MoneyFormat.formatNumber(1234.5, 2))
        assertEquals("0", MoneyFormat.formatNumber(0.0, 0))
    }

    @Test
    fun formatRateValue_smallRatesUseFourDecimals() {
        assertEquals("₩819", MoneyFormat.formatRateValue(819.0, krw))
        assertEquals("$5.21", MoneyFormat.formatRateValue(5.21, usd))
        assertEquals("$0.0007", MoneyFormat.formatRateValue(0.0007, usd))
        assertEquals("₩1,451", MoneyFormat.formatRateValue(1450.7, krw))
    }

    @Test
    fun formatRatePlain_matchesPairRateExamples() {
        assertEquals("8.19", MoneyFormat.formatRatePlain(8.186456))
        assertEquals("1,432", MoneyFormat.formatRatePlain(1432.0))
        assertEquals("1,432.5", MoneyFormat.formatRatePlain(1432.5))
        assertEquals("0.006945", MoneyFormat.formatRatePlain(0.006945))
        assertEquals("0.0007", MoneyFormat.formatRatePlain(0.0007))
        assertEquals("0.9198", MoneyFormat.formatRatePlain(0.9198))
        assertEquals("—", MoneyFormat.formatRatePlain(Double.NaN))
    }

    @Test
    fun formatPercent_trimsTrailingZeros() {
        assertEquals("28", MoneyFormat.formatPercent(28.000000000000004))
        assertEquals("19.25", MoneyFormat.formatPercent(19.25))
        assertEquals("33.33", MoneyFormat.formatPercent(33.333))
        assertEquals("0", MoneyFormat.formatPercent(0.0))
        assertEquals("100", MoneyFormat.formatPercent(100.0))
    }

    @Test
    fun parseAmount_ignoresCommasAndSpaces() {
        assertEquals(10000.0, MoneyFormat.parseAmount("10,000")!!, 1e-9)
        assertEquals(12.5, MoneyFormat.parseAmount(" 12.5 ")!!, 1e-9)
        assertEquals(10.0, MoneyFormat.parseAmount("10.")!!, 1e-9)
        assertNull(MoneyFormat.parseAmount("abc"))
        assertNull(MoneyFormat.parseAmount(""))
        assertNull(MoneyFormat.parseAmount("  "))
        assertNull(MoneyFormat.parseAmount("."))
        assertNull(MoneyFormat.parseAmount(null))
    }
}
