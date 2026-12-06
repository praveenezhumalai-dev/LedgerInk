package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.spendtracker.data.local.entity.AccountTombstoneEntity
import com.example.spendtracker.data.local.entity.BalanceAccountEntity
import com.example.spendtracker.data.local.entity.BalanceEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BalanceDao {
    @Query("SELECT * FROM accounts ORDER BY isIgnored, bankName, displayName")
    fun observeAccounts(): Flow<List<BalanceAccountEntity>>

    @Query("SELECT * FROM accounts WHERE isDeleted = 0 ORDER BY isIgnored, bankName, displayName")
    suspend fun getAccounts(): List<BalanceAccountEntity>

    @Query("SELECT * FROM accounts ORDER BY isIgnored, bankName, displayName")
    suspend fun getAllAccounts(): List<BalanceAccountEntity>

    @Query("SELECT * FROM balance_events ORDER BY smsTimestamp DESC")
    fun observeEvents(): Flow<List<BalanceEventEntity>>

    @Query("SELECT * FROM balance_events WHERE accountId IS NULL AND isSuppressed = 0 ORDER BY smsTimestamp DESC")
    fun observeUnassignedEvents(): Flow<List<BalanceEventEntity>>

    @Query("SELECT * FROM balance_events WHERE accountId = :accountId ORDER BY smsTimestamp DESC")
    fun observeHistory(accountId: Long): Flow<List<BalanceEventEntity>>

    @Query("SELECT * FROM balance_events WHERE accountId = :accountId ORDER BY smsTimestamp DESC")
    suspend fun getHistory(accountId: Long): List<BalanceEventEntity>

    @Query("SELECT * FROM balance_events WHERE accountId = :accountId AND isSuppressed = 0 ORDER BY smsTimestamp DESC LIMIT 1")
    suspend fun getCurrentEvent(accountId: Long): BalanceEventEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEventIgnore(event: BalanceEventEntity): Long

    @Insert
    suspend fun insertAccount(account: BalanceAccountEntity): Long

    @Update
    suspend fun updateAccount(account: BalanceAccountEntity)

    @Query("UPDATE balance_events SET isSuppressed = :suppressed WHERE id = :eventId")
    suspend fun setSuppressed(eventId: Long, suppressed: Boolean)

    @Query("UPDATE balance_events SET isSuppressed = 1 WHERE accountId IS NULL AND isSuppressed = 0")
    suspend fun suppressAllUnassigned(): Int

    @Query("UPDATE balance_events SET isSuppressed = 0 WHERE id IN (:eventIds)")
    suspend fun restoreSuppressed(eventIds: List<Long>): Int

    @Query("SELECT id FROM balance_events WHERE accountId IS NULL AND isSuppressed = 0")
    suspend fun getUnassignedIds(): List<Long>

    @Query("UPDATE balance_events SET accountId = :accountId WHERE id = :eventId AND accountId IS NULL")
    suspend fun assignEvent(eventId: Long, accountId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putTombstone(tombstone: AccountTombstoneEntity)

    @Query("DELETE FROM account_tombstones WHERE matchKey IN (:matchKeys)")
    suspend fun removeTombstones(matchKeys: List<String>)

    @Query("SELECT matchKey FROM account_tombstones")
    suspend fun getTombstoneKeys(): List<String>

    @Query("UPDATE accounts SET isDeleted = :deleted WHERE id = :accountId")
    suspend fun setAccountDeleted(accountId: Long, deleted: Boolean)

    @Query("SELECT bodyHash FROM balance_events WHERE isSuppressed = 0")
    suspend fun getUnsuppressedHashes(): List<String>

    @Query("DELETE FROM balance_events WHERE bodyHash = :bodyHash AND isSuppressed = 0")
    suspend fun deleteUnsuppressedByHash(bodyHash: String)

    @Query("SELECT COUNT(*) FROM balance_events WHERE bodyHash = :bodyHash")
    suspend fun eventCountForHash(bodyHash: String): Int

    @Query("SELECT * FROM accounts WHERE id = :accountId")
    suspend fun getAccount(accountId: Long): BalanceAccountEntity?
}
