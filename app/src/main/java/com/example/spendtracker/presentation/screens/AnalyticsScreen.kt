@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package com.example.spendtracker.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spendtracker.core.theme.LocalLedgerMonoFontFamily
import com.example.spendtracker.core.format.MoneyFormatter
import com.example.spendtracker.core.theme.InkBlack
import com.example.spendtracker.core.theme.InkCharcoal
import com.example.spendtracker.core.theme.InkDarkGray
import com.example.spendtracker.core.theme.InkLightGray
import com.example.spendtracker.core.theme.InkMediumGray
import com.example.spendtracker.core.theme.InkPaperSecondary
import com.example.spendtracker.core.theme.InkWhite
import com.example.spendtracker.core.theme.LocalIsGenZTheme
import com.example.spendtracker.domain.engine.CategorySpendComparison
import com.example.spendtracker.domain.engine.CategorySpendStatus
import com.example.spendtracker.domain.engine.FinancialHealth
import com.example.spendtracker.domain.engine.ReportComparisonEngine
import com.example.spendtracker.domain.model.CategoryPatternId
import com.example.spendtracker.domain.model.ReportCategoryTotals
import com.example.spendtracker.domain.model.ReportPeriodLogic
import com.example.spendtracker.domain.model.ReportPeriodTotals
import com.example.spendtracker.domain.model.ReportReceiver
import com.example.spendtracker.domain.model.ReportTimeRange
import com.example.spendtracker.domain.model.BalanceTotals
import com.example.spendtracker.domain.model.ReportsPeriod
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.model.toDisplayTitleCase
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.EInkScreenHeader
import com.example.spendtracker.presentation.components.EInkSelectionChip
import com.example.spendtracker.presentation.components.GroupedBarPair
import com.example.spendtracker.presentation.components.HorizontalBarRow
import com.example.spendtracker.presentation.components.MiniRing
import com.example.spendtracker.presentation.components.ProgressBarWithOverflow
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import com.example.spendtracker.presentation.viewmodel.ReportsUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AnalyticsScreen(
    viewModel: LedgerViewModel,
    onOpenTransactions: (
        ReportTimeRange,
        TransactionCategory?,
        String?
    ) -> Unit,
    onOpenTransaction: (Long) -> Unit
) {
    val reportsState by viewModel.reportsUiState.collectAsState()
    val selectedPeriod by viewModel.reportsPeriod.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val balanceTotals by viewModel.balanceTotals.collectAsState()
    val categorySelection by viewModel.categoryReportSelection.collectAsState()
    val categoryBudgets by viewModel.categoryBudgets.collectAsState()

    categorySelection?.let { selection ->
        selection.selectedMerchant?.let { merchant ->
            MerchantReportDetailScreen(
                selection = selection,
                merchant = merchant,
                onBack = viewModel::closeReportMerchant,
                onViewTransactions = {
                    onOpenTransactions(selection.range, selection.category, merchant)
                }
            )
            return
        }
        val reportData = (reportsState as? ReportsUiState.Loaded)?.data
        val totals = reportData?.categories?.firstOrNull { it.category == selection.category }
        CategoryReportDetailScreen(
            selection = selection,
            totals = totals,
            budget = categoryBudgets[selection.category],
            onSetBudget = { amount -> viewModel.setCategoryBudget(selection.category, amount) },
            onBack = viewModel::closeCategoryReport,
            onOpenMerchant = viewModel::openReportMerchant
        )
        return
    }

    val isCurrentPeriod = when (val state = reportsState) {
        is ReportsUiState.Loaded -> currentTimeIsIn(state.windows.current)
        else -> currentTimeIsIn(
            ReportPeriodLogic.windows(selectedPeriod, System.currentTimeMillis()).current
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "reports-header") {
            EInkScreenHeader(title = "Reports", subtitle = "Spending and cashflow")
        }
        item(key = "reports-period-control") {
            PeriodControl(
                selected = selectedPeriod,
                label = (reportsState as? ReportsUiState.Loaded)?.windows?.currentLabel,
                nextDisabled = isCurrentPeriod,
                onSelected = viewModel::onReportsPeriodChanged,
                onShift = viewModel::shiftReportsPeriod
            )
        }
        when (val state = reportsState) {
            ReportsUiState.Loading -> items(4, key = { "report-skeleton-$it" }) {
                ReportSkeletonCard()
            }
            is ReportsUiState.Failed -> item(key = "reports-error") {
                EInkCard {
                    Text(
                        state.message,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is ReportsUiState.Loaded -> {
                item(key = "category-donut") {
                    CategoryDonutCard(
                        categories = state.data.categories,
                        range = state.windows.current,
                        onSelectCategory = viewModel::openCategoryReport
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutCard(
    categories: List<ReportCategoryTotals>,
    range: ReportTimeRange,
    onSelectCategory: (TransactionCategory, ReportTimeRange) -> Unit
) {
    val ranked = categories.sortedWith(
        compareByDescending<ReportCategoryTotals> { it.currentAmount }
            .thenBy { it.category.displayName }
    )
    val top = ranked.take(5)
    val restAmount = ranked.drop(5).sumOf { it.currentAmount }
    val restCount = ranked.drop(5).sumOf { it.currentCount }
    val entries = top.map {
        ReportCategoryTotals(
            category = it.category,
            currentAmount = it.currentAmount,
            currentCount = it.currentCount,
            previousAmount = it.previousAmount,
            previousCount = it.previousCount,
            twoPeriodsAgoAmount = it.twoPeriodsAgoAmount,
            threePeriodsAgoAmount = it.threePeriodsAgoAmount
        )
    }.toMutableList()
    if (restAmount > 0.0) {
        entries += ReportCategoryTotals(
            category = TransactionCategory.OTHERS,
            currentAmount = restAmount,
            currentCount = restCount,
            previousAmount = 0.0,
            previousCount = 0,
            twoPeriodsAgoAmount = 0.0,
            threePeriodsAgoAmount = 0.0
        )
    }
    val total = entries.sumOf { it.currentAmount }
    val chartColors = if (LocalIsGenZTheme.current) {
        listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.outline,
            MaterialTheme.colorScheme.outlineVariant,
            MaterialTheme.colorScheme.surfaceVariant
        )
    } else {
        listOf(
            InkBlack,
            InkCharcoal,
            InkDarkGray,
            InkMediumGray,
            InkLightGray,
            InkPaperSecondary
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        EInkCard(contentPadding = PaddingValues(20.dp)) {
            if (entries.isEmpty() || total <= 0.0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .border(
                                10.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                androidx.compose.foundation.shape.CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No data for this period",
                            modifier = Modifier.width(150.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(220.dp)
                            .pointerInput(entries, range) {
                                detectTapGestures { point ->
                                    val center = androidx.compose.ui.geometry.Offset(
                                        size.width / 2f,
                                        size.height / 2f
                                    )
                                    val angle = (
                                        Math.toDegrees(
                                            kotlin.math.atan2(
                                                (point.y - center.y).toDouble(),
                                                (point.x - center.x).toDouble()
                                            )
                                        ).toFloat() + 90f + 360f
                                        ) % 360f
                                    var start = 0f
                                    entries.firstOrNull { entry ->
                                        val sweep = entry.currentAmount / total * 360.0
                                        val matches = angle >= start && angle < start + sweep
                                        start += sweep.toFloat()
                                        matches
                                    }?.let { onSelectCategory(it.category, range) }
                                }
                            }
                    ) {
                        val stroke = 20.dp.toPx()
                        var start = -90f
                        entries.forEachIndexed { index, entry ->
                            val sweep = (entry.currentAmount / total * 360.0).toFloat()
                            val color = chartColors[index.coerceAtMost(chartColors.lastIndex)]
                            drawArc(
                                color = color,
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(stroke / 2f, stroke / 2f),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke)
                            )
                            start += sweep
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(176.dp)
                            .clickable {
                                entries.firstOrNull()?.let { onSelectCategory(it.category, range) }
                            }
                    ) {
                        Text(
                            MoneyFormatter.format(total),
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = LocalLedgerMonoFontFamily.current,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Total spent · tap a slice",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        ranked.filter { it.currentAmount > 0.0 }.forEach { category ->
            val percentage = if (total > 0.0) {
                (category.currentAmount / total * 100.0).coerceIn(0.0, 100.0)
            } else {
                0.0
            }
            EInkCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectCategory(category.category, range) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            category.category.displayName,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${percentage.toInt()}%",
                            modifier = Modifier.width(44.dp),
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.End
                        )
                        Text(
                            MoneyFormatter.format(category.currentAmount),
                            modifier = Modifier.width(104.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = LocalLedgerMonoFontFamily.current,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((percentage / 100.0).toFloat())
                                .height(4.dp)
                                .background(MaterialTheme.colorScheme.onSurface)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryReportDetailScreen(
    selection: com.example.spendtracker.presentation.viewmodel.CategoryReportSelection,
    totals: ReportCategoryTotals?,
    budget: Double?,
    onSetBudget: (Double) -> Unit,
    onBack: () -> Unit,
    onOpenMerchant: (String) -> Unit
) {
    val details = selection.details
    var budgetInput by rememberSaveable(selection.category.name) {
        mutableStateOf(budget?.toString().orEmpty())
    }
    val amount = totals?.currentAmount ?: 0.0
    val previousAmount = totals?.previousAmount ?: 0.0
    val changePercent = if (previousAmount > 0.0) {
        ((amount - previousAmount) / previousAmount * 100.0).toInt()
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to reports")
            }
            Text(
                selection.category.displayName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "category-summary") {
                EInkCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            MoneyFormatter.format(amount),
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = LocalLedgerMonoFontFamily.current,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Spend", style = MaterialTheme.typography.labelSmall)
                            Text("${totals?.currentCount ?: 0} transactions", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "Avg ${MoneyFormatter.format(if ((totals?.currentCount ?: 0) > 0) amount / totals!!.currentCount else 0.0)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        details?.largestExpense?.let { transaction ->
                            Text(
                                "Largest: ${transaction.displayName} · ${MoneyFormatter.format(transaction.amount)}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenMerchant(transaction.receiverName.ifBlank { transaction.merchant }) },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            item(key = "category-trend") {
                EInkCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Monthly trend", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        CategoryTrendBars(totals)
                        when {
                            changePercent != null && changePercent > 0 ->
                                Text("You spent $changePercent% more than the previous period.", style = MaterialTheme.typography.bodySmall)
                            changePercent != null && changePercent < 0 ->
                                Text("You spent ${-changePercent}% less than the previous period.", style = MaterialTheme.typography.bodySmall)
                        }
                        details?.topMerchants?.firstOrNull()?.let { merchant ->
                            val share = if (amount > 0.0) (merchant.totalAmount / amount * 100.0).toInt() else 0
                            Text(
                                "${merchant.name} accounts for $share% of this category's spending.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            item(key = "category-budget") {
                EInkCard {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Category budget", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (budget != null) {
                            val remaining = budget - amount
                            Text(
                                "Spent ${MoneyFormatter.format(amount)} / ${MoneyFormatter.format(budget)} · " +
                                    "${MoneyFormatter.format(remaining.coerceAtLeast(0.0))} remaining",
                                style = MaterialTheme.typography.bodySmall
                            )
                            val status = when {
                                amount >= budget -> "Exceeded"
                                amount >= budget * 0.8 -> "Near limit"
                                else -> "Within budget"
                            }
                            Text(status, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.OutlinedTextField(
                                value = budgetInput,
                                onValueChange = { budgetInput = it.filter { char -> char.isDigit() || char == '.' } },
                                modifier = Modifier.weight(1f),
                                label = { Text("Monthly limit ₹") },
                                singleLine = true
                            )
                            TextButton(
                                onClick = {
                                    onSetBudget(budgetInput.toDoubleOrNull() ?: 0.0)
                                },
                                enabled = budgetInput.isBlank() || (budgetInput.toDoubleOrNull()?.let { it >= 0.0 } == true)
                            ) { Text(if (budgetInput.isBlank()) "Remove" else "Save") }
                        }
                    }
                }
            }
            item(key = "category-merchants-heading") {
                Text("Top merchants", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (selection.isLoading) {
                item(key = "category-detail-loading") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator()
                    }
                }
            } else if (selection.error != null) {
                item(key = "category-detail-error") {
                    Text(selection.error, color = MaterialTheme.colorScheme.error)
                }
            } else if (details?.topMerchants.isNullOrEmpty()) {
                item(key = "category-no-merchants") {
                    Text("No merchants in this period.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                details?.topMerchants.orEmpty().forEach { merchant ->
                    item(key = "category-merchant-${merchant.name}") {
                        EInkCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenMerchant(merchant.name) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(merchant.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${merchant.transactionCount} transactions", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(
                                    MoneyFormatter.format(merchant.totalAmount),
                                    fontFamily = LocalLedgerMonoFontFamily.current,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantReportDetailScreen(
    selection: com.example.spendtracker.presentation.viewmodel.CategoryReportSelection,
    merchant: String,
    onBack: () -> Unit,
    onViewTransactions: () -> Unit
) {
    val details = selection.merchantDetails
    val lastTransactionLabel = remember(details?.lastTransactionMillis) {
        details?.lastTransactionMillis
            ?.takeIf { it > 0L }
            ?.let {
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(it))
            } ?: "No transactions in this period"
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to category")
            }
            Column {
                Text(merchant, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(selection.category.displayName, style = MaterialTheme.typography.labelSmall)
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "merchant-summary") {
                EInkCard {
                    if (selection.isMerchantLoading) {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            androidx.compose.material3.CircularProgressIndicator()
                        }
                    } else if (selection.merchantError != null) {
                        Text(selection.merchantError, color = MaterialTheme.colorScheme.error)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                MoneyFormatter.format(details?.totalSpend ?: 0.0),
                                style = MaterialTheme.typography.headlineSmall,
                                fontFamily = LocalLedgerMonoFontFamily.current,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Total spend", style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    "${details?.transactionCount ?: 0} transactions",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "Avg ${MoneyFormatter.format(details?.averageOrderValue ?: 0.0)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text("Last transaction · $lastTransactionLabel", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item(key = "merchant-monthly-trend") {
                EInkCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Period trend", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val currentSpend = details?.totalSpend ?: 0.0
                        val previousSpend = details?.previousPeriodSpend ?: 0.0
                        val maximum = maxOf(currentSpend, previousSpend, 1.0)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            listOf("Previous" to previousSpend, "Current" to currentSpend).forEach { (label, value) ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(MoneyFormatter.format(value), style = MaterialTheme.typography.labelSmall)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((72.0 * value / maximum).coerceAtLeast(3.0).dp)
                                            .background(
                                                if (label == "Current") MaterialTheme.colorScheme.onSurface
                                                else MaterialTheme.colorScheme.outlineVariant
                                            )
                                    )
                                    Text(label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
            item(key = "merchant-transactions-action") {
                Button(
                    onClick = onViewTransactions,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View all ${merchant} transactions")
                }
            }
        }
    }
}

@Composable
private fun CategoryTrendBars(totals: ReportCategoryTotals?) {
    val values = listOf(
        totals?.threePeriodsAgoAmount ?: 0.0,
        totals?.twoPeriodsAgoAmount ?: 0.0,
        totals?.previousAmount ?: 0.0,
        totals?.currentAmount ?: 0.0
    )
    val labels = listOf("−3", "−2", "−1", "Now")
    val maximum = values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        values.forEachIndexed { index, value ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((72.0 * value / maximum).coerceAtLeast(3.0).dp)
                        .background(if (index == values.lastIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant)
                )
                Text(labels[index], style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun PeriodControl(
    selected: ReportsPeriod,
    label: String?,
    nextDisabled: Boolean,
    onSelected: (ReportsPeriod) -> Unit,
    onShift: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(6.dp))
        ) {
            ReportsPeriod.entries.forEachIndexed { index, period ->
                val isSelected = selected == period
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.surface
                        )
                        .clickable { onSelected(period) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = period.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (index < ReportsPeriod.entries.lastIndex) {
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(42.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onShift(-1) }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous period")
            }
            Text(
                text = label ?: "Current period",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            IconButton(
                onClick = { onShift(1) },
                enabled = !nextDisabled,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next period")
            }
        }
    }
}

@Composable
private fun ReportSkeletonCard() {
    EInkCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .fillMaxWidth(0.45f)
                    .height(18.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            repeat(3) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
    }
}

@Composable
private fun FinancialHealthCard(
    totals: ReportPeriodTotals,
    balanceTotals: BalanceTotals,
    monthlyBudget: Double,
    period: ReportsPeriod,
    previousLabel: String
) {
    val currentBudget = budgetForPeriod(monthlyBudget, period)
    val health = ReportComparisonEngine.financialHealth(totals, currentBudget, currentBudget)
    var selectedMetric by rememberSaveable { mutableStateOf("") }
    EInkCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Financial health", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Bank and wallet balances · ${MoneyFormatter.format(balanceTotals.totalPaise / 100.0)} · " +
                    "${balanceTotals.accountCount} accounts" +
                    (balanceTotals.staleAccountCount.takeIf { it > 0 }
                        ?.let { " · excludes $it stale" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (totals.currentCount == 0) {
                EmptyReportState()
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    SavingsTile(
                        health = health,
                        onTap = { selectedMetric = if (selectedMetric == "Savings") "" else "Savings" },
                        modifier = Modifier.weight(1f)
                    )
                    MetricDivider()
                    CashflowTile(
                        health = health,
                        income = totals.currentIncome,
                        expense = totals.currentExpense,
                        previousCashflow = totals.previousIncome - totals.previousExpense,
                        onTap = { selectedMetric = if (selectedMetric == "Cashflow") "" else "Cashflow" },
                        modifier = Modifier.weight(1f)
                    )
                    MetricDivider()
                    BudgetTile(
                        health = health,
                        expense = totals.currentExpense,
                        budget = currentBudget,
                        previousBudgetUsed = budgetUsed(totals.previousExpense, currentBudget),
                        onTap = { selectedMetric = if (selectedMetric == "Budget") "" else "Budget" },
                        modifier = Modifier.weight(1f)
                    )
                }
                when (selectedMetric) {
                    "Savings" -> ReportTooltip(
                        title = "Savings",
                        detail = "${health.savingsRatePercent.toInt()}% now · " +
                            "${savingsRate(totals.previousIncome, totals.previousExpense).toInt()}% in $previousLabel",
                        onDismiss = { selectedMetric = "" }
                    )
                    "Cashflow" -> ReportTooltip(
                        title = "Cashflow",
                        detail = "${MoneyFormatter.format(health.netCashflow)} now · " +
                            "${MoneyFormatter.format(totals.previousIncome - totals.previousExpense)} in $previousLabel",
                        onDismiss = { selectedMetric = "" }
                    )
                    "Budget" -> ReportTooltip(
                        title = "Budget",
                        detail = "${health.budgetUsedPercent.toInt()}% used now · " +
                            "${budgetUsed(totals.previousExpense, currentBudget).toInt()}% in $previousLabel · " +
                            "limit ${MoneyFormatter.format(currentBudget)}",
                        onDismiss = { selectedMetric = "" }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavingsTile(
    health: FinancialHealth,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 124.dp)
            .clickable(onClick = onTap)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("Savings", style = MaterialTheme.typography.labelSmall)
        MiniRing(
            percent = health.savingsRatePercent,
            contentDescription = "Savings rate ${health.savingsRatePercent.toInt()} percent",
            onTap = onTap
        )
        Text(
            "${ReportComparisonEngine.deltaArrow(health.savingsRateDelta)} " +
                "${ReportComparisonEngine.deltaSign(health.savingsRateDelta)}" +
                "${kotlin.math.abs(health.savingsRateDelta).toInt()} pts",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = LocalLedgerMonoFontFamily.current,
            maxLines = 1
        )
    }
}

@Composable
private fun CashflowTile(
    health: FinancialHealth,
    income: Double,
    expense: Double,
    previousCashflow: Double,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 124.dp)
            .clickable(onClick = onTap)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Cashflow", style = MaterialTheme.typography.labelSmall)
        Text(
            MoneyFormatter.format(health.netCashflow),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = LocalLedgerMonoFontFamily.current,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        CashflowBar(income = income, expense = expense)
        Text(
            "${ReportComparisonEngine.deltaArrow(health.netCashflowDelta)} " +
                ReportComparisonEngine.deltaSign(health.netCashflowDelta) +
                MoneyFormatter.format(kotlin.math.abs(health.netCashflowDelta)),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = LocalLedgerMonoFontFamily.current,
            maxLines = 1
        )
    }
}

@Composable
private fun CashflowBar(income: Double, expense: Double) {
    val colors = MaterialTheme.colorScheme
    val outline = if (LocalIsGenZTheme.current) colors.outline else InkDarkGray
    val ink = if (LocalIsGenZTheme.current) colors.primary else InkBlack
    val surface = if (LocalIsGenZTheme.current) colors.surface else InkWhite
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .semantics {
                contentDescription = "Income ${MoneyFormatter.format(income)}, expense ${MoneyFormatter.format(expense)}"
            }
    ) {
        val total = income.coerceAtLeast(0.0) + expense.coerceAtLeast(0.0)
        if (total <= 0.0) {
            drawRect(
                outline,
                size = Size(size.width, size.height),
                style = Stroke(width = 1.dp.toPx())
            )
            return@Canvas
        }
        val incomeWidth = size.width * (income.coerceAtLeast(0.0) / total).toFloat()
        val expenseWidth = size.width - incomeWidth
        drawRect(
            surface,
            topLeft = Offset.Zero,
            size = Size(incomeWidth, size.height)
        )
        drawRect(
            ink,
            topLeft = Offset.Zero,
            size = Size(incomeWidth, size.height),
            style = Stroke(width = 1.dp.toPx())
        )
        drawRect(
            ink,
            topLeft = Offset(incomeWidth, 0f),
            size = Size(expenseWidth, size.height)
        )
        drawRect(
            ink,
            size = Size(size.width, size.height),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
private fun BudgetTile(
    health: FinancialHealth,
    expense: Double,
    budget: Double,
    previousBudgetUsed: Double,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 124.dp)
            .clickable(onClick = onTap)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text("Budget", style = MaterialTheme.typography.labelSmall)
        Box(contentAlignment = Alignment.TopEnd) {
            ProgressBarWithOverflow(
                value = expense,
                limit = budget,
                contentDescription = "Budget used ${health.budgetUsedPercent.toInt()} percent",
                onTap = onTap
            )
            if (health.budgetUsedPercent > 100.0) {
                Text(
                    "Over",
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.onSurface)
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                    color = MaterialTheme.colorScheme.surface,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            if (budget > 0.0) "${health.budgetUsedPercent.toInt()}%" else "No budget",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = LocalLedgerMonoFontFamily.current,
            fontWeight = FontWeight.Bold
        )
        Text(
            "${ReportComparisonEngine.deltaArrow(health.budgetUsedDelta)} " +
                "${ReportComparisonEngine.deltaSign(health.budgetUsedDelta)}" +
                "${kotlin.math.abs(health.budgetUsedDelta).toInt()} pts",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = LocalLedgerMonoFontFamily.current,
            maxLines = 1
        )
    }
}

@Composable
private fun MetricDivider() {
    Box(
        modifier = Modifier
            .padding(top = 22.dp)
            .width(1.dp)
            .height(84.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun SpendingPatternCard(
    categories: List<ReportCategoryTotals>,
    totals: ReportPeriodTotals,
    fixedCategories: Set<TransactionCategory>,
    previousLabel: String,
    onOpenCategory: (TransactionCategory) -> Unit,
    onOpenUncategorized: () -> Unit
) {
    val hasPrevious = totals.previousCount > 0
    val hasThreePeriods = totals.previousCount > 0 &&
        totals.twoPeriodsAgoCount > 0 &&
        totals.threePeriodsAgoCount > 0
    val maximum = categories.maxOfOrNull { maxOf(it.currentAmount, it.previousAmount) } ?: 0.0
    val insight = remember(categories, hasPrevious, fixedCategories, hasThreePeriods, previousLabel) {
        ReportComparisonEngine.selectInsight(
            categories = categories,
            hasPreviousPeriodData = hasPrevious,
            fixedCategories = fixedCategories,
            hasThreePeriodsOfData = hasThreePeriods,
            previousLabel = previousLabel
        )
    }
    var selectedCategory by rememberSaveable { mutableStateOf("") }
    EInkCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Spending pattern", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (categories.isEmpty()) {
                EmptyReportState()
            } else {
                categories.take(5).forEach { category ->
                    val comparison = ReportComparisonEngine.compareCategory(
                        totals = category,
                        hasPreviousPeriodData = hasPrevious,
                        fixedCategories = fixedCategories,
                        hasThreePeriodsOfData = hasThreePeriods
                    )
                    val selected = selectedCategory == category.category.name
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 40.dp)
                            .combinedClickable(
                                onClick = {
                                    selectedCategory =
                                        if (selected) "" else category.category.name
                                },
                                onLongClick = { onOpenCategory(category.category) }
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            category.category.displayName,
                            modifier = Modifier.width(80.dp),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        GroupedBarPair(
                            previous = if (hasPrevious) category.previousAmount else null,
                            current = category.currentAmount,
                            maximum = maximum,
                            modifier = Modifier.weight(1f),
                            contentDescription = "${category.category.displayName} previous and current spend",
                            onTap = {
                                selectedCategory =
                                    if (selected) "" else category.category.name
                            },
                            onLongPress = { onOpenCategory(category.category) }
                        )
                        DeltaBadge(comparison, hasPrevious)
                    }
                    if (selected) {
                        ReportTooltip(
                            title = category.category.displayName,
                            detail = "${MoneyFormatter.format(category.currentAmount)} vs " +
                                "${MoneyFormatter.format(category.previousAmount)} " +
                                "(${signedMoney(category.currentAmount - category.previousAmount)}) · " +
                                "${category.currentCount} transactions",
                            onDismiss = { selectedCategory = "" }
                        )
                    }
                }
                Text(
                    if (hasPrevious) "▭ Previous   ■ Current" else "No earlier data",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = LocalLedgerMonoFontFamily.current,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                insight?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (totals.uncategorizedCount > 0) {
                Text(
                    "${totals.uncategorizedCount} uncategorized",
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clickable(onClick = onOpenUncategorized)
                        .padding(vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = TextDecoration.Underline
                )
            }
        }
    }
}

@Composable
private fun DeltaBadge(comparison: CategorySpendComparison, hasPrevious: Boolean) {
    if (!hasPrevious || comparison.status == CategorySpendStatus.NO_COMPARISON) return
    val (label, filled, boldOutline) = when (comparison.status) {
        CategorySpendStatus.VERY_HIGH -> Triple("Very high", true, false)
        CategorySpendStatus.HIGH -> Triple("High", false, true)
        CategorySpendStatus.NEW -> Triple("New", false, false)
        CategorySpendStatus.LOWER -> Triple("Lower", false, false)
        CategorySpendStatus.CHANGED -> Triple("Changed", false, false)
        CategorySpendStatus.STEADY -> {
            val percent = comparison.changePercent ?: 0.0
            val text = if (percent == 0.0) "Steady"
            else "${ReportComparisonEngine.deltaSign(percent)}${kotlin.math.abs(percent).toInt()}%"
            Triple(text, false, false)
        }
        CategorySpendStatus.NO_COMPARISON -> return
    }
    Box(
        modifier = Modifier
            .border(
                if (boldOutline) 2.dp else 1.dp,
                MaterialTheme.colorScheme.onSurface
            )
            .background(
                if (filled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.surface
            )
            .padding(horizontal = 4.dp, vertical = 3.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (boldOutline || filled) FontWeight.Bold else FontWeight.Normal,
            color = if (filled) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun TopReceiversCard(
    receivers: List<ReportReceiver>,
    onOpenReceiver: (String) -> Unit
) {
    var selectedReceiver by rememberSaveable { mutableStateOf("") }
    val ranked = receivers.take(5)
    val maximum = ranked.maxOfOrNull { it.totalAmount } ?: 0.0
    EInkCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Top receivers and merchants", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (ranked.isEmpty()) {
                EmptyReportState()
            } else {
                ranked.forEachIndexed { index, receiver ->
                    val label = "${index + 1}. ${receiver.name.toDisplayTitleCase()}"
                    HorizontalBarRow(
                        label = label,
                        amount = receiver.totalAmount,
                        percentage = if (maximum > 0.0) receiver.totalAmount / maximum else 0.0,
                        pattern = CategoryPatternId.SOLID_BLACK,
                        onTap = { onOpenReceiver(receiver.name) },
                        onLongPress = {
                            selectedReceiver =
                                if (selectedReceiver == receiver.name) "" else receiver.name
                        }
                    )
                    if (selectedReceiver == receiver.name) {
                        ReportTooltip(
                            title = receiver.name.toDisplayTitleCase(),
                            detail = "${MoneyFormatter.format(receiver.totalAmount)} · " +
                                "${receiver.transactionCount} transactions",
                            onDismiss = { selectedReceiver = "" }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LargestTransactionsCard(
    transactions: List<TransactionItem>,
    onOpenTransaction: (Long) -> Unit
) {
    var selectedType by rememberSaveable { mutableStateOf(TransactionType.DEBIT.name) }
    val type = TransactionType.valueOf(selectedType)
    val ranked = transactions
        .filter { it.type == type && it.displayName.isNotBlank() }
        .sortedByDescending { kotlin.math.abs(it.amount) }
        .take(5)
    val maximum = ranked.maxOfOrNull { kotlin.math.abs(it.amount) } ?: 0.0
    EInkCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Largest transactions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentedOption(
                    label = "Debits",
                    selected = type == TransactionType.DEBIT,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedType = TransactionType.DEBIT.name }
                )
                SegmentedOption(
                    label = "Credits",
                    selected = type == TransactionType.CREDIT,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedType = TransactionType.CREDIT.name }
                )
            }
            if (ranked.isEmpty()) {
                EmptyReportState()
            } else {
                ranked.forEach { transaction ->
                    LargestTransactionRow(
                        transaction = transaction,
                        maximum = maximum,
                        onClick = { onOpenTransaction(transaction.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentedOption(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .border(1.dp, MaterialTheme.colorScheme.onSurface)
            .background(
                if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.surface
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LargestTransactionRow(
    transaction: TransactionItem,
    maximum: Double,
    onClick: () -> Unit
) {
    val barColor = MaterialTheme.colorScheme.onSurface
    val date = remember(transaction.dateMillis) {
        SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(transaction.dateMillis))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    transaction.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                (if (transaction.type == TransactionType.DEBIT) "−" else "") +
                    MoneyFormatter.format(kotlin.math.abs(transaction.amount)),
                fontFamily = LocalLedgerMonoFontFamily.current,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelMedium
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .semantics {
                    contentDescription = "Transaction amount bar for ${transaction.displayName}"
                }
        ) {
            val fraction = if (maximum > 0.0) {
                (kotlin.math.abs(transaction.amount) / maximum).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            drawRect(
                barColor,
                size = Size(size.width * fraction, size.height)
            )
        }
    }
}

@Composable
private fun EmptyReportState() {
    val faint = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .semantics { contentDescription = "Empty chart" }
        ) {
            val chartHeight = size.height * 0.8f
            drawLine(
                faint,
                Offset(0f, chartHeight),
                Offset(size.width, chartHeight),
                strokeWidth = 1.dp.toPx()
            )
            drawRect(
                faint,
                topLeft = Offset(size.width * 0.15f, size.height * 0.45f),
                size = Size(size.width * 0.14f, size.height * 0.35f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawRect(
                faint,
                topLeft = Offset(size.width * 0.43f, size.height * 0.25f),
                size = Size(size.width * 0.14f, size.height * 0.55f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawRect(
                faint,
                topLeft = Offset(size.width * 0.71f, size.height * 0.52f),
                size = Size(size.width * 0.14f, size.height * 0.28f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Text(
            "No data for this period",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ReportTooltip(
    title: String,
    detail: String,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val backgroundColor = if (LocalIsGenZTheme.current) colors.surfaceContainerHigh else InkWhite
    val borderColor = if (LocalIsGenZTheme.current) colors.outlineVariant else InkDarkGray
    val textColor = if (LocalIsGenZTheme.current) colors.onSurface else InkBlack
    val shape = if (LocalIsGenZTheme.current) MaterialTheme.shapes.small else RoundedCornerShape(4.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor, shape)
            .border(
                1.dp,
                borderColor,
                shape
            )
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                color = textColor,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "×",
                modifier = Modifier
                    .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                    .clickable(onClick = onDismiss),
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
        Text(
            detail,
            color = textColor,
            fontFamily = LocalLedgerMonoFontFamily.current,
            fontSize = 11.sp
        )
    }
}

private fun signedMoney(amount: Double): String =
    ReportComparisonEngine.deltaSign(amount) +
        MoneyFormatter.format(kotlin.math.abs(amount))

private fun savingsRate(income: Double, expense: Double): Double =
    if (income > 0.0) (income - expense) / income * 100.0 else 0.0

private fun budgetUsed(expense: Double, budget: Double): Double =
    if (budget > 0.0) expense / budget * 100.0 else 0.0

private fun budgetForPeriod(monthlyBudget: Double, period: ReportsPeriod): Double =
    when (period) {
        ReportsPeriod.WEEK -> monthlyBudget * 7.0 / 30.0
        ReportsPeriod.MONTH -> monthlyBudget
        ReportsPeriod.YEAR -> monthlyBudget * 12.0
    }

private fun currentTimeIsIn(range: ReportTimeRange): Boolean {
    val now = System.currentTimeMillis()
    return now >= range.startInclusiveMillis && now < range.endExclusiveMillis
}

@Preview(showBackground = true, name = "Financial health empty")
@Composable
private fun FinancialHealthEmptyPreview() {
    MaterialTheme {
        FinancialHealthCard(
            ReportPeriodTotals(),
            BalanceTotals(),
            0.0,
            ReportsPeriod.MONTH,
            "Previous month"
        )
    }
}

@Preview(showBackground = true, name = "Spending pattern empty")
@Composable
private fun SpendingPatternEmptyPreview() {
    MaterialTheme {
        SpendingPatternCard(
            categories = emptyList(),
            totals = ReportPeriodTotals(),
            fixedCategories = emptySet(),
            previousLabel = "Previous month",
            onOpenCategory = {},
            onOpenUncategorized = {}
        )
    }
}

@Preview(showBackground = true, name = "Top receivers empty")
@Composable
private fun TopReceiversEmptyPreview() {
    MaterialTheme { TopReceiversCard(emptyList(), {}) }
}

@Preview(showBackground = true, name = "Largest transactions empty")
@Composable
private fun LargestTransactionsEmptyPreview() {
    MaterialTheme { LargestTransactionsCard(emptyList(), {}) }
}
