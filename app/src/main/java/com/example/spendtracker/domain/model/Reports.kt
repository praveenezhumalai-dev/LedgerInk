package com.example.spendtracker.domain.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportsPeriod(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

data class ReportTimeRange(
    val startInclusiveMillis: Long,
    val endExclusiveMillis: Long
)

data class ReportPeriodWindows(
    val current: ReportTimeRange,
    val previous: ReportTimeRange,
    val twoPeriodsAgo: ReportTimeRange,
    val threePeriodsAgo: ReportTimeRange,
    val currentLabel: String,
    val previousLabel: String
) {
    val historyStartMillis: Long
        get() = threePeriodsAgo.startInclusiveMillis
}

object ReportPeriodLogic {
    fun windows(period: ReportsPeriod, anchorMillis: Long): ReportPeriodWindows {
        val currentStart = Calendar.getInstance().apply {
            timeInMillis = anchorMillis
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            when (period) {
                ReportsPeriod.WEEK -> {
                    val daysSinceMonday = (get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
                    add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
                }
                ReportsPeriod.MONTH -> set(Calendar.DAY_OF_MONTH, 1)
                ReportsPeriod.YEAR -> {
                    set(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.MONTH, Calendar.JANUARY)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
            }
        }
        val field = when (period) {
            ReportsPeriod.WEEK -> Calendar.WEEK_OF_YEAR
            ReportsPeriod.MONTH -> Calendar.MONTH
            ReportsPeriod.YEAR -> Calendar.YEAR
        }
        fun rangeAt(offset: Int): ReportTimeRange {
            val start = (currentStart.clone() as Calendar).apply { add(field, offset) }
            val end = (start.clone() as Calendar).apply { add(field, 1) }
            return ReportTimeRange(start.timeInMillis, end.timeInMillis)
        }
        val current = rangeAt(0)
        val previous = rangeAt(-1)
        val twoPeriodsAgo = rangeAt(-2)
        val threePeriodsAgo = rangeAt(-3)
        return ReportPeriodWindows(
            current = current,
            previous = previous,
            twoPeriodsAgo = twoPeriodsAgo,
            threePeriodsAgo = threePeriodsAgo,
            currentLabel = label(period, current),
            previousLabel = label(period, previous)
        )
    }

    private fun label(period: ReportsPeriod, range: ReportTimeRange): String {
        val locale = Locale.getDefault()
        return when (period) {
            ReportsPeriod.WEEK -> {
                val start = SimpleDateFormat("d", locale).format(Date(range.startInclusiveMillis))
                val end = SimpleDateFormat("d MMM yyyy", locale)
                    .format(Date(range.endExclusiveMillis - 1L))
                "$start–$end"
            }
            ReportsPeriod.MONTH ->
                SimpleDateFormat("MMMM yyyy", locale).format(Date(range.startInclusiveMillis))
            ReportsPeriod.YEAR ->
                SimpleDateFormat("yyyy", locale).format(Date(range.startInclusiveMillis))
        }
    }
}

data class ReportCategoryTotals(
    val category: TransactionCategory,
    val currentAmount: Double,
    val currentCount: Int,
    val previousAmount: Double,
    val previousCount: Int,
    val twoPeriodsAgoAmount: Double,
    val threePeriodsAgoAmount: Double
)

data class ReportPeriodTotals(
    val currentIncome: Double = 0.0,
    val currentExpense: Double = 0.0,
    val currentCount: Int = 0,
    val previousIncome: Double = 0.0,
    val previousExpense: Double = 0.0,
    val previousCount: Int = 0,
    val twoPeriodsAgoCount: Int = 0,
    val threePeriodsAgoCount: Int = 0,
    val uncategorizedCount: Int = 0
)

data class ReportReceiver(
    val name: String,
    val transactionCount: Int,
    val totalAmount: Double
)

data class ReportCategoryDetails(
    val topMerchants: List<ReportReceiver>,
    val largestExpense: TransactionItem?
)

data class ReportMerchantDetails(
    val totalSpend: Double,
    val transactionCount: Int,
    val averageOrderValue: Double,
    val lastTransactionMillis: Long,
    val previousPeriodSpend: Double
)

data class ReportsData(
    val categories: List<ReportCategoryTotals>,
    val totals: ReportPeriodTotals,
    val topReceivers: List<ReportReceiver>,
    val largestTransactions: List<TransactionItem>
)
