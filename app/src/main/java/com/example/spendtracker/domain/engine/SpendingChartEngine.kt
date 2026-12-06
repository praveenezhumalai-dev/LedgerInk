package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.AnalyticsChartPoint
import com.example.spendtracker.domain.model.AnalyticsPeriod
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object SpendingChartEngine {
    fun build(
        transactions: List<TransactionItem>,
        period: AnalyticsPeriod,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AnalyticsChartPoint> {
        val expenses = transactions.filter {
            it.type == TransactionType.DEBIT && !it.isCreditCardStatement()
        }
        val now = calendarAt(nowMillis)

        return when (period) {
            AnalyticsPeriod.WEEK -> weeklyPoints(expenses, now)
            AnalyticsPeriod.MONTH -> monthlyPoints(expenses, now)
            AnalyticsPeriod.YEAR -> yearlyPoints(expenses, now)
        }
    }

    private fun weeklyPoints(
        expenses: List<TransactionItem>,
        now: Calendar
    ): List<AnalyticsChartPoint> {
        val weekStart = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val daysFromWeekStart =
                (get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + 7) % 7
            add(Calendar.DAY_OF_MONTH, -daysFromWeekStart)
        }
        val dayTotals = mutableMapOf<Pair<Int, Int>, Double>()

        expenses.forEach { transaction ->
            val transactionDate = calendarAt(transaction.dateMillis)
            val key = transactionDate.get(Calendar.YEAR) to
                transactionDate.get(Calendar.DAY_OF_YEAR)
            dayTotals[key] = dayTotals.getOrDefault(key, 0.0) + transaction.amount
        }

        return (0..6).map { offset ->
            val day = (weekStart.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, offset)
            }
            val key = day.get(Calendar.YEAR) to day.get(Calendar.DAY_OF_YEAR)
            AnalyticsChartPoint(
                label = SimpleDateFormat("EEE", Locale.getDefault()).format(day.time),
                value = dayTotals[key] ?: 0.0,
                isHighlighted = isSameDay(day, now)
            )
        }
    }

    private fun monthlyPoints(
        expenses: List<TransactionItem>,
        now: Calendar
    ): List<AnalyticsChartPoint> {
        val monthStart = (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDayOffset =
            (monthStart.get(Calendar.DAY_OF_WEEK) - monthStart.firstDayOfWeek + 7) % 7
        val daysInMonth = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH)
        val weekCount = (firstDayOffset + daysInMonth + 6) / 7
        val totals = DoubleArray(weekCount)

        expenses.forEach { transaction ->
            val date = calendarAt(transaction.dateMillis)
            if (date.get(Calendar.YEAR) == monthStart.get(Calendar.YEAR) &&
                date.get(Calendar.MONTH) == monthStart.get(Calendar.MONTH)
            ) {
                val weekIndex = (firstDayOffset + date.get(Calendar.DAY_OF_MONTH) - 1) / 7
                totals[weekIndex] += transaction.amount
            }
        }

        val highlightedWeek =
            (firstDayOffset + now.get(Calendar.DAY_OF_MONTH) - 1) / 7
        return totals.mapIndexed { index, total ->
            AnalyticsChartPoint(
                label = "W${index + 1}",
                value = total,
                isHighlighted = index == highlightedWeek
            )
        }
    }

    private fun yearlyPoints(
        expenses: List<TransactionItem>,
        now: Calendar
    ): List<AnalyticsChartPoint> {
        val totals = DoubleArray(12)
        expenses.forEach { transaction ->
            val date = calendarAt(transaction.dateMillis)
            if (date.get(Calendar.YEAR) == now.get(Calendar.YEAR)) {
                totals[date.get(Calendar.MONTH)] += transaction.amount
            }
        }

        val monthFormat = SimpleDateFormat("MMM", Locale.getDefault())
        return totals.mapIndexed { month, total ->
            val date = (now.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.MONTH, month)
            }
            AnalyticsChartPoint(
                label = monthFormat.format(Date(date.timeInMillis)),
                value = total,
                isHighlighted = month == now.get(Calendar.MONTH)
            )
        }
    }

    private fun calendarAt(millis: Long): Calendar =
        Calendar.getInstance().apply { timeInMillis = millis }

    private fun isSameDay(first: Calendar, second: Calendar): Boolean =
        first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
            first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)
}
