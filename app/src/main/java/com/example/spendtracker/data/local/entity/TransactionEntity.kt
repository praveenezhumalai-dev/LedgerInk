package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import com.example.spendtracker.domain.model.ConfidenceScore
import com.example.spendtracker.domain.model.CategoryConfidence
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.ReceiptLineItemCodec
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionType

@Entity(
    tableName = "ledger_transactions",
    indices = [
        Index(value = ["dateMillis"]),
        Index(value = ["dateMillis", "id"]),
        Index(value = ["type"]),
        Index(value = ["category"]),
        Index(value = ["transactionKind"]),
        Index(value = ["bankName"]),
        Index(value = ["transactionRef"]),
        Index(value = ["smsId"]),
        Index(value = ["fingerprintHash"]),
        Index(value = ["accountNumber"]),
        Index(value = ["accountNumber", "dateMillis", "amount"]),
        Index(value = ["upiId"]),
        Index(value = ["amount"]),
        Index(value = ["ruleId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val type: String, // "CREDIT" or "DEBIT"
    val category: String,
    @ColumnInfo(defaultValue = "'MEDIUM'") val categoryConfidence: String = "MEDIUM",
    @ColumnInfo(defaultValue = "70") val categoryConfidenceScore: Int = 70,
    @ColumnInfo(defaultValue = "0") val isRecurring: Boolean = false,
    val merchant: String,
    val description: String,
    val dateMillis: Long,
    val transactionRef: String = "",
    val source: String = "MANUAL",
    val confidenceScore: Int = 100,
    val isVerified: Boolean = true,
    @ColumnInfo(defaultValue = "'OTHER'") val transactionKind: String = "OTHER",
    @ColumnInfo(defaultValue = "''") val transactionId: String = "",
    @ColumnInfo(defaultValue = "''") val utrNumber: String = "",
    @ColumnInfo(defaultValue = "''") val upiReferenceNumber: String = "",
    @ColumnInfo(defaultValue = "''") val senderName: String = "",
    @ColumnInfo(defaultValue = "''") val receiverName: String = "",
    @ColumnInfo(defaultValue = "''") val upiId: String = "",
    @ColumnInfo(defaultValue = "''") val bankName: String = "",
    @ColumnInfo(defaultValue = "''") val accountNumber: String = "",
    @ColumnInfo(defaultValue = "''") val smsSenderId: String = "",
    @ColumnInfo(defaultValue = "''") val smsId: String = "",
    @ColumnInfo(defaultValue = "''") val fingerprintHash: String = "",
    @ColumnInfo(defaultValue = "''") val originalSms: String = "",
    @ColumnInfo(defaultValue = "''") val receiptImageUri: String = "",
    val balanceAfterTransaction: Double? = null,
    @ColumnInfo(defaultValue = "''") val notes: String = "",
    @ColumnInfo(defaultValue = "''") val receiptLineItemsData: String = "",
    val ruleId: Long? = null,
    @ColumnInfo(defaultValue = "''") val ruleName: String = "",
    @ColumnInfo(defaultValue = "0") val isRuleApplied: Boolean = false,
    val ruleAppliedAtMillis: Long? = null,
    @ColumnInfo(defaultValue = "0") val isManualCategory: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isExcludedFromTotals: Boolean = false
) {
    fun toDomain(): TransactionItem = TransactionItem(
        id = id,
        amount = amount,
        type = TransactionType.fromString(type),
        category = TransactionCategory.fromString(category),
        categoryConfidence = CategoryConfidence.fromString(categoryConfidence),
        categoryConfidenceScore = categoryConfidenceScore,
        isRecurring = isRecurring,
        merchant = merchant,
        description = description,
        dateMillis = dateMillis,
        transactionRef = transactionRef,
        source = TransactionSource.fromString(source),
        confidence = ConfidenceScore.fromScore(confidenceScore),
        isVerified = isVerified,
        transactionKind = com.example.spendtracker.domain.model.TransactionKind.fromString(transactionKind),
        transactionId = transactionId,
        utrNumber = utrNumber,
        upiReferenceNumber = upiReferenceNumber,
        senderName = senderName,
        receiverName = receiverName,
        upiId = upiId,
        bankName = bankName,
        accountNumber = accountNumber,
        smsSenderId = smsSenderId,
        smsId = smsId,
        fingerprintHash = fingerprintHash,
        originalSms = originalSms,
        receiptImageUri = receiptImageUri,
        balanceAfterTransaction = balanceAfterTransaction,
        notes = notes,
        receiptLineItems = ReceiptLineItemCodec.decode(receiptLineItemsData),
        ruleId = ruleId,
        ruleName = ruleName,
        isRuleApplied = isRuleApplied,
        ruleAppliedAtMillis = ruleAppliedAtMillis,
        isManualCategory = isManualCategory,
        isExcludedFromTotals = isExcludedFromTotals
    )

    companion object {
        fun fromDomain(domain: TransactionItem): TransactionEntity = TransactionEntity(
            id = domain.id,
            amount = domain.amount,
            type = domain.type.name,
            category = domain.category.name,
            categoryConfidence = domain.categoryConfidence.name,
            categoryConfidenceScore = domain.categoryConfidenceScore,
            isRecurring = domain.isRecurring,
            merchant = domain.merchant,
            description = domain.description,
            dateMillis = domain.dateMillis,
            transactionRef = domain.transactionRef,
            source = domain.source.name,
            confidenceScore = domain.confidence.score,
            isVerified = domain.isVerified,
            transactionKind = domain.transactionKind.name,
            transactionId = domain.transactionId,
            utrNumber = domain.utrNumber,
            upiReferenceNumber = domain.upiReferenceNumber,
            senderName = domain.senderName,
            receiverName = domain.receiverName,
            upiId = domain.upiId,
            bankName = domain.bankName,
            accountNumber = domain.accountNumber,
            smsSenderId = domain.smsSenderId,
            smsId = domain.smsId,
            fingerprintHash = domain.fingerprintHash,
            originalSms = domain.originalSms,
            receiptImageUri = domain.receiptImageUri,
            balanceAfterTransaction = domain.balanceAfterTransaction,
            notes = domain.notes,
            receiptLineItemsData = ReceiptLineItemCodec.encode(domain.receiptLineItems),
            ruleId = domain.ruleId,
            ruleName = domain.ruleName,
            isRuleApplied = domain.isRuleApplied,
            ruleAppliedAtMillis = domain.ruleAppliedAtMillis,
            isManualCategory = domain.isManualCategory,
            isExcludedFromTotals = domain.isExcludedFromTotals
        )
    }
}
