package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.spendtracker.data.local.entity.DebtRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtRecordDao {
    @Query("SELECT * FROM debt_records ORDER BY dateCreated DESC, id DESC")
    fun getAllFlow(): Flow<List<DebtRecordEntity>>

    @Query("SELECT * FROM debt_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DebtRecordEntity?

    @Insert
    suspend fun insert(record: DebtRecordEntity): Long

    @Update
    suspend fun update(record: DebtRecordEntity)

    @Delete
    suspend fun delete(record: DebtRecordEntity)

    @Query(
        """UPDATE debt_records SET status = 'OVERDUE', modifiedDate = :modifiedDate
           WHERE outstandingAmount > 0 AND dueDate IS NOT NULL AND dueDate < :todayStart
             AND status != 'SETTLED' AND status != 'OVERDUE'"""
    )
    suspend fun markOverdue(todayStart: Long, modifiedDate: Long): Int
}
