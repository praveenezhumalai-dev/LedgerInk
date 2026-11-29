package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.spendtracker.domain.model.ConfidenceScore
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionType

@Entity(tableName = "sms_review_queue")
data class ReviewQueueEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val type: String,
    val category: String,
    val merchant: String,
    val rawSms: String,
    val senderAddress: String,
    val dateMillis: Long,
    val transactionRef: String,
    val confidenceScore: Int = 50,
    val reviewNotes: String = ""
) {
    fun toDomain(): TransactionItem = TransactionItem(
        id = id,
        amount = amount,
        type = TransactionType.fromString(type),
        category = TransactionCategory.fromString(category),
        merchant = merchant,
        description = rawSms,
        dateMillis = dateMillis,
        transactionRef = transactionRef,
        source = TransactionSource.SMS,
        confidence = ConfidenceScore.fromScore(confidenceScore),
        isVerified = false
    )
}
