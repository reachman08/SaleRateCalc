package com.jihoon.saleratecalc.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeypadExpressionTest {

    private val eps = 1e-9

    // ───── 숫자 붙이기 ─────

    @Test
    fun appendDigit_intoEmpty_startsNumber() {
        assertEquals("7", KeypadExpression.appendDigit("", '7', maxDecimals = 0))
        assertEquals("0", KeypadExpression.appendDigit("", '0', maxDecimals = 0))
    }

    @Test
    fun appendDigit_replacesLeadingZero() {
        assertEquals("5", KeypadExpression.appendDigit("0", '5', maxDecimals = 0))
        assertEquals("0", KeypadExpression.appendDigit("0", '0', maxDecimals = 0))
        assertEquals("105", KeypadExpression.appendDigit(KeypadExpression.appendDigit("1", '0', 0), '5', 0))
    }

    @Test
    fun appendDigit_honorsMaxDigits() {
        assertEquals("12345", KeypadExpression.appendDigit("12345", '6', maxDecimals = 0, maxDigits = 5))
    }

    @Test
    fun appendDigit_decimalLimitedByMaxDecimals() {
        assertEquals("12.3", KeypadExpression.appendDigit("12.3", '4', maxDecimals = 1))
        assertEquals("12.34", KeypadExpression.appendDigit("12.3", '4', maxDecimals = 2))
    }

    @Test
    fun appendDigit_zeroDecimalsCurrency_cannotAddDecimalDigit() {
        assertEquals("12.", KeypadExpression.appendDigit("12.", '5', maxDecimals = 0))
    }

    @Test
    fun appendDigit_afterOperator_startsNewToken() {
        assertEquals("1200+8", KeypadExpression.appendDigit("1200+", '8', maxDecimals = 0))
    }

    @Test
    fun appendDigit_ignoresNonDigit() {
        assertEquals("12", KeypadExpression.appendDigit("12", 'a', maxDecimals = 2))
    }

    // ───── 00 / 소수점 ─────

    @Test
    fun doubleZero_onEmptyOrZero_staysSingleZero() {
        assertEquals("0", KeypadExpression.appendDoubleZero("", maxDecimals = 0))
        assertEquals("0", KeypadExpression.appendDoubleZero("0", maxDecimals = 0))
    }

    @Test
    fun doubleZero_appendsTwoZeros() {
        assertEquals("1500", KeypadExpression.appendDoubleZero("15", maxDecimals = 0))
        assertEquals("1200+800", KeypadExpression.appendDoubleZero("1200+8", maxDecimals = 0))
    }

    @Test
    fun doubleZero_respectsDigitCap() {
        assertEquals("12300", KeypadExpression.appendDoubleZero("123", maxDecimals = 0, maxDigits = 5))
        assertEquals("12340", KeypadExpression.appendDoubleZero("1234", maxDecimals = 0, maxDigits = 5))
    }

    @Test
    fun appendDecimal_emptyBecomesZeroDot() {
        assertEquals("0.", KeypadExpression.appendDecimal("", maxDecimals = 2))
    }

    @Test
    fun appendDecimal_secondDotIgnored() {
        assertEquals("12.3", KeypadExpression.appendDecimal("12.3", maxDecimals = 2))
    }

    @Test
    fun appendDecimal_zeroDecimalsCurrency_ignored() {
        assertEquals("12", KeypadExpression.appendDecimal("12", maxDecimals = 0))
    }

    // ───── 지우기 ─────

    @Test
    fun backspace_removesLastChar() {
        assertEquals("12", KeypadExpression.backspace("123"))
        assertEquals("1200", KeypadExpression.backspace("1200+"))
        assertEquals("", KeypadExpression.backspace("1"))
        assertEquals("", KeypadExpression.backspace(""))
    }

    @Test
    fun clear_emptiesExpression() {
        assertEquals("", KeypadExpression.clear())
    }

    // ───── 연산자 ─────

    @Test
    fun appendOperator_onEmpty_isIgnored() {
        assertEquals("", KeypadExpression.appendOperator("", '+'))
    }

    @Test
    fun appendOperator_replacesTrailingOperator() {
        assertEquals("12+", KeypadExpression.appendOperator("12+", '+'))
        assertEquals("12×", KeypadExpression.appendOperator("12+", '×'))
    }

    @Test
    fun appendOperator_trimsTrailingDot() {
        assertEquals("12+", KeypadExpression.appendOperator("12.", '+'))
        assertEquals("1200+800×", KeypadExpression.appendOperator("1200+800", '×'))
    }

    @Test
    fun appendOperator_rejectsNonOperator() {
        assertEquals("12", KeypadExpression.appendOperator("12", '5'))
    }

    // ───── 계산 ─────

    @Test
    fun evaluate_emptyOrBlank_returnsEmpty() {
        assertEquals(KeypadExpression.EvalResult.Empty, KeypadExpression.evaluate(""))
        assertEquals(KeypadExpression.EvalResult.Empty, KeypadExpression.evaluate("   "))
    }

    @Test
    fun evaluate_plainNumber() {
        assertEquals(KeypadExpression.EvalResult.Value(1200.0), KeypadExpression.evaluate("1200"))
        assertEquals(KeypadExpression.EvalResult.Value(12.5), KeypadExpression.evaluate("12.5"))
    }

    @Test
    fun evaluate_addition_matchesReferenceExample() {
        val r = KeypadExpression.evaluate("1200+800")
        assertEquals(2000.0, (r as KeypadExpression.EvalResult.Value).value, eps)
    }

    @Test
    fun evaluate_multiplicationBeforeAddition() {
        val r = KeypadExpression.evaluate("2+3×4")
        assertEquals(14.0, (r as KeypadExpression.EvalResult.Value).value, eps)
    }

    @Test
    fun evaluate_divisionAndSubtraction_leftToRight() {
        val r = KeypadExpression.evaluate("100÷4-5")
        assertEquals(20.0, (r as KeypadExpression.EvalResult.Value).value, eps)
    }

    @Test
    fun evaluate_chainOfAdditions() {
        val r = KeypadExpression.evaluate("1200+800+300")
        assertEquals(2300.0, (r as KeypadExpression.EvalResult.Value).value, eps)
    }

    @Test
    fun evaluate_decimalFloatingPrecision_isFormattedCleanly() {
        val v = KeypadExpression.evaluateNumber("0.1+0.2")!!
        assertEquals(0.3, v, eps)
        assertEquals("0.3", KeypadExpression.formatPlain(v))
    }

    @Test
    fun evaluate_divisionByZero_returnsDivisionByZeroSafely() {
        assertEquals(KeypadExpression.EvalResult.DivisionByZero, KeypadExpression.evaluate("100÷0"))
        assertEquals(KeypadExpression.EvalResult.DivisionByZero, KeypadExpression.evaluate("100÷0+5"))
        assertNull(KeypadExpression.evaluateNumber("100÷0"))
    }

    @Test
    fun evaluate_trailingOperatorIsIgnored() {
        val r = KeypadExpression.evaluate("1200+")
        assertEquals(1200.0, (r as KeypadExpression.EvalResult.Value).value, eps)
        val r2 = KeypadExpression.evaluate("12.")
        assertEquals(12.0, (r2 as KeypadExpression.EvalResult.Value).value, eps)
    }

    @Test
    fun evaluate_invalidText_returnsInvalid() {
        assertEquals(KeypadExpression.EvalResult.Invalid, KeypadExpression.evaluate("12..3"))
        assertEquals(KeypadExpression.EvalResult.Invalid, KeypadExpression.evaluate("1+abc"))
        assertNull(KeypadExpression.evaluateNumber("1+abc"))
    }

    @Test
    fun evaluate_veryLargeExpression_doesNotCrash() {
        val expr = "999999999999×999999999999×999999999999×999999999999×999999999999"
        val result = KeypadExpression.evaluate(expr)
        assertTrue(result is KeypadExpression.EvalResult.Value || result is KeypadExpression.EvalResult.Invalid)
    }

    // ───── 표시·보조 함수 ─────

    @Test
    fun formatPlain_trimsZerosAndRounds() {
        assertEquals("2000", KeypadExpression.formatPlain(2000.0))
        assertEquals("0", KeypadExpression.formatPlain(0.0))
        assertEquals("33.3333", KeypadExpression.formatPlain(100.0 / 3.0))
        assertEquals("12.35", KeypadExpression.formatPlain(12.345, maxDecimals = 2))
    }

    @Test
    fun formatDisplay_addsGroupingPerNumberToken() {
        assertEquals("", KeypadExpression.formatDisplay(""))
        assertEquals("1,200", KeypadExpression.formatDisplay("1200"))
        assertEquals("1,200+800", KeypadExpression.formatDisplay("1200+800"))
        assertEquals("1,234,567.50", KeypadExpression.formatDisplay("1234567.50"))
        assertEquals("12.", KeypadExpression.formatDisplay("12."))
    }

    @Test
    fun applyMaxDecimals_trimsEachToken() {
        assertEquals("12.34", KeypadExpression.applyMaxDecimals("12.345", 2))
        assertEquals("12", KeypadExpression.applyMaxDecimals("12.5", 0))
        assertEquals("1200+80", KeypadExpression.applyMaxDecimals("1200.9+80.25", 0))
    }

    @Test
    fun clampToMax_percentStyle() {
        assertEquals("100", KeypadExpression.clampToMax("150", 100.0))
        assertEquals("100", KeypadExpression.clampToMax("100.5", 100.0))
        assertEquals("15", KeypadExpression.clampToMax("15", 100.0))
        assertEquals("12+3", KeypadExpression.clampToMax("12+3", 100.0))
    }

    @Test
    fun currentNumber_readsLastToken() {
        assertEquals("80", KeypadExpression.currentNumber("1200+80"))
        assertEquals("1200", KeypadExpression.currentNumber("1200"))
        assertEquals("", KeypadExpression.currentNumber("1200+"))
    }

    @Test
    fun hasOperator_detectsOperators() {
        assertTrue(KeypadExpression.hasOperator("12+3"))
        assertTrue(KeypadExpression.hasOperator("12÷3"))
        assertFalse(KeypadExpression.hasOperator("1234.5"))
    }
}
