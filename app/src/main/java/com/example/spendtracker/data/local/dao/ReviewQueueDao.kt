package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spendtracker.data.local.entity.ReviewQueueEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewQueueDao {

    @Query("SELECT * FROM sms_review_queue ORDER BY dateMillis DESC")
    fun getAllReviewItemsFlow(): Flow<List<ReviewQueueEntity>>

    @Query("SELECT * FROM sms_review_queue ORDER BY dateMillis DESC")
    suspend fun getAllReviewItems(): List<ReviewQueueEntity>

    @Query("SELECT * FROM sms_review_queue WHERE id = :id LIMIT 1")
    suspend fun getReviewItem(id: Long): ReviewQueueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ReviewQueueEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ReviewQueueEntity>): List<Long>

    @Delete
    suspend fun delete(item: ReviewQueueEntity)

    @Query("DELETE FROM sms_review_queue WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sms_review_queue")
    suspend fun clearAll()
}
