package com.jihoon.saleratecalc.core

import org.junit.Assert.assertTrue
import org.junit.Test

class CrashLogFormatTest {

    @Test
    fun build_containsTimeVersionThreadAndStack() {
        val error = IllegalStateException("boom")
        val text = CrashLogFormat.build(
            timeText = "2026-12-29 13:30:00 +0900",
            versionName = "1.0.0",
            versionCode = 1,
            threadName = "main",
            error = error,
            deviceNote = "samsung SM-S938B / Android 16"
        )
        assertTrue(text.contains("time: 2026-12-29 13:30:00 +0900"))
        assertTrue(text.contains("version: 1.0.0 (1)"))
        assertTrue(text.contains("device: samsung SM-S938B / Android 16"))
        assertTrue(text.contains("thread: main"))
        assertTrue(text.contains("java.lang.IllegalStateException: boom"))
        assertTrue(text.contains("CrashLogFormatTest"))
    }

    @Test
    fun build_isCappedAtMaxChars() {
        val huge = RuntimeException("x".repeat(100))
        val text = CrashLogFormat.build(
            timeText = "now",
            versionName = "1.0.0",
            versionCode = 1,
            threadName = "t",
            error = huge
        )
        assertTrue(text.length <= CrashLogFormat.MAX_CHARS)
    }
}
