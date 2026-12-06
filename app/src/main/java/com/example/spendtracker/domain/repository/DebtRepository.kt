package com.example.spendtracker.domain.repository

import com.example.spendtracker.domain.model.DebtPayment
import com.example.spendtracker.domain.model.DebtRecord
import com.example.spendtracker.domain.model.DebtSummary
import kotlinx.coroutines.flow.Flow

interface DebtRepository {
    fun getDebtRecordsFlow(): Flow<List<DebtRecord>>
    fun getDebtPaymentsFlow(debtRecordId: Long): Flow<List<DebtPayment>>
    fun getDebtSummaryFlow(): Flow<DebtSummary>
    suspend fun getDebtRecord(id: Long): DebtRecord?
    suspend fun addDebtRecord(record: DebtRecord): Long
    suspend fun updateDebtRecord(record: DebtRecord): DebtRecord
    suspend fun recordDebtPayment(payment: DebtPayment): Long
    suspend fun deleteDebtRecord(id: Long)
    suspend fun markOverdueDebtRecords(nowMillis: Long = System.currentTimeMillis()): Int
}
