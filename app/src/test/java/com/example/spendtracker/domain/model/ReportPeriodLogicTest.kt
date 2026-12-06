package com.example.spendtracker.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class ReportPeriodLogicTest {
    @Test
    fun monthWindowsUseCalendarBoundariesAndAdjacentPreviousPeriod() {
        val anchor = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 15, 14, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val windows = ReportPeriodLogic.windows(ReportsPeriod.MONTH, anchor)
        val currentStart = Calendar.getInstance().apply { timeInMillis = windows.current.startInclusiveMillis }
        val previousStart = Calendar.getInstance().apply { timeInMillis = windows.previous.startInclusiveMillis }

        assertEquals(Calendar.DECEMBER, currentStart.get(Calendar.MONTH))
        assertEquals(1, currentStart.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.NOVEMBER, previousStart.get(Calendar.MONTH))
        assertEquals(1, previousStart.get(Calendar.DAY_OF_MONTH))
        assertEquals(windows.current.startInclusiveMillis, windows.previous.endExclusiveMillis)
        assertEquals("December 2026", windows.currentLabel)
    }

    @Test
    fun weekWindowsStartOnMondayAndHaveSevenDays() {
        val anchor = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 1, 12, 0, 0)
        }.timeInMillis

        val windows = ReportPeriodLogic.windows(ReportsPeriod.WEEK, anchor)
        val currentStart = Calendar.getInstance().apply { timeInMillis = windows.current.startInclusiveMillis }
        val days = (windows.current.endExclusiveMillis - windows.current.startInclusiveMillis) /
            (24L * 60L * 60L * 1000L)

        assertEquals(Calendar.MONDAY, currentStart.get(Calendar.DAY_OF_WEEK))
        assertEquals(7L, days)
        assertEquals(windows.current.startInclusiveMillis, windows.previous.endExclusiveMillis)
    }
}
