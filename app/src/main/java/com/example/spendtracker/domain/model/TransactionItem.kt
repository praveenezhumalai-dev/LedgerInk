package com.example.spendtracker.domain.model

data class TransactionItem(
    val id: Long = 0,
    val amount: Double,
    val type: TransactionType,
    val category: TransactionCategory,
    val merchant: String,
    val description: String,
    val dateMillis: Long,
    val transactionRef: String = "",
    val source: TransactionSource = TransactionSource.MANUAL,
    val confidence: ConfidenceScore = ConfidenceScore.VERIFIED,
    val isVerified: Boolean = true
) {
    val signedAmountText: String get() = "${type.sign}$amount"
}
