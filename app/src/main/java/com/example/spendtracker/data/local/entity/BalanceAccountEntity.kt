package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import com.example.spendtracker.domain.model.BalanceAccount
import com.example.spendtracker.domain.model.BalanceAccountType

@Entity(tableName = "accounts")
data class BalanceAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bankName: String,
    val accountType: String,
    val accountNumberFull: String?,
    val maskedLast4: String?,
    val displayName: String,
    @ColumnInfo(defaultValue = "0") val isIgnored: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isDeleted: Boolean = false,
    val createdAt: Long
) {
    fun toDomain() = BalanceAccount(
        id = id,
        bankName = bankName,
        accountType = BalanceAccountType.valueOf(accountType),
        accountNumberFull = accountNumberFull,
        maskedLast4 = maskedLast4,
        displayName = displayName,
        isIgnored = isIgnored,
        isDeleted = isDeleted,
        createdAt = createdAt,
        currentEvent = null,
        isStale = false,
        needsCheck = false
    )
}
