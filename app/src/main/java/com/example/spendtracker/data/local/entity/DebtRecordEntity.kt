package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.spendtracker.domain.model.DebtRecord
import com.example.spendtracker.domain.model.DebtReminderTiming
import com.example.spendtracker.domain.model.DebtStatus
import com.example.spendtracker.domain.model.DebtType

@Entity(
    tableName = "debt_records",
    indices = [
        Index(value = ["type", "status", "dueDate"]),
        Index(value = ["dueDate"])
    ]
)
data class DebtRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val personName: String,
    val phoneNumber: String,
    val originalAmount: Double,
    val outstandingAmount: Double,
    val dateCreated: Long,
    val dueDate: Long?,
    val status: String,
    val notes: String,
    val isReminderEnabled: Boolean,
    val reminderTiming: String,
    val customReminderDate: Long?,
    val photoUri: String?,
    val createdDate: Long,
    val modifiedDate: Long
) {
    fun toDomain() = DebtRecord(
        id = id,
        type = DebtType.valueOf(type),
        personName = personName,
        phoneNumber = phoneNumber,
        originalAmount = originalAmount,
        outstandingAmount = outstandingAmount,
        dateCreated = dateCreated,
        dueDate = dueDate,
        status = DebtStatus.valueOf(status),
        notes = notes,
        isReminderEnabled = isReminderEnabled,
        reminderTiming = DebtReminderTiming.valueOf(reminderTiming),
        customReminderDate = customReminderDate,
        photoUri = photoUri,
        createdDate = createdDate,
        modifiedDate = modifiedDate
    )

    companion object {
        fun fromDomain(record: DebtRecord) = DebtRecordEntity(
            id = record.id,
            type = record.type.name,
            personName = record.personName,
            phoneNumber = record.phoneNumber,
            originalAmount = record.originalAmount,
            outstandingAmount = record.outstandingAmount,
            dateCreated = record.dateCreated,
            dueDate = record.dueDate,
            status = record.status.name,
            notes = record.notes,
            isReminderEnabled = record.isReminderEnabled,
            reminderTiming = record.reminderTiming.name,
            customReminderDate = record.customReminderDate,
            photoUri = record.photoUri,
            createdDate = record.createdDate,
            modifiedDate = record.modifiedDate
        )
    }
}
