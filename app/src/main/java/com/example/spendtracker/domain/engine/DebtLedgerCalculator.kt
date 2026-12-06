package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.DebtRecord
import com.example.spendtracker.domain.model.DebtSortOrder
import com.example.spendtracker.domain.model.DebtStatus
import com.example.spendtracker.domain.model.DebtSummary
import com.example.spendtracker.domain.model.DebtType
import java.util.Calendar

object DebtLedgerCalculator {
    fun filterRecords(
        records: List<DebtRecord>,
        type: DebtType,
        query: String,
        status: DebtStatus?,
        sortOrder: DebtSortOrder
    ): List<DebtRecord> {
        val normalizedQuery = query.trim()
        val filtered = records.filter { record ->
            record.type == type &&
                (status == null || record.status == status) &&
                (normalizedQuery.isEmpty() ||
                    record.personName.contains(normalizedQuery, ignoreCase = true) ||
                    record.phoneNumber.contains(normalizedQuery, ignoreCase = true) ||
                    record.originalAmount.toString().contains(normalizedQuery) ||
                    record.outstandingAmount.toString().contains(normalizedQuery) ||
                    record.notes.contains(normalizedQuery, ignoreCase = true))
        }
        val comparator = when (sortOrder) {
            DebtSortOrder.LATEST -> compareByDescending<DebtRecord> { it.modifiedDate }
            DebtSortOrder.OLDEST -> compareBy<DebtRecord> { it.dateCreated }
            DebtSortOrder.HIGHEST_AMOUNT -> compareByDescending<DebtRecord> { it.originalAmount }
            DebtSortOrder.DUE_DATE -> compareBy<DebtRecord> { it.dueDate ?: Long.MAX_VALUE }
            DebtSortOrder.OUTSTANDING_BALANCE ->
                compareByDescending<DebtRecord> { it.outstandingAmount }
        }
        return filtered.sortedWith(comparator)
    }

    fun remainingAfterPayment(outstanding: Double, payment: Double): Double {
        require(outstanding >= 0.0) { "Outstanding amount cannot be negative." }
        require(payment > 0.0) { "Payment must be greater than zero." }
        require(payment <= outstanding + 0.00001) {
            "Payment cannot exceed the outstanding amount."
        }
        return (outstanding - payment).coerceAtLeast(0.0)
    }

    fun statusFor(
        outstanding: Double,
        hasPayments: Boolean,
        dueDate: Long?,
        nowMillis: Long
    ): DebtStatus = when {
        outstanding <= 0.00001 -> DebtStatus.SETTLED
        dueDate != null && startOfDay(dueDate) < startOfDay(nowMillis) -> DebtStatus.OVERDUE
        hasPayments -> DebtStatus.PARTIALLY_SETTLED
        else -> DebtStatus.PENDING
    }

    fun summarize(
        records: List<DebtRecord>,
        recoveredAmount: Double,
        nowMillis: Long
    ): DebtSummary {
        val lentRecords = records.filter { it.type == DebtType.LENT }
        val borrowedRecords = records.filter { it.type == DebtType.BORROWED }
        val todayStart = startOfDay(nowMillis)
        val endOfWeek = Calendar.getInstance().apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_YEAR, 7)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return DebtSummary(
            totalLent = lentRecords.sumOf { it.originalAmount },
            totalBorrowed = borrowedRecords.sumOf { it.originalAmount },
            recoveredAmount = recoveredAmount,
            lentOutstanding = lentRecords.sumOf { it.outstandingAmount },
            borrowedOutstanding = borrowedRecords.sumOf { it.outstandingAmount },
            overdueAmount = records
                .filter { it.status == DebtStatus.OVERDUE }
                .sumOf { it.outstandingAmount },
            dueThisWeek = records
                .filter { it.dueDate != null && it.dueDate in todayStart..endOfWeek }
                .sumOf { it.outstandingAmount }
        )
    }

    private fun startOfDay(timeMillis: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
