package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.spendtracker.data.local.entity.DebtPaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtPaymentDao {
    @Query("SELECT * FROM debt_payments WHERE debtRecordId = :debtRecordId ORDER BY paymentDate ASC, id ASC")
    fun getForRecordFlow(debtRecordId: Long): Flow<List<DebtPaymentEntity>>

    @Query(
        """SELECT COALESCE(SUM(payment.amount), 0)
           FROM debt_payments AS payment
           INNER JOIN debt_records AS record ON record.id = payment.debtRecordId
           WHERE record.type = 'LENT'"""
    )
    fun getRecoveredAmountFlow(): Flow<Double>

    @Insert
    suspend fun insert(payment: DebtPaymentEntity): Long
}
