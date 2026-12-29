package com.jihoon.saleratecalc.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * 내장 4×4 숫자 키패드가 쓰는 순수 Kotlin 입력·수식 도우미.
 *
 * 식은 "1200+800" 처럼 숫자 토큰과 연산자(+, -, ×, ÷)를 이어 붙인 문자열이다.
 * 숫자·소수점 규칙, 지우기, 연산자, 안전한 계산(0으로 나누기 방어)을 모두 순수 함수로 처리한다.
 */
object KeypadExpression {
    const val MAX_DIGITS = 12
    const val MAX_LENGTH = 40

    const val OP_PLUS = '+'
    const val OP_MINUS = '-'
    const val OP_TIMES = '×'
    const val OP_DIVIDE = '÷'

    sealed interface EvalResult {
        data class Value(val value: Double) : EvalResult
        data object Empty : EvalResult
        data object DivisionByZero : EvalResult
        data object Invalid : EvalResult
    }

    fun isOperator(c: Char): Boolean =
        c == OP_PLUS || c == OP_MINUS || c == OP_TIMES || c == OP_DIVIDE

    fun hasOperator(expr: String): Boolean = expr.any { isOperator(it) }

    /** 마지막 연산자 뒤의 현재 숫자 토큰 (예: "1200+80" → "80") */
    fun currentNumber(expr: String): String {
        val idx = expr.indexOfLast { isOperator(it) }
        return if (idx < 0) expr else expr.substring(idx + 1)
    }

    private fun prefixBeforeCurrent(expr: String): String {
        val idx = expr.indexOfLast { isOperator(it) }
        return if (idx < 0) "" else expr.substring(0, idx + 1)
    }

    /**
     * 숫자 하나 붙이기.
     * - 앞자리 0 은 새 숫자로 바꾼다 ("0" + "5" → "5")
     * - 정수 자릿수는 maxDigits 개까지
     * - 소수는 maxDecimals 자리까지 (0 이면 소수점 입력 자체를 무시)
     */
    fun appendDigit(
        expr: String,
        digit: Char,
        maxDecimals: Int,
        maxDigits: Int = MAX_DIGITS
    ): String {
        if (digit !in '0'..'9') return expr
        if (expr.length >= MAX_LENGTH) return expr
        val prefix = prefixBeforeCurrent(expr)
        var token = currentNumber(expr)
        val dot = token.indexOf('.')
        if (dot >= 0) {
            val decimals = token.length - dot - 1
            if (decimals >= maxDecimals.coerceAtLeast(0)) return expr
            token += digit
        } else {
            if (token.length >= maxDigits) return expr
            token = when {
                token == "0" -> digit.toString()
                token.isEmpty() -> if (digit == '0') "0" else digit.toString()
                else -> token + digit
            }
        }
        return prefix + token
    }

    /** "00" 키: 빈 칸·0 에서는 "0" 하나만, 그 외에는 0 두 개를 붙인다 */
    fun appendDoubleZero(
        expr: String,
        maxDecimals: Int,
        maxDigits: Int = MAX_DIGITS
    ): String {
        val token = currentNumber(expr)
        if (token.isEmpty()) return prefixBeforeCurrent(expr) + "0"
        if (token == "0") return expr
        val once = appendDigit(expr, '0', maxDecimals, maxDigits)
        return appendDigit(once, '0', maxDecimals, maxDigits)
    }

    /** 소수점: 칸이 비었으면 "0." 으로 시작, 두 번째 소수점은 무시, 소수 자리가 없는 통화면 무시 */
    fun appendDecimal(expr: String, maxDecimals: Int, maxDigits: Int = MAX_DIGITS): String {
        if (maxDecimals <= 0) return expr
        if (expr.length >= MAX_LENGTH) return expr
        val token = currentNumber(expr)
        if (token.contains('.')) return expr
        if (!token.contains('.') && token.length > maxDigits) return expr
        val prefix = prefixBeforeCurrent(expr)
        return prefix + (if (token.isEmpty()) "0." else "$token.")
    }

    /** 한 글자 지우기 */
    fun backspace(expr: String): String = if (expr.isEmpty()) expr else expr.dropLast(1)

    /** 전체 지우기 */
    fun clear(): String = ""

    /**
     * 연산자(+, -, ×, ÷) 붙이기.
     * - 식이 비어 있으면 무시
     * - 끝이 연산자면 새 연산자로 교체
     * - 끝이 소수점이면 소수점을 떼고 붙인다 ("12." + "+" → "12+")
     */
    fun appendOperator(expr: String, op: Char): String {
        if (!isOperator(op)) return expr
        if (expr.isEmpty()) return expr
        val token = currentNumber(expr)
        if (token.isEmpty()) return expr.dropLast(1) + op
        val prefix = prefixBeforeCurrent(expr)
        val cleanToken = if (token.endsWith(".")) token.dropLast(1).ifEmpty { "0" } else token
        val cleanExpr = prefix + cleanToken
        if (cleanExpr.length >= MAX_LENGTH) return expr
        return cleanExpr + op
    }

    /**
     * 식 계산. 곱셈·나눗셈을 먼저, 그다음 덧셈·뺄셈 (왼쪽부터).
     * 0 으로 나누면 [EvalResult.DivisionByZero], 잘못된 식이면 [EvalResult.Invalid]. 절대 예외를 던지지 않는다.
     */
    fun evaluate(expr: String): EvalResult {
        var text = expr.trim()
        if (text.isEmpty()) return EvalResult.Empty
        while (text.isNotEmpty() && isOperator(text.last())) text = text.dropLast(1)
        if (text.endsWith(".")) text = text.dropLast(1)
        if (text.isEmpty()) return EvalResult.Empty

        val numbers = ArrayList<Double>()
        val ops = ArrayList<Char>()
        val sb = StringBuilder()
        for (ch in text) {
            if (isOperator(ch)) {
                val v = sb.toString().toDoubleOrNull() ?: return EvalResult.Invalid
                if (!v.isFinite()) return EvalResult.Invalid
                numbers.add(v)
                ops.add(ch)
                sb.setLength(0)
            } else if (ch.isDigit() || ch == '.') {
                sb.append(ch)
            } else {
                return EvalResult.Invalid
            }
        }
        val last = sb.toString().toDoubleOrNull() ?: return EvalResult.Invalid
        if (!last.isFinite()) return EvalResult.Invalid
        numbers.add(last)
        if (numbers.size != ops.size + 1) return EvalResult.Invalid

        // 1차: × ÷
        val reducedN = ArrayList<Double>()
        val reducedO = ArrayList<Char>()
        reducedN.add(numbers[0])
        for (i in ops.indices) {
            val op = ops[i]
            val rhs = numbers[i + 1]
            if (op == OP_TIMES || op == OP_DIVIDE) {
                val lhs = reducedN.removeAt(reducedN.size - 1)
                if (op == OP_DIVIDE && rhs == 0.0) return EvalResult.DivisionByZero
                val v = if (op == OP_TIMES) lhs * rhs else lhs / rhs
                if (!v.isFinite()) return EvalResult.Invalid
                reducedN.add(v)
            } else {
                reducedO.add(op)
                reducedN.add(rhs)
            }
        }
        // 2차: + −
        var acc = reducedN[0]
        for (i in reducedO.indices) {
            val rhs = reducedN[i + 1]
            acc = if (reducedO[i] == OP_PLUS) acc + rhs else acc - rhs
            if (!acc.isFinite()) return EvalResult.Invalid
        }
        return EvalResult.Value(acc)
    }

    /** 계산해서 숫자만 필요할 때. 비었거나 잘못됐거나 0으로 나누면 null */
    fun evaluateNumber(expr: String): Double? = (evaluate(expr) as? EvalResult.Value)?.value

    /** 계산 결과를 깔끔한 소수 문자열로: 2000.0 → "2000", 0.30000000000000004 → "0.3" */
    fun formatPlain(value: Double, maxDecimals: Int = 4): String {
        if (!value.isFinite()) return ""
        if (value == 0.0) return "0"
        val rounded = BigDecimal.valueOf(value)
            .setScale(maxDecimals.coerceAtLeast(0), RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return if (rounded.signum() == 0) "0" else rounded.toPlainString()
    }

    /** 화면 표시용: 식 안의 각 숫자 토큰에만 천 단위 쉼표를 넣는다 ("1200+800" → "1,200+800") */
    fun formatDisplay(expr: String): String {
        if (expr.isEmpty()) return ""
        val out = StringBuilder()
        val token = StringBuilder()
        fun flush() {
            if (token.isEmpty()) return
            out.append(groupToken(token.toString()))
            token.setLength(0)
        }
        for (ch in expr) {
            if (isOperator(ch)) {
                flush()
                out.append(ch)
            } else {
                token.append(ch)
            }
        }
        flush()
        return out.toString()
    }

    private fun groupToken(token: String): String {
        val dot = token.indexOf('.')
        val intPart = if (dot >= 0) token.substring(0, dot) else token
        val fracPart = if (dot >= 0) token.substring(dot) else ""
        if (intPart.length <= 3 || intPart.isEmpty()) return token
        if (!intPart.all { it.isDigit() }) return token
        val sb = StringBuilder()
        val first = intPart.length % 3
        for (i in intPart.indices) {
            if (i != 0 && (i - first) % 3 == 0) sb.append(',')
            sb.append(intPart[i])
        }
        return sb.toString() + fracPart
    }

    /** 통화가 바뀌어 소수 자릿수가 줄었을 때 식 안의 모든 숫자 토큰 소수 자리를 잘라낸다 */
    fun applyMaxDecimals(expr: String, maxDecimals: Int): String {
        if (expr.isEmpty()) return expr
        val out = StringBuilder()
        val token = StringBuilder()
        fun flush() {
            if (token.isEmpty()) return
            val t = token.toString()
            token.setLength(0)
            val dot = t.indexOf('.')
            if (dot < 0) {
                out.append(t)
                return
            }
            val intPart = t.substring(0, dot)
            val frac = t.substring(dot + 1)
            if (maxDecimals <= 0) {
                out.append(intPart.ifEmpty { "0" })
            } else {
                out.append(intPart).append('.').append(frac.take(maxDecimals))
            }
        }
        for (ch in expr) {
            if (isOperator(ch)) {
                flush()
                out.append(ch)
            } else {
                token.append(ch)
            }
        }
        flush()
        return out.toString()
    }

    /** 할인율처럼 최대값이 있는 칸: 숫자 하나가 max 를 넘으면 max 로 고정 ("150" → "100") */
    fun clampToMax(expr: String, max: Double): String {
        if (expr.isEmpty()) return expr
        if (hasOperator(expr)) return expr
        val v = expr.toDoubleOrNull() ?: return expr
        if (!v.isFinite() || v <= max) return expr
        return formatPlain(max, 0)
    }
}
