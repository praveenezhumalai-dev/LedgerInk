package com.example.spendtracker.domain.model

enum class TransactionCategory(val displayName: String, val isIncomeCategory: Boolean = false) {
    // Expense Categories
    FOOD_DINING("Food & Dining"),
    GROCERIES("Groceries"),
    TEA_COFFEE("Tea & Coffee"),
    TRAVEL_COMMUTE("Travel & Commute"),
    SHOPPING("Shopping"),
    BILLS_UTILITIES("Bills & Utilities"),
    ENTERTAINMENT("Entertainment"),
    HEALTH_MEDICAL("Health & Medical"),
    UPI_TRANSFER("UPI & Transfer"),
    HOUSING_RENT("Housing & Rent"),
    EDUCATION("Education"),
    OTHER_EXPENSE("Other Expense"),

    // Income Categories
    SALARY("Salary & Wages", true),
    BUSINESS_FREELANCE("Business & Freelance", true),
    INVESTMENT_RETURN("Investments & Interest", true),
    CASHBACK_REFUND("Cashback & Refund", true),
    GIFT_RECEIVED("Gift & Bonus", true),
    OTHER_INCOME("Other Income", true);

    companion object {
        fun defaultExpenseList(): List<TransactionCategory> =
            entries.filter { !it.isIncomeCategory }

        fun defaultIncomeList(): List<TransactionCategory> =
            entries.filter { it.isIncomeCategory }

        fun fromString(name: String): TransactionCategory {
            return entries.find { it.name.equals(name, ignoreCase = true) || it.displayName.equals(name, ignoreCase = true) }
                ?: if (name.contains("Income", ignoreCase = true) || name.contains("Salary", ignoreCase = true)) {
                    SALARY
                } else {
                    OTHER_EXPENSE
                }
        }
    }
}
