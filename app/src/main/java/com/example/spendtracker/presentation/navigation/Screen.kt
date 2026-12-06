package com.example.spendtracker.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    data object Dashboard : Screen("dashboard", "Home", Icons.Default.Home)
    data object Transactions : Screen("transactions", "Ledger", Icons.AutoMirrored.Filled.ReceiptLong)
    data object TransactionExplorer : Screen("transaction_explorer", "All transactions", Icons.AutoMirrored.Filled.List)
    data object LentBorrowed : Screen("lent_borrowed", "Lending", Icons.Default.AccountBalanceWallet)
    data object AddEntry : Screen("add_entry", "Post", Icons.Default.Add)
    data object Analytics : Screen("analytics", "Reports", Icons.Default.BarChart)
    data object Banks : Screen("banks", "Banks", Icons.Default.AccountBalance)
    data object RuleManagement : Screen("rules", "Rules", Icons.AutoMirrored.Filled.List)
    data object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    data object Approvals : Screen("approvals", "Approvals", Icons.Default.CheckCircle)
}

val BottomNavItems = listOf(
    Screen.Dashboard,
    Screen.Transactions,
    Screen.LentBorrowed,
    Screen.Analytics,
    Screen.Settings
)
