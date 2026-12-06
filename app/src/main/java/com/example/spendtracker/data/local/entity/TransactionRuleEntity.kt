package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionRule
import com.example.spendtracker.domain.model.RuleCondition
import com.example.spendtracker.domain.model.RuleMatchLogic
import com.example.spendtracker.domain.model.TransactionRuleType
import java.util.Base64

@Entity(
    tableName = "transaction_rules",
    indices = [
        Index(value = ["enabled", "applyToExisting"]),
        Index(value = ["enabled", "applyToFuture"])
    ]
)
data class TransactionRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val matchValue: String,
    val category: String,
    val enabled: Boolean,
    val applyToExisting: Boolean,
    val applyToFuture: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val matchCount: Int,
    val appliedCount: Int,
    val skippedCount: Int,
    val lastSkipReason: String,
    val lastRunAtMillis: Long?,
    @androidx.room.ColumnInfo(defaultValue = "''") val conditionsSerialized: String = "",
    @androidx.room.ColumnInfo(defaultValue = "'ALL'") val matchLogic: String = "ALL",
    @androidx.room.ColumnInfo(defaultValue = "''") val customLogic: String = ""
) {
    fun toDomain() = TransactionRule(
        id = id,
        name = name,
        type = TransactionRuleType.entries.firstOrNull { it.name == type }
            ?: throw IllegalStateException("Unknown transaction rule type: $type"),
        matchValue = matchValue,
        category = TransactionCategory.fromString(category),
        enabled = enabled,
        applyToExisting = applyToExisting,
        applyToFuture = applyToFuture,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        matchCount = matchCount,
        appliedCount = appliedCount,
        skippedCount = skippedCount,
        lastSkipReason = lastSkipReason,
        lastRunAtMillis = lastRunAtMillis,
        conditions = decodeConditions(conditionsSerialized),
        matchLogic = RuleMatchLogic.entries.firstOrNull { it.name == matchLogic }
            ?: throw IllegalStateException("Unknown rule match logic: $matchLogic"),
        customLogic = customLogic
    )

    companion object {
        fun fromDomain(rule: TransactionRule) = TransactionRuleEntity(
            id = rule.id,
            name = rule.name,
            type = rule.type.name,
            matchValue = rule.matchValue,
            category = rule.category.name,
            enabled = rule.enabled,
            applyToExisting = rule.applyToExisting,
            applyToFuture = rule.applyToFuture,
            createdAtMillis = rule.createdAtMillis,
            updatedAtMillis = rule.updatedAtMillis,
            matchCount = rule.matchCount,
            appliedCount = rule.appliedCount,
            skippedCount = rule.skippedCount,
            lastSkipReason = rule.lastSkipReason,
            lastRunAtMillis = rule.lastRunAtMillis,
            conditionsSerialized = encodeConditions(rule.conditions),
            matchLogic = rule.matchLogic.name,
            customLogic = rule.customLogic
        )

        private fun encodeConditions(conditions: List<RuleCondition>): String =
            conditions.joinToString(";") { condition ->
                listOf(
                    condition.type.name,
                    encode(condition.value),
                    encode(condition.secondValue)
                ).joinToString("|")
            }

        private fun decodeConditions(value: String): List<RuleCondition> {
            if (value.isBlank()) return emptyList()
            return value.split(";").map { encoded ->
                val parts = encoded.split("|")
                if (parts.size != 3) {
                    throw IllegalStateException("Malformed persisted rule condition.")
                }
                val type = TransactionRuleType.entries.firstOrNull { it.name == parts[0] }
                    ?: throw IllegalStateException("Unknown transaction rule condition: ${parts[0]}")
                RuleCondition(
                    type = type,
                    value = decode(parts[1]),
                    secondValue = decode(parts[2])
                )
            }
        }

        private fun encode(value: String): String =
            Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.toByteArray(Charsets.UTF_8))

        private fun decode(value: String): String =
            String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
    }
}
