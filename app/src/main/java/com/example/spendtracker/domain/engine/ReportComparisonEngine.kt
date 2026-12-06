package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.ReportCategoryTotals
import com.example.spendtracker.domain.model.ReportPeriodTotals
import com.example.spendtracker.domain.model.TransactionCategory

enum class CategorySpendStatus {
    VERY_HIGH,
    HIGH,
    NEW,
    STEADY,
    LOWER,
    CHANGED,
    NO_COMPARISON
}

data class CategorySpendComparison(
    val status: CategorySpendStatus,
    val changeAmount: Double,
    val changePercent: Double?,
    val aboveUsual: Boolean
)

data class FinancialHealth(
    val savingsRatePercent: Double,
    val netCashflow: Double,
    val budgetUsedPercent: Double,
    val savingsRateDelta: Double,
    val netCashflowDelta: Double,
    val budgetUsedDelta: Double
)

object ReportComparisonEngine {
    fun deltaArrow(delta: Double): String = when {
        delta > 0.0 -> "▲"
        delta < 0.0 -> "▼"
        else -> "→"
    }

    fun deltaSign(delta: Double): String = when {
        delta > 0.0 -> "+"
        delta < 0.0 -> "−"
        else -> ""
    }

    fun selectInsight(
        categories: List<ReportCategoryTotals>,
        hasPreviousPeriodData: Boolean,
        fixedCategories: Set<TransactionCategory>,
        hasThreePeriodsOfData: Boolean,
        previousLabel: String
    ): String? {
        if (!hasPreviousPeriodData) return null
        val comparisons = categories.map { totals ->
            totals to compareCategory(
                totals,
                hasPreviousPeriodData = true,
                fixedCategories = fixedCategories,
                hasThreePeriodsOfData = hasThreePeriodsOfData
            )
        }
        val flagged = comparisons.filter {
            it.second.status == CategorySpendStatus.VERY_HIGH ||
                it.second.status == CategorySpendStatus.HIGH
        }.maxWithOrNull(
            compareBy<Pair<ReportCategoryTotals, CategorySpendComparison>> {
                if (it.second.status == CategorySpendStatus.VERY_HIGH) 2 else 1
            }.thenBy { it.second.changePercent ?: 0.0 }
        )
        val selected = flagged ?: comparisons
            .filter { it.second.status != CategorySpendStatus.NO_COMPARISON }
            .filter { it.second.changeAmount != 0.0 }
            .maxByOrNull { kotlin.math.abs(it.second.changeAmount) }
            ?: return null
        val (totals, comparison) = selected
        val name = totals.category.displayName
        return when (comparison.status) {
            CategorySpendStatus.VERY_HIGH,
            CategorySpendStatus.HIGH ->
                "$name is up ${comparison.changePercent?.toInt() ?: 0}% from $previousLabel."
            CategorySpendStatus.LOWER ->
                "$name is down ${kotlin.math.abs(comparison.changePercent ?: 0.0).toInt()}% from $previousLabel."
            CategorySpendStatus.CHANGED -> "$name changed from $previousLabel."
            CategorySpendStatus.NEW -> "$name is new this period."
            CategorySpendStatus.STEADY -> {
                val percent = comparison.changePercent ?: 0.0
                val direction = if (percent > 0.0) "up" else "down"
                "$name is $direction ${kotlin.math.abs(percent).toInt()}% from $previousLabel."
            }
            CategorySpendStatus.NO_COMPARISON -> null
        }
    }

    fun topFive(categories: List<ReportCategoryTotals>): List<ReportCategoryTotals> =
        categories.asSequence()
            .filter {
                it.category != TransactionCategory.OTHERS &&
                    it.category.name != "UNCATEGORIZED" &&
                    it.category != TransactionCategory.UPI_VERIFICATION &&
                    it.currentAmount > 0.0
            }
            .sortedWith(
                compareByDescending<ReportCategoryTotals> { it.currentAmount }
                    .thenBy { it.category.displayName }
            )
            .take(5)
            .toList()

    fun compareCategory(
        totals: ReportCategoryTotals,
        hasPreviousPeriodData: Boolean,
        fixedCategories: Set<TransactionCategory>,
        hasThreePeriodsOfData: Boolean
    ): CategorySpendComparison {
        val change = totals.currentAmount - totals.previousAmount
        if (!hasPreviousPeriodData) {
            return CategorySpendComparison(CategorySpendStatus.NO_COMPARISON, change, null, false)
        }
        if (totals.previousAmount <= 0.0) {
            return CategorySpendComparison(
                status = CategorySpendStatus.NEW,
                changeAmount = totals.currentAmount,
                changePercent = null,
                aboveUsual = isAboveUsual(totals, hasThreePeriodsOfData)
            )
        }

        val changePercent = change / totals.previousAmount * 100.0
        val status = when {
            totals.category in fixedCategories && change != 0.0 -> CategorySpendStatus.CHANGED
            changePercent >= ReportsThresholds.VERY_HIGH_PERCENT &&
                change >= ReportsThresholds.VERY_HIGH_MINIMUM_INCREASE -> CategorySpendStatus.VERY_HIGH
            changePercent >= ReportsThresholds.HIGH_PERCENT &&
                change >= ReportsThresholds.HIGH_MINIMUM_INCREASE -> CategorySpendStatus.HIGH
            changePercent <= ReportsThresholds.LOWER_PERCENT -> CategorySpendStatus.LOWER
            else -> CategorySpendStatus.STEADY
        }
        return CategorySpendComparison(
            status = status,
            changeAmount = change,
            changePercent = changePercent,
            aboveUsual = isAboveUsual(totals, hasThreePeriodsOfData)
        )
    }

    fun financialHealth(totals: ReportPeriodTotals, currentBudget: Double, previousBudget: Double): FinancialHealth {
        val currentNet = totals.currentIncome - totals.currentExpense
        val previousNet = totals.previousIncome - totals.previousExpense
        val currentSavings = savingsRate(totals.currentIncome, totals.currentExpense)
        val previousSavings = savingsRate(totals.previousIncome, totals.previousExpense)
        val currentBudgetUsed = budgetUsed(totals.currentExpense, currentBudget)
        val previousBudgetUsed = budgetUsed(totals.previousExpense, previousBudget)
        return FinancialHealth(
            savingsRatePercent = currentSavings,
            netCashflow = currentNet,
            budgetUsedPercent = currentBudgetUsed,
            savingsRateDelta = currentSavings - previousSavings,
            netCashflowDelta = currentNet - previousNet,
            budgetUsedDelta = currentBudgetUsed - previousBudgetUsed
        )
    }

    private fun isAboveUsual(
        totals: ReportCategoryTotals,
        hasThreePeriodsOfData: Boolean
    ): Boolean {
        if (!hasThreePeriodsOfData) return false
        val previousAverage =
            (totals.previousAmount + totals.twoPeriodsAgoAmount + totals.threePeriodsAgoAmount) / 3.0
        return previousAverage > 0.0 &&
            totals.currentAmount > previousAverage * (1.0 + ReportsThresholds.ABOVE_USUAL_PERCENT / 100.0)
    }

    private fun savingsRate(income: Double, expense: Double): Double =
        if (income > 0.0) (income - expense) / income * 100.0 else 0.0

    private fun budgetUsed(expense: Double, budget: Double): Double =
        if (budget > 0.0) expense / budget * 100.0 else 0.0
}
