package com.gokcank.curalis.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Today
import androidx.compose.ui.graphics.vector.ImageVector
import com.gokcank.curalis.R

/**
 * Alt menünün dört sekmesi (ADR-016). Her sekmenin kökü bir rotadır; uygulama Bugün'de açılır.
 * Alt menü yalnızca bu kök ekranlarda görünür.
 */
enum class TopLevelTab(val route: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    TODAY(Screen.DailyTimeline.route, R.string.tab_today, Icons.Default.Today),
    MEDICATIONS(Screen.MedicationList.route, R.string.tab_medications, Icons.Default.MedicalServices),
    HISTORY(Screen.Calendar.route, R.string.tab_history, Icons.Default.History),
    HEALTH(Screen.HealthHub.route, R.string.tab_health, Icons.Default.Favorite);

    companion object {
        val START = TODAY

        /** [route] bir sekmenin kökü ise o sekme, değilse (alt ekranlar) null. */
        fun forRoute(route: String?): TopLevelTab? = entries.firstOrNull { it.route == route }
    }
}
