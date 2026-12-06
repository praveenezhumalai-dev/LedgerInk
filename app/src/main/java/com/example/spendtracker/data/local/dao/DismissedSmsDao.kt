package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spendtracker.data.local.entity.DismissedSmsEntity

@Dao
interface DismissedSmsDao {
    @Query("SELECT fingerprint FROM dismissed_sms WHERE fingerprint IN (:fingerprints)")
    suspend fun getFingerprints(fingerprints: List<String>): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<DismissedSmsEntity>)
}
