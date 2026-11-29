package com.example.spendtracker.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.EInkCategoryHatchedList
import com.example.spendtracker.presentation.components.EInkSectionHeader
import com.example.spendtracker.presentation.components.EInkWeeklyBarChart
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import java.util.Locale

@Composable
fun AnalyticsScreen(
    viewModel: LedgerViewModel
) {
    val weeklyData by viewModel.weeklyChartData.collectAsState()
    val categoryShares by viewModel.categoryShares.collectAsState()
    val summary by viewModel.summary.collectAsState()

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(
            text = "ANALYTICS & METRICS",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "MONOCHROME FINANCIAL AUDIT",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        // High-level Metrics Card
        EInkSectionHeader(title = "Accounting Health")
        EInkCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "SAVINGS RATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val savingsRate = if (summary.monthlyIncome > 0) {
                        ((summary.netBalance.coerceAtLeast(0.0) / summary.monthlyIncome) * 100).toInt()
                    } else 0
                    Text(
                        text = "$savingsRate%",
                        style = MaterialTheme.typography.displayMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column {
                    Text(
                        text = "NET MARGIN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "₹${summary.netBalance.toInt()}",
                        style = MaterialTheme.typography.displayMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 1. Weekly Spending Trend (Monochrome Bar Chart)
        EInkSectionHeader(title = "Weekly Spending Curve (7 Days)")
        EInkCard {
            EInkWeeklyBarChart(
                data = weeklyData,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 2. Category Share Breakdown
        EInkSectionHeader(title = "Category Allocation")
        if (categoryShares.isEmpty()) {
            EInkCard {
                Text(
                    text = "No expenses recorded yet to formulate category allocations.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            EInkCard {
                EInkCategoryHatchedList(shares = categoryShares)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
