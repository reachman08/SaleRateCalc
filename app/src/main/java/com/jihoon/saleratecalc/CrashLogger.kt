package com.jihoon.saleratecalc

import android.content.Context
import android.os.Build
import com.jihoon.saleratecalc.core.CrashLogFormat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 로컬 오류 기록: 잡지 못한 예외가 나면 files/last_crash.txt 에
 * 시간·버전·기기·스레드·스택을 적어 두고 원래 처리기로 넘긴다.
 * 어디로도 전송하지 않으며 설정 화면의 "오류 로그 보기 / 복사"에서만 읽는다.
 */
object CrashLogger {
    const val FILE_NAME = "last_crash.txt"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                write(app, thread, error)
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun write(app: Context, thread: Thread, error: Throwable) {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())
        val device = "${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
        val text = CrashLogFormat.build(
            timeText = time,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            threadName = thread.name,
            error = error,
            deviceNote = device
        )
        app.openFileOutput(FILE_NAME, Context.MODE_PRIVATE).use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    fun read(context: Context): String? = try {
        val f = File(context.applicationContext.filesDir, FILE_NAME)
        if (!f.exists()) null else f.readText(Charsets.UTF_8).ifBlank { null }
    } catch (_: Throwable) {
        null
    }

    fun clear(context: Context) {
        try {
            File(context.applicationContext.filesDir, FILE_NAME).delete()
        } catch (_: Throwable) {
        }
    }
}
