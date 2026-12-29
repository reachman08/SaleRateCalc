package com.jihoon.saleratecalc.core

import org.junit.Assert.assertEquals
import org.junit.Test

class InputSanitizerTest {

    @Test
    fun sanitizeAmount_removesCommasAndLetters() {
        assertEquals("10000", InputSanitizer.sanitizeAmount("10,000"))
        assertEquals("1234", InputSanitizer.sanitizeAmount("abc12x34"))
    }

    @Test
    fun sanitizeAmount_limitsDecimalsAndKeepsOneDot() {
        assertEquals("12.34", InputSanitizer.sanitizeAmount("12.345", maxDecimals = 2))
        assertEquals("12.3", InputSanitizer.sanitizeAmount("12..3"))
        assertEquals("0.5", InputSanitizer.sanitizeAmount(".5"))
        assertEquals("100", InputSanitizer.sanitizeAmount("100.5", maxDecimals = 0))
    }

    @Test
    fun sanitizeAmount_normalizesLeadingZeros() {
        assertEquals("7", InputSanitizer.sanitizeAmount("007"))
        assertEquals("0.5", InputSanitizer.sanitizeAmount("00.5"))
        assertEquals("100", InputSanitizer.sanitizeAmount("100"))
        assertEquals("0", InputSanitizer.sanitizeAmount("0"))
    }

    @Test
    fun sanitizeAmount_limitsTotalDigits() {
        assertEquals("123456789012", InputSanitizer.sanitizeAmount("123456789012345", maxDigits = 12))
    }

    @Test
    fun sanitizePercent_capsAt100() {
        assertEquals("100", InputSanitizer.sanitizePercent("150"))
        assertEquals("100", InputSanitizer.sanitizePercent("100.9"))
        assertEquals("12.3", InputSanitizer.sanitizePercent("12.34"))
        assertEquals("20", InputSanitizer.sanitizePercent("20"))
        assertEquals("", InputSanitizer.sanitizePercent("abc"))
        assertEquals("", InputSanitizer.sanitizePercent(""))
    }
}
