package com.example.spendtracker.domain.model

enum class DebtType {
    LENT,
    BORROWED
}

enum class DebtStatus {
    PENDING,
    PARTIALLY_SETTLED,
    SETTLED,
    OVERDUE
}

enum class DebtReminderTiming {
    ONE_DAY_BEFORE,
    THREE_DAYS_BEFORE,
    SEVEN_DAYS_BEFORE,
    ON_DUE_DATE,
    CUSTOM_DATE
}

enum class DebtSortOrder {
    LATEST,
    OLDEST,
    HIGHEST_AMOUNT,
    DUE_DATE,
    OUTSTANDING_BALANCE
}

data class DebtRecord(
    val id: Long = 0,
    val type: DebtType,
    val personName: String,
    val phoneNumber: String = "",
    val originalAmount: Double,
    val outstandingAmount: Double = originalAmount,
    val dateCreated: Long,
    val dueDate: Long? = null,
    val status: DebtStatus = DebtStatus.PENDING,
    val notes: String = "",
    val isReminderEnabled: Boolean = false,
    val reminderTiming: DebtReminderTiming = DebtReminderTiming.ONE_DAY_BEFORE,
    val customReminderDate: Long? = null,
    val photoUri: String? = null,
    val createdDate: Long = System.currentTimeMillis(),
    val modifiedDate: Long = createdDate
)

data class DebtPayment(
    val id: Long = 0,
    val debtRecordId: Long,
    val amount: Double,
    val paymentDate: Long,
    val notes: String = ""
)

data class DebtSummary(
    val totalLent: Double = 0.0,
    val totalBorrowed: Double = 0.0,
    val recoveredAmount: Double = 0.0,
    val lentOutstanding: Double = 0.0,
    val borrowedOutstanding: Double = 0.0,
    val overdueAmount: Double = 0.0,
    val dueThisWeek: Double = 0.0
) {
    val netPosition: Double get() = lentOutstanding - borrowedOutstanding
    val outstandingAmount: Double get() = lentOutstanding + borrowedOutstanding
    val collectionRate: Double
        get() = if (totalLent > 0) recoveredAmount / totalLent * 100.0 else 0.0
}
