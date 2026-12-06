package com.example.spendtracker.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Size
import com.example.spendtracker.core.theme.LocalLedgerMonoFontFamily
import com.example.spendtracker.domain.model.CategorySpend
import com.example.spendtracker.domain.model.BalanceAccountType
import com.example.spendtracker.core.format.MoneyFormatter
import com.example.spendtracker.core.theme.LocalIsGenZTheme
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.presentation.components.CategoryPill
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.EInkScreenHeader
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: LedgerViewModel,
    onNavigateToJournal: () -> Unit,
    onNavigateToTransactionDetails: (Long) -> Unit,
    onNavigateToBanks: () -> Unit,
    onScanSmsClick: () -> Unit,
    onRecentSmsRefresh: () -> Unit,
    onNavigateToCategory: (TransactionCategory) -> Unit,
    onNavigateToApprovals: () -> Unit
) {
    val summary by viewModel.summary.collectAsState()
    val transactions by viewModel.allTransactions.collectAsState()
    val balanceTotals by viewModel.balanceTotals.collectAsState()
    val balanceAccounts by viewModel.bankBalances.collectAsState()
    val categories by viewModel.topSpendingCategories.collectAsState()
    val reviewQueue by viewModel.reviewQueue.collectAsState()
    val isSmsScanInProgress by viewModel.isSmsScanInProgress.collectAsState()
    val isFullSmsSync by viewModel.isFullSmsSync.collectAsState()
    val smsSyncStage by viewModel.smsSyncStage.collectAsState()
    val lastSyncedAt by viewModel.lastSyncedAt.collectAsState()
    var balancesVisible by remember { mutableStateOf(false) }
    var showFullSyncWarning by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("dd MMM · h:mm a", Locale.getDefault()) }
    val moneyFormat = remember {
        MoneyFormatter.create()
    }
    val scrollState = rememberScrollState()
    val recentEntries = transactions
        .filterNot { item ->
            item.category == com.example.spendtracker.domain.model.TransactionCategory.UPI_VERIFICATION ||
                item.category.name == "TEST_TRANSACTIONS" ||
                "${item.originalSms} ${item.description}".contains("verification", ignoreCase = true) ||
                "${item.originalSms} ${item.description}".contains("test transaction", ignoreCase = true)
        }
        .take(3)
    var pullDistance by remember { mutableStateOf(0f) }
    val pullThreshold = with(LocalDensity.current) { 72.dp.toPx() }
    val latestRefresh by rememberUpdatedState(onRecentSmsRefresh)
    val latestRefreshing by rememberUpdatedState(isSmsScanInProgress)
    val pullRefreshConnection = remember(scrollState, pullThreshold) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y > 0f && scrollState.value == 0) {
                    pullDistance = (pullDistance + available.y).coerceAtMost(pullThreshold)
                } else if (available.y < 0f) {
                    pullDistance = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullDistance >= pullThreshold && !latestRefreshing) {
                    pullDistance = 0f
                    latestRefresh()
                } else {
                    pullDistance = 0f
                }
                return Velocity.Zero
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(pullRefreshConnection)
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when {
            isSmsScanInProgress && isFullSmsSync -> {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurface,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )
                Text(
                    smsSyncStage?.label ?: "Syncing full SMS history...",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            isSmsScanInProgress -> {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurface,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )
                Text(
                    "Refreshing recent transactions...",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            pullDistance > 0f -> {
                Text(
                    text = if (pullDistance >= pullThreshold) {
                        "Release to refresh recent transactions"
                    } else {
                        "Pull to refresh recent transactions"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        EInkScreenHeader(title = "Home", subtitle = "Your financial journal")

        EInkSectionTitle(
            title = "Monthly budget",
            action = {
                if (summary.budgetSpentPercentage > 100f) {
                    Text(
                        text = "Over budget",
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.errorContainer,
                                RoundedCornerShape(4.dp)
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.error,
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        )
        EInkCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    BudgetRing(
                        percentage = summary.budgetSpentPercentage,
                        modifier = Modifier.size(96.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    BudgetAmountRow("Budget", moneyFormat.format(summary.monthlyBudget))
                    androidx.compose.material3.HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    BudgetAmountRow("Spent", moneyFormat.format(summary.monthlyExpense))
                    androidx.compose.material3.HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    BudgetAmountRow("Remaining", moneyFormat.format(summary.budgetRemaining))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DailyCashflowCard(
                label = "Today's credit",
                amount = moneyFormat.format(summary.todayIncome),
                isCredit = true,
                modifier = Modifier.weight(1f)
            )
            DailyCashflowCard(
                label = "Today's debit",
                amount = moneyFormat.format(summary.todayExpense),
                isCredit = false,
                modifier = Modifier.weight(1f)
            )
        }
        val bankAccounts = remember(balanceAccounts) {
            balanceAccounts.filter {
                it.accountType == BalanceAccountType.BANK && !it.isDeleted
            }
        }
        EInkSectionTitle(
            title = "Account details",
            action = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${balanceTotals.accountCount} linked",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = { balancesVisible = !balancesVisible },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (balancesVisible) Icons.Default.VisibilityOff
                            else Icons.Default.Visibility,
                            contentDescription = if (balancesVisible) "Hide account balances"
                            else "Show account balances",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item(key = "combined-bank-accounts") {
                DashboardBalanceCard(
                    title = "Combined accounts",
                    subtitle = "${balanceTotals.accountCount} bank accounts",
                    balance = if (balancesVisible) {
                        MoneyFormatter.format(balanceTotals.totalPaise / 100.0)
                    } else "••••••••",
                    updatedAt = balanceTotals.oldestUpdatedAt,
                    emphasized = true,
                    onClick = onNavigateToBanks
                )
            }
            items(bankAccounts, key = { "bank-${it.id}" }) { account ->
                DashboardBalanceCard(
                    title = account.displayName,
                    subtitle = "${account.bankName} · •••• ${
                        account.maskedLast4
                            ?: account.accountNumberFull?.filter(Char::isDigit)?.takeLast(4).orEmpty()
                    }",
                    balance = if (!balancesVisible) "••••••••"
                    else account.currentBalancePaise?.let {
                        MoneyFormatter.format(it / 100.0)
                    } ?: "No reading",
                    updatedAt = account.updatedAt,
                    stale = account.isStale,
                    onClick = onNavigateToBanks
                )
            }
        }
        if (balanceTotals.staleAccountCount > 0) {
            Text(
                "Combined total excludes ${balanceTotals.staleAccountCount} stale accounts",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        EInkSectionTitle(
            title = "Recent transactions",
            action = {
                TextButton(onClick = onNavigateToJournal) { Text("Show all") }
            }
        )
        if (recentEntries.isEmpty()) {
            EInkCard {
                Text(
                    "Your ledger is ready. Add a transaction or refresh recent messages to get started.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recentEntries.forEach { item ->
                    EInkCard(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        RecentTransactionRow(
                            item = item,
                            moneyFormat = moneyFormat,
                            onClick = { onNavigateToTransactionDetails(item.id) }
                        )
                    }
                }
            }
        }

        EInkSectionTitle("Top spending categories")
        if (categories.isEmpty()) {
            Text(
                "No spending recorded for this period.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            categories.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { categorySpend ->
                        CategorySpendBubble(
                            categorySpend = categorySpend,
                            moneyFormat = moneyFormat,
                            onClick = { onNavigateToCategory(categorySpend.category) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        EInkCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Sync status",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    when {
                        isSmsScanInProgress && isFullSmsSync -> "Full sync in progress"
                        isSmsScanInProgress -> "Refreshing recent transactions"
                        lastSyncedAt != null -> "Synced ${relativeSyncTime(lastSyncedAt!!)}"
                        else -> "Not synced yet"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                OutlinedButton(
                    onClick = { showFullSyncWarning = true },
                    enabled = !isSmsScanInProgress,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isSmsScanInProgress) "Sync in progress" else "Full Sync")
                }
            }
        }

        EInkCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onNavigateToApprovals)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Review queue", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${reviewQueue.size}", fontWeight = FontWeight.SemiBold)
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open review queue",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(72.dp))
    }

    if (showFullSyncWarning) {
        AlertDialog(
            onDismissRequest = { showFullSyncWarning = false },
            title = { Text("Run full SMS sync?") },
            text = {
                Text("This may take a few minutes depending on SMS history.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFullSyncWarning = false
                        onScanSmsClick()
                    }
                ) {
                    Text("FULL SYNC")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFullSyncWarning = false }) {
                    Text("CANCEL")
                }
            }
        )
    }
}

@Composable
private fun EInkSectionTitle(
    title: String,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        action?.invoke()
    }
}

@Composable
private fun BudgetAmountRow(label: String, amount: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Text(
            amount,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            fontFamily = LocalLedgerMonoFontFamily.current
        )
    }
}

@Composable
private fun BudgetRing(
    percentage: Float,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val progressColor = if (LocalIsGenZTheme.current) {
        colorScheme.primary
    } else {
        when {
            percentage <= 70f -> if (isDark) Color(0xFFD4D4D8) else Color(0xFFBDBDBD)
            percentage <= 90f -> if (isDark) Color(0xFF909097) else Color(0xFF66666D)
            else -> colorScheme.onSurface
        }
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 5.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = colorScheme.outlineVariant,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )
            if (percentage > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = percentage.coerceIn(0f, 100f) * 3.6f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
            }
            drawCircle(
                color = colorScheme.outline,
                radius = (arcSize.minDimension / 2f) * 0.8f,
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                        floatArrayOf(4.dp.toPx(), 3.dp.toPx())
                    )
                )
            )
            if (percentage > 100f) {
                val overflowStroke = 3.dp.toPx()
                val innerInset = strokeWidth + 3.dp.toPx() + overflowStroke / 2f
                drawArc(
                    color = colorScheme.onSurface,
                    startAngle = -90f,
                    sweepAngle = (percentage - 100f).coerceIn(0f, 100f) * 3.6f,
                    useCenter = false,
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(
                        size.width - innerInset * 2f,
                        size.height - innerInset * 2f
                    ),
                    style = Stroke(width = overflowStroke, cap = StrokeCap.Butt)
                )
            }
        }
        Text(
            "${percentage.toInt()}%",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun relativeSyncTime(timestampMillis: Long): String {
    val nowCalendar = Calendar.getInstance()
    val syncCalendar = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val time = SimpleDateFormat("h:mm a", Locale.getDefault())
        .format(Date(timestampMillis))
        .lowercase(Locale.getDefault())
    return when {
        nowCalendar.get(Calendar.YEAR) == syncCalendar.get(Calendar.YEAR) &&
            nowCalendar.get(Calendar.DAY_OF_YEAR) == syncCalendar.get(Calendar.DAY_OF_YEAR) ->
            "today $time"
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.let {
            it.get(Calendar.YEAR) == syncCalendar.get(Calendar.YEAR) &&
                it.get(Calendar.DAY_OF_YEAR) == syncCalendar.get(Calendar.DAY_OF_YEAR)
        } -> "yesterday $time"
        else -> "${SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(timestampMillis))} $time"
    }
}

@Composable
private fun DailyCashflowCard(
    label: String,
    amount: String,
    isCredit: Boolean,
    modifier: Modifier = Modifier
) {
    val indicatorColor = MaterialTheme.colorScheme.onSurface
    EInkCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .then(
                            if (isCredit) {
                                Modifier.border(
                                    1.dp,
                                    MaterialTheme.colorScheme.onSurface,
                                    CircleShape
                                )
                            } else {
                                Modifier
                            }
                        )
                        .drawWithContent {
                            if (!isCredit) {
                                drawCircle(indicatorColor)
                            } else {
                                drawContent()
                            }
                        }
                )
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = LocalLedgerMonoFontFamily.current,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DashboardBalanceCard(
    title: String,
    subtitle: String,
    balance: String,
    updatedAt: Long?,
    stale: Boolean = false,
    emphasized: Boolean = false,
    onClick: () -> Unit
) {
    val updatedLabel = remember(updatedAt) {
        updatedAt?.let(::relativeSyncTime) ?: "No balance reading"
    }
    EInkCard(
        modifier = Modifier
            .width(220.dp)
            .height(104.dp)
            .clickable(onClick = onClick),
        borderWidth = if (emphasized) 2.dp else 1.dp,
        borderColor = if (emphasized) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    balance,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = LocalLedgerMonoFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (stale) Text("Stale", style = MaterialTheme.typography.labelSmall)
            }
            Text(
                "Updated $updatedLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategorySpendBubble(
    categorySpend: CategorySpend,
    moneyFormat: java.text.NumberFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        CategoryPill(categorySpend.category.displayName)
        Text(
            moneyFormat.format(categorySpend.amount),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            fontFamily = LocalLedgerMonoFontFamily.current
        )
    }
}

@Composable
private fun RecentTransactionRow(
    item: TransactionItem,
    moneyFormat: java.text.NumberFormat,
    onClick: () -> Unit
) {
    val today = remember { Calendar.getInstance() }
    val transactionCalendar = remember(item.dateMillis) {
        Calendar.getInstance().apply { timeInMillis = item.dateMillis }
    }
    val timeLabel = remember(item.dateMillis) {
        val isToday = today.get(Calendar.YEAR) == transactionCalendar.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == transactionCalendar.get(Calendar.DAY_OF_YEAR)
        SimpleDateFormat(
            if (isToday) "'Today' h:mm a" else "dd MMM · h:mm a",
            Locale.getDefault()
        ).format(Date(item.dateMillis))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .padding(end = 10.dp)
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(8.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (item.bankName.isNotBlank()) {
                    Icons.Default.AccountBalance
                } else {
                    Icons.Default.Person
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = item.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryPill(item.category.displayName)
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = "${item.type.sign}${moneyFormat.format(item.amount)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            fontFamily = LocalLedgerMonoFontFamily.current,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
