package com.example.spendtracker.domain.model

data class CategoryAllocationInput(
    val category: TransactionCategory,
    val amount: Double,
    val count: Int
)

data class CategoryAllocationSegment(
    val category: TransactionCategory?,
    val label: String,
    val amount: Double,
    val count: Int,
    val percentage: Double,
    val pattern: CategoryPatternId
)

object CategoryAllocationEngine {
    fun group(
        entries: List<CategoryAllocationInput>,
        topCount: Int = 4,
        uncategorizedThresholdPercent: Double = 5.0
    ): List<CategoryAllocationSegment> {
        require(topCount >= 0)
        require(uncategorizedThresholdPercent >= 0.0)

        val positiveEntries = entries.filter { it.amount > 0.0 }
        val total = positiveEntries.sumOf { it.amount }
        if (total <= 0.0) return emptyList()

        val uncategorized = positiveEntries
            .filter { it.category == TransactionCategory.UNCATEGORIZED }
            .sumOf { it.amount }
        val showUncategorized = uncategorized / total * 100.0 > uncategorizedThresholdPercent
        val ranked = positiveEntries
            .filter { it.category != TransactionCategory.UNCATEGORIZED }
            .sortedWith(
                compareByDescending<CategoryAllocationInput> { it.amount }
                    .thenBy { it.category.displayName }
            )
        val top = ranked.take(topCount)
        val topCategories = top.mapTo(mutableSetOf()) { it.category }
        val restAmount = positiveEntries
            .filter {
                it.category !in topCategories &&
                    (it.category != TransactionCategory.UNCATEGORIZED || !showUncategorized)
            }
            .sumOf { it.amount }
        val restCount = positiveEntries
            .filter {
                it.category !in topCategories &&
                    (it.category != TransactionCategory.UNCATEGORIZED || !showUncategorized)
            }
            .sumOf { it.count }

        return buildList {
            top.forEach { entry ->
                add(entry.toSegment(total))
            }
            if (restAmount > 0.0) {
                add(
                    CategoryAllocationSegment(
                        category = null,
                        label = "Rest",
                        amount = restAmount,
                        count = restCount,
                        percentage = restAmount / total * 100.0,
                        pattern = CategoryPatternId.REST
                    )
                )
            }
            if (showUncategorized) {
                val count = positiveEntries
                    .filter { it.category == TransactionCategory.UNCATEGORIZED }
                    .sumOf { it.count }
                add(
                    CategoryAllocationSegment(
                        category = TransactionCategory.UNCATEGORIZED,
                        label = TransactionCategory.UNCATEGORIZED.displayName,
                        amount = uncategorized,
                        count = count,
                        percentage = uncategorized / total * 100.0,
                        pattern = CategoryPatternId.DIAGONAL_HATCH
                    )
                )
            }
        }
    }

    fun allocateWidths(
        totalWidth: Double,
        values: List<Double>,
        minimumWidth: Double
    ): List<Double> {
        require(totalWidth >= 0.0)
        require(minimumWidth >= 0.0)
        require(values.all { it >= 0.0 })

        val positiveIndices = values.indices.filter { values[it] > 0.0 }
        if (positiveIndices.isEmpty() || totalWidth == 0.0) {
            return List(values.size) { 0.0 }
        }
        if (totalWidth <= positiveIndices.size * minimumWidth) {
            val equalWidth = totalWidth / positiveIndices.size
            return values.map { if (it > 0.0) equalWidth else 0.0 }
        }

        val widths = MutableList(values.size) { 0.0 }
        val remainingIndices = positiveIndices.toMutableList()
        var remainingWidth = totalWidth
        while (remainingIndices.isNotEmpty()) {
            val remainingValue = remainingIndices.sumOf { values[it] }
            val undersized = remainingIndices.filter {
                remainingWidth * values[it] / remainingValue < minimumWidth
            }
            if (undersized.isEmpty()) {
                remainingIndices.forEach { index ->
                    widths[index] = remainingWidth * values[index] / remainingValue
                }
                break
            }
            undersized.forEach { index ->
                widths[index] = minimumWidth
                remainingWidth -= minimumWidth
                remainingIndices.remove(index)
            }
        }
        return widths
    }

    private fun CategoryAllocationInput.toSegment(total: Double) =
        CategoryAllocationSegment(
            category = category,
            label = category.displayName,
            amount = amount,
            count = count,
            percentage = amount / total * 100.0,
            pattern = CategoryPatternRegistry.patternFor(category)
        )
}
