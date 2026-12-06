package com.example.spendtracker.domain.model

enum class TransactionCategory(
    val displayName: String,
    val isIncomeCategory: Boolean = false,
    val isSharedCategory: Boolean = false
) {
    FOOD_DINING("Food & Dining"),
    FOOD_DELIVERY("Food Delivery"),
    RESTAURANTS("Restaurants"),
    TEA_COFFEE("Tea/Coffee"),
    SNACKS("Snacks"),
    TRAVEL_TRANSPORT("Travel & Transport"),
    AUTO_FARE("Auto Fare"),
    LOCAL_TRAVEL("Local Travel"),
    FUEL("Fuel"),
    GROCERIES("Groceries"),
    SHOPPING("Shopping"),
    MEDICAL("Medical"),
    ENTERTAINMENT("Entertainment"),
    EDUCATION("Education"),
    BILLS_UTILITIES("Bills & Utilities"),
    RENT("Rent"),
    HOUSEHOLD_EXPENSES("Household Expenses"),
    SALARY("Salary", isIncomeCategory = true),
    INVESTMENTS("Investments", isSharedCategory = true),
    SIP("SIP"),
    INSURANCE("Insurance"),
    INSURANCE_PREMIUM("Insurance Premium"),
    ATM_WITHDRAWAL("ATM Withdrawal"),
    BANK_CHARGES("Bank Charges"),
    TRANSFERS("Transfers", isSharedCategory = true),
    LOAN_PAYMENTS("Loan Payments"),
    EMI("EMI"),
    TAXES("Taxes"),
    SCHOOL_FEES("School Fees"),
    LARGE_PURCHASES("Large Purchases"),
    BUSINESS_EXPENSES("Business Expenses"),
    SUBSCRIPTION("Subscription"),
    UPI_VERIFICATION("UPI Verification"),
    DONATIONS("Donations"),
    DIGITAL_SERVICES("Digital Services"),
    TEST_TRANSACTIONS("Test Transactions"),
    CASH_DEPOSIT("Cash Deposit", isIncomeCategory = true),
    CASH_WITHDRAWAL("Cash Withdrawal"),
    REFUNDS("Refunds", isIncomeCategory = true),
    REWARDS_CASHBACK("Rewards & Cashback", isIncomeCategory = true),
    UNCATEGORIZED("Uncategorized", isSharedCategory = true),
    OTHERS("Others", isSharedCategory = true);

    companion object {
        fun defaultExpenseList(): List<TransactionCategory> =
            entries.filter { !it.isIncomeCategory || it.isSharedCategory }

        fun defaultIncomeList(): List<TransactionCategory> =
            entries.filter { it.isIncomeCategory || it.isSharedCategory }

        fun fromString(name: String): TransactionCategory {
            entries.find {
                it.name.equals(name, ignoreCase = true) ||
                    it.displayName.equals(name, ignoreCase = true)
            }?.let { return it }

            return when (name.uppercase()) {
                "TRAVEL_COMMUTE" -> TRAVEL_TRANSPORT
                "HEALTH_MEDICAL" -> MEDICAL
                "UPI_TRANSFER" -> TRANSFERS
                "HOUSING_RENT" -> RENT
                "INVESTMENT_RETURN" -> INVESTMENTS
                "CASHBACK_REFUND" -> REFUNDS
                "BUSINESS_FREELANCE", "GIFT_RECEIVED", "OTHER_INCOME", "OTHER_EXPENSE" -> OTHERS
                else -> OTHERS
            }
        }
    }
}
