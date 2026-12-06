package com.example.spendtracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.spendtracker.domain.model.DebtPayment

@Entity(
    tableName = "debt_payments",
    foreignKeys = [
        ForeignKey(
            entity = DebtRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtRecordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["debtRecordId"])]
)
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtRecordId: Long,
    val amount: Double,
    val paymentDate: Long,
    val notes: String
) {
    fun toDomain() = DebtPayment(id, debtRecordId, amount, paymentDate, notes)

    companion object {
        fun fromDomain(payment: DebtPayment) = DebtPaymentEntity(
            id = payment.id,
            debtRecordId = payment.debtRecordId,
            amount = payment.amount,
            paymentDate = payment.paymentDate,
            notes = payment.notes
        )
    }
}
