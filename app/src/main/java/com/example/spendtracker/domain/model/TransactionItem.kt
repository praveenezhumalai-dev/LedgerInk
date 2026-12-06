package com.example.spendtracker.domain.model

import java.util.Locale

private val beneficiaryNamePattern = Regex(
    """(?i)\bbeneficiary(?:\s+name)?\s*[:\-]\s*([A-Za-z][A-Za-z .'-]{1,40}?)(?=\s+(?:for|from|on|at|via|has|is|was|to)\b|[,;\n.]|$)"""
)
private val genericCounterpartyNames = setOf(
    "bank transfer",
    "merchant",
    "payment",
    "transaction",
    "unknown",
    "unknown merchant",
    "upi",
    "upi payment",
    "upi transfer"
)

private fun String.counterpartyNameOrEmpty(): String =
    trim().takeUnless { it.lowercase(Locale.ROOT) in genericCounterpartyNames }.orEmpty()

data class TransactionItem(
    val id: Long = 0,
    val amount: Double,
    val type: TransactionType,
    val category: TransactionCategory,
    val categoryConfidence: CategoryConfidence = CategoryConfidence.HIGH,
    val categoryConfidenceScore: Int = 100,
    val merchant: String,
    val description: String,
    val dateMillis: Long,
    val transactionRef: String = "",
    val source: TransactionSource = TransactionSource.MANUAL,
    val confidence: ConfidenceScore = ConfidenceScore.VERIFIED,
    val isVerified: Boolean = true,
    val transactionKind: TransactionKind = TransactionKind.OTHER,
    val transactionId: String = "",
    val utrNumber: String = "",
    val upiReferenceNumber: String = "",
    val senderName: String = "",
    val receiverName: String = "",
    val upiId: String = "",
    val bankName: String = "",
    val accountNumber: String = "",
    val smsSenderId: String = "",
    val smsId: String = "",
    val fingerprintHash: String = "",
    val originalSms: String = "",
    val receiptImageUri: String = "",
    val balanceAfterTransaction: Double? = null,
    val notes: String = "",
    val receiptLineItems: List<ReceiptLineItem> = emptyList(),
    val rememberCategoryForMerchant: Boolean = false,
    val isRecurring: Boolean = false,
    val ruleId: Long? = null,
    val ruleName: String = "",
    val isRuleApplied: Boolean = false,
    val ruleAppliedAtMillis: Long? = null,
    val isManualCategory: Boolean = false,
    val isExcludedFromTotals: Boolean = false
) {
    val signedAmountText: String get() = "${type.sign}$amount"

    val displayName: String
        get() {
            val beneficiary = beneficiaryNamePattern.find("$description $originalSms")
                ?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val upiName = if (transactionKind == TransactionKind.UPI_PAYMENT ||
                transactionKind == TransactionKind.UPI_RECEIVE
            ) {
                senderName.counterpartyNameOrEmpty()
            } else {
                ""
            }
            val name = sequenceOf(
                receiverName.counterpartyNameOrEmpty(),
                beneficiary.counterpartyNameOrEmpty(),
                upiName,
                merchant.takeUnless { it.contains('@') }.orEmpty().counterpartyNameOrEmpty(),
                upiId.substringBefore('@').takeIf { upiId.contains('@') }
                    .orEmpty().counterpartyNameOrEmpty(),
                senderName.counterpartyNameOrEmpty()
            ).firstOrNull(String::isNotBlank).orEmpty()
            return name.toDisplayTitleCase()
        }
}

fun String.toDisplayTitleCase(): String =
    trim().split(Regex("\\s+")).filter(String::isNotBlank).joinToString(" ") { word ->
        word.lowercase(Locale.ROOT).replaceFirstChar { character ->
            if (character.isLowerCase()) character.titlecase(Locale.ROOT) else character.toString()
        }
    }
