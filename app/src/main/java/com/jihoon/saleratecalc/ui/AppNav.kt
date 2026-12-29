package com.jihoon.saleratecalc.ui

import androidx.compose.runtime.Composable
import kotlinx.serialization.Serializable

/**
 * 타입 안전 Compose Navigation 경로 (Navigation 2.8 type-safe routes).
 * 각 탭은 @Serializable 객체 경로로 이동한다.
 */
object AppRoutes {
    @Serializable
    data object Calc

    @Serializable
    data object Fx

    @Serializable
    data object History

    @Serializable
    data object Settings
}

/** 하단 탭 4개를 정의하는 목록 (아이콘 글자, 라벨, 경로) */
data class BottomTab(
    val icon: String,
    val labelRes: Int,
    val route: Any
)

@Composable
fun bottomTabs(): List<BottomTab> = listOf(
    BottomTab("%", com.jihoon.saleratecalc.R.string.tab_calc, AppRoutes.Calc),
    BottomTab("⇄", com.jihoon.saleratecalc.R.string.tab_fx, AppRoutes.Fx),
    BottomTab("🕘", com.jihoon.saleratecalc.R.string.tab_history, AppRoutes.History),
    BottomTab("⚙", com.jihoon.saleratecalc.R.string.tab_settings, AppRoutes.Settings)
)
