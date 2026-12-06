package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionDateFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TransactionDateFilterTest {
    @Test
    fun filtersByYearMonthAndInclusiveDateRange() {
        val start = day(2025, Calendar.MARCH, 10)
        val end = day(2025, Calendar.MARCH, 20, endOfDay = true)
        val filter = TransactionDateFilter(
            year = 2025,
            month = Calendar.MARCH + 1,
            startMillis = start,
            endMillis = end
        )

        assertTrue(filter.matches(day(2025, Calendar.MARCH, 10)))
        assertTrue(filter.matches(day(2025, Calendar.MARCH, 20, endOfDay = true)))
        assertFalse(filter.matches(day(2025, Calendar.MARCH, 9)))
        assertFalse(filter.matches(day(2024, Calendar.MARCH, 15)))
        assertFalse(filter.matches(day(2025, Calendar.APRIL, 15)))
    }

    @Test
    fun currentMonthFilterUsesTheProvidedDateAndCalculatesIndexedBounds() {
        val now = day(2026, Calendar.DECEMBER, 15)
        val filter = TransactionDateFilter.currentMonth(now)

        assertTrue(filter.matches(day(2026, Calendar.DECEMBER, 1)))
        assertTrue(filter.matches(day(2026, Calendar.DECEMBER, 31, endOfDay = true)))
        assertFalse(filter.matches(day(2026, Calendar.NOVEMBER, 30)))
        assertEquals(day(2026, Calendar.DECEMBER, 1), filter.queryStartMillis())
        assertEquals(day(2026, Calendar.DECEMBER, 31, endOfDay = true), filter.queryEndMillis())
    }

    private fun day(year: Int, month: Int, day: Int, endOfDay: Boolean = false): Long =
        Calendar.getInstance().apply {
            set(year, month, day, if (endOfDay) 23 else 0, if (endOfDay) 59 else 0, if (endOfDay) 59 else 0)
            set(Calendar.MILLISECOND, if (endOfDay) 999 else 0)
        }.timeInMillis
}
