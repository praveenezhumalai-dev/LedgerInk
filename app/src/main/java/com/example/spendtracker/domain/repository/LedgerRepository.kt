package com.example.spendtracker.domain.repository

import com.example.spendtracker.data.local.entity.UserSettingsEntity
import com.example.spendtracker.domain.model.LedgerSummary
import com.example.spendtracker.domain.model.TransactionItem
import kotlinx.coroutines.flow.Flow

interface LedgerRepository {
    fun getAllTransactionsFlow(): Flow<List<TransactionItem>>
    fun getTransactionsInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<TransactionItem>>
    fun getSummaryFlow(): Flow<LedgerSummary>
    fun searchTransactions(query: String): Flow<List<TransactionItem>>
    fun getReviewQueueFlow(): Flow<List<TransactionItem>>
    fun getUserSettingsFlow(): Flow<UserSettingsEntity>

    suspend fun getTransactionById(id: Long): TransactionItem?
    suspend fun getAllTransactions(): List<TransactionItem>
    suspend fun addTransaction(item: TransactionItem): Long
    suspend fun updateTransaction(item: TransactionItem)
    suspend fun deleteTransaction(id: Long)
    suspend fun clearAllTransactions()

    suspend fun addToReviewQueue(item: TransactionItem): Long
    suspend fun approveReviewItem(item: TransactionItem)
    suspend fun dismissReviewItem(id: Long)

    suspend fun updateUserSettings(settings: UserSettingsEntity)
    suspend fun getUserSettings(): UserSettingsEntity
}
