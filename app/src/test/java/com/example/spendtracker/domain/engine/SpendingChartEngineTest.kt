package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.AnalyticsPeriod
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SpendingChartEngineTest {
    @Test
    fun weekShowsSevenDaysAndExcludesOtherWeeksAndCredits() {
        val now = calendar(2025, Calendar.JANUARY, 15, 12).timeInMillis
        val weekStart = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + 7) % 7))
        }
        val selectedDay = (weekStart.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 2)
        }.timeInMillis
        val beforeWeek = (weekStart.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -1)
        }.timeInMillis

        val chart = SpendingChartEngine.build(
            listOf(
                transaction(20.0, TransactionType.DEBIT, selectedDay),
                transaction(15.0, TransactionType.CREDIT, selectedDay),
                transaction(99.0, TransactionType.DEBIT, beforeWeek)
            ),
            AnalyticsPeriod.WEEK,
            now
        )

        assertEquals(7, chart.size)
        assertEquals(20.0, chart.sumOf { it.value }, 0.0)
        assertEquals(1, chart.count { it.isHighlighted })
    }

    @Test
    fun monthGroupsExpensesIntoCalendarWeeksAndIncludesOnlyCurrentMonth() {
        val now = calendar(2024, Calendar.FEBRUARY, 15, 12).timeInMillis
        val chart = SpendingChartEngine.build(
            listOf(
                transaction(40.0, TransactionType.DEBIT, calendar(2024, Calendar.FEBRUARY, 1, 10).timeInMillis),
                transaction(30.0, TransactionType.DEBIT, calendar(2024, Calendar.FEBRUARY, 29, 10).timeInMillis),
                transaction(100.0, TransactionType.DEBIT, calendar(2024, Calendar.JANUARY, 31, 10).timeInMillis),
                transaction(25.0, TransactionType.CREDIT, calendar(2024, Calendar.FEBRUARY, 3, 10).timeInMillis)
            ),
            AnalyticsPeriod.MONTH,
            now
        )

        assertTrue(chart.size in 4..6)
        assertEquals(70.0, chart.sumOf { it.value }, 0.0)
        assertEquals(1, chart.count { it.isHighlighted })
    }

    @Test
    fun yearShowsTwelveMonthsAndExcludesOtherYears() {
        val now = calendar(2024, Calendar.DECEMBER, 31, 12).timeInMillis
        val chart = SpendingChartEngine.build(
            listOf(
                transaction(40.0, TransactionType.DEBIT, calendar(2024, Calendar.JANUARY, 1, 10).timeInMillis),
                transaction(30.0, TransactionType.DEBIT, calendar(2024, Calendar.DECEMBER, 31, 10).timeInMillis),
                transaction(100.0, TransactionType.DEBIT, calendar(2023, Calendar.DECEMBER, 31, 10).timeInMillis)
            ),
            AnalyticsPeriod.YEAR,
            now
        )

        assertEquals(12, chart.size)
        assertEquals(70.0, chart.sumOf { it.value }, 0.0)
        assertEquals(1, chart.count { it.isHighlighted })
    }

    @Test
    fun excludesCreditCardStatementAmountsFromSpendingCharts() {
        val now = calendar(2025, Calendar.JANUARY, 15, 12).timeInMillis
        val chart = SpendingChartEngine.build(
            listOf(
                transaction(200.0, TransactionType.DEBIT, now),
                transaction(40_891.51, TransactionType.DEBIT, now).copy(
                    originalSms = "ICICI Credit Card XX0001 Statement. Total Rs 40,891.51 is due."
                )
            ),
            AnalyticsPeriod.WEEK,
            now
        )

        assertEquals(200.0, chart.sumOf { it.value }, 0.001)
    }

    private fun transaction(
        amount: Double,
        type: TransactionType,
        dateMillis: Long
    ) = TransactionItem(
        amount = amount,
        type = type,
        category = TransactionCategory.OTHERS,
        merchant = "Test",
        description = "",
        dateMillis = dateMillis
    )

    private fun calendar(year: Int, month: Int, day: Int, hour: Int): Calendar =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
}
