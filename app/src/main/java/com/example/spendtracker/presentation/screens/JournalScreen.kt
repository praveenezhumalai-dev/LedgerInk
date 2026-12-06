@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package com.example.spendtracker.presentation.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.spendtracker.core.theme.LocalLedgerMonoFontFamily
import com.example.spendtracker.domain.model.TransactionExplorerFilters
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.CategoryConfidence
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.core.format.MoneyFormatter
import com.example.spendtracker.domain.model.LedgerTotals
import com.example.spendtracker.domain.model.toDisplayTitleCase
import com.example.spendtracker.domain.model.TransactionRule
import com.example.spendtracker.domain.model.RuleCondition
import com.example.spendtracker.domain.model.TransactionRuleType
import com.example.spendtracker.domain.model.TransactionKind
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.engine.TransactionSimilarity
import com.example.spendtracker.domain.engine.SimilarTransactionMatch
import com.example.spendtracker.domain.engine.LedgerTotalsEngine
import com.example.spendtracker.domain.engine.isCreditCardStatement
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.ChartTooltip
import com.example.spendtracker.presentation.components.CategoryPatternSwatch
import com.example.spendtracker.presentation.components.EInkScreenHeader
import com.example.spendtracker.presentation.components.EInkSectionHeader
import com.example.spendtracker.presentation.components.EInkSelectionChip
import com.example.spendtracker.presentation.components.CategoryPill
import com.example.spendtracker.presentation.components.HorizontalBarRow
import com.example.spendtracker.presentation.components.StackedBar
import com.example.spendtracker.domain.model.CategoryAllocationEngine
import com.example.spendtracker.domain.model.CategoryAllocationSegment
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.text.DateFormatSymbols
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class CategoryChangeScope {
    THIS_TRANSACTION,
    RECEIVER_TRANSACTIONS,
    UPI_TRANSACTIONS,
    CREATE_RULE
}

private fun requestCategoryRule(
    viewModel: LedgerViewModel,
    item: TransactionItem,
    onOpenRuleBuilder: () -> Unit
) {
    val keyword = item.merchant.ifBlank {
        item.receiverName.ifBlank { item.description }
    }.trim()
    if (keyword.isNotBlank()) {
        viewModel.requestRuleDraft(
            TransactionRule(
                name = "Category: ${item.category.displayName}",
                type = TransactionRuleType.SMS_CONTAINS_TEXT,
                matchValue = keyword,
                category = item.category,
                conditions = listOf(
                    RuleCondition(TransactionRuleType.SMS_CONTAINS_TEXT, keyword)
                )
            )
        )
        onOpenRuleBuilder()
    }
}

@Composable
fun JournalScreen(
    viewModel: LedgerViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenRuleBuilder: () -> Unit,
    onOpenExplorer: () -> Unit,
    onOpenReports: () -> Unit,
    onVoiceClick: () -> Unit,
    onReceiptScanClick: () -> Unit
) {
    val transactions by viewModel.journalPreviewTransactions.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val typeFilter by viewModel.typeFilter.collectAsStateWithLifecycle()
    val filters by viewModel.explorerFilters.collectAsStateWithLifecycle()
    val requestedTransactionId by viewModel.requestedTransactionId.collectAsStateWithLifecycle()
    val totalsEligibleIds by viewModel.totalsEligibleTransactionIds.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val createRuleForTransaction: (TransactionItem) -> Unit = { item ->
        requestCategoryRule(viewModel, item, onOpenRuleBuilder)
    }
    var selectedItemForDetail by remember { mutableStateOf<TransactionItem?>(null) }
    var transactionForCategoryEdit by remember { mutableStateOf<TransactionItem?>(null) }
    var selectedCategoryForTransactions by remember { mutableStateOf<TransactionCategory?>(null) }
    var showFullTransactionList by remember { mutableStateOf(false) }
    val journalListState = rememberLazyListState()
    val categoryTransactionsListState = rememberLazyListState()
    var showFilters by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(requestedTransactionId) {
        requestedTransactionId?.let { requestedId ->
            selectedItemForDetail = viewModel.transactionById(requestedId)
            viewModel.clearTransactionDetailsRequest()
        }
    }

    BackHandler(
        enabled = selectedItemForDetail != null ||
            selectedCategoryForTransactions != null ||
            showFullTransactionList
    ) {
        if (selectedItemForDetail != null) {
            selectedItemForDetail = null
        } else if (selectedCategoryForTransactions != null) {
            selectedCategoryForTransactions = null
        } else if (showFullTransactionList) {
            showFullTransactionList = false
        }
    }

    selectedItemForDetail?.let { item ->
        ModalBottomSheet(onDismissRequest = { selectedItemForDetail = null }) {
            TransactionDetailsScreen(
                item = item,
                viewModel = viewModel,
                snackbarHostState = snackbarHostState,
                onOpenRuleBuilder = onOpenRuleBuilder,
                onSelectSimilar = { selectedItemForDetail = it },
                onBack = { selectedItemForDetail = null },
                onSave = { updatedItem, scope ->
                    selectedItemForDetail = updatedItem
                    when (scope) {
                        CategoryChangeScope.RECEIVER_TRANSACTIONS ->
                            viewModel.updateTransaction(updatedItem, applyToReceiverTransactions = true)
                        CategoryChangeScope.UPI_TRANSACTIONS ->
                            viewModel.updateTransaction(updatedItem, applyToUpiTransactions = true)
                        else -> viewModel.updateTransaction(updatedItem)
                    }
                },
                onDelete = {
                    viewModel.deleteTransaction(item.id)
                    selectedItemForDetail = null
                }
            )
        }
    }

    if (showFullTransactionList) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showFullTransactionList = false }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    "All transactions",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            LedgerTransactionList(
                transactions = transactions,
                listState = categoryTransactionsListState,
                totalsEligibleIds = totalsEligibleIds,
                onChangeCategory = { transactionForCategoryEdit = it },
                onIgnoreFromTotals = viewModel::setTransactionExcludedFromTotals,
                onOpenTransaction = { selectedItemForDetail = it },
                onDeleteTransaction = viewModel::deleteTransaction,
                onCreateRule = createRuleForTransaction,
                onMarkReviewed = { viewModel.updateTransaction(it.copy(isVerified = true)) },
                sortInitial = "Latest",
                onViewAll = null,
                limitToTwenty = false
            )
        }
        return
    }

    selectedCategoryForTransactions?.let { category ->
        val filtered by viewModel.filteredTransactions.collectAsStateWithLifecycle()
        CategoryTransactionsPage(
            category = category,
            transactions = filtered.filter {
                it.category == category && !it.isCreditCardStatement()
            },
            viewModel = viewModel,
            snackbarHostState = snackbarHostState,
            listState = categoryTransactionsListState,
            onBack = { selectedCategoryForTransactions = null },
            onOpenTransaction = { selectedItemForDetail = it },
            onDeleteTransaction = viewModel::deleteTransaction,
            onOpenRuleBuilder = onOpenRuleBuilder,
            onSaveCategory = { transaction, scope ->
                when (scope) {
                    CategoryChangeScope.RECEIVER_TRANSACTIONS ->
                        viewModel.updateTransaction(transaction, applyToReceiverTransactions = true)
                    CategoryChangeScope.UPI_TRANSACTIONS ->
                        viewModel.updateTransaction(transaction, applyToUpiTransactions = true)
                    else -> viewModel.updateTransaction(transaction)
                }
            }
        )
        return
    }

    val activeQuickFilter = when {
        filters.transactionKind == "UPI" -> "UPI"
        filters.transactionKind == "TRANSFER" -> "Transfer"
        filters.transactionKind == "REFUND" -> "Refund"
        typeFilter == TransactionType.DEBIT || filters.type == TransactionType.DEBIT -> "Debit"
        typeFilter == TransactionType.CREDIT || filters.type == TransactionType.CREDIT -> "Credit"
        else -> "All"
    }
    val hasAdvancedFilters = filters.copy(
        type = null,
        transactionKind = filters.transactionKind.takeUnless {
            it == "UPI" || it == "TRANSFER" || it == "REFUND"
        }
    ) != TransactionExplorerFilters()
    val filterStatusLabel = when {
        searchQuery.isNotBlank() -> "Filtered: Search results (${transactions.size})"
        hasAdvancedFilters -> "Filtered: Custom filters (${transactions.size})"
        activeQuickFilter != "All" ->
            "Filtered: $activeQuickFilter messages (${transactions.size})"
        else -> "Filtered: All messages (${transactions.size})"
    }
    val previewTotals = remember(transactions, totalsEligibleIds) {
        LedgerTotalsEngine.calculate(transactions, totalsEligibleIds)
    }
    val monthLabel = remember {
        SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
            .padding(top = 5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Ledger",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onOpenReports) {
                Text(
                    "Reports",
                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                )
            }
        }

        EInkCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        filterStatusLabel,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        monthLabel,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = LocalLedgerMonoFontFamily.current,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LedgerSummaryMetric(
                        label = "Total",
                        amount = previewTotals.net,
                        sign = when {
                            previewTotals.net < 0.0 -> "-"
                            previewTotals.net > 0.0 -> "+"
                            else -> ""
                        },
                        amountColor = if (previewTotals.net < 0.0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(
                        Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    LedgerSummaryMetric(
                        label = "Credit",
                        amount = previewTotals.credit,
                        sign = "+",
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(
                        Modifier
                            .width(1.dp)
                            .height(36.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    LedgerSummaryMetric(
                        label = "Debit",
                        amount = previewTotals.debit,
                        sign = "-",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                placeholder = { Text("Search transactions") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp),
                singleLine = true
            )
            IconButton(
                onClick = { showFilters = true },
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        MaterialTheme.colorScheme.surface,
                        RoundedCornerShape(12.dp)
                    )
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Icon(Icons.Default.FilterList, contentDescription = "Advanced filters")
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf("All", "Debit", "Credit", "UPI", "Transfer", "Refund").forEach { label ->
                item(key = "quick-filter-$label") {
                    FilterChip(
                        text = label,
                        isSelected = activeQuickFilter == label,
                        onClick = {
                            when (label) {
                                "Debit" -> viewModel.onTypeFilterChanged(TransactionType.DEBIT)
                                "Credit" -> viewModel.onTypeFilterChanged(TransactionType.CREDIT)
                                else -> viewModel.onJournalQuickFilterChanged(label)
                            }
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        LedgerTransactionList(
            transactions = transactions,
            listState = journalListState,
            totalsEligibleIds = totalsEligibleIds,
            onChangeCategory = { transactionForCategoryEdit = it },
            onIgnoreFromTotals = viewModel::setTransactionExcludedFromTotals,
            onOpenTransaction = { selectedItemForDetail = it },
            onDeleteTransaction = viewModel::deleteTransaction,
            onCreateRule = createRuleForTransaction,
            onMarkReviewed = { viewModel.updateTransaction(it.copy(isVerified = true)) },
            sortInitial = "Latest",
            onViewAll = {
                viewModel.prepareExplorerFromJournal()
                onOpenExplorer()
            },
            limitToTwenty = false
        )
    }

    if (showFilters) {
        var draft by remember(filters) { mutableStateOf(filters) }
        var categoryMenuExpanded by remember { mutableStateOf(false) }
        ModalBottomSheet(onDismissRequest = { showFilters = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Advanced filters", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showDatePicker(context, draft.startMillis) {
                                draft = draft.copy(startMillis = it)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(draft.startMillis?.let { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(it)) } ?: "From date") }
                    OutlinedButton(
                        onClick = {
                            showDatePicker(context, draft.endMillis) {
                                draft = draft.copy(endMillis = it)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(draft.endMillis?.let { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(it)) } ?: "To date") }
                }
                OutlinedTextField(
                    value = draft.bankName.orEmpty(),
                    onValueChange = { draft = draft.copy(bankName = it.takeIf(String::isNotBlank)) },
                    label = { Text("Bank or account") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.merchant.orEmpty(),
                    onValueChange = { draft = draft.copy(merchant = it.takeIf(String::isNotBlank)) },
                    label = { Text("Merchant") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    OutlinedButton(
                        onClick = { categoryMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(draft.category?.displayName ?: "Any category")
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(categoryMenuExpanded, { categoryMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Any category") },
                            onClick = { draft = draft.copy(category = null); categoryMenuExpanded = false }
                        )
                        TransactionCategory.entries.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.displayName) },
                                onClick = { draft = draft.copy(category = category); categoryMenuExpanded = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.minimumAmount?.toString().orEmpty(),
                        onValueChange = { draft = draft.copy(minimumAmount = it.toDoubleOrNull()) },
                        label = { Text("Minimum ₹") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draft.maximumAmount?.toString().orEmpty(),
                        onValueChange = { draft = draft.copy(maximumAmount = it.toDoubleOrNull()) },
                        label = { Text("Maximum ₹") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip("All", draft.type == null, { draft = draft.copy(type = null) }, Modifier.weight(1f))
                    FilterChip("Debit", draft.type == TransactionType.DEBIT, { draft = draft.copy(type = TransactionType.DEBIT) }, Modifier.weight(1f))
                    FilterChip("Credit", draft.type == TransactionType.CREDIT, { draft = draft.copy(type = TransactionType.CREDIT) }, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = {
                            draft = TransactionExplorerFilters()
                            viewModel.clearExplorerFilters()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Reset") }
                    Button(
                        onClick = {
                            viewModel.onExplorerFiltersChanged(draft)
                            viewModel.applyJournalTypeFilter(draft.type)
                            viewModel.applyJournalCategoryFilter(draft.category)
                            viewModel.onDateRangeStartChanged(draft.startMillis)
                            viewModel.onDateRangeEndChanged(draft.endMillis)
                            showFilters = false
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Apply filters") }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    transactionForCategoryEdit?.let { item ->
        ChangeTransactionCategoryDialog(
            item = item,
            onDismiss = { transactionForCategoryEdit = null },
            onSave = {
                viewModel.updateTransaction(it)
                transactionForCategoryEdit = null
            }
        )
    }
}

@Composable
private fun LedgerSummaryMetric(
    label: String,
    amount: Double,
    sign: String,
    modifier: Modifier = Modifier,
    amountColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier.padding(horizontal = 4.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "$sign${MoneyFormatter.format(kotlin.math.abs(amount))}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = LocalLedgerMonoFontFamily.current,
            fontWeight = FontWeight.Medium,
            color = amountColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TransactionExplorerScreen(
    viewModel: LedgerViewModel,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenRuleBuilder: () -> Unit
) {
    val pagedTransactions = viewModel.explorerTransactions.collectAsLazyPagingItems()
    val query by viewModel.explorerQuery.collectAsStateWithLifecycle()
    val filters by viewModel.explorerFilters.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val dateLabel = remember { SimpleDateFormat("EEE d MMM", Locale.getDefault()) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<TransactionItem?>(null) }
    var transactionForCategoryEdit by remember { mutableStateOf<TransactionItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .padding(top = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Ledger")
            }
            Text(
                "All transactions",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = { showFilters = true }) {
                Icon(Icons.Default.FilterList, contentDescription = "Filter transactions")
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onExplorerQueryChanged,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search merchant, amount, UTR, notes…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { viewModel.onExplorerQueryChanged("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        val activeFilters = filters != TransactionExplorerFilters()
        if (activeFilters) {
            TextButton(
                onClick = viewModel::clearExplorerFilters,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Clear filters")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (pagedTransactions.loadState.refresh is LoadState.Loading &&
                pagedTransactions.itemCount == 0
            ) {
                item(key = "explorer-loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                }
            } else if (pagedTransactions.loadState.refresh is LoadState.Error &&
                pagedTransactions.itemCount == 0
            ) {
                item(key = "explorer-error") {
                    TextButton(onClick = pagedTransactions::retry) {
                        Text("Could not load transactions. Tap to retry.")
                    }
                }
            } else if (pagedTransactions.itemCount == 0) {
                item(key = "explorer-empty") {
                    Text(
                        "No matching transactions.",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(
                    count = pagedTransactions.itemCount,
                    key = { index ->
                        pagedTransactions.peek(index)?.id ?: -(index.toLong() + 1L)
                    },
                    contentType = { "ledger-transaction" }
                ) { index ->
                    val item = pagedTransactions[index]
                    if (item == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        )
                    } else {
                        val previous = if (index > 0) pagedTransactions.peek(index - 1) else null
                        val dayStart = Calendar.getInstance().apply {
                            timeInMillis = item.dateMillis
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        val previousDayStart = previous?.let {
                            Calendar.getInstance().apply {
                                timeInMillis = it.dateMillis
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                        }
                        Column {
                            if (previousDayStart != dayStart) {
                                Text(
                                    ledgerRelativeDayLabel(dayStart, dateLabel),
                                    modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 3.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            LedgerTransactionRow(
                                item = item,
                                onOpen = { selectedItem = item },
                                onChangeCategory = { transactionForCategoryEdit = item },
                                onDelete = { viewModel.deleteTransaction(item.id) },
                                onCreateRule = {
                                    requestCategoryRule(viewModel, item, onOpenRuleBuilder)
                                },
                                onMarkReviewed = {
                                    viewModel.updateTransaction(item.copy(isVerified = true))
                                },
                                onIgnoreFromTotals = {
                                    viewModel.setTransactionExcludedFromTotals(
                                        item.id,
                                        !item.isExcludedFromTotals
                                    )
                                }
                            )
                        }
                    }
                }
                if (pagedTransactions.loadState.append is LoadState.Loading) {
                    item(key = "explorer-append-loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }
                    }
                }
                if (pagedTransactions.loadState.append is LoadState.Error) {
                    item(key = "explorer-append-error") {
                        TextButton(onClick = pagedTransactions::retry) {
                            Text("Could not load more. Tap to retry.")
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        var draft by remember(filters) { mutableStateOf(filters) }
        var categoryMenuExpanded by remember { mutableStateOf(false) }
        ModalBottomSheet(onDismissRequest = { showFilters = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Filter transactions", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        "All",
                        draft.type == null,
                        { draft = draft.copy(type = null) },
                        Modifier.weight(1f)
                    )
                    FilterChip(
                        "Debit",
                        draft.type == TransactionType.DEBIT,
                        { draft = draft.copy(type = TransactionType.DEBIT) },
                        Modifier.weight(1f)
                    )
                    FilterChip(
                        "Credit",
                        draft.type == TransactionType.CREDIT,
                        { draft = draft.copy(type = TransactionType.CREDIT) },
                        Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showDatePicker(context, draft.startMillis) {
                                draft = draft.copy(startMillis = it)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(draft.startMillis?.let { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(it)) } ?: "From date") }
                    OutlinedButton(
                        onClick = {
                            showDatePicker(context, draft.endMillis) {
                                draft = draft.copy(endMillis = it)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(draft.endMillis?.let { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(it)) } ?: "To date") }
                }
                OutlinedTextField(
                    value = draft.bankName.orEmpty(),
                    onValueChange = { draft = draft.copy(bankName = it.takeIf(String::isNotBlank)) },
                    label = { Text("Bank") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.merchant.orEmpty(),
                    onValueChange = { draft = draft.copy(merchant = it.takeIf(String::isNotBlank)) },
                    label = { Text("Merchant") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    OutlinedButton(
                        onClick = { categoryMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(draft.category?.displayName ?: "Any category")
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Any category") },
                            onClick = {
                                draft = draft.copy(category = null)
                                categoryMenuExpanded = false
                            }
                        )
                        TransactionCategory.entries.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.displayName) },
                                onClick = {
                                    draft = draft.copy(category = category)
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.minimumAmount?.toString().orEmpty(),
                        onValueChange = { draft = draft.copy(minimumAmount = it.toDoubleOrNull()) },
                        label = { Text("Minimum ₹") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draft.maximumAmount?.toString().orEmpty(),
                        onValueChange = { draft = draft.copy(maximumAmount = it.toDoubleOrNull()) },
                        label = { Text("Maximum ₹") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { draft = TransactionExplorerFilters() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Reset") }
                    Button(
                        onClick = {
                            viewModel.onExplorerFiltersChanged(draft)
                            showFilters = false
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Apply filters") }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    selectedItem?.let { item ->
        ModalBottomSheet(onDismissRequest = { selectedItem = null }) {
            TransactionDetailsScreen(
                item = item,
                viewModel = viewModel,
                snackbarHostState = snackbarHostState,
                onOpenRuleBuilder = onOpenRuleBuilder,
                onSelectSimilar = { selectedItem = it },
                onBack = { selectedItem = null },
                onSave = { updatedItem, scope ->
                    selectedItem = updatedItem
                    when (scope) {
                        CategoryChangeScope.RECEIVER_TRANSACTIONS ->
                            viewModel.updateTransaction(updatedItem, applyToReceiverTransactions = true)
                        CategoryChangeScope.UPI_TRANSACTIONS ->
                            viewModel.updateTransaction(updatedItem, applyToUpiTransactions = true)
                        else -> viewModel.updateTransaction(updatedItem)
                    }
                },
                onDelete = {
                    viewModel.deleteTransaction(item.id)
                    selectedItem = null
                }
            )
        }
    }
    transactionForCategoryEdit?.let { item ->
        ChangeTransactionCategoryDialog(
            item = item,
            onDismiss = { transactionForCategoryEdit = null },
            onSave = {
                viewModel.updateTransaction(it)
                transactionForCategoryEdit = null
            }
        )
    }
}

@Composable
private fun LedgerTransactionList(
    transactions: List<TransactionItem>,
    listState: LazyListState,
    totalsEligibleIds: Set<Long>,
    onChangeCategory: (TransactionItem) -> Unit,
    onIgnoreFromTotals: (Long, Boolean) -> Unit,
    onOpenTransaction: (TransactionItem) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onCreateRule: (TransactionItem) -> Unit,
    onMarkReviewed: (TransactionItem) -> Unit,
    sortInitial: String,
    onViewAll: (() -> Unit)? = null,
    limitToTwenty: Boolean = true
) {
    var sortByAmount by rememberSaveable { mutableStateOf(sortInitial == "Amount") }
    var showSortMenu by remember { mutableStateOf(false) }
    val dateLabel = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
    val grouped = remember(transactions, sortByAmount) {
        val groups = transactions.groupBy { transaction ->
            Calendar.getInstance().apply {
                timeInMillis = transaction.dateMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val entries = groups.entries.map { entry ->
            val rows = if (sortByAmount) {
                entry.value.sortedByDescending { it.amount }
            } else {
                entry.value.sortedByDescending { it.dateMillis }
            }
            entry.key to rows
        }
        if (sortByAmount) {
            entries.sortedByDescending { (_, rows) -> rows.maxOfOrNull { it.amount } ?: 0.0 }
        } else {
            entries.sortedByDescending { it.first }
        }
    }
    val limitedGrouped = remember(grouped, limitToTwenty) {
        if (!limitToTwenty) return@remember grouped
        var remaining = 20
        buildList {
            grouped.forEach { (day, dayTransactions) ->
                if (remaining > 0) {
                    val takeCount = remaining.coerceAtMost(dayTransactions.size)
                    add(day to dayTransactions.take(takeCount))
                    remaining -= takeCount
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = 72.dp)
    ) {
        item(key = "transactions-title") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Transactions (${transactions.size})",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Box {
                    TextButton(onClick = { showSortMenu = true }) {
                        Text(if (sortByAmount) "Amount" else "Latest")
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        listOf("Latest", "Amount").forEach { sort ->
                            DropdownMenuItem(
                                text = { Text(sort) },
                                onClick = {
                                    sortByAmount = sort == "Amount"
                                    showSortMenu = false
                                }
                            )
                        }
                        if (onViewAll != null) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("View all transactions") },
                                onClick = {
                                    showSortMenu = false
                                    onViewAll()
                                }
                            )
                        }
                    }
                }
            }
        }
        if (grouped.isEmpty()) {
            item {
                Text(
                    "No matching transactions found.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        limitedGrouped.forEach { (dayMillis, dayTransactions) ->
            stickyHeader(key = "transaction-day-$dayMillis") {
                val eligibleDayTransactions = dayTransactions.filter { it.id in totalsEligibleIds }
                val dayNet = eligibleDayTransactions
                    .filter { it.type.isCredit }
                    .sumOf { it.amount } - eligibleDayTransactions
                    .filter { it.type == TransactionType.DEBIT }
                    .sumOf { it.amount }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            ledgerRelativeDayLabel(dayMillis, dateLabel),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            formatTotalAmount(dayNet),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = LocalLedgerMonoFontFamily.current,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
            items(dayTransactions, key = { it.id }) { item ->
                LedgerTransactionRow(
                    item = item,
                    onOpen = { onOpenTransaction(item) },
                    onChangeCategory = { onChangeCategory(item) },
                    onDelete = { onDeleteTransaction(item.id) },
                    onCreateRule = { onCreateRule(item) },
                    onMarkReviewed = { onMarkReviewed(item) },
                    onIgnoreFromTotals = { onIgnoreFromTotals(item.id, !item.isExcludedFromTotals) }
                )
            }
        }
        if (transactions.size > 20) {
            item(key = "view-all-transactions") {
                TextButton(
                    onClick = { onViewAll?.invoke() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View all transactions")
                }
            }
        }
    }
}

@Composable
private fun LedgerTransactionRow(
    item: TransactionItem,
    onOpen: () -> Unit,
    onChangeCategory: () -> Unit,
    onDelete: () -> Unit,
    onCreateRule: () -> Unit,
    onMarkReviewed: () -> Unit,
    onIgnoreFromTotals: () -> Unit
) {
    var revealedAction by remember(item.id) { mutableStateOf(0) }
    var showActions by remember(item.id) { mutableStateOf(false) }
    var confirmDelete by remember(item.id) { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current
    val rowOffset by animateDpAsState(
        targetValue = when (revealedAction) {
            -1 -> (-220).dp
            1 -> 220.dp
            else -> 0.dp
        },
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 100),
        label = "ledgerRowSwipe"
    )
    val name = item.displayName
    val timeLabel = remember(item.dateMillis) {
        SimpleDateFormat("hh:mm a", Locale.getDefault())
            .format(Date(item.dateMillis))
            .lowercase(Locale.getDefault())
    }
    val transactionIcon = when {
        item.bankName.isNotBlank() -> Icons.Default.AccountBalance
        item.category == TransactionCategory.TRAVEL_TRANSPORT ||
            item.category == TransactionCategory.LOCAL_TRAVEL ||
            item.category == TransactionCategory.AUTO_FARE -> Icons.Default.DirectionsSubway
        item.category == TransactionCategory.RENT ||
            item.category == TransactionCategory.HOUSEHOLD_EXPENSES -> Icons.Default.Apartment
        item.category == TransactionCategory.OTHERS -> Icons.Default.Person
        else -> Icons.Default.Category
    }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        if (revealedAction == 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TextButton(onClick = { confirmDelete = true; revealedAction = 0 }) { Text("Delete") }
                TextButton(onClick = { onMarkReviewed(); revealedAction = 0 }) { Text("Mark reviewed") }
                TextButton(onClick = { onOpen(); revealedAction = 0 }) { Text("Add note") }
            }
        }
        if (revealedAction == -1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TextButton(onClick = { onOpen(); revealedAction = 0 }) { Text("Edit") }
                TextButton(onClick = { onChangeCategory(); revealedAction = 0 }) { Text("Category") }
                TextButton(onClick = { onCreateRule(); revealedAction = 0 }) { Text("Create rule") }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(x = rowOffset)
                .border(
                    BorderStroke(
                        1.dp,
                        if (item.type == TransactionType.CREDIT)
                            MaterialTheme.colorScheme.outline
                        else
                            MaterialTheme.colorScheme.outlineVariant
                    ),
                    RoundedCornerShape(12.dp)
                )
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                .pointerInput(item.id) {
                    var drag = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, amount -> drag += amount },
                        onDragEnd = {
                            val threshold = 40.dp.toPx()
                            when {
                                drag < -threshold -> revealedAction = -1
                                drag > threshold -> revealedAction = 1
                                else -> revealedAction = 0
                            }
                            drag = 0f
                        },
                        onDragCancel = { drag = 0f }
                    )
                }
                .combinedClickable(
                    onClick = {
                        if (revealedAction != 0) revealedAction = 0
                        else onOpen()
                    },
                    onDoubleClick = onOpen,
                    onLongClick = { showActions = true }
                )
                .heightIn(min = 60.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(4.dp)
                    )
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(4.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = transactionIcon,
                    contentDescription = "${item.category.displayName} transaction",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        item.category.displayName,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(4.dp)
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.isExcludedFromTotals) {
                        Text(
                            "Ignored",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    MoneyFormatter.format(
                        if (item.type == TransactionType.DEBIT) -kotlin.math.abs(item.amount)
                        else kotlin.math.abs(item.amount)
                    ),
                    fontFamily = LocalLedgerMonoFontFamily.current,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
        if (showActions) {
            AlertDialog(
                onDismissRequest = { showActions = false },
                title = { Text(item.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                text = {
                    Column {
                        TextButton(onClick = { showActions = false; onOpen() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Edit transaction")
                        }
                        TextButton(onClick = { showActions = false; onChangeCategory() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Change category")
                        }
                        TextButton(onClick = { showActions = false; onCreateRule() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Create rule")
                        }
                        TextButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(item.utrNumber))
                                showActions = false
                            },
                            enabled = item.utrNumber.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Copy UTR") }
                        TextButton(
                            onClick = { showActions = false; confirmDelete = true },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Delete") }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showActions = false }) { Text("Close") }
                }
            )
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete transaction?") },
                text = { Text("This transaction will be removed from your ledger.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDelete = false
                            onDelete()
                        }
                    ) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                }
            )
        }
    }
}

private fun ledgerRelativeDayLabel(
    dayMillis: Long,
    dateFormat: SimpleDateFormat
): String {
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return when (dayMillis) {
        today -> "Today"
        today - 24L * 60L * 60L * 1000L -> "Yesterday"
        else -> dateFormat.format(Date(dayMillis))
    }
}

private fun monogram(name: String): String {
    val initials = name.trim().split(Regex("\\s+")).filter(String::isNotBlank).take(2)
    return initials.joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "?" }
}

@Composable
private fun AllTransactionsPage(
    transactions: List<TransactionItem>,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenTransaction: (TransactionItem) -> Unit,
    onDeleteTransaction: (Long) -> Unit
) {
    val dateFormat = remember {
        SimpleDateFormat("EEE, dd MMM yyyy · hh:mm a", Locale.getDefault())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to journal")
            }
            Text(
                text = "ALL TRANSACTIONS (${transactions.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        TransactionListContent(
            transactions = transactions,
            listState = listState,
            dateFormat = dateFormat,
            emptyMessage = "No matching transactions found.",
            onOpenTransaction = onOpenTransaction,
            onDeleteTransaction = onDeleteTransaction
        )
    }
}

@Composable
private fun CategoryTransactionsPage(
    category: TransactionCategory,
    transactions: List<TransactionItem>,
    viewModel: LedgerViewModel,
    snackbarHostState: SnackbarHostState,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenTransaction: (TransactionItem) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onOpenRuleBuilder: () -> Unit,
    onSaveCategory: (TransactionItem, CategoryChangeScope) -> Unit
) {
    val dateFormat = remember {
        SimpleDateFormat("EEE, dd MMM yyyy · hh:mm a", Locale.getDefault())
    }
    var transactionForCategoryEdit by remember { mutableStateOf<TransactionItem?>(null) }
    var pendingCategoryChange by remember { mutableStateOf<TransactionItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to journal")
            }
            Column {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${transactions.size} MATCHING TRANSACTIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TransactionListContent(
            transactions = transactions,
            listState = listState,
            dateFormat = dateFormat,
            emptyMessage = "No transactions remain in this category.",
            onOpenTransaction = onOpenTransaction,
            onDeleteTransaction = onDeleteTransaction,
            onChangeCategory = { transactionForCategoryEdit = it }
        )
    }

    transactionForCategoryEdit?.let { item ->
        ChangeTransactionCategoryDialog(
            item = item,
            onDismiss = { transactionForCategoryEdit = null },
            onSave = {
                if (it.category == item.category) {
                    onSaveCategory(it, CategoryChangeScope.THIS_TRANSACTION)
                } else {
                    pendingCategoryChange = it
                }
                transactionForCategoryEdit = null
            }
        )
    }

    CategoryUpdatedFlow(
        item = pendingCategoryChange,
        viewModel = viewModel,
        onOpenRuleBuilder = onOpenRuleBuilder,
        onDismiss = { pendingCategoryChange = null },
        onApplyCategory = { changedItem, scope ->
            onSaveCategory(changedItem, scope)
            pendingCategoryChange = null
        }
    )
}

@Composable
private fun TransactionListContent(
    transactions: List<TransactionItem>,
    listState: LazyListState,
    dateFormat: SimpleDateFormat,
    emptyMessage: String,
    onOpenTransaction: (TransactionItem) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onChangeCategory: ((TransactionItem) -> Unit)? = null
) {
    if (transactions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = 72.dp)
        ) {
            items(transactions, key = { it.id }) { item ->
                var actionsRevealed by remember(item.id) { mutableStateOf(false) }
                val cardOffset by animateDpAsState(
                    targetValue = if (actionsRevealed) (-132).dp else 0.dp,
                    label = "transactionSwipeActions"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                actionsRevealed = false
                                onOpenTransaction(item)
                            },
                            modifier = Modifier.size(60.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open ${item.displayName}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                actionsRevealed = false
                                onDeleteTransaction(item.id)
                            },
                            modifier = Modifier.size(60.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete ${item.displayName}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                EInkCard(
                    modifier = Modifier
                        .offset(x = cardOffset)
                        .pointerInput(item.id) {
                            var dragAmount = 0f
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, amount -> dragAmount += amount },
                                onDragEnd = {
                                    if (dragAmount < -36f) {
                                        actionsRevealed = true
                                    } else if (dragAmount > 36f) {
                                        actionsRevealed = false
                                    }
                                    dragAmount = 0f
                                },
                                onDragCancel = { dragAmount = 0f }
                            )
                        }
                        .clickable {
                            if (actionsRevealed) actionsRevealed = false
                            else onOpenTransaction(item)
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryPill(item.category.displayName)
                                Text(
                                    text = dateFormat.format(Date(item.dateMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            if (onChangeCategory != null) {
                                TextButton(onClick = { onChangeCategory(item) }) {
                                    Text("CHANGE CATEGORY")
                                }
                            }
                            if (item.isCreditCardStatement()) {
                                Text(
                                    text = "CREDIT CARD STATEMENT · EXCLUDED FROM TOTALS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.categoryConfidence == com.example.spendtracker.domain.model.CategoryConfidence.LOW) {
                                Text(
                                    text = "CATEGORY NEEDS REVIEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                text = "CATEGORY CONFIDENCE · ${item.categoryConfidenceScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (item.isRecurring) {
                                Text(
                                    text = "RECURRING EXPENSE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.accountNumber.isNotBlank()) {
                                Text(
                                    text = "A/C ${maskAccount(item.accountNumber)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.upiId.isNotBlank()) {
                                Text(
                                    text = "UPI ID ${maskUpiId(item.upiId)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.transactionKind != TransactionKind.OTHER) {
                                Text(
                                    text = item.transactionKind.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.source.name != "SMS" && item.description.isNotBlank() && item.description != item.merchant) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (item.type.isCredit) {
                                    "+${com.example.spendtracker.core.format.MoneyFormatter.format(kotlin.math.abs(item.amount))}"
                                } else {
                                    "-${com.example.spendtracker.core.format.MoneyFormatter.format(kotlin.math.abs(item.amount))}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = LocalLedgerMonoFontFamily.current,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.source.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(onClick = { onDeleteTransaction(item.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun ChangeTransactionCategoryDialog(
    item: TransactionItem,
    onDismiss: () -> Unit,
    onSave: (TransactionItem) -> Unit
) {
    var selectedCategory by remember(item.id) { mutableStateOf(item.category) }
    var showCategories by remember { mutableStateOf(false) }
    val categories = if (item.type == TransactionType.DEBIT) {
        TransactionCategory.defaultExpenseList()
    } else {
        TransactionCategory.defaultIncomeList()
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Change Category", style = MaterialTheme.typography.titleLarge)
                Text(item.displayName, style = MaterialTheme.typography.bodyMedium)
                Box {
                    TextButton(onClick = { showCategories = true }) {
                        Text(selectedCategory.displayName)
                    }
                    DropdownMenu(
                        expanded = showCategories,
                        onDismissRequest = { showCategories = false }
                    ) {
                        categories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category.displayName) },
                                onClick = {
                                    selectedCategory = category
                                    showCategories = false
                                }
                            )
                        }
                    }
                }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("CANCEL") }
                TextButton(
                    onClick = {
                        onSave(
                            item.copy(
                                category = selectedCategory,
                                categoryConfidence = if (selectedCategory != item.category) {
                                    CategoryConfidence.HIGH
                                } else {
                                    item.categoryConfidence
                                },
                                categoryConfidenceScore = if (selectedCategory != item.category) {
                                    100
                                } else {
                                    item.categoryConfidenceScore
                                }
                            )
                        )
                    }
                ) { Text("SAVE") }
            }
        }
    }
}

@Composable
private fun DateFilterDropdown(
    selectedLabel: String,
    options: List<Pair<String, Int?>>,
    onSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        TextButton(onClick = { expanded = true }) {
            Text(selectedLabel, maxLines = 1)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (label, value) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onSelected(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

private data class PeriodFilterOption(
    val label: String,
    val year: Int?,
    val month: Int?
)

@Composable
private fun PeriodFilterDropdown(
    selectedLabel: String,
    options: List<PeriodFilterOption>,
    onSelected: (PeriodFilterOption) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { expanded = true },
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RectangleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(selectedLabel, modifier = Modifier.weight(1f), maxLines = 1)
        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Choose month and year")
    }
    if (expanded) {
        ModalBottomSheet(
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Choose month and year", style = MaterialTheme.typography.titleLarge)
                LazyColumn(
                    modifier = Modifier.heightIn(max = 480.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(
                        options.distinctBy { it.year to it.month },
                        key = { it.label }
                    ) { option ->
                        TextButton(
                            onClick = {
                                onSelected(option)
                                expanded = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                option.label,
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateRangeButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(label, maxLines = 1)
    }
}

@Composable
private fun CategoryUpdatedFlow(
    item: TransactionItem?,
    viewModel: LedgerViewModel,
    onOpenRuleBuilder: () -> Unit,
    onDismiss: () -> Unit,
    onApplyCategory: (TransactionItem, CategoryChangeScope) -> Unit
) {
    val transaction = item ?: return
    var selectedScope by remember(transaction.id) {
        mutableStateOf(CategoryChangeScope.THIS_TRANSACTION)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text("Apply category to", style = MaterialTheme.typography.titleLarge)
            CategoryScopeOption(
                label = "This Transaction",
                selected = selectedScope == CategoryChangeScope.THIS_TRANSACTION,
                onClick = { selectedScope = CategoryChangeScope.THIS_TRANSACTION }
            )
            CategoryScopeOption(
                label = "Receiver",
                selected = selectedScope == CategoryChangeScope.RECEIVER_TRANSACTIONS,
                enabled = transaction.receiverName.isNotBlank(),
                onClick = { selectedScope = CategoryChangeScope.RECEIVER_TRANSACTIONS }
            )
            CategoryScopeOption(
                label = "UPI ID",
                selected = selectedScope == CategoryChangeScope.UPI_TRANSACTIONS,
                enabled = transaction.upiId.isNotBlank(),
                onClick = { selectedScope = CategoryChangeScope.UPI_TRANSACTIONS }
            )
            CategoryScopeOption(
                label = "Create Rule",
                selected = selectedScope == CategoryChangeScope.CREATE_RULE,
                onClick = { selectedScope = CategoryChangeScope.CREATE_RULE }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("CANCEL") }
                TextButton(
                    onClick = {
                        if (selectedScope == CategoryChangeScope.CREATE_RULE) {
                            val keyword = transaction.merchant.ifBlank {
                                transaction.receiverName.ifBlank { transaction.description }
                            }.trim()
                            onApplyCategory(transaction, CategoryChangeScope.THIS_TRANSACTION)
                            viewModel.requestRuleDraft(
                                TransactionRule(
                                    name = "Category: ${transaction.category.displayName}",
                                    type = TransactionRuleType.SMS_CONTAINS_TEXT,
                                    matchValue = keyword,
                                    category = transaction.category,
                                    conditions = listOf(
                                        RuleCondition(
                                            TransactionRuleType.SMS_CONTAINS_TEXT,
                                            keyword
                                        )
                                    )
                                )
                            )
                            onDismiss()
                            onOpenRuleBuilder()
                        } else {
                            onApplyCategory(transaction, selectedScope)
                            onDismiss()
                        }
                    }
                ) {
                    Text(if (selectedScope == CategoryChangeScope.CREATE_RULE) "OPEN RULE BUILDER" else "APPLY")
                }
            }
        }
    }
}

@Composable
private fun CategoryScopeOption(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            enabled = enabled
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

private fun showDatePicker(
    context: android.content.Context,
    initialDateMillis: Long?,
    onSelected: (Long) -> Unit
) {
    val initialDate = Calendar.getInstance().apply {
        if (initialDateMillis != null) timeInMillis = initialDateMillis
    }
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val selectedDate = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
            }
            onSelected(selectedDate.timeInMillis)
        },
        initialDate.get(Calendar.YEAR),
        initialDate.get(Calendar.MONTH),
        initialDate.get(Calendar.DAY_OF_MONTH)
    ).show()
}

@Composable
private fun TransactionDetailsScreen(
    item: TransactionItem,
    viewModel: LedgerViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenRuleBuilder: () -> Unit,
    onSelectSimilar: (TransactionItem) -> Unit,
    onBack: () -> Unit,
    onSave: (TransactionItem, CategoryChangeScope) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var pendingCategoryChange by remember(item.id) { mutableStateOf<TransactionItem?>(null) }
    var showSimilarTransactions by remember(item.id) { mutableStateOf(false) }
    val transactionId = item.transactionId
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    val timeFormat = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 720.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to journal")
            }
            Text(
                text = "TRANSACTION DETAILS",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val details = listOf(
                        item.transactionKind.displayName,
                        "${item.type.display}: ${com.example.spendtracker.core.format.MoneyFormatter.format(item.amount)}",
                        "Bank: ${item.bankName}",
                        "Account: ${item.accountNumber}",
                        "Sender: ${item.senderName.toDisplayTitleCase()}",
                        "Receiver: ${item.receiverName.toDisplayTitleCase()}",
                        "Merchant: ${item.merchant.toDisplayTitleCase()}",
                        "Date: ${dateFormat.format(Date(item.dateMillis))} ${timeFormat.format(Date(item.dateMillis))}",
                        "Transaction ID: $transactionId",
                        "UTR: ${item.utrNumber}",
                        "UPI reference: ${item.upiReferenceNumber}",
                        "UPI ID: ${item.upiId}",
                        "Category: ${item.category.displayName}",
                        "Description: ${item.description}",
                        "Notes: ${item.notes}"
                    ).filterNot { it.endsWith(": ") }.joinToString("\n")
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, details)
                            },
                            "Share transaction"
                        )
                    )
                }
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share transaction details")
            }
        }

        Text(
            text = if (item.isCreditCardStatement()) {
                "CREDIT CARD STATEMENT · EXCLUDED FROM TOTALS"
            } else {
                "${item.type.display.uppercase()} · CONFIRMED"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = com.example.spendtracker.core.format.MoneyFormatter.format(item.amount),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

        DetailRow("Transaction Type", item.transactionKind.displayName)
        DetailRow("Credit / Debit", item.type.display)
        DetailRow("Bank Name", item.bankName)
        DetailRow("Account Number", item.accountNumber)
        DetailRow("UPI ID", item.upiId)
        DetailRow("Sender Name", item.senderName.toDisplayTitleCase())
        DetailRow("Receiver Name", item.receiverName.toDisplayTitleCase())
        DetailRow("UTR Number", item.utrNumber)
        DetailRow("UPI Reference Number", item.upiReferenceNumber)
        DetailRow("Transaction ID", transactionId)
        DetailRow("Transaction Reference", item.transactionRef.takeUnless { it == transactionId }.orEmpty())
        DetailRow("Merchant Name", item.merchant.toDisplayTitleCase())
        if (item.isRuleApplied && item.ruleName.isNotBlank()) {
            DetailRow("Category Rule", item.ruleName)
        }
        if (item.isManualCategory) {
            DetailRow("Category Source", "Manually selected")
        }
        Button(
            onClick = { showSimilarTransactions = !showSimilarTransactions },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (showSimilarTransactions) "HIDE SIMILAR TRANSACTIONS"
                else "SHOW SIMILAR TRANSACTIONS"
            )
        }
        if (showSimilarTransactions) {
            SimilarTransactionsContent(
                item = item,
                transactions = viewModel.allTransactions,
                viewModel = viewModel,
                dateFormat = dateFormat,
                onSelect = onSelectSimilar
            )
        }
        DetailRow("Transaction Date", dateFormat.format(Date(item.dateMillis)))
        DetailRow("Transaction Time", timeFormat.format(Date(item.dateMillis)))
        DetailRow("Category", item.category.displayName)
        DetailRow(
            "Category Confidence",
            "${item.categoryConfidenceScore}% (${item.categoryConfidence.name.lowercase().replaceFirstChar(Char::uppercase)})"
        )
        DetailRow("Recurring", if (item.isRecurring) "Yes" else "No")
        DetailRow("Notes", item.notes)
        DetailRow("Remarks / Description", item.description)
        DetailRow("SMS Sender ID", item.smsSenderId)
        DetailRow("Balance After Transaction", item.balanceAfterTransaction?.let {
            com.example.spendtracker.core.format.MoneyFormatter.format(it)
        }.orEmpty())
        DetailRow("Receipt Image", item.receiptImageUri)
        if (item.receiptLineItems.isNotEmpty()) {
            Text(
                text = "RECEIPT LINE ITEMS",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            item.receiptLineItems.forEach { lineItem ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = lineItem.description,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = com.example.spendtracker.core.format.MoneyFormatter.format(lineItem.amount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = LocalLedgerMonoFontFamily.current
                    )
                }
            }
        }
        DetailRow("Original SMS Message", item.originalSms)

        if (item.receiptImageUri.isNotBlank()) {
            TextButton(
                onClick = {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(item.receiptImageUri), "image/*")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    )
                }
            ) {
                Text("OPEN RECEIPT IMAGE")
            }
        }

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CopyButton("TRANSACTION ID", transactionId, clipboard::setText)
                CopyButton("UTR", item.utrNumber, clipboard::setText)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CopyButton("UPI ID", item.upiId, clipboard::setText)
                CopyButton("UPI REFERENCE", item.upiReferenceNumber, clipboard::setText)
            }
        }
        Button(onClick = { showEditDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("EDIT TRANSACTION")
        }
        TextButton(
            onClick = { showHistoryDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("VIEW RECONCILIATION HISTORY")
        }
        TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
            Text("DELETE TRANSACTION", color = MaterialTheme.colorScheme.error)
        }
    }

    if (showEditDialog) {
        EditTransactionDialog(
            item = item,
            onDismiss = { showEditDialog = false },
            onSave = { updatedItem ->
                if (updatedItem.category != item.category) {
                    pendingCategoryChange = updatedItem
                } else {
                    onSave(updatedItem, CategoryChangeScope.THIS_TRANSACTION)
                }
                showEditDialog = false
            }
        )
    }

    CategoryUpdatedFlow(
        item = pendingCategoryChange,
        viewModel = viewModel,
        onOpenRuleBuilder = onOpenRuleBuilder,
        onDismiss = { pendingCategoryChange = null },
        onApplyCategory = { updatedItem, scope ->
            onSave(updatedItem, scope)
            pendingCategoryChange = null
        }
    )

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Reconciliation History") },
            text = { Text("No reconciliation history is recorded for this transaction.") },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("CLOSE") }
            },
            shape = RectangleShape
        )
    }
}

@Composable
private fun SimilarTransactionsContent(
    item: TransactionItem,
    transactions: kotlinx.coroutines.flow.StateFlow<List<TransactionItem>>,
    viewModel: LedgerViewModel,
    dateFormat: SimpleDateFormat,
    onSelect: (TransactionItem) -> Unit
) {
    val allTransactions by transactions.collectAsStateWithLifecycle()
    var matches by remember(item.id) {
        mutableStateOf<List<SimilarTransactionMatch>?>(null)
    }

    LaunchedEffect(item.id, allTransactions) {
        matches = withContext(Dispatchers.Default) {
            TransactionSimilarity.rankSimilarTransactions(item, allTransactions)
        }
    }

    val similarMatches = matches
    if (similarMatches == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        }
        return
    }

    val similarTransactions = similarMatches.map { it.transaction }
    Text(
        text = "Similar transactions (${similarMatches.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold
    )
    Text(
        text = "Scored by receiver, UPI ID, merchant, category, amount, date pattern and frequency.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    TransactionTotalsSummary(
        totals = LedgerTotalsEngine.calculate(
            similarTransactions,
            viewModel.totalsEligibleTransactionIds.value
        )
    )
    if (similarMatches.isEmpty()) {
        Text("No similar transactions found.")
    } else {
        similarMatches.forEach { match ->
            val similar = match.transaction
            EInkCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clickable { onSelect(similar) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = listOf(
                                similar.senderName,
                                similar.receiverName,
                                similar.merchant
                            ).filter(String::isNotBlank).distinct().joinToString(" · "),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${dateFormat.format(Date(similar.dateMillis))} · ${similar.category.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${match.scorePercentage}% match",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (similar.type.isCredit) {
                                "+${MoneyFormatter.format(kotlin.math.abs(similar.amount))}"
                            } else {
                                "-${MoneyFormatter.format(kotlin.math.abs(similar.amount))}"
                            },
                            fontFamily = LocalLedgerMonoFontFamily.current
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    if (value.isBlank()) return
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CopyButton(
    label: String,
    value: String,
    copy: (AnnotatedString) -> Unit
) {
    if (value.isBlank()) return
    TextButton(onClick = { copy(AnnotatedString(value)) }) {
        Text("COPY $label", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun EditTransactionDialog(
    item: TransactionItem,
    onDismiss: () -> Unit,
    onSave: (TransactionItem) -> Unit
) {
    var merchant by remember(item.id) { mutableStateOf(item.merchant) }
    var amount by remember(item.id) { mutableStateOf(item.amount.toString()) }
    var description by remember(item.id) { mutableStateOf(item.description) }
    var notes by remember(item.id) { mutableStateOf(item.notes) }
    var category by remember(item.id) { mutableStateOf(item.category) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf(false) }
    val categories = if (item.type == TransactionType.DEBIT) {
        TransactionCategory.defaultExpenseList()
    } else {
        TransactionCategory.defaultIncomeList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = merchant, onValueChange = { merchant = it }, label = { Text("Merchant") })
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount") })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                Box {
                    TextButton(onClick = { showCategoryMenu = true }) {
                        Text("CATEGORY: ${category.displayName}")
                    }
                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false }
                    ) {
                        categories.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.displayName) },
                                onClick = {
                                    category = option
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }
                if (validationError) {
                    Text(
                        "Enter a valid amount greater than zero.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedAmount = amount.toDoubleOrNull()
                    if (parsedAmount == null || !parsedAmount.isFinite() || parsedAmount <= 0.0 ||
                        parsedAmount > 100_000_000.0 || merchant.isBlank()
                    ) {
                        validationError = true
                    } else {
                        onSave(
                            item.copy(
                                amount = parsedAmount,
                                merchant = merchant,
                                description = description,
                                notes = notes,
                                category = category,
                                categoryConfidence = if (category != item.category) {
                                    CategoryConfidence.HIGH
                                } else {
                                    item.categoryConfidence
                                },
                                categoryConfidenceScore = if (category != item.category) {
                                    100
                                } else {
                                    item.categoryConfidenceScore
                                }
                            )
                        )
                    }
                }
            ) {
                Text("SAVE")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } },
        shape = RectangleShape
    )
}

@Composable
private fun TransactionTotalsSummary(
    totals: LedgerTotals
) {
    EInkCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TotalsColumn("Debit", totals.debit, Modifier.weight(1f))
                TotalsColumn("Credit", totals.credit, Modifier.weight(1f))
                TotalsColumn("Net", totals.net, Modifier.weight(1f), endAligned = true)
            }
            if (totals.verificationCount > 0) {
                Text(
                    "Excludes ${totals.verificationCount} verification transactions",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CategoryAllocationCard(
    segments: List<CategoryAllocationSegment>,
    categories: List<com.example.spendtracker.domain.model.CategoryAllocationInput>,
    total: Double,
    onCategoryClick: (TransactionCategory?) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showAllCategories by rememberSaveable { mutableStateOf(false) }
    var tooltipSegment by remember { mutableStateOf<CategoryAllocationSegment?>(null) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "categoryAllocationChevron"
    )
    EInkCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Category allocation",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    formatTotalAmount(total),
                    fontFamily = LocalLedgerMonoFontFamily.current,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse category allocation" else "Expand category allocation",
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            if (total <= 0.0 || segments.isEmpty()) {
                Text(
                    "No spending in this period",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StackedBar(emptyList(), modifier = Modifier.height(40.dp))
            } else {
                StackedBar(
                    segments = segments,
                    modifier = Modifier.height(40.dp),
                    onSegmentTap = { segment ->
                        if (segment.category == null) {
                            expanded = true
                        } else {
                            onCategoryClick(segment.category)
                        }
                    },
                    onSegmentLongPress = { tooltipSegment = it }
                )

                segments.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { segment ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 40.dp)
                                    .combinedClickable(
                                        onClick = {
                                        if (segment.category == null) expanded = true
                                        else onCategoryClick(segment.category)
                                        },
                                        onLongClick = { tooltipSegment = segment }
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                CategoryPatternSwatch(segment.pattern)
                                Text(
                                    segment.label,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                                Text(
                                    "${segment.percentage.toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = LocalLedgerMonoFontFamily.current
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            tooltipSegment?.let { segment ->
                ChartTooltip(
                    title = segment.label,
                    amount = segment.amount,
                    count = segment.count,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { tooltipSegment = null }
                )
            }

            if (expanded && categories.isNotEmpty()) {
                androidx.compose.material3.HorizontalDivider()
                val ranked = categories.sortedByDescending { it.amount }
                val visible = if (showAllCategories) ranked else ranked.take(8)
                val maximum = ranked.maxOfOrNull { it.amount } ?: 0.0
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    visible.forEach { entry ->
                        val pattern = com.example.spendtracker.domain.model.CategoryPatternRegistry
                            .patternFor(entry.category)
                        HorizontalBarRow(
                            label = entry.category.displayName,
                            amount = entry.amount,
                            percentage = if (maximum > 0) entry.amount / maximum else 0.0,
                            pattern = pattern,
                            onTap = { onCategoryClick(entry.category) },
                            onLongPress = {
                                tooltipSegment = CategoryAllocationSegment(
                                    category = entry.category,
                                    label = entry.category.displayName,
                                    amount = entry.amount,
                                    count = entry.count,
                                    percentage = if (total > 0.0) entry.amount / total * 100.0 else 0.0,
                                    pattern = pattern
                                )
                            }
                        )
                    }
                }
                if (ranked.size > 8) {
                    TextButton(onClick = { showAllCategories = !showAllCategories }) {
                        Text(if (showAllCategories) "Show less" else "Show all")
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalsColumn(
    label: String,
    amount: Double,
    modifier: Modifier = Modifier,
    endAligned: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (endAligned) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(
            formatTotalAmount(amount),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleSmall,
            fontFamily = LocalLedgerMonoFontFamily.current,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatTotalAmount(amount: Double): String =
    com.example.spendtracker.core.format.MoneyFormatter.format(amount)

private fun maskAccount(accountNumber: String): String {
    val digits = accountNumber.filter(Char::isDigit).takeLast(4)
    return "XXXX${digits}"
}

private fun maskUpiId(upiId: String): String {
    val domain = upiId.substringAfter("@", "")
    return if (domain.isBlank()) "xxxxxx" else "xxxxxx@$domain"
}

@Composable
private fun FilterChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .border(
                BorderStroke(
                    1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                RectangleShape
            )
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                RectangleShape
            )
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}
