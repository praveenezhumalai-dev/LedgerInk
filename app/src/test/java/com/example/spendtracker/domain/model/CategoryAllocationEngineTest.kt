package com.example.spendtracker.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryAllocationEngineTest {
    @Test
    fun combinesCategoriesBelowTopFourIntoRestAndKeepsLargeUncategorizedSeparate() {
        val segments = CategoryAllocationEngine.group(
            listOf(
                entry(TransactionCategory.FOOD_DINING, 400.0),
                entry(TransactionCategory.RENT, 300.0),
                entry(TransactionCategory.GROCERIES, 200.0),
                entry(TransactionCategory.FUEL, 100.0),
                entry(TransactionCategory.MEDICAL, 50.0),
                entry(TransactionCategory.UNCATEGORIZED, 100.0)
            )
        )

        assertEquals(
            listOf("Food & Dining", "Rent", "Groceries", "Fuel", "Rest", "Uncategorized"),
            segments.map { it.label }
        )
        assertEquals(50.0, segments.first { it.label == "Rest" }.amount, 0.0)
        assertEquals(100.0, segments.last().amount, 0.0)
        assertEquals(1, segments.last().count)
    }

    @Test
    fun smallUncategorizedShareIsIncludedInRestAndNeverRanksInTopFour() {
        val segments = CategoryAllocationEngine.group(
            listOf(
                entry(TransactionCategory.FOOD_DINING, 80.0),
                entry(TransactionCategory.RENT, 10.0),
                entry(TransactionCategory.UNCATEGORIZED, 4.0),
                entry(TransactionCategory.MEDICAL, 3.0),
                entry(TransactionCategory.GROCERIES, 2.0),
                entry(TransactionCategory.FUEL, 1.0)
            )
        )

        assertEquals(4, segments.count { it.category != null })
        assertTrue(segments.none { it.category == TransactionCategory.UNCATEGORIZED })
        assertEquals(5.0, segments.single { it.label == "Rest" }.amount, 0.0)
    }

    @Test
    fun widthAllocationKeepsTinyPositiveSegmentsAtSixWhenSpaceAllows() {
        val widths = CategoryAllocationEngine.allocateWidths(
            totalWidth = 100.0,
            values = listOf(99.0, 1.0),
            minimumWidth = 6.0
        )

        assertEquals(6.0, widths[1], 0.0)
        assertEquals(100.0, widths.sum(), 0.0001)
    }

    @Test
    fun patternMappingIsStableWhenCategorySpendingRankChanges() {
        val firstRank = CategoryAllocationEngine.group(
            listOf(
                entry(TransactionCategory.FOOD_DINING, 100.0),
                entry(TransactionCategory.RENT, 50.0)
            )
        ).associate { it.category to it.pattern }
        val changedRank = CategoryAllocationEngine.group(
            listOf(
                entry(TransactionCategory.RENT, 100.0),
                entry(TransactionCategory.FOOD_DINING, 50.0)
            )
        ).associate { it.category to it.pattern }

        assertEquals(
            firstRank[TransactionCategory.FOOD_DINING],
            changedRank[TransactionCategory.FOOD_DINING]
        )
        assertEquals(
            firstRank[TransactionCategory.RENT],
            changedRank[TransactionCategory.RENT]
        )
    }

    private fun entry(category: TransactionCategory, amount: Double) =
        CategoryAllocationInput(category = category, amount = amount, count = 1)
}
