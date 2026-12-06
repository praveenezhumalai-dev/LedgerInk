package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.spendtracker.domain.model.BalanceEvent
import com.example.spendtracker.domain.model.BalanceSource

@Entity(
    tableName = "balance_events",
    foreignKeys = [
        ForeignKey(
            entity = BalanceAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["accountId", "smsTimestamp"]),
        Index(value = ["bodyHash"], unique = true)
    ]
)
data class BalanceEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: Long?,
    val balancePaise: Long,
    val smsTimestamp: Long,
    val effectiveAt: Long = smsTimestamp,
    val source: String = "SMS",
    val smsId: String,
    val senderId: String,
    val bodyHash: String,
    val rawSnippet: String?,
    @ColumnInfo(defaultValue = "0") val isSuppressed: Boolean = false,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "0") val needsCheck: Boolean = false
) {
    fun toDomain() = BalanceEvent(
        id = id,
        accountId = accountId,
        balancePaise = balancePaise,
        smsTimestamp = smsTimestamp,
        effectiveAt = effectiveAt,
        source = BalanceSource.valueOf(source),
        smsId = smsId,
        senderId = senderId,
        bodyHash = bodyHash,
        rawSnippet = rawSnippet,
        isSuppressed = isSuppressed,
        createdAt = createdAt,
        needsCheck = needsCheck
    )
}
