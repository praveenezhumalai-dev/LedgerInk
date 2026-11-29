package com.example.spendtracker.domain.model

enum class TransactionType(val sign: String, val display: String) {
    DEBIT("−", "Expense"),
    CREDIT("+", "Income");

    val isDebit: Boolean get() = this == DEBIT
    val isCredit: Boolean get() = this == CREDIT

    companion object {
        fun fromString(value: String): TransactionType {
            return if (value.equals("CREDIT", ignoreCase = true) || value.equals("Income", ignoreCase = true)) {
                CREDIT
            } else {
                DEBIT
            }
        }
    }
}
