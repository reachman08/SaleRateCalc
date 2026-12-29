package com.jihoon.saleratecalc.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jihoon.saleratecalc.BuildConfig
import com.jihoon.saleratecalc.CrashLogger
import com.jihoon.saleratecalc.R

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTab(state: UiState, vm: MainViewModel, onLanguageChanged: () -> Unit) {
    val context = LocalContext.current
    var showCrashLog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)

        // 언어: 한국어 / 日本語 / English
        SettingsCard(title = stringResource(R.string.settings_language)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "ko" to R.string.lang_ko,
                    "ja" to R.string.lang_ja,
                    "en" to R.string.lang_en
                ).forEach { (code, labelRes) ->
                    FilterChip(
                        selected = state.language == code,
                        onClick = {
                            if (state.language != code) vm.setLanguage(code, onLanguageChanged)
                        },
                        label = {
                            Text(stringResource(labelRes), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        }
                    )
                }
            }
        }

        // 기본 세금 모드
        SettingsCard(title = stringResource(R.string.settings_tax_default)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 8, 10).forEach { t ->
                    FilterChip(
                        selected = state.defaultTaxPercent == t,
                        onClick = { vm.setDefaultTaxPercent(t) },
                        label = {
                            Text(
                                if (t == 0) stringResource(R.string.calc_tax_none) else "$t%",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )
                }
            }
        }

        // 사용할 통화 + GitHub 통화 목록 업데이트
        SettingsCard(title = stringResource(R.string.settings_currencies)) {
            Text(
                stringResource(R.string.settings_currencies_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                state.activeCurrencies.forEach { c ->
                    FilterChip(
                        selected = true,
                        onClick = { vm.toggleActiveCurrency(c.code) },
                        label = {
                            Text(
                                c.label(state.language),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    )
                }
            }
            Text(
                stringResource(
                    R.string.settings_currencies_count,
                    state.allCurrencies.size.toString(),
                    state.activeCodes.size.toString()
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                OutlinedButton(
                    onClick = { vm.updateCurrencyList() },
                    enabled = state.currencyUpdate !is CurrencyUpdateStatus.Updating,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (state.currencyUpdate is CurrencyUpdateStatus.Updating)
                            stringResource(R.string.settings_currency_updating)
                        else stringResource(R.string.settings_currency_update),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            when (val u = state.currencyUpdate) {
                is CurrencyUpdateStatus.Success -> Text(
                    stringResource(R.string.settings_currency_updated, u.count.toString()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                is CurrencyUpdateStatus.Error -> Text(
                    stringResource(R.string.settings_currency_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                else -> Unit
            }
        }

        // 환율 새로고침 + 최근 시각
        SettingsCard(title = stringResource(R.string.settings_fx)) {
            val ts = state.fxFetchedAtMs?.let { formatTimestamp(it) }
            if (ts != null) {
                Text(
                    stringResource(R.string.fx_updated_at, ts) + " · " +
                        stringResource(
                            if (state.fxSessionOnline) R.string.fx_online
                            else R.string.fx_offline_cached
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    stringResource(R.string.fx_no_rates),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                OutlinedButton(
                    onClick = { vm.refreshRates() },
                    enabled = !state.fxRefreshing,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (state.fxRefreshing) stringResource(R.string.fx_refreshing)
                        else stringResource(R.string.fx_refresh),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 로컬 오류 로그 보기 / 복사
        SettingsCard(title = stringResource(R.string.settings_error_log)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        val text = vm.readCrashLogNow()
                        if (text == null) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_error_empty),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("SaleRateCalc crash log", text))
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_error_copied),
                                Toast.LENGTH_SHORT
                            ).show()
                            showCrashLog = true
                        }
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.settings_error_copy), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        if (showCrashLog) {
                            showCrashLog = false
                        } else {
                            vm.refreshCrashLog()
                            showCrashLog = true
                        }
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        stringResource(
                            if (showCrashLog) R.string.settings_error_hide
                            else R.string.settings_error_view
                        ),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            // 선택: 내려받은 오류 로그 파일(last_crash.txt)을 FileProvider + ACTION_SEND 로 내보내기
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                OutlinedButton(
                    onClick = {
                        val text = vm.readCrashLogNow()
                        if (text == null) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.settings_error_empty),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            try {
                                val uri = Uri.parse(
                                    "content://${context.packageName}.fileprovider/log/${CrashLogger.FILE_NAME}"
                                )
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(
                                        Intent.EXTRA_SUBJECT,
                                        context.getString(R.string.settings_error_share_title)
                                    )
                                    clipData = ClipData.newRawUri("crash_log", uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(
                                        send,
                                        context.getString(R.string.settings_error_share_title)
                                    )
                                )
                            } catch (_: Throwable) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.settings_error_empty),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        stringResource(R.string.settings_error_share),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (showCrashLog) {
                val log = state.crashLogText
                if (log == null) {
                    Text(
                        stringResource(R.string.settings_error_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            log,
                            modifier = Modifier
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            vm.clearCrashLog()
                            showCrashLog = false
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.settings_error_clear), fontSize = 15.sp)
                    }
                }
            }
        }

        // 버전 + GitHub 업데이트 확인
        SettingsCard(title = stringResource(R.string.settings_update)) {
            Text(
                stringResource(R.string.settings_version) + "  " +
                    stringResource(
                        R.string.settings_version_value,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE.toString()
                    ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                OutlinedButton(
                    onClick = { vm.checkForUpdate() },
                    enabled = state.updateStatus != UpdateStatus.Checking,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (state.updateStatus == UpdateStatus.Checking)
                            stringResource(R.string.settings_update_checking)
                        else stringResource(R.string.settings_update),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            when (val u = state.updateStatus) {
                is UpdateStatus.Latest -> Text(
                    stringResource(R.string.settings_update_latest, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                is UpdateStatus.CheckError -> Text(
                    stringResource(R.string.settings_update_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                is UpdateStatus.Available -> {
                    val info = u.info
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                stringResource(R.string.settings_update_available, info.latestVersionName),
                                style = MaterialTheme.typography.titleMedium
                            )
                            val notes = info.notes(state.language)
                            if (notes.isNotBlank()) {
                                Text(notes, style = MaterialTheme.typography.bodyMedium)
                            }
                            Button(
                                onClick = { vm.downloadUpdate() },
                                enabled = !u.downloading,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    if (u.downloading)
                                        stringResource(R.string.settings_update_downloading, u.progress.toString())
                                    else stringResource(R.string.settings_update_download),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (u.downloading) {
                                LinearProgressIndicator(
                                    progress = { u.progress / 100f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            u.downloadError?.let { err ->
                                Text(
                                    if (err == "checksum mismatch")
                                        stringResource(R.string.settings_update_verify_error)
                                    else stringResource(R.string.settings_update_download_error, err),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            u.noticeRes?.let { res ->
                                Text(
                                    stringResource(res),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
                else -> Unit
            }
        }

        Text(
            stringResource(R.string.settings_privacy_note),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
