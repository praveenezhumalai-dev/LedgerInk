package com.example.spendtracker.domain.model

data class LedgerTotals(
    val debit: Double = 0.0,
    val credit: Double = 0.0,
    val verificationCount: Int = 0,
    val categories: List<CategoryAllocationInput> = emptyList()
) {
    val net: Double get() = credit - debit
}
