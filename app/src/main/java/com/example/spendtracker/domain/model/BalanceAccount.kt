package com.example.spendtracker.domain.model

enum class BalanceAccountType {
    BANK,
    WALLET,
    CREDIT_CARD
}

data class BalanceAccount(
    val id: Long,
    val bankName: String,
    val accountType: BalanceAccountType,
    val accountNumberFull: String?,
    val maskedLast4: String?,
    val displayName: String,
    val isIgnored: Boolean,
    val isDeleted: Boolean,
    val createdAt: Long,
    val currentEvent: BalanceEvent?,
    val isStale: Boolean,
    val needsCheck: Boolean
) {
    val currentBalancePaise: Long? get() = currentEvent?.balancePaise
    val updatedAt: Long? get() = currentEvent?.effectiveAt
}

data class BalanceTotals(
    val totalPaise: Long = 0L,
    val accountCount: Int = 0,
    val oldestUpdatedAt: Long? = null,
    val staleAccountCount: Int = 0
)
