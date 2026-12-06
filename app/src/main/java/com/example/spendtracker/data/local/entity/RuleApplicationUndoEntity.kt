package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "rule_application_undo",
    indices = [
        Index(value = ["batchId", "id"]),
        Index(value = ["transactionId"])
    ]
)
data class RuleApplicationUndoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: String,
    val transactionId: Long,
    val previousCategory: String,
    val previousRuleId: Long?,
    val previousRuleName: String,
    val previousIsRuleApplied: Boolean,
    val previousRuleAppliedAtMillis: Long?,
    val previousIsManualCategory: Boolean,
    val appliedRuleId: Long,
    val appliedAtMillis: Long
)
