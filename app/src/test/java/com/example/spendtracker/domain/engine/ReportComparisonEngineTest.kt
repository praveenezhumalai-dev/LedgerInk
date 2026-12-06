package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.ReportCategoryTotals
import com.example.spendtracker.domain.model.ReportPeriodTotals
import com.example.spendtracker.domain.model.TransactionCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportComparisonEngineTest {
    @Test
    fun topFiveRanksCurrentSpendingAndExcludesUncategorizedOthersAndVerification() {
        val categories = listOf(
            totals(TransactionCategory.FOOD_DINING, 500.0),
            totals(TransactionCategory.GROCERIES, 400.0),
            totals(TransactionCategory.FUEL, 300.0),
            totals(TransactionCategory.RENT, 200.0),
            totals(TransactionCategory.MEDICAL, 100.0),
            totals(TransactionCategory.SHOPPING, 50.0),
            totals(TransactionCategory.UNCATEGORIZED, 900.0),
            totals(TransactionCategory.OTHERS, 800.0),
            totals(TransactionCategory.UPI_VERIFICATION, 700.0)
        )

        assertEquals(
            listOf(
                TransactionCategory.FOOD_DINING,
                TransactionCategory.GROCERIES,
                TransactionCategory.FUEL,
                TransactionCategory.RENT,
                TransactionCategory.MEDICAL
            ),
            ReportComparisonEngine.topFive(categories).map { it.category }
        )
    }

    @Test
    fun categoryThresholdsCoverVeryHighHighLowerAndSteady() {
        assertEquals(
            CategorySpendStatus.VERY_HIGH,
            compare(current = 3100.0, previous = 2000.0).status
        )
        assertEquals(
            CategorySpendStatus.HIGH,
            compare(current = 1600.0, previous = 1000.0).status
        )
        assertEquals(
            CategorySpendStatus.LOWER,
            compare(current = 700.0, previous = 1000.0).status
        )
        assertEquals(
            CategorySpendStatus.STEADY,
            compare(current = 1200.0, previous = 1000.0).status
        )
    }

    @Test
    fun fixedCategoryChangeUsesChangedAndZeroPriorSpendUsesNew() {
        val fixedResult = ReportComparisonEngine.compareCategory(
            totals = totals(TransactionCategory.RENT, current = 1600.0, previous = 1000.0),
            hasPreviousPeriodData = true,
            fixedCategories = setOf(TransactionCategory.RENT),
            hasThreePeriodsOfData = false
        )
        val newResult = compare(current = 750.0, previous = 0.0)

        assertEquals(CategorySpendStatus.CHANGED, fixedResult.status)
        assertEquals(CategorySpendStatus.NEW, newResult.status)
        assertNull(newResult.changePercent)
    }

    @Test
    fun noPreviousPeriodSuppressesComparisonAndAboveUsualRequiresThreePeriods() {
        val comparison = ReportComparisonEngine.compareCategory(
            totals = totals(
                TransactionCategory.FOOD_DINING,
                current = 2000.0,
                previous = 1000.0,
                twoAgo = 1000.0,
                threeAgo = 1000.0
            ),
            hasPreviousPeriodData = false,
            fixedCategories = emptySet(),
            hasThreePeriodsOfData = false
        )

        assertEquals(CategorySpendStatus.NO_COMPARISON, comparison.status)
        assertNull(comparison.changePercent)
        assertFalse(comparison.aboveUsual)
    }

    @Test
    fun aboveUsualAppearsWhenCurrentIsMoreThanTwentyFivePercentAboveThreePeriodAverage() {
        val comparison = ReportComparisonEngine.compareCategory(
            totals = totals(
                TransactionCategory.FOOD_DINING,
                current = 1300.0,
                previous = 1000.0,
                twoAgo = 1000.0,
                threeAgo = 1000.0
            ),
            hasPreviousPeriodData = true,
            fixedCategories = emptySet(),
            hasThreePeriodsOfData = true
        )

        assertTrue(comparison.aboveUsual)
    }

    @Test
    fun financialHealthIncludesCurrentMetricsAndPeriodDeltas() {
        val health = ReportComparisonEngine.financialHealth(
            totals = ReportPeriodTotals(
                currentIncome = 10_000.0,
                currentExpense = 6_000.0,
                previousIncome = 8_000.0,
                previousExpense = 5_000.0
            ),
            currentBudget = 7_500.0,
            previousBudget = 10_000.0
        )

        assertEquals(40.0, health.savingsRatePercent, 0.001)
        assertEquals(4_000.0, health.netCashflow, 0.001)
        assertEquals(80.0, health.budgetUsedPercent, 0.001)
        assertEquals(2.5, health.savingsRateDelta, 0.001)
        assertEquals(1_000.0, health.netCashflowDelta, 0.001)
        assertEquals(30.0, health.budgetUsedDelta, 0.001)
    }

    @Test
    fun deltaArrowAndSignFollowTheDeltaDirection() {
        assertEquals("▲", ReportComparisonEngine.deltaArrow(4.0))
        assertEquals("+", ReportComparisonEngine.deltaSign(4.0))
        assertEquals("▼", ReportComparisonEngine.deltaArrow(-241.0))
        assertEquals("−", ReportComparisonEngine.deltaSign(-241.0))
        assertEquals("→", ReportComparisonEngine.deltaArrow(0.0))
        assertEquals("", ReportComparisonEngine.deltaSign(0.0))
    }

    @Test
    fun oneLineInsightPrefersHighestFlaggedCategory() {
        val insight = ReportComparisonEngine.selectInsight(
            categories = listOf(
                totals(TransactionCategory.FOOD_DINING, current = 1600.0, previous = 1000.0),
                totals(TransactionCategory.GROCERIES, current = 3500.0, previous = 2000.0),
                totals(TransactionCategory.RENT, current = 100.0, previous = 1000.0)
            ),
            hasPreviousPeriodData = true,
            fixedCategories = emptySet(),
            hasThreePeriodsOfData = false,
            previousLabel = "May"
        )

        assertEquals("Groceries is up 75% from May.", insight)
    }

    private fun compare(current: Double, previous: Double) =
        ReportComparisonEngine.compareCategory(
            totals(
                TransactionCategory.FOOD_DINING,
                current = current,
                previous = previous
            ),
            hasPreviousPeriodData = true,
            fixedCategories = emptySet(),
            hasThreePeriodsOfData = false
        )

    private fun totals(
        category: TransactionCategory,
        current: Double,
        previous: Double = 0.0,
        twoAgo: Double = 0.0,
        threeAgo: Double = 0.0
    ) = ReportCategoryTotals(
        category = category,
        currentAmount = current,
        currentCount = 1,
        previousAmount = previous,
        previousCount = if (previous > 0) 1 else 0,
        twoPeriodsAgoAmount = twoAgo,
        threePeriodsAgoAmount = threeAgo
    )
}
