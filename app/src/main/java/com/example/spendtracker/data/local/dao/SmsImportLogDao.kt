package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import com.example.spendtracker.data.local.entity.SmsImportLogEntity

@Dao
interface SmsImportLogDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: SmsImportLogEntity): Long
}
