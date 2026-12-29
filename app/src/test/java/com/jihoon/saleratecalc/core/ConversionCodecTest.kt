package com.jihoon.saleratecalc.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversionCodecTest {

    @Test
    fun encodeDecode_roundTrip() {
        val map = linkedMapOf("KRW" to 12345.0, "USD" to 8.61)
        val json = ConversionCodec.encode(map)
        val back = ConversionCodec.decode(json)
        assertEquals(2, back.size)
        assertEquals(12345.0, back["KRW"]!!, 1e-9)
        assertEquals(8.61, back["USD"]!!, 1e-9)
    }

    @Test
    fun decode_emptyOrBroken_returnsEmptyMap() {
        assertTrue(ConversionCodec.decode(null).isEmpty())
        assertTrue(ConversionCodec.decode("").isEmpty())
        assertTrue(ConversionCodec.decode("not json").isEmpty())
        assertTrue(ConversionCodec.decode("{}").isEmpty())
    }

    @Test
    fun encode_empty_returnsEmptyJsonObject() {
        assertEquals("{}", ConversionCodec.encode(emptyMap()))
    }
}
