package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dismissed_sms")
data class DismissedSmsEntity(
    @PrimaryKey val fingerprint: String,
    val dismissedAtMillis: Long
)
