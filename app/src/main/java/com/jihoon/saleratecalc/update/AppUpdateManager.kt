package com.jihoon.saleratecalc.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.jihoon.saleratecalc.BuildConfig
import com.jihoon.saleratecalc.core.UpdateSecurity
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** GitHub releases/update.json 정보 */
data class UpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val apkUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val releasedAt: String,
    val notesKo: String,
    val notesEn: String,
    val notesJa: String
) {
    fun notes(lang: String): String = when (lang) {
        "ko" -> notesKo
        "ja" -> notesJa
        "en" -> notesEn
        else -> notesKo
    }.ifBlank { notesEn.ifBlank { notesJa.ifBlank { notesKo } } }
}

/**
 * 설정 → GitHub 업데이트 확인 (사용자가 직접 누를 때만 네트워크 사용).
 * SafeMemo 의 검증된 방식과 동일:
 *  - update.json 은 고정 raw.githubusercontent.com 주소만 허용
 *  - APK 주소는 https + github.com/raw.githubusercontent.com + /reachman08/SaleRateCalc/ 만 허용
 *  - cacheDir/apk/update.apk 로 내려받고 sha256 검증 후 자체 FileProvider 로 설치 화면에 전달
 */
object AppUpdateManager {
    const val UPDATE_URL = UpdateSecurity.MANIFEST_URL
    private const val MAX_JSON_CHARS = 128 * 1024
    private const val MAX_APK_BYTES = 60L * 1024 * 1024
    private const val USER_AGENT = "SaleRateCalc/1.0.0 (Android)"

    fun currentVersionCode(): Int = BuildConfig.VERSION_CODE
    fun currentVersionName(): String = BuildConfig.VERSION_NAME

    fun parse(json: String?): UpdateInfo? {
        val text = json?.trim().orEmpty()
        if (text.isEmpty()) return null
        return try {
            val o = JSONObject(text)
            val code = o.optInt("latestVersionCode", 0)
            val name = o.optString("latestVersionName", "").trim()
            if (code <= 0 || name.isEmpty()) return null
            val apkUrl = o.optString("apkUrl", "").trim()
            if (!UpdateSecurity.isAllowedApkUrl(apkUrl)) return null
            val sha = o.optString("sha256", "").trim().lowercase()
            UpdateInfo(
                latestVersionCode = code,
                latestVersionName = name.take(24),
                apkUrl = apkUrl,
                sha256 = if (sha.length == 64 && sha.all { it in "0123456789abcdef" }) sha else "",
                sizeBytes = o.optLong("sizeBytes", 0L).coerceAtLeast(0L),
                releasedAt = o.optString("releasedAt", "").trim().take(40),
                notesKo = o.optString("notes_ko", "").trim().take(2000),
                notesEn = o.optString("notes_en", "").trim().take(2000),
                notesJa = o.optString("notes_ja", "").trim().take(2000)
            )
        } catch (_: Throwable) {
            null
        }
    }

    /** update.json 확인. 콜백은 메인 스레드로 전달된다. */
    fun check(callback: (UpdateInfo?, String?) -> Unit) {
        val main = Handler(Looper.getMainLooper())
        Thread {
            var info: UpdateInfo? = null
            var err: String? = null
            var conn: HttpURLConnection? = null
            try {
                if (!UpdateSecurity.isAllowedManifestUrl(UPDATE_URL)) {
                    err = "insecure url"
                } else {
                    conn = (URL(UPDATE_URL).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 8000
                        readTimeout = 8000
                        instanceFollowRedirects = true
                        setRequestProperty("Accept", "application/json")
                        setRequestProperty("User-Agent", USER_AGENT)
                    }
                    val code = conn.responseCode
                    if (code != 200) {
                        err = "HTTP $code"
                    } else if (!UpdateSecurity.isAllowedFinalUrl(conn.url?.toString())) {
                        err = "unexpected redirect"
                    } else {
                        val sb = StringBuilder()
                        conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                            val buf = CharArray(8192)
                            while (true) {
                                val n = reader.read(buf)
                                if (n <= 0) break
                                sb.append(buf, 0, n)
                                if (sb.length > MAX_JSON_CHARS) break
                            }
                        }
                        if (sb.length > MAX_JSON_CHARS) {
                            err = "too large"
                        } else {
                            val parsed = parse(sb.toString())
                            if (parsed == null) err = "parse error / disallowed apk url" else info = parsed
                        }
                    }
                }
            } catch (e: Exception) {
                err = e.javaClass.simpleName
            } finally {
                try {
                    conn?.disconnect()
                } catch (_: Throwable) {
                }
            }
            main.post { callback(info, err) }
        }.start()
    }

    fun apkDir(context: Context): File =
        File(context.applicationContext.cacheDir, "apk").apply { mkdirs() }

    fun apkFile(context: Context): File = File(apkDir(context), "update.apk")

    fun sha256(file: File): String = try {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    } catch (_: Throwable) {
        ""
    }

    /** APK 다운로드 + 주소 검증 + SHA-256 검증. 콜백은 메인 스레드로 전달된다. */
    fun download(
        context: Context,
        info: UpdateInfo,
        onProgress: (Int) -> Unit,
        onDone: (File?, String?) -> Unit
    ) {
        val app = context.applicationContext
        val main = Handler(Looper.getMainLooper())
        if (!UpdateSecurity.isAllowedApkUrl(info.apkUrl)) {
            main.post { onDone(null, "insecure url") }
            return
        }
        Thread {
            var out: File? = null
            var err: String? = null
            var conn: HttpURLConnection? = null
            var fos: FileOutputStream? = null
            try {
                val dir = apkDir(app)
                val tmp = File(dir, "update.apk.part")
                val target = File(dir, "update.apk")
                if (tmp.exists()) tmp.delete()
                conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 20000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", USER_AGENT)
                }
                val code = conn.responseCode
                if (code != 200) {
                    err = "HTTP $code"
                } else if (!UpdateSecurity.isAllowedFinalUrl(conn.url?.toString())) {
                    err = "disallowed redirect host"
                } else {
                    val total = conn.contentLengthLong
                    if (total > MAX_APK_BYTES) {
                        err = "too large"
                    } else {
                        fos = FileOutputStream(tmp)
                        conn.inputStream.use { input ->
                            val buf = ByteArray(64 * 1024)
                            var written = 0L
                            var lastPct = -1
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                written += n
                                if (written > MAX_APK_BYTES) throw IllegalStateException("too large")
                                fos.write(buf, 0, n)
                                if (total > 0) {
                                    val pct = ((written * 100) / total).toInt().coerceIn(0, 100)
                                    if (pct != lastPct) {
                                        lastPct = pct
                                        main.post { onProgress(pct) }
                                    }
                                }
                            }
                        }
                        fos.flush()
                        fos.close()
                        fos = null
                        val size = tmp.length()
                        if (size < 100_000L) {
                            err = "download incomplete"
                        } else if (info.sha256.length == 64) {
                            val got = sha256(tmp)
                            if (!got.equals(info.sha256, ignoreCase = true)) {
                                err = "checksum mismatch"
                            }
                        }
                        if (err == null) {
                            if (target.exists()) target.delete()
                            if (!tmp.renameTo(target)) {
                                tmp.copyTo(target, overwrite = true)
                                tmp.delete()
                            }
                            out = target
                        } else {
                            tmp.delete()
                        }
                    }
                }
            } catch (e: Exception) {
                err = e.javaClass.simpleName
            } finally {
                try {
                    fos?.close()
                } catch (_: Throwable) {
                }
                try {
                    conn?.disconnect()
                } catch (_: Throwable) {
                }
            }
            main.post { onDone(out, err) }
        }.start()
    }

    fun canInstallPackages(context: Context): Boolean = try {
        context.packageManager.canRequestPackageInstalls()
    } catch (_: Throwable) {
        false
    }

    /** "알 수 없는 앱 설치" 설정 화면으로 이동 */
    fun openInstallPermissionSettings(context: Context) {
        try {
            val i = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(i)
        } catch (_: Throwable) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * 다운로드한 APK를 자체 FileProvider(content://<pkg>.fileprovider/apk/update.apk)로
     * 시스템 설치기에 전달한다.
     * @return true 이면 설치 화면을 열었다는 뜻. false 이면 설치 권한 설정을 열었거나 실패.
     */
    fun install(context: Context, file: File): Boolean {
        if (!file.exists()) return false
        if (!canInstallPackages(context)) {
            openInstallPermissionSettings(context)
            return false
        }
        return try {
            val uri = Uri.parse("content://${context.packageName}.fileprovider/apk/${file.name}")
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("apk", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
