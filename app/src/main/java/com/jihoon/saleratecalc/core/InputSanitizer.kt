package com.jihoon.saleratecalc.core

/** 금액·할인율 입력칸 정리 (순수 Kotlin, 단위 테스트 대상) */
object InputSanitizer {

    /** 숫자와 소수점 하나만 허용. 앞의 불필요한 0 제거, 소수 자릿수·전체 자릿수 제한. */
    fun sanitizeAmount(raw: String, maxDecimals: Int = 2, maxDigits: Int = 12): String {
        val sb = StringBuilder()
        var dotSeen = false
        var decimals = 0
        var digits = 0
        for (ch in raw) {
            if (ch.isDigit()) {
                if (dotSeen) {
                    if (decimals >= maxDecimals) continue
                    decimals++
                } else {
                    if (digits >= maxDigits) continue
                    // "007" → "7": 첫 0 뒤에 숫자가 오면 첫 0 자리를 바꾼다 ("0.5" 의 0 은 소수점 때문에 유지)
                    if (digits == 1 && sb.length == 1 && sb[0] == '0') {
                        sb.setCharAt(0, ch)
                        continue
                    }
                }
                digits++
                sb.append(ch)
            } else if (ch == '.') {
                if (dotSeen) continue
                // 소수를 받지 않는 통화(JPY·KRW): 소수점 뒤는 잘라 버린다 ("100.5" → "100")
                if (maxDecimals <= 0) break
                if (digits == 0) {
                    sb.append('0')
                    digits = 1
                }
                dotSeen = true
                sb.append('.')
            }
            // 그 밖의 문자(쉼표, 공백, 기호)는 버림
        }
        return sb.toString()
    }

    /** 할인율 입력: 소수 첫째 자리까지, 100을 넘으면 100으로 고정 */
    fun sanitizePercent(raw: String, maxDecimals: Int = 1): String {
        val s = sanitizeAmount(raw, maxDecimals = maxDecimals, maxDigits = 3)
        val value = s.toDoubleOrNull() ?: return s
        if (value > 100.0) return "100"
        return s
    }
}
