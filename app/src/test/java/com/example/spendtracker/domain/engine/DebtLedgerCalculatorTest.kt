package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.DebtRecord
import com.example.spendtracker.domain.model.DebtSortOrder
import com.example.spendtracker.domain.model.DebtStatus
import com.example.spendtracker.domain.model.DebtType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Calendar

class DebtLedgerCalculatorTest {
    @Test
    fun partialPaymentReducesOutstandingAndKeepsRecordPartial() {
        val remaining = DebtLedgerCalculator.remainingAfterPayment(10_000.0, 3_000.0)

        assertEquals(7_000.0, remaining, 0.0)
        assertEquals(
            DebtStatus.PARTIALLY_SETTLED,
            DebtLedgerCalculator.statusFor(remaining, hasPayments = true, dueDate = null, nowMillis = 0L)
        )
    }

    @Test
    fun fullPaymentMarksRecordSettled() {
        val remaining = DebtLedgerCalculator.remainingAfterPayment(2_000.0, 2_000.0)

        assertEquals(0.0, remaining, 0.0)
        assertEquals(
            DebtStatus.SETTLED,
            DebtLedgerCalculator.statusFor(remaining, hasPayments = true, dueDate = null, nowMillis = 0L)
        )
    }

    @Test
    fun paymentCannotExceedOutstandingBalance() {
        assertThrows(IllegalArgumentException::class.java) {
            DebtLedgerCalculator.remainingAfterPayment(500.0, 501.0)
        }
    }

    @Test
    fun overdueStatusStartsAfterDueCalendarDay() {
        val now = Calendar.getInstance()
        val dueDate = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 12)
        }.timeInMillis

        assertEquals(
            DebtStatus.OVERDUE,
            DebtLedgerCalculator.statusFor(
                100.0,
                hasPayments = false,
                dueDate = dueDate,
                nowMillis = now.timeInMillis
            )
        )
        assertEquals(
            DebtStatus.PENDING,
            DebtLedgerCalculator.statusFor(
                100.0,
                hasPayments = false,
                dueDate = now.timeInMillis,
                nowMillis = now.timeInMillis
            )
        )
    }

    @Test
    fun summarySeparatesLentBorrowedRecoveredAndOverdue() {
        val today = startOfToday()
        val records = listOf(
            DebtRecord(
                type = DebtType.LENT,
                personName = "A",
                originalAmount = 10_000.0,
                outstandingAmount = 7_000.0,
                dateCreated = today,
                dueDate = today + 2L * 24 * 60 * 60 * 1000,
                status = DebtStatus.PARTIALLY_SETTLED
            ),
            DebtRecord(
                type = DebtType.BORROWED,
                personName = "B",
                originalAmount = 4_000.0,
                outstandingAmount = 4_000.0,
                dateCreated = today,
                dueDate = today - 2L * 24 * 60 * 60 * 1000,
                status = DebtStatus.OVERDUE
            )
        )

        val summary = DebtLedgerCalculator.summarize(
            records,
            recoveredAmount = 3_000.0,
            nowMillis = today
        )

        assertEquals(10_000.0, summary.totalLent, 0.0)
        assertEquals(4_000.0, summary.totalBorrowed, 0.0)
        assertEquals(3_000.0, summary.recoveredAmount, 0.0)
        assertEquals(7_000.0, summary.lentOutstanding, 0.0)
        assertEquals(4_000.0, summary.borrowedOutstanding, 0.0)
        assertEquals(4_000.0, summary.overdueAmount, 0.0)
        assertEquals(7_000.0, summary.dueThisWeek, 0.0)
        assertEquals(3_000.0, summary.netPosition, 0.0)
        assertEquals(30.0, summary.collectionRate, 0.0)
    }

    @Test
    fun searchFiltersAndSortsDebtRecords() {
        val ravi = DebtRecord(
            id = 1,
            type = DebtType.LENT,
            personName = "Ravi Kumar",
            phoneNumber = "555-0101",
            originalAmount = 10_000.0,
            outstandingAmount = 7_000.0,
            dateCreated = 100L,
            status = DebtStatus.PARTIALLY_SETTLED,
            notes = "Travel loan",
            modifiedDate = 300L
        )
        val asha = DebtRecord(
            id = 2,
            type = DebtType.LENT,
            personName = "Asha",
            phoneNumber = "555-0102",
            originalAmount = 20_000.0,
            dateCreated = 200L,
            status = DebtStatus.PENDING,
            modifiedDate = 200L
        )
        val borrowed = DebtRecord(
            id = 3,
            type = DebtType.BORROWED,
            personName = "Ravi Kumar",
            originalAmount = 50_000.0,
            dateCreated = 300L,
            status = DebtStatus.PENDING,
            modifiedDate = 400L
        )
        val records = listOf(ravi, asha, borrowed)

        assertEquals(
            listOf(ravi),
            DebtLedgerCalculator.filterRecords(
                records,
                DebtType.LENT,
                "rAvI",
                null,
                DebtSortOrder.LATEST
            )
        )
        assertEquals(
            listOf(asha),
            DebtLedgerCalculator.filterRecords(
                records,
                DebtType.LENT,
                "555-0102",
                null,
                DebtSortOrder.LATEST
            )
        )
        assertEquals(
            listOf(ravi),
            DebtLedgerCalculator.filterRecords(
                records,
                DebtType.LENT,
                "10000",
                null,
                DebtSortOrder.LATEST
            )
        )
        assertEquals(
            listOf(ravi),
            DebtLedgerCalculator.filterRecords(
                records,
                DebtType.LENT,
                "travel loan",
                DebtStatus.PARTIALLY_SETTLED,
                DebtSortOrder.LATEST
            )
        )
        assertEquals(
            listOf(asha, ravi),
            DebtLedgerCalculator.filterRecords(
                records,
                DebtType.LENT,
                "",
                null,
                DebtSortOrder.HIGHEST_AMOUNT
            )
        )
    }

    private fun startOfToday(): Long =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
