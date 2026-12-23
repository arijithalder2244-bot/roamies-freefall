package com.roamies.freefall.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.roamies.freefall.R

sealed class Screen(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    data object Home : Screen("home", R.string.nav_home, Icons.Filled.Home)
    data object Memory : Screen("memory", R.string.nav_memory, Icons.Filled.Psychology)
    data object Abilities : Screen("abilities", R.string.nav_abilities, Icons.Filled.AutoAwesome)
    data object Model : Screen("model", R.string.nav_model, Icons.Filled.Memory)
    data object Settings : Screen("settings", R.string.nav_settings, Icons.Filled.Settings)

    companion object {
        val bottomNavItems: List<Screen> = listOf(Home, Memory, Abilities, Model, Settings)
    }
}
