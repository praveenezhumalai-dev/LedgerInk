package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "rule_application_batches",
    indices = [Index(value = ["expiresAtMillis"])]
)
data class RuleApplicationBatchEntity(
    @PrimaryKey val batchId: String,
    val ruleId: Long,
    val expiresAtMillis: Long,
    val previousMatchCount: Int,
    val previousAppliedCount: Int,
    val previousSkippedCount: Int,
    val previousSkipReason: String
)
