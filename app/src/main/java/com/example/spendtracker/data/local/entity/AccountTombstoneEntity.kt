package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "account_tombstones")
data class AccountTombstoneEntity(
    @PrimaryKey val matchKey: String,
    val deletedAt: Long
)
