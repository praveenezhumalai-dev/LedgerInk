package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.spendtracker.domain.model.ConfidenceScore
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionType

@Entity(
    tableName = "ledger_transactions",
    indices = [
        Index(value = ["dateMillis"]),
        Index(value = ["type"]),
        Index(value = ["category"]),
        Index(value = ["transactionRef"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val type: String, // "CREDIT" or "DEBIT"
    val category: String,
    val merchant: String,
    val description: String,
    val dateMillis: Long,
    val transactionRef: String = "",
    val source: String = "MANUAL",
    val confidenceScore: Int = 100,
    val isVerified: Boolean = true
) {
    fun toDomain(): TransactionItem = TransactionItem(
        id = id,
        amount = amount,
        type = TransactionType.fromString(type),
        category = TransactionCategory.fromString(category),
        merchant = merchant,
        description = description,
        dateMillis = dateMillis,
        transactionRef = transactionRef,
        source = TransactionSource.fromString(source),
        confidence = ConfidenceScore.fromScore(confidenceScore),
        isVerified = isVerified
    )

    companion object {
        fun fromDomain(domain: TransactionItem): TransactionEntity = TransactionEntity(
            id = domain.id,
            amount = domain.amount,
            type = domain.type.name,
            category = domain.category.name,
            merchant = domain.merchant,
            description = domain.description,
            dateMillis = domain.dateMillis,
            transactionRef = domain.transactionRef,
            source = domain.source.name,
            confidenceScore = domain.confidence.score,
            isVerified = domain.isVerified
        )
    }
}
