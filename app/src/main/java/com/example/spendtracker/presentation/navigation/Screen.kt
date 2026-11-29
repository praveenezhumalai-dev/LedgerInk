package com.example.spendtracker.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    data object Dashboard : Screen("dashboard", "Ledger", Icons.Default.Home)
    data object Transactions : Screen("transactions", "Journal", Icons.AutoMirrored.Filled.List)
    data object AddEntry : Screen("add_entry", "Post", Icons.Default.Add)
    data object Analytics : Screen("analytics", "Analytics", Icons.Default.BarChart)
    data object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}

val BottomNavItems = listOf(
    Screen.Dashboard,
    Screen.Transactions,
    Screen.AddEntry,
    Screen.Analytics,
    Screen.Settings
)
