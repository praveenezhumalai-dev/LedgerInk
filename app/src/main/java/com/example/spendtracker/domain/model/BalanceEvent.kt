package com.example.spendtracker.domain.model

data class BalanceEvent(
    val id: Long,
    val accountId: Long?,
    val balancePaise: Long,
    val smsTimestamp: Long,
    val effectiveAt: Long = smsTimestamp,
    val source: BalanceSource = BalanceSource.SMS,
    val smsId: String,
    val senderId: String,
    val bodyHash: String,
    val rawSnippet: String?,
    val isSuppressed: Boolean,
    val createdAt: Long,
    val needsCheck: Boolean = false
)

enum class BalanceSource {
    SMS,
    MANUAL
}

data class ParsedBalanceEvent(
    val bankName: String?,
    val accountNumberFull: String?,
    val maskedLast4: String?,
    val balancePaise: Long,
    val smsTimestamp: Long,
    val smsId: String,
    val senderId: String,
    val bodyHash: String,
    val rawSnippet: String?
)
