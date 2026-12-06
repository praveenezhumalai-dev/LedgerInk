package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sms_import_logs")
data class SmsImportLogEntity(
    @PrimaryKey(autoGenerate = true) val logId: Long = 0,
    val importedCount: Int,
    val duplicateCount: Int,
    val failedCount: Int,
    val startTime: Long,
    val endTime: Long
)
