package com.example.spendtracker.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.spendtracker.domain.model.CategoryAllocationSegment
import com.example.spendtracker.domain.model.CategoryPatternId
import com.example.spendtracker.domain.model.TransactionCategory

@Preview(showBackground = true, name = "Stacked bar dominant 66 percent")
@Composable
private fun DominantStackedBarPreview() {
    MaterialTheme {
        StackedBar(
            segments = listOf(
                segment(TransactionCategory.RENT, "Rent", 66.0, CategoryPatternId.SOLID_BLACK),
                segment(TransactionCategory.FOOD_DINING, "Food", 20.0, CategoryPatternId.SOLID_DARK_GRAY),
                segment(TransactionCategory.GROCERIES, "Groceries", 14.0, CategoryPatternId.DIAGONAL_HATCH)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(8.dp)
        )
    }
}

@Preview(showBackground = true, name = "Stacked bar tiny segment")
@Composable
private fun TinyStackedBarPreview() {
    MaterialTheme {
        StackedBar(
            segments = listOf(
                segment(TransactionCategory.FOOD_DINING, "Food", 90.0, CategoryPatternId.SOLID_BLACK),
                segment(TransactionCategory.GROCERIES, "Groceries", 9.0, CategoryPatternId.SOLID_DARK_GRAY),
                segment(TransactionCategory.RENT, "Rent", 1.0, CategoryPatternId.DIAGONAL_HATCH)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(8.dp)
        )
    }
}

@Preview(showBackground = true, name = "Grouped bars new category")
@Composable
private fun NewGroupedBarPreview() {
    MaterialTheme {
        GroupedBarPair(
            previous = null,
            current = 80.0,
            maximum = 100.0,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(8.dp),
            contentDescription = "New category comparison"
        )
    }
}

@Preview(showBackground = true, name = "Grouped bars changed category")
@Composable
private fun ChangedGroupedBarPreview() {
    MaterialTheme {
        GroupedBarPair(
            previous = 64.0,
            current = 100.0,
            maximum = 100.0,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(8.dp),
            contentDescription = "Changed category comparison"
        )
    }
}

@Preview(showBackground = true, name = "Budget overflow 365 percent")
@Composable
private fun BudgetOverflow365Preview() {
    MaterialTheme {
        ProgressBarWithOverflow(
            value = 365.0,
            limit = 100.0,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(8.dp),
            contentDescription = "Budget used 365 percent"
        )
    }
}

private fun segment(
    category: TransactionCategory,
    label: String,
    amount: Double,
    pattern: CategoryPatternId
) = CategoryAllocationSegment(
    category = category,
    label = label,
    amount = amount,
    count = 1,
    percentage = amount,
    pattern = pattern
)
