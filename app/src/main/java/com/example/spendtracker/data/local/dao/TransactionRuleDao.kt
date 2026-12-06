package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spendtracker.data.local.entity.TransactionRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionRuleDao {
    @Query("SELECT * FROM transaction_rules ORDER BY createdAtMillis DESC, id DESC")
    fun getAllFlow(): Flow<List<TransactionRuleEntity>>

    @Query("SELECT * FROM transaction_rules ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getAll(): List<TransactionRuleEntity>

    @Query("SELECT * FROM transaction_rules WHERE enabled = 1 AND applyToFuture = 1 ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getEnabledForFuture(): List<TransactionRuleEntity>

    @Query("SELECT * FROM transaction_rules WHERE enabled = 1 AND applyToExisting = 1 ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getEnabledForExisting(): List<TransactionRuleEntity>

    @Query("SELECT * FROM transaction_rules WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(rule: TransactionRuleEntity): Long

    @Query("DELETE FROM transaction_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transaction_rules")
    suspend fun clearAll()
}
