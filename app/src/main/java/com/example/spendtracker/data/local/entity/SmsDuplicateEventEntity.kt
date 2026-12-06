package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sms_duplicate_events",
    indices = [
        Index(value = ["smsId"]),
        Index(value = ["detectedAt"])
    ]
)
data class SmsDuplicateEventEntity(
    @PrimaryKey(autoGenerate = true) val eventId: Long = 0,
    val fingerprintHash: String,
    val smsId: String,
    val matchReason: String,
    val detectedAt: Long = System.currentTimeMillis()
)
