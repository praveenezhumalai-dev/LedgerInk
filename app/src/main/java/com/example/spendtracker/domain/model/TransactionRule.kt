package com.example.spendtracker.domain.model

enum class TransactionRuleType(val label: String) {
    SMS_CONTAINS_TEXT("SMS contains text"),
    RECEIVER_CONTAINS("Receiver contains"),
    MERCHANT_CONTAINS("Merchant contains"),
    UPI_ID_CONTAINS("UPI ID contains"),
    SENDER_CONTAINS("Sender contains"),
    BANK_NAME_CONTAINS("Bank name contains"),
    AMOUNT_GREATER_THAN("Amount greater than"),
    AMOUNT_LESS_THAN("Amount less than"),
    AMOUNT_BETWEEN("Amount between"),
    DATE_RANGE("Date range"),
    CATEGORY_EQUALS("Category equals")
}

enum class RuleMatchLogic(val label: String) {
    ALL("Match ALL conditions"),
    ANY("Match ANY condition"),
    NONE("Match NONE conditions"),
    CUSTOM("Custom logic")
}

data class RuleCondition(
    val type: TransactionRuleType,
    val value: String,
    val secondValue: String = ""
)

enum class RuleApplyMode(
    val applyToExisting: Boolean,
    val applyToFuture: Boolean
) {
    FUTURE_ONLY(false, true),
    EXISTING_ONLY(true, false),
    EXISTING_AND_FUTURE(true, true)
}

data class TransactionRule(
    val id: Long = 0,
    val name: String,
    val type: TransactionRuleType,
    val matchValue: String,
    val category: TransactionCategory,
    val enabled: Boolean = true,
    val applyToExisting: Boolean = true,
    val applyToFuture: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = createdAtMillis,
    val matchCount: Int = 0,
    val appliedCount: Int = 0,
    val skippedCount: Int = 0,
    val lastSkipReason: String = "",
    val lastRunAtMillis: Long? = null,
    val conditions: List<RuleCondition> = emptyList(),
    val matchLogic: RuleMatchLogic = RuleMatchLogic.ALL,
    val customLogic: String = ""
)

data class RuleApplicationPreview(
    val matchCount: Int,
    val manualOverrideCount: Int,
    val higherPriorityCount: Int
)

data class RuleApplicationResult(
    val batchId: String?,
    val matchCount: Int,
    val appliedCount: Int,
    val skippedCount: Int,
    val skipReason: String
)

data class RuleUndoResult(
    val restoredCount: Int
)
