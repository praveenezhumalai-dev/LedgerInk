package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import com.example.spendtracker.domain.model.ConfidenceScore
import com.example.spendtracker.domain.model.CategoryConfidence
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionKind
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.model.ReceiptLineItemCodec

@Entity(tableName = "sms_review_queue")
data class ReviewQueueEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val type: String,
    val category: String,
    @ColumnInfo(defaultValue = "'MEDIUM'") val categoryConfidence: String = "MEDIUM",
    @ColumnInfo(defaultValue = "70") val categoryConfidenceScore: Int = 70,
    @ColumnInfo(defaultValue = "0") val isRecurring: Boolean = false,
    val merchant: String,
    val rawSms: String,
    val senderAddress: String,
    val dateMillis: Long,
    val transactionRef: String,
    val confidenceScore: Int = 50,
    val reviewNotes: String = "",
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
    @ColumnInfo(defaultValue = "''") val receiptLineItemsData: String = ""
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
        description = rawSms,
        dateMillis = dateMillis,
        transactionRef = transactionRef,
        source = TransactionSource.SMS,
        confidence = ConfidenceScore.fromScore(confidenceScore),
        isVerified = false,
        transactionKind = TransactionKind.fromString(transactionKind),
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
        receiptLineItems = ReceiptLineItemCodec.decode(receiptLineItemsData)
    )
}
