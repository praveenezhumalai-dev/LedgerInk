package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spendtracker.data.local.entity.RuleApplicationBatchEntity
import com.example.spendtracker.data.local.entity.RuleApplicationUndoEntity

@Dao
interface RuleApplicationUndoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBatch(batch: RuleApplicationBatchEntity)

    @Insert
    suspend fun saveSnapshots(snapshots: List<RuleApplicationUndoEntity>)

    @Query("SELECT * FROM rule_application_batches WHERE batchId = :batchId LIMIT 1")
    suspend fun getBatch(batchId: String): RuleApplicationBatchEntity?

    @Query("""
        SELECT * FROM rule_application_undo
        WHERE batchId = :batchId AND id > :afterId
        ORDER BY id ASC
        LIMIT :limit
    """)
    suspend fun getSnapshotsAfterId(
        batchId: String,
        afterId: Long,
        limit: Int
    ): List<RuleApplicationUndoEntity>

    @Query("DELETE FROM rule_application_undo WHERE batchId = :batchId")
    suspend fun deleteSnapshots(batchId: String)

    @Query("DELETE FROM rule_application_batches WHERE batchId = :batchId")
    suspend fun deleteBatch(batchId: String)

    @Query("DELETE FROM rule_application_batches WHERE expiresAtMillis < :now")
    suspend fun deleteExpiredBatches(now: Long)

    @Query("DELETE FROM rule_application_undo WHERE batchId NOT IN (SELECT batchId FROM rule_application_batches)")
    suspend fun deleteOrphanSnapshots()

    @Query("DELETE FROM rule_application_undo")
    suspend fun clearSnapshots()

    @Query("DELETE FROM rule_application_batches")
    suspend fun clearBatches()
}
