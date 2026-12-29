package com.jihoon.saleratecalc.ui

import android.app.Application
import com.jihoon.saleratecalc.data.AppDatabase
import com.jihoon.saleratecalc.data.HistoryRepository
import com.jihoon.saleratecalc.data.SettingsRepository

/**
 * 최강 완전체 v2 — 가벼운 수동 DI 컨테이너 (Hilt 대신).
 * 의존성 연결이 단순하므로 AppContainer 하나로 Repository 를 만들어 ViewModel 에 넘긴다.
 */
class AppContainer(app: Application) {
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(app) }
    val historyRepository: HistoryRepository by lazy {
        HistoryRepository(AppDatabase.getInstance(app).historyDao())
    }
}
