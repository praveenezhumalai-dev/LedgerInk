package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sms_sync_tracker")
data class SmsSyncTrackerEntity(
    @PrimaryKey val trackerId: Int = SINGLETON_ID,
    val lastSyncTimestamp: Long?,
    val lastProcessedSmsId: String,
    val syncSource: String,
    val createdAt: Long
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
