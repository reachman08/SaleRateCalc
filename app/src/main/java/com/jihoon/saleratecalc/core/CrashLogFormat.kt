package com.jihoon.saleratecalc.core

/** 로컬 오류 기록 파일(last_crash.txt) 내용 만들기 (순수 Kotlin) */
object CrashLogFormat {
    const val MAX_CHARS = 16_000

    fun build(
        timeText: String,
        versionName: String,
        versionCode: Int,
        threadName: String,
        error: Throwable,
        deviceNote: String = ""
    ): String {
        val sb = StringBuilder()
        sb.appendLine("SaleRateCalc 오류 기록 / crash log")
        sb.appendLine("time: $timeText")
        sb.appendLine("version: $versionName ($versionCode)")
        if (deviceNote.isNotBlank()) sb.appendLine("device: $deviceNote")
        sb.appendLine("thread: $threadName")
        sb.appendLine("error: ${error.javaClass.name}: ${error.message}")
        sb.appendLine("---")
        sb.appendLine(error.stackTraceToString())
        return sb.toString().take(MAX_CHARS)
    }
}
