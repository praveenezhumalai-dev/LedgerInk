@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.spendtracker.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spendtracker.core.theme.LocalLedgerMonoFontFamily
import com.example.spendtracker.domain.model.DebtPayment
import com.example.spendtracker.core.format.MoneyFormatter
import com.example.spendtracker.domain.model.DebtRecord
import com.example.spendtracker.domain.model.DebtReminderTiming
import com.example.spendtracker.domain.model.DebtStatus
import com.example.spendtracker.domain.model.DebtSummary
import com.example.spendtracker.domain.model.DebtType
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.EInkScreenHeader
import com.example.spendtracker.presentation.components.EInkSelectionChip
import com.example.spendtracker.presentation.components.EInkSectionHeader
import com.example.spendtracker.domain.model.DebtSortOrder
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun LentBorrowedScreen(viewModel: LedgerViewModel) {
    val records by viewModel.debtRecords.collectAsState()
    val visibleRecords by viewModel.visibleDebtRecords.collectAsState()
    val summary by viewModel.debtSummary.collectAsState()
    val selectedType by viewModel.selectedDebtType.collectAsState()
    val query by viewModel.debtSearchQuery.collectAsState()
    val statusFilter by viewModel.debtStatusFilter.collectAsState()
    val sortOrder by viewModel.debtSortOrder.collectAsState()
    val notificationCenterRequested by viewModel.notificationCenterRequested.collectAsState()
    val requestedDebtEntryType by viewModel.requestedDebtEntryType.collectAsState()
    val requestedDebtRecordId by viewModel.requestedDebtRecordId.collectAsState()
    val lastImportedTransactionCount by viewModel.lastImportedTransactionCount.collectAsState()
    val lastNewTransactionsAt by viewModel.lastNewTransactionsAt.collectAsState()
    val lastBankBalanceRemovedAt by viewModel.lastBankBalanceRemovedAt.collectAsState()
    val lastBankBalanceRemovedName by viewModel.lastBankBalanceRemovedName.collectAsState()
    val ledgerSummary by viewModel.summary.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val rules by viewModel.transactionRules.collectAsState()
    val lastSyncedAt by viewModel.lastSyncedAt.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val moneyFormat = remember { MoneyFormatter.create() }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val listState = rememberLazyListState()
    var selectedRecordId by rememberSaveable { mutableStateOf<Long?>(null) }
    var formRecord by remember { mutableStateOf<DebtRecord?>(null) }
    var formType by remember { mutableStateOf(DebtType.LENT) }
    var showForm by remember { mutableStateOf(false) }
    var showPaymentFor by remember { mutableStateOf<DebtRecord?>(null) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshDebtStatuses()
    }
    LaunchedEffect(notificationCenterRequested) {
        if (notificationCenterRequested) {
            viewModel.markNotificationCenterViewed()
            showNotifications = true
            viewModel.clearNotificationCenterRequest()
        }
    }
    LaunchedEffect(requestedDebtEntryType) {
        requestedDebtEntryType?.let { type ->
            formType = type
            formRecord = null
            showForm = true
            viewModel.clearDebtEntryRequest()
        }
    }
    LaunchedEffect(requestedDebtRecordId, records) {
        requestedDebtRecordId?.let { id ->
            if (records.any { it.id == id }) {
                selectedRecordId = id
                viewModel.clearDebtRecordRequest()
            }
        }
    }

    val selectedRecord = records.firstOrNull { it.id == selectedRecordId }
    BackHandler(enabled = selectedRecordId != null) {
        selectedRecordId = null
    }

    if (selectedRecord != null) {
        DebtDetailScreen(
            record = selectedRecord,
            viewModel = viewModel,
            moneyFormat = moneyFormat,
            dateFormat = dateFormat,
            onBack = { selectedRecordId = null },
            onRecordPayment = { showPaymentFor = selectedRecord },
            onEdit = {
                formRecord = selectedRecord
                formType = selectedRecord.type
                showForm = true
            },
            onMarkSettled = {
                scope.launch {
                    runDebtAction(context) { viewModel.markDebtSettled(selectedRecord) }
                }
            },
            onDelete = {
                scope.launch {
                    try {
                        viewModel.deleteDebtRecord(selectedRecord.id)
                        selectedRecordId = null
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        showDebtError(context, exception)
                    }
                }
            }
        )
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                state = listState,
                contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "debt-screen-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EInkScreenHeader(
                            title = "Lending",
                            subtitle = "Lent and borrowed records",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item(key = "debt-summary") {
                    DebtSummaryGrid(summary, moneyFormat)
                }

                item(key = "debt-type-tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.onSurface,
                                RoundedCornerShape(4.dp)
                            )
                    ) {
                        DebtType.values().forEachIndexed { index, type ->
                            val selected = selectedType == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .clickable { viewModel.selectDebtType(type) }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (type == DebtType.LENT) "Lent" else "Borrowed",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.surface
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (index < DebtType.values().lastIndex) {
                                Box(
                                    Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                            }
                        }
                    }
                }

                item(key = "debt-search") {
                    OutlinedTextField(
                        value = query,
                        onValueChange = viewModel::onDebtSearchChanged,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Search name, phone, amount or notes") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        shape = RoundedCornerShape(6.dp)
                    )
                }

                item(key = "debt-filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DebtStatusFilter.entries.forEach { filter ->
                            val count = records.count {
                                it.type == selectedType &&
                                    (filter.status == null || it.status == filter.status)
                            }
                            EInkSelectionChip(
                                label = "${filter.label} ($count)",
                                selected = statusFilter == filter.status,
                                onClick = { viewModel.onDebtStatusFilterChanged(filter.status) }
                            )
                        }
                    }
                }

                item(key = "debt-sort") {
                    Box {
                        TextButton(onClick = { sortMenuExpanded = true }) {
                            Text("Sort: ${sortOrder.label()}")
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            DebtSortOrder.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label()) },
                                    onClick = {
                                        viewModel.onDebtSortChanged(option)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (visibleRecords.isEmpty()) {
                    item(key = "debt-empty") {
                        LendingEmptyState(
                            type = selectedType,
                            isFilteredEmpty = records.any { it.type == selectedType }
                        )
                    }
                } else {
                    items(visibleRecords, key = { "debt-${it.id}" }) { record ->
                        DebtRecordCard(
                            record = record,
                            moneyFormat = moneyFormat,
                            dateFormat = dateFormat,
                            onClick = { selectedRecordId = record.id }
                        )
                    }
                }
            }

            FloatingActionButton(
                onClick = { showAddMenu = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .size(56.dp)
                    .border(
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        CircleShape
                    ),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface,
                elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    focusedElevation = 0.dp,
                    hoveredElevation = 0.dp
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add lending record")
            }
        }
    }

    if (showAddMenu) {
        ModalBottomSheet(onDismissRequest = { showAddMenu = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Add a record", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                listOf(DebtType.LENT to "Lent Money", DebtType.BORROWED to "Borrowed Money")
                    .forEach { (type, label) ->
                        EInkCard(
                            modifier = Modifier.clickable {
                                showAddMenu = false
                                formType = type
                                formRecord = null
                                showForm = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    label,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
            }
        }
    }

    if (showForm) {
        DebtRecordFormDialog(
            record = formRecord,
            type = formType,
            onDismiss = { showForm = false },
            onSave = { updated ->
                scope.launch {
                    try {
                        if (formRecord == null) viewModel.saveDebtRecord(updated)
                        else viewModel.updateDebtRecord(updated)
                        showForm = false
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        showDebtError(context, exception)
                    }
                }
            }
        )
    }

    showPaymentFor?.let { record ->
        DebtPaymentDialog(
            record = record,
            onDismiss = { showPaymentFor = null },
            onSave = { payment ->
                scope.launch {
                    try {
                        viewModel.recordDebtPayment(payment)
                        showPaymentFor = null
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        showDebtError(context, exception)
                    }
                }
            }
        )
    }

    if (showNotifications) {
        DebtNotificationCenterDialog(
            records = records,
            monthlyExpense = ledgerSummary.monthlyExpense,
            budget = settings.monthlyBudget,
            rules = rules,
            lastSyncedAt = lastSyncedAt,
            lastImportedTransactionCount = lastImportedTransactionCount,
            lastNewTransactionsAt = lastNewTransactionsAt,
            lastBankBalanceRemovedAt = lastBankBalanceRemovedAt,
            lastBankBalanceRemovedName = lastBankBalanceRemovedName,
            moneyFormat = moneyFormat,
            dateFormat = dateFormat,
            onDismiss = { showNotifications = false },
            onOpenRecord = { record ->
                showNotifications = false
                selectedRecordId = record.id
            }
        )
    }
}

@Composable
private fun DebtSummaryGrid(summary: DebtSummary, moneyFormat: NumberFormat) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DebtMetricCard("YOU LENT", summary.totalLent, moneyFormat, Modifier.weight(1f))
            DebtMetricCard("YOU BORROWED", summary.totalBorrowed, moneyFormat, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DebtMetricCard("NET POSITION", summary.netPosition, moneyFormat, Modifier.weight(1f))
            DebtMetricCard("DUE THIS WEEK", summary.dueThisWeek, moneyFormat, Modifier.weight(1f))
        }
    }
}

@Composable
private fun LendingEmptyState(type: DebtType, isFilteredEmpty: Boolean) {
    val lent = type == DebtType.LENT
    val shape = RoundedCornerShape(12.dp)
    val emptyBorder = MaterialTheme.colorScheme.outline
    val title = when {
        isFilteredEmpty -> "No matching entries"
        lent -> "No lent entries yet"
        else -> "No borrowed entries yet"
    }
    val message = when {
        isFilteredEmpty -> "Try changing your search or filters."
        lent -> "Tap + to record your first loan and track due dates or partial repayments."
        else -> "Tap + to log money you borrowed so nothing slips through the cracks."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .drawBehind {
                drawRoundRect(
                    color = emptyBorder,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(7.dp.toPx(), 4.dp.toPx())
                        )
                    )
                )
            }
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    isFilteredEmpty -> Icons.Default.Search
                    lent -> Icons.Default.Handshake
                    else -> Icons.Default.AccountBalanceWallet
                },
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun DebtMetricCard(
    label: String,
    amount: Double,
    moneyFormat: NumberFormat,
    modifier: Modifier = Modifier
) {
    EInkCard(
        modifier = modifier,
        contentPadding = PaddingValues(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 0.8.sp
            )
            Text(
                text = moneyFormat.format(amount),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = LocalLedgerMonoFontFamily.current,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DebtRecordCard(
    record: DebtRecord,
    moneyFormat: NumberFormat,
    dateFormat: DateFormat,
    onClick: () -> Unit
) {
    val overdueDays = if (record.status == DebtStatus.OVERDUE && record.dueDate != null) {
        daysBetween(record.dueDate, System.currentTimeMillis())
    } else 0
    EInkCard(
        modifier = Modifier.clickable(onClick = onClick),
        borderWidth = if (record.status == DebtStatus.OVERDUE) 2.dp else 1.dp,
        borderColor = if (record.status == DebtStatus.OVERDUE) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        record.personName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (record.phoneNumber.isNotBlank()) {
                        Text(
                            record.phoneNumber,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                DebtStatusBadge(record.status)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "OUTSTANDING",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        moneyFormat.format(record.outstandingAmount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalLedgerMonoFontFamily.current
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (record.dueDate == null) "No due date"
                        else "Due ${dateFormat.format(Date(record.dueDate))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (overdueDays > 0) {
                        Text(
                            "$overdueDays days overdue",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (record.notes.isNotBlank()) {
                Text(
                    record.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun DebtStatusBadge(status: DebtStatus) {
    val label = when (status) {
        DebtStatus.PENDING -> "PENDING"
        DebtStatus.PARTIALLY_SETTLED -> "PARTIAL"
        DebtStatus.SETTLED -> "SETTLED"
        DebtStatus.OVERDUE -> "OVERDUE"
    }
    Box(
        modifier = Modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RectangleShape)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DebtDetailScreen(
    record: DebtRecord,
    viewModel: LedgerViewModel,
    moneyFormat: NumberFormat,
    dateFormat: DateFormat,
    onBack: () -> Unit,
    onRecordPayment: () -> Unit,
    onEdit: () -> Unit,
    onMarkSettled: () -> Unit,
    onDelete: () -> Unit
) {
    val payments by remember(record.id) {
        viewModel.debtPaymentsFlow(record.id)
    }.collectAsState(initial = emptyList())
    var confirmDelete by remember { mutableStateOf(false) }
    val timeFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "debt-detail-header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        record.personName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (record.type == DebtType.LENT) "LENT RECORD" else "BORROWED RECORD",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DebtStatusBadge(record.status)
            }
        }
        item(key = "debt-detail-amount") {
            EInkCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("OUTSTANDING", style = MaterialTheme.typography.labelSmall)
                    Text(
                        moneyFormat.format(record.outstandingAmount),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalLedgerMonoFontFamily.current
                    )
                    Text(
                        "Original amount ${moneyFormat.format(record.originalAmount)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item(key = "debt-actions") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (record.outstandingAmount > 0) {
                    TextButton(onClick = onRecordPayment, modifier = Modifier.fillMaxWidth()) {
                        Text("RECORD PAYMENT")
                    }
                    TextButton(onClick = onMarkSettled, modifier = Modifier.fillMaxWidth()) {
                        Text("MARK SETTLED")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(onClick = onEdit) { Text("EDIT") }
                    TextButton(onClick = { confirmDelete = true }) { Text("DELETE") }
                }
            }
        }
        item(key = "debt-person-info") {
            EInkSectionHeader("PERSON INFORMATION")
            EInkCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DebtDetailLine("Name", record.personName)
                    DebtDetailLine("Phone", record.phoneNumber.ifBlank { "Not provided" })
                    DebtDetailLine(
                        if (record.type == DebtType.LENT) "Date given" else "Date borrowed",
                        dateFormat.format(Date(record.dateCreated))
                    )
                    DebtDetailLine(
                        "Expected date",
                        record.dueDate?.let { dateFormat.format(Date(it)) } ?: "Not set"
                    )
                    DebtDetailLine(
                        "Reminder",
                        if (record.isReminderEnabled) record.reminderTiming.label() else "Off"
                    )
                }
            }
        }
        if (record.photoUri != null) {
            item(key = "debt-photo") {
                EInkSectionHeader("ATTACHMENT")
                Text(
                    "Photo attached",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (record.notes.isNotBlank()) {
            item(key = "debt-notes") {
                EInkSectionHeader("NOTES")
                EInkCard { Text(record.notes, style = MaterialTheme.typography.bodyMedium) }
            }
        }
        item(key = "debt-history-header") {
            EInkSectionHeader("REPAYMENT HISTORY")
        }
        item(key = "debt-original-entry") {
            DebtHistoryRow(
                title = if (record.type == DebtType.LENT) "Lent" else "Borrowed",
                date = dateFormat.format(Date(record.dateCreated)),
                amount = record.originalAmount,
                moneyFormat = moneyFormat
            )
        }
        items(payments, key = { "payment-${it.id}" }) { payment ->
            DebtHistoryRow(
                title = if (record.type == DebtType.LENT) "Received" else "Repaid",
                date = timeFormat.format(Date(payment.paymentDate)),
                amount = payment.amount,
                moneyFormat = moneyFormat,
                notes = payment.notes
            )
        }
        item(key = "debt-outstanding-history") {
            EInkCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Outstanding", fontWeight = FontWeight.Bold)
                    Text(
                        moneyFormat.format(record.outstandingAmount),
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalLedgerMonoFontFamily.current
                    )
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this record?") },
            text = { Text("The record and its repayment history will be removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    }
                ) { Text("DELETE") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("CANCEL") }
            }
        )
    }
}

@Composable
private fun DebtHistoryRow(
    title: String,
    date: String,
    amount: Double,
    moneyFormat: NumberFormat,
    notes: String = ""
) {
    EInkCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (notes.isNotBlank()) {
                    Text(notes, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(
                moneyFormat.format(amount),
                fontWeight = FontWeight.Bold,
                fontFamily = LocalLedgerMonoFontFamily.current
            )
        }
    }
}

@Composable
private fun DebtDetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DebtNotificationCenterDialog(
    records: List<DebtRecord>,
    monthlyExpense: Double,
    budget: Double,
    rules: List<com.example.spendtracker.domain.model.TransactionRule>,
    lastSyncedAt: Long?,
    lastImportedTransactionCount: Int,
    lastNewTransactionsAt: Long?,
    lastBankBalanceRemovedAt: Long?,
    lastBankBalanceRemovedName: String?,
    moneyFormat: NumberFormat,
    dateFormat: DateFormat,
    onDismiss: () -> Unit,
    onOpenRecord: (DebtRecord) -> Unit
) {
    val todayStart = startOfToday()
    val weekEnd = todayStart + 7L * 24 * 60 * 60 * 1000
    val overdue = records.filter { it.status == DebtStatus.OVERDUE && it.outstandingAmount > 0 }
    val dueSoon = records.filter {
        it.dueDate != null && it.dueDate in todayStart..weekEnd && it.outstandingAmount > 0
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Notifications") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (overdue.isNotEmpty()) {
                    EInkSectionHeader("OVERDUE")
                    overdue.forEach { record ->
                        NotificationDebtRow(record, moneyFormat, dateFormat, onOpenRecord)
                    }
                }
                if (dueSoon.isNotEmpty()) {
                    EInkSectionHeader("DUE THIS WEEK")
                    dueSoon.forEach { record ->
                        NotificationDebtRow(record, moneyFormat, dateFormat, onOpenRecord)
                    }
                }
                if (budget > 0 && monthlyExpense > budget) {
                    EInkSectionHeader("BUDGET ALERT")
                    Text("Monthly spending has reached or exceeded ${moneyFormat.format(budget)}.")
                }
                if (lastNewTransactionsAt != null) {
                    EInkSectionHeader("NEW TRANSACTIONS")
                    Text(
                        "$lastImportedTransactionCount transactions were added during the last SMS sync · " +
                            dateFormat.format(Date(lastNewTransactionsAt)),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (lastBankBalanceRemovedAt != null) {
                    EInkSectionHeader("BANK BALANCE REMOVED")
                    Text(
                        "${lastBankBalanceRemovedName ?: "A bank balance"} was removed. SMS data was kept.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                val recentRules = rules
                    .filter { it.lastRunAtMillis != null }
                    .sortedByDescending { it.lastRunAtMillis }
                    .take(3)
                val ruleConflicts = rules
                    .filter { it.skippedCount > 0 && it.lastSkipReason.isNotBlank() }
                    .sortedByDescending { it.lastRunAtMillis }
                    .take(3)
                if (recentRules.isNotEmpty()) {
                    EInkSectionHeader("RULE EXECUTION")
                    recentRules.forEach { rule ->
                        Text(
                            "${rule.name}: ${rule.appliedCount} applied, ${rule.skippedCount} skipped",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (ruleConflicts.isNotEmpty()) {
                    EInkSectionHeader("RULE CONFLICTS")
                    ruleConflicts.forEach { rule ->
                        Text(
                            "${rule.name}: ${rule.skippedCount} skipped · ${rule.lastSkipReason}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (lastSyncedAt != null) {
                    EInkSectionHeader("SMS SYNC")
                    Text(
                        "Last sync completed ${dateFormat.format(Date(lastSyncedAt))}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (overdue.isEmpty() && dueSoon.isEmpty() &&
                    (budget <= 0 || monthlyExpense <= budget) &&
                    recentRules.isEmpty() && lastSyncedAt == null &&
                    lastNewTransactionsAt == null && lastBankBalanceRemovedAt == null &&
                    ruleConflicts.isEmpty()
                ) {
                    Text("You're all caught up.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("DONE") }
        }
    )
}

@Composable
private fun NotificationDebtRow(
    record: DebtRecord,
    moneyFormat: NumberFormat,
    dateFormat: DateFormat,
    onClick: (DebtRecord) -> Unit
) {
    EInkCard(modifier = Modifier.clickable { onClick(record) }) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(record.personName, fontWeight = FontWeight.Bold)
            Text(
                "${moneyFormat.format(record.outstandingAmount)} · Due ${
                    record.dueDate?.let { dateFormat.format(Date(it)) } ?: "date not set"
                }",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private enum class DebtStatusFilter(val label: String, val status: DebtStatus?) {
    ALL("All", null),
    PENDING("Pending", DebtStatus.PENDING),
    PARTIAL("Partial", DebtStatus.PARTIALLY_SETTLED),
    SETTLED("Settled", DebtStatus.SETTLED),
    OVERDUE("Overdue", DebtStatus.OVERDUE)
}

private fun DebtSortOrder.label(): String = when (this) {
    DebtSortOrder.LATEST -> "Latest"
    DebtSortOrder.OLDEST -> "Oldest"
    DebtSortOrder.HIGHEST_AMOUNT -> "Highest amount"
    DebtSortOrder.DUE_DATE -> "Due date"
    DebtSortOrder.OUTSTANDING_BALANCE -> "Outstanding balance"
}

private fun DebtReminderTiming.label(): String = when (this) {
    DebtReminderTiming.ONE_DAY_BEFORE -> "1 day before"
    DebtReminderTiming.THREE_DAYS_BEFORE -> "3 days before"
    DebtReminderTiming.SEVEN_DAYS_BEFORE -> "7 days before"
    DebtReminderTiming.ON_DUE_DATE -> "On due date"
    DebtReminderTiming.CUSTOM_DATE -> "Custom date"
}

private fun startOfToday(): Long =
    Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun daysBetween(start: Long, end: Long): Int {
    val startCalendar = Calendar.getInstance().apply {
        timeInMillis = start
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val endCalendar = Calendar.getInstance().apply {
        timeInMillis = end
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return ((endCalendar.timeInMillis - startCalendar.timeInMillis) / (24L * 60 * 60 * 1000)).toInt()
}

internal fun unreadNotificationCount(
    records: List<DebtRecord>,
    monthlyExpense: Double,
    budget: Double,
    rules: List<com.example.spendtracker.domain.model.TransactionRule>,
    lastSyncedAt: Long?,
    viewedAt: Long,
    lastNewTransactionsAt: Long? = null,
    lastBankBalanceRemovedAt: Long? = null
): Int {
    val today = startOfToday()
    val weekEnd = today + 7L * 24 * 60 * 60 * 1000
    val debtAlerts = records.count { record ->
        record.outstandingAmount > 0 &&
            (record.status == DebtStatus.OVERDUE ||
                (record.dueDate != null && record.dueDate in today..weekEnd)) &&
            debtAlertStart(record) > viewedAt
    }
    val budgetAlerts = if (budget > 0 && monthlyExpense > budget &&
        startOfCurrentMonth() > viewedAt
    ) 1 else 0
    val unreadRules = rules.count { (it.lastRunAtMillis ?: 0L) > viewedAt }
    val unreadSync = if ((lastSyncedAt ?: 0L) > viewedAt) 1 else 0
    val unreadTransactions = if ((lastNewTransactionsAt ?: 0L) > viewedAt) 1 else 0
    val unreadBankBalance = if ((lastBankBalanceRemovedAt ?: 0L) > viewedAt) 1 else 0
    return debtAlerts + budgetAlerts + unreadRules + unreadSync +
        unreadTransactions + unreadBankBalance
}

private fun debtAlertStart(record: DebtRecord): Long {
    val dueDate = record.dueDate ?: return record.modifiedDate
    val dueCalendar = Calendar.getInstance().apply {
        timeInMillis = dueDate
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (record.status == DebtStatus.OVERDUE) {
        dueCalendar.add(Calendar.DAY_OF_YEAR, 1)
    } else {
        dueCalendar.add(Calendar.DAY_OF_YEAR, -7)
    }
    return maxOf(record.modifiedDate, dueCalendar.timeInMillis)
}

private fun showDebtError(context: android.content.Context, exception: Exception) {
    android.widget.Toast.makeText(
        context,
        exception.message ?: "Could not save debt record.",
        android.widget.Toast.LENGTH_LONG
    ).show()
}

private suspend fun runDebtAction(context: android.content.Context, action: suspend () -> Unit) {
    try {
        action()
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        showDebtError(context, exception)
    }
}

private fun startOfCurrentMonth(): Long =
    Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
