package com.example.spendtracker.domain.model

import java.util.Calendar

data class TransactionDateFilter(
    val year: Int? = null,
    val month: Int? = null,
    val startMillis: Long? = null,
    val endMillis: Long? = null
) {
    fun matches(dateMillis: Long): Boolean {
        if (startMillis != null && dateMillis < startMillis) return false
        if (endMillis != null && dateMillis > endMillis) return false

        if (year == null && month == null) return true

        val date = Calendar.getInstance().apply { timeInMillis = dateMillis }
        if (year != null && date.get(Calendar.YEAR) != year) return false
        if (month != null && date.get(Calendar.MONTH) + 1 != month) return false
        return true
    }

    fun queryStartMillis(): Long? = combineRange(startMillis, selectedRange()?.first, true)

    fun queryEndMillis(): Long? = combineRange(endMillis, selectedRange()?.second, false)

    private fun selectedRange(): Pair<Long, Long>? {
        val selectedMonth = month ?: return null
        if (year == null || selectedMonth !in 1..12) return null
        val start = Calendar.getInstance().apply {
            set(year, selectedMonth - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = start.clone() as Calendar
        end.set(Calendar.DAY_OF_MONTH, end.getActualMaximum(Calendar.DAY_OF_MONTH))
        end.set(Calendar.HOUR_OF_DAY, 23)
        end.set(Calendar.MINUTE, 59)
        end.set(Calendar.SECOND, 59)
        end.set(Calendar.MILLISECOND, 999)
        return start.timeInMillis to end.timeInMillis
    }

    private fun combineRange(
        explicitBound: Long?,
        selectedBound: Long?,
        isStart: Boolean
    ): Long? = when {
        explicitBound == null -> selectedBound
        selectedBound == null -> explicitBound
        isStart -> maxOf(explicitBound, selectedBound)
        else -> minOf(explicitBound, selectedBound)
    }

    companion object {
        fun currentMonth(nowMillis: Long = System.currentTimeMillis()): TransactionDateFilter {
            val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
            return TransactionDateFilter(
                year = now.get(Calendar.YEAR),
                month = now.get(Calendar.MONTH) + 1
            )
        }
    }
}
