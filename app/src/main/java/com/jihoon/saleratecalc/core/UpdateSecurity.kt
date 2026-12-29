package com.jihoon.saleratecalc.core

import java.net.URI

/**
 * GitHub 자가 업데이트·통화 목록 주소 검증 (순수 Kotlin, 단위 테스트 대상).
 *
 * - update.json / currencies.json 은 고정된 https raw.githubusercontent.com 주소만 허용.
 * - APK 다운로드 주소는 https + github.com 또는 raw.githubusercontent.com +
 *   /reachman08/SaleRateCalc/ 경로만 허용하고, 리다이렉트 후 최종 호스트도 검사한다.
 */
object UpdateSecurity {
    const val OWNER_REPO_PATH = "/reachman08/SaleRateCalc/"
    const val MANIFEST_URL =
        "https://raw.githubusercontent.com/reachman08/SaleRateCalc/main/releases/update.json"
    const val CURRENCIES_URL =
        "https://raw.githubusercontent.com/reachman08/SaleRateCalc/main/releases/currencies.json"

    private const val RAW_HOST = "raw.githubusercontent.com"
    private val ALLOWED_APK_HOSTS = setOf("github.com", RAW_HOST)
    private val ALLOWED_REDIRECT_HOSTS = setOf("github.com", RAW_HOST, "objects.githubusercontent.com")

    fun isNewerVersion(installedVersionCode: Int, latestVersionCode: Int): Boolean =
        latestVersionCode > installedVersionCode

    fun isAllowedManifestUrl(url: String?): Boolean =
        isExactRawUrl(url, MANIFEST_URL, "/reachman08/SaleRateCalc/main/releases/update.json")

    fun isAllowedCurrenciesUrl(url: String?): Boolean =
        isExactRawUrl(url, CURRENCIES_URL, "/reachman08/SaleRateCalc/main/releases/currencies.json")

    private fun isExactRawUrl(url: String?, expected: String, expectedPath: String): Boolean {
        if (url != expected) return false
        val uri = parse(url) ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            uri.host == RAW_HOST &&
            uri.userInfo == null &&
            (uri.port == -1 || uri.port == 443) &&
            uri.path == expectedPath
    }

    fun isAllowedApkUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = parse(url) ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (uri.userInfo != null) return false
        if (uri.port != -1 && uri.port != 443) return false
        val host = uri.host?.lowercase() ?: return false
        if (host !in ALLOWED_APK_HOSTS) return false
        val path = uri.path ?: return false
        if (!path.startsWith(OWNER_REPO_PATH)) return false
        if (path.contains("..")) return false
        if (path.contains('\\')) return false
        return true
    }

    fun isAllowedFinalUrl(url: String?): Boolean {
        val uri = parse(url ?: return false) ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host in ALLOWED_REDIRECT_HOSTS
    }

    private fun parse(url: String): URI? = try {
        val uri = URI(url.trim())
        if (uri.host == null) null else uri
    } catch (_: Throwable) {
        null
    }
}
