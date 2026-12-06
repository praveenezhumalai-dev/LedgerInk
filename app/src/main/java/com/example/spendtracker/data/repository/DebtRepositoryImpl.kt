package com.example.spendtracker.data.repository

import androidx.room.withTransaction
import com.example.spendtracker.data.local.LedgerDatabase
import com.example.spendtracker.data.local.dao.DebtPaymentDao
import com.example.spendtracker.data.local.dao.DebtRecordDao
import com.example.spendtracker.data.local.entity.DebtPaymentEntity
import com.example.spendtracker.data.local.entity.DebtRecordEntity
import com.example.spendtracker.domain.engine.DebtLedgerCalculator
import com.example.spendtracker.domain.model.DebtPayment
import com.example.spendtracker.domain.model.DebtRecord
import com.example.spendtracker.domain.model.DebtSummary
import com.example.spendtracker.domain.repository.DebtRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Calendar

class DebtRepositoryImpl(
    private val debtRecordDao: DebtRecordDao,
    private val debtPaymentDao: DebtPaymentDao,
    private val database: LedgerDatabase
) : DebtRepository {
    override suspend fun getDebtRecord(id: Long): DebtRecord? =
        debtRecordDao.getById(id)?.toDomain()

    override fun getDebtRecordsFlow(): Flow<List<DebtRecord>> =
        debtRecordDao.getAllFlow().map { records -> records.map(DebtRecordEntity::toDomain) }

    override fun getDebtPaymentsFlow(debtRecordId: Long): Flow<List<DebtPayment>> =
        debtPaymentDao.getForRecordFlow(debtRecordId).map { payments ->
            payments.map(DebtPaymentEntity::toDomain)
        }

    override fun getDebtSummaryFlow(): Flow<DebtSummary> =
        combine(getDebtRecordsFlow(), debtPaymentDao.getRecoveredAmountFlow()) { records, recovered ->
            DebtLedgerCalculator.summarize(records, recovered, System.currentTimeMillis())
        }

    override suspend fun addDebtRecord(record: DebtRecord): Long {
        require(record.personName.isNotBlank()) { "Person name is required." }
        require(record.originalAmount.isFinite() && record.originalAmount > 0) {
            "Amount must be a finite value greater than zero."
        }
        require(record.outstandingAmount == record.originalAmount) {
            "A new debt record must start with its full amount outstanding."
        }
        val now = System.currentTimeMillis()
        val normalized = record.copy(
            personName = record.personName.trim(),
            phoneNumber = record.phoneNumber.trim(),
            status = DebtLedgerCalculator.statusFor(
                outstanding = record.originalAmount,
                hasPayments = false,
                dueDate = record.dueDate,
                nowMillis = now
            ),
            createdDate = now,
            modifiedDate = now
        )
        return debtRecordDao.insert(DebtRecordEntity.fromDomain(normalized))
    }

    override suspend fun updateDebtRecord(record: DebtRecord): DebtRecord {
        require(record.personName.isNotBlank()) { "Person name is required." }
        require(record.originalAmount.isFinite() && record.originalAmount > 0) {
            "Amount must be a finite value greater than zero."
        }
        return database.withTransaction {
            val current = debtRecordDao.getById(record.id)?.toDomain()
                ?: throw IllegalArgumentException("Debt record not found.")
            val paidAmount = (current.originalAmount - current.outstandingAmount).coerceAtLeast(0.0)
            require(record.originalAmount + 0.00001 >= paidAmount) {
                "Original amount cannot be less than payments already recorded."
            }
            val newOutstanding = (record.originalAmount - paidAmount).coerceAtLeast(0.0)
            val now = System.currentTimeMillis()
            val updated = record.copy(
                personName = record.personName.trim(),
                phoneNumber = record.phoneNumber.trim(),
                outstandingAmount = newOutstanding,
                status = DebtLedgerCalculator.statusFor(
                    outstanding = newOutstanding,
                    hasPayments = paidAmount > 0,
                    dueDate = record.dueDate,
                    nowMillis = now
                ),
                modifiedDate = now
            )
            debtRecordDao.update(DebtRecordEntity.fromDomain(updated))
            updated
        }
    }

    override suspend fun recordDebtPayment(payment: DebtPayment): Long {
        require(payment.amount.isFinite() && payment.amount > 0) {
            "Payment must be a finite value greater than zero."
        }
        return database.withTransaction {
            val current = debtRecordDao.getById(payment.debtRecordId)?.toDomain()
                ?: throw IllegalArgumentException("Debt record not found.")
            require(payment.amount <= current.outstandingAmount + 0.00001) {
                "Payment cannot exceed the outstanding amount."
            }
            val newOutstanding = DebtLedgerCalculator.remainingAfterPayment(
                current.outstandingAmount,
                payment.amount
            )
            val now = System.currentTimeMillis()
            val updated = current.copy(
                outstandingAmount = newOutstanding,
                status = DebtLedgerCalculator.statusFor(
                    outstanding = newOutstanding,
                    hasPayments = current.originalAmount > newOutstanding,
                    dueDate = current.dueDate,
                    nowMillis = now
                ),
                modifiedDate = now
            )
            val paymentId = debtPaymentDao.insert(
                DebtPaymentEntity.fromDomain(payment.copy(amount = minOf(payment.amount, current.outstandingAmount)))
            )
            debtRecordDao.update(DebtRecordEntity.fromDomain(updated))
            paymentId
        }
    }

    override suspend fun deleteDebtRecord(id: Long) {
        val record = debtRecordDao.getById(id) ?: return
        debtRecordDao.delete(record)
    }

    override suspend fun markOverdueDebtRecords(nowMillis: Long): Int =
        debtRecordDao.markOverdue(startOfDay(nowMillis), nowMillis)

    private fun startOfDay(timeMillis: Long): Long =
        java.util.Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
