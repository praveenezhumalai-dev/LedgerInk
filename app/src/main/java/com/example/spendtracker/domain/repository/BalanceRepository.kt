package com.example.spendtracker.domain.repository

import com.example.spendtracker.domain.model.BalanceAccount
import com.example.spendtracker.domain.model.BalanceAccountType
import com.example.spendtracker.domain.model.BalanceEvent
import com.example.spendtracker.domain.model.BalanceTotals
import com.example.spendtracker.domain.model.ParsedBalanceEvent
import kotlinx.coroutines.flow.Flow

interface BalanceRepository {
    fun observeAccounts(): Flow<List<BalanceAccount>>
    fun observeTotals(): Flow<BalanceTotals>
    fun observeUnassignedEvents(): Flow<List<BalanceEvent>>
    fun observeHistory(accountId: Long): Flow<List<BalanceEvent>>
    suspend fun ingest(events: List<ParsedBalanceEvent>, fullSync: Boolean): Int
    suspend fun setEventSuppressed(eventId: Long, suppressed: Boolean)
    suspend fun suppressAllUnassigned(): List<Long>
    suspend fun restoreSuppressed(eventIds: List<Long>)
    suspend fun assignEvent(eventId: Long, accountId: Long)
    suspend fun setAccountIgnored(accountId: Long, ignored: Boolean)
    suspend fun deleteAccount(accountId: Long)
    suspend fun restoreAccount(accountId: Long)
    suspend fun createAccount(
        bankName: String,
        accountType: BalanceAccountType,
        accountNumberFull: String?,
        maskedLast4: String?,
        displayName: String
    ): Long
    suspend fun editBalance(accountId: Long, amountPaise: Long, displayName: String?)
}
