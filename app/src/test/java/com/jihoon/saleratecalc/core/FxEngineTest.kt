package com.jihoon.saleratecalc.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FxEngineTest {

    private val rates = mapOf("USD" to 1.0, "KRW" to 1432.0, "JPY" to 155.0, "EUR" to 0.91)
    private val eps = 1e-6

    @Test
    fun convert_usdToKrw() {
        assertEquals(14320.0, FxEngine.convert(10.0, "USD", "KRW", rates)!!, eps)
    }

    @Test
    fun convert_jpyToKrw_crossRate() {
        // 100엔 = 100 / 155 * 1432 ≈ 923.87원
        assertEquals(923.8709677, FxEngine.convert(100.0, "JPY", "KRW", rates)!!, 1e-4)
    }

    @Test
    fun convert_krwToUsd() {
        assertEquals(1432.0 / 1432.0, FxEngine.convert(1432.0, "KRW", "USD", rates)!!, eps)
    }

    @Test
    fun convert_sameCurrency_returnsSameAmount() {
        assertEquals(500.0, FxEngine.convert(500.0, "JPY", "JPY", rates)!!, eps)
    }

    @Test
    fun convert_missingRate_returnsNull() {
        assertNull(FxEngine.convert(100.0, "JPY", "GBP", rates))
        assertNull(FxEngine.convert(100.0, "GBP", "JPY", rates))
    }

    @Test
    fun convert_invalidRateOrAmount_returnsNull() {
        assertNull(FxEngine.convert(100.0, "USD", "KRW", mapOf("USD" to 1.0, "KRW" to 0.0)))
        assertNull(FxEngine.convert(100.0, "USD", "KRW", mapOf("USD" to -1.0, "KRW" to 1432.0)))
        assertNull(FxEngine.convert(Double.NaN, "USD", "KRW", rates))
    }

    @Test
    fun rate_returnsOneUnitRate() {
        assertEquals(1432.0, FxEngine.rate("USD", "KRW", rates)!!, eps)
    }

    @Test
    fun baseAmountFor_yenIs100_othersAre1() {
        assertEquals(100.0, FxEngine.baseAmountFor("JPY"), eps)
        assertEquals(1.0, FxEngine.baseAmountFor("USD"), eps)
        assertEquals(1.0, FxEngine.baseAmountFor("EUR"), eps)
    }

    @Test
    fun parseOpenErApi_parsesSuccessResponse() {
        val json = """
            {"result":"success","provider":"https://www.exchangerate-api.com","base_code":"USD",
             "time_last_update_unix":1798502551,"time_next_update_unix":1798589421,
             "rates":{"USD":1,"JPY":155.5,"KRW":1432.0,"EUR":0.91,"BAD":-1}}
        """.trimIndent()
        val parsed = FxEngine.parseOpenErApi(json)
        assertNotNull(parsed)
        parsed!!
        assertEquals("USD", parsed.base)
        assertEquals(1432.0, parsed.rates["KRW"]!!, eps)
        assertEquals(155.5, parsed.rates["JPY"]!!, eps)
        assertEquals(1.0, parsed.rates["USD"]!!, eps)
        assertTrue("BAD" !in parsed.rates)
        assertEquals(1798502551L, parsed.updatedAtEpochSec)
        assertEquals(1798589421L, parsed.timeNextUpdateEpochSec)
    }

    @Test
    fun parseOpenErApi_rejectsErrorOrMalformed() {
        assertNull(FxEngine.parseOpenErApi(""))
        assertNull(FxEngine.parseOpenErApi(null))
        assertNull(FxEngine.parseOpenErApi("not json"))
        assertNull(FxEngine.parseOpenErApi("""{"result":"error","error-type":"unsupported-code"}"""))
        assertNull(FxEngine.parseOpenErApi("""{"result":"success","base_code":"USD"}"""))
        assertNull(FxEngine.parseOpenErApi("""{"result":"success","base_code":"USD","rates":{}}"""))
    }

    @Test
    fun serializeAndDeserializeRates_roundTrip() {
        val json = FxEngine.serializeRates(rates)
        val back = FxEngine.deserializeRates(json)
        assertEquals(rates.size, back.size)
        assertEquals(1432.0, back["KRW"]!!, eps)
        assertEquals(0.91, back["EUR"]!!, eps)
    }

    @Test
    fun deserializeRates_invalidOrEmpty_returnsEmptyMap() {
        assertTrue(FxEngine.deserializeRates(null).isEmpty())
        assertTrue(FxEngine.deserializeRates("").isEmpty())
        assertTrue(FxEngine.deserializeRates("not json").isEmpty())
    }

    @Test
    fun serializeRates_skipsNonPositiveValues() {
        val json = FxEngine.serializeRates(mapOf("USD" to 1.0, "BAD" to -3.0, "ZERO" to 0.0))
        val back = FxEngine.deserializeRates(json)
        assertEquals(setOf("USD"), back.keys)
    }
}
