package com.example.spendtracker.domain.model

data class LedgerSummary(
    val todayExpense: Double = 0.0,
    val todayIncome: Double = 0.0,
    val monthlyExpense: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val netBalance: Double = 0.0,
    val monthlyBudget: Double = 0.0,
    val budgetRemaining: Double = 0.0,
    val totalTransactionsCount: Int = 0
) {
    val budgetSpentPercentage: Float
        get() = if (monthlyBudget > 0.0) {
            ((monthlyExpense / monthlyBudget) * 100f).toFloat().coerceIn(0f, 100f)
        } else {
            0f
        }
}
