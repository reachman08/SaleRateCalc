package com.jihoon.saleratecalc

import android.app.Application
import com.jihoon.saleratecalc.ui.AppContainer

class SaleRateApp : Application() {

    /** 가벼운 수동 DI 컨테이너 (Hilt 없이 Repository 연결) */
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(this)
    }
}
