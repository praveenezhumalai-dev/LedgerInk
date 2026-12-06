package com.example.spendtracker.domain.model

enum class CategoryPatternId {
    SOLID_BLACK,
    SOLID_DARK_GRAY,
    DIAGONAL_HATCH,
    SOLID_GRAY,
    DOTS,
    REST
}

object CategoryPatternRegistry {
    private val categoryPatterns = TransactionCategory.entries
        .filterNot {
            it == TransactionCategory.UNCATEGORIZED ||
                it == TransactionCategory.OTHERS ||
                it == TransactionCategory.UPI_VERIFICATION
        }
        .sortedBy { it.ordinal }
        .mapIndexed { index, category ->
            category to CategoryPatternId.entries[index % 5]
        }
        .toMap()

    fun patternFor(category: TransactionCategory): CategoryPatternId =
        categoryPatterns[category] ?: CategoryPatternId.SOLID_GRAY
}
