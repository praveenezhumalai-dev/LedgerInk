package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spendtracker.data.local.entity.SmsSyncTrackerEntity

@Dao
interface SmsSyncTrackerDao {
    @Query("SELECT * FROM sms_sync_tracker WHERE trackerId = 1")
    suspend fun get(): SmsSyncTrackerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entity: SmsSyncTrackerEntity)
}
