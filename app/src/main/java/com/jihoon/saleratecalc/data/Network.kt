package com.jihoon.saleratecalc.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.jihoon.saleratecalc.core.FxEngine
import com.jihoon.saleratecalc.core.FxRates
import com.jihoon.saleratecalc.core.UpdateSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Reader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

object NetworkState {
    fun isOnline(context: Context): Boolean = try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Throwable) {
        true
    }
}

private const val USER_AGENT = "SaleRateCalc/1.0.0 (Android)"

private fun readLimited(reader: Reader, maxChars: Int): String? {
    val buf = CharArray(8192)
    val sb = StringBuilder()
    while (true) {
        val n = reader.read(buf)
        if (n <= 0) break
        sb.append(buf, 0, n)
        if (sb.length > maxChars) return null
    }
    return sb.toString()
}

/** 실시간 환율 (open.er-api.com — 무료, API 키 없음) */
object FxApi {
    private const val MAX_CHARS = 512 * 1024

    suspend fun fetchUsdRates(): FxRates? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(FxEngine.OPEN_ER_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 10000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode != 200) return@withContext null
            val finalUri = try {
                URI(conn.url.toString())
            } catch (_: Throwable) {
                null
            }
            val host = finalUri?.host?.lowercase()
            if (!finalUri?.scheme.equals("https", ignoreCase = true) ||
                (host != "open.er-api.com" && host != "www.open.er-api.com")
            ) {
                return@withContext null
            }
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { r ->
                readLimited(r, MAX_CHARS)
            } ?: return@withContext null
            FxEngine.parseOpenErApi(text)
        } catch (_: Throwable) {
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }
}

/** GitHub releases 의 currencies.json / update.json 가져오기 */
object GithubSync {
    private const val MAX_CHARS = 128 * 1024

    suspend fun fetchCurrenciesJson(): String? =
        fetchJson(UpdateSecurity.CURRENCIES_URL) { UpdateSecurity.isAllowedCurrenciesUrl(it) }

    suspend fun fetchUpdateJson(): String? =
        fetchJson(UpdateSecurity.MANIFEST_URL) { UpdateSecurity.isAllowedManifestUrl(it) }

    private suspend fun fetchJson(url: String, allowed: (String?) -> Boolean): String? =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                if (!allowed(url)) return@withContext null
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", USER_AGENT)
                }
                if (conn.responseCode != 200) return@withContext null
                if (!UpdateSecurity.isAllowedFinalUrl(conn.url?.toString())) return@withContext null
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { r -> readLimited(r, MAX_CHARS) }
            } catch (_: Throwable) {
                null
            } finally {
                try {
                    conn?.disconnect()
                } catch (_: Throwable) {
                }
            }
        }
}
