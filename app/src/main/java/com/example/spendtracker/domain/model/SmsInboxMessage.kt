package com.example.spendtracker.domain.model

data class SmsInboxMessage(
    val smsId: String,
    val body: String,
    val senderAddress: String,
    val timestampMillis: Long
)

sealed interface SmsCandidateSaveResult {
    data class Imported(
        val id: Long,
        val transaction: TransactionItem? = null
    ) : SmsCandidateSaveResult
    data object AddedToReview : SmsCandidateSaveResult
    data object Duplicate : SmsCandidateSaveResult
}
