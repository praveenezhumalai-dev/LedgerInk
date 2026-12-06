package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transaction_fingerprints",
    indices = [
        Index(value = ["smsId"]),
        Index(value = ["transactionReference"]),
        Index(value = ["fingerprintHash"], unique = true),
        Index(value = ["transactionDate"]),
        Index(value = ["accountNumber"]),
        Index(value = ["accountNumber", "transactionDate", "amount"])
    ]
)
data class TransactionFingerprintEntity(
    @PrimaryKey(autoGenerate = true) val fingerprintId: Long = 0,
    val smsId: String,
    val smsTimestamp: Long,
    val senderAddress: String,
    val transactionReference: String,
    val transactionType: String,
    val accountNumber: String,
    val amount: Double,
    val transactionDate: Long,
    val fingerprintHash: String,
    val createdAt: Long = System.currentTimeMillis()
)
