package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spendtracker.data.local.entity.TransactionFingerprintEntity

@Dao
interface TransactionFingerprintDao {
    @Query("SELECT EXISTS(SELECT 1 FROM transaction_fingerprints WHERE fingerprintHash = :hash)")
    suspend fun hasHash(hash: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM transaction_fingerprints WHERE smsId = :smsId AND smsId != '')")
    suspend fun hasSmsId(smsId: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM transaction_fingerprints WHERE transactionReference = :reference AND transactionReference != '')")
    suspend fun hasReference(reference: String): Boolean

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM transaction_fingerprints
            WHERE accountNumber = :accountNumber
                AND accountNumber != ''
                AND amount BETWEEN :minimumAmount AND :maximumAmount
                AND transactionDate = :dateMillis
        )
    """)
    suspend fun hasAccountAmountAndDate(
        accountNumber: String,
        minimumAmount: Double,
        maximumAmount: Double,
        dateMillis: Long
    ): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: TransactionFingerprintEntity): Long
}
