package com.example.spendtracker.presentation.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spendtracker.domain.model.LedgerSummary
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.R
import com.example.spendtracker.presentation.components.EInkButton
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.EInkLedgerRow
import com.example.spendtracker.presentation.components.EInkProgressBar
import com.example.spendtracker.presentation.components.EInkSectionHeader
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: LedgerViewModel,
    onNavigateToAdd: () -> Unit,
    onNavigateToJournal: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onScanSmsClick: () -> Unit
) {
    val summary by viewModel.summary.collectAsState()
    val transactions by viewModel.allTransactions.collectAsState()
    val reviewQueue by viewModel.reviewQueue.collectAsState()

    val scrollState = rememberScrollState()
    val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // App Header: E-Ink Journal Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_ledgerink_foreground),
                    contentDescription = "LedgerInk logo",
                    modifier = Modifier.size(44.dp)
                )
                Column {
                    Text(
                        text = "LEDGERINK",
                        style = MaterialTheme.typography.displayMedium,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "E-INK ACCOUNTING JOURNAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 2.sp
                    )
                }
            }
            EInkButton(
                text = "SYNC SMS",
                onClick = onScanSmsClick,
                isPrimary = false
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Review Queue Alert Banner (if any SMS transactions need review)
        if (reviewQueue.isNotEmpty()) {
            EInkCard(
                borderColor = MaterialTheme.colorScheme.outline
            ) {
                Column {
                    Text(
                        text = "REVIEW QUEUE (${reviewQueue.size} PENDING)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Recent incoming SMS requires verification before entering official ledger.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val item = reviewQueue.first()
                        EInkButton(
                            text = "APPROVE ₹${item.amount.toInt()}",
                            onClick = { viewModel.approveReviewItem(item) },
                            modifier = Modifier.weight(1f)
                        )
                        EInkButton(
                            text = "DISMISS",
                            onClick = { viewModel.dismissReviewItem(item.id) },
                            isPrimary = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // ==========================================
        // 1. MONTH SUMMARY LEDGER TABLE
        // ==========================================
        EInkSectionHeader(title = "Month Summary")
        EInkCard {
            Column {
                SummaryRow(label = "Income", value = summary.monthlyIncome, isCredit = true)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                SummaryRow(label = "Expenses", value = summary.monthlyExpense, isCredit = false)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 1.5.dp)
                SummaryRow(
                    label = "Net Balance",
                    value = summary.netBalance,
                    isCredit = summary.netBalance >= 0.0,
                    isBold = true
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ==========================================
        // 2. BUDGET REMAINING
        // ==========================================
        EInkSectionHeader(
            title = "Budget Allocation",
            action = {
                Text(
                    text = "ANALYTICS →",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onNavigateToAnalytics)
                )
            }
        )
        EInkCard {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Remaining: ₹${summary.budgetRemaining.toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Budget: ₹${summary.monthlyBudget.toInt()}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                EInkProgressBar(progress = summary.budgetSpentPercentage / 100f, height = 8.dp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${summary.budgetSpentPercentage.toInt()}% of monthly budget spent",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ==========================================
        // 3. TODAY'S TRANSACTIONS SNAPSHOT
        // ==========================================
        EInkSectionHeader(title = "Today's Ledger")
        EInkCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TODAY INCOME",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "+₹${summary.todayIncome.toInt()}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TODAY EXPENSE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "−₹${summary.todayExpense.toInt()}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ==========================================
        // 4. RECENT TRANSACTIONS
        // ==========================================
        EInkSectionHeader(
            title = "Recent Transactions",
            action = {
                Text(
                    text = "VIEW ALL →",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clickable(onClick = onNavigateToJournal)
                )
            }
        )

        val recentEntries = transactions.take(6)
        if (recentEntries.isEmpty()) {
            EInkCard {
                Text(
                    text = "No transactions recorded yet in ledger. Tap '+ Post' below or sync SMS.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp)
                )
            }
        } else {
            EInkCard {
                Column {
                    recentEntries.forEachIndexed { index, item ->
                        EInkLedgerRow(
                            title = item.merchant,
                            subtitle = "${dateFormat.format(Date(item.dateMillis))} · ${item.category.displayName}",
                            amountText = "${item.type.sign}₹${item.amount.toInt()}",
                            badgeText = item.source.name
                        )
                        if (index < recentEntries.size - 1) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: Double,
    isCredit: Boolean,
    isBold: Boolean = false
) {
    val sign = if (isCredit) "+" else "−"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (isBold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium
        )
        Text(
            text = "$sign₹${String.format(Locale.getDefault(), "%,.0f", value)}",
            style = if (isBold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
        )
    }
}
