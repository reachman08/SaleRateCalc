package com.jihoon.saleratecalc

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jihoon.saleratecalc.data.SettingsRepository
import com.jihoon.saleratecalc.ui.MainScreen
import com.jihoon.saleratecalc.ui.MainViewModel
import com.jihoon.saleratecalc.ui.SaleRateTheme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels {
        val app = application
        MainViewModel.factory(app, (app as SaleRateApp).container)
    }

    override fun attachBaseContext(newBase: Context) {
        val lang = SettingsRepository.readLanguageBlocking(newBase)
        super.attachBaseContext(SettingsRepository.wrapLocale(newBase, lang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            SaleRateTheme(darkTheme = isSystemInDarkTheme()) {
                MainScreen(
                    state = state,
                    vm = vm,
                    onLanguageChanged = { recreate() }
                )
            }
        }
    }
}
