package com.example.spendtracker.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.spendtracker.core.theme.LocalLedgerMonoFontFamily
import com.example.spendtracker.core.format.MoneyFormatter
import com.example.spendtracker.domain.model.BalanceAccount
import com.example.spendtracker.domain.model.BalanceAccountType
import com.example.spendtracker.domain.model.BalanceEvent
import com.example.spendtracker.domain.model.BalanceTotals
import com.example.spendtracker.presentation.components.EInkButton
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.EInkScreenHeader
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BanksScreen(
    viewModel: LedgerViewModel,
    onScanSmsClick: () -> Unit
) {
    val accounts by viewModel.bankBalances.collectAsState()
    val unassigned by viewModel.unassignedBalanceEvents.collectAsState()
    val totals by viewModel.balanceTotals.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val isSyncing by viewModel.isSmsScanInProgress.collectAsState()
    var showFullSyncWarning by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showUndo(message: String, onUndo: suspend () -> Unit) {
        scope.launch {
            val result = withTimeoutOrNull(8_000L) {
                snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = "UNDO",
                    duration = SnackbarDuration.Indefinite
                )
            }
            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                onUndo()
            }
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 72.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EInkScreenHeader(
                title = "Manage balances",
                subtitle = "SMS readings are kept as history; current balances are derived."
            )
            EInkButton(
                text = if (isSyncing) "SYNCING…" else "FULL SYNC",
                onClick = { showFullSyncWarning = true },
                enabled = !isSyncing,
                modifier = Modifier.height(52.dp)
            )
            BankBalancesPanel(
                accounts = accounts,
                unassignedEvents = unassigned,
                totals = totals,
                includeStale = settings.includeStaleBalancesInTotal,
                history = viewModel::balanceHistory,
                onSuppressEvent = { eventId, suppressed ->
                    scope.launch {
                        try {
                            viewModel.setBalanceEventSuppressed(eventId, suppressed)
                            if (suppressed) {
                                showUndo("Balance reading deleted.", onUndo = {
                                    viewModel.setBalanceEventSuppressed(eventId, false)
                                })
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            snackbarHostState.showSnackbar(
                                "Could not update balance reading: ${error.localizedMessage ?: "storage error"}"
                            )
                        }
                    }
                },
                onSetIgnored = { accountId, ignored ->
                    scope.launch {
                        try {
                            viewModel.setBalanceAccountIgnored(accountId, ignored)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            snackbarHostState.showSnackbar(
                                "Could not update account: ${error.localizedMessage ?: "storage error"}"
                            )
                        }
                    }
                },
                onDeleteAccount = { accountId ->
                    scope.launch {
                        try {
                            viewModel.deleteBalanceAccount(accountId)
                            showUndo("Account deleted.", onUndo = {
                                viewModel.restoreBalanceAccount(accountId)
                            })
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            snackbarHostState.showSnackbar(
                                "Could not delete account: ${error.localizedMessage ?: "storage error"}"
                            )
                        }
                    }
                },
                onAssignEvent = { eventId, accountId ->
                    scope.launch {
                        try {
                            viewModel.assignBalanceEvent(eventId, accountId)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            snackbarHostState.showSnackbar(
                                "Could not assign balance: ${error.localizedMessage ?: "storage error"}"
                            )
                        }
                    }
                },
                onDeleteAllUnassigned = {
                    scope.launch {
                        val ids = viewModel.suppressAllUnassignedBalanceEvents()
                        if (ids.isNotEmpty()) {
                            showUndo("Deleted ${ids.size} balance readings.", onUndo = {
                                viewModel.restoreSuppressedBalanceEvents(ids)
                            })
                        }
                    }
                },
                onCreateAccount = { bankName, type, full, last4, displayName ->
                    scope.launch {
                        try {
                            viewModel.createBalanceAccount(bankName, type, full, last4, displayName)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            snackbarHostState.showSnackbar(
                                "Could not create account: ${error.localizedMessage ?: "storage error"}"
                            )
                        }
                    }
                },
                onEditBalance = { accountId, amountPaise, displayName ->
                    scope.launch {
                        try {
                            viewModel.editBalanceAccount(accountId, amountPaise, displayName)
                            snackbarHostState.showSnackbar("Balance updated manually.")
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            snackbarHostState.showSnackbar(
                                "Could not edit balance: ${error.localizedMessage ?: "storage error"}"
                            )
                        }
                    }
                }
            )
            Spacer(modifier = Modifier.height(72.dp))
        }
    }

    if (showFullSyncWarning) {
        AlertDialog(
            onDismissRequest = { showFullSyncWarning = false },
            title = { Text("Run full SMS sync?") },
            text = { Text("This rebuilds balance readings from the SMS history on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFullSyncWarning = false
                        onScanSmsClick()
                    }
                ) { Text("FULL SYNC") }
            },
            dismissButton = {
                TextButton(onClick = { showFullSyncWarning = false }) { Text("CANCEL") }
            }
        )
    }
}

@Composable
fun BankBalancesPanel(
    accounts: List<BalanceAccount>,
    unassignedEvents: List<BalanceEvent>,
    totals: BalanceTotals,
    includeStale: Boolean,
    history: (Long) -> kotlinx.coroutines.flow.Flow<List<BalanceEvent>>,
    onSuppressEvent: (Long, Boolean) -> Unit,
    onSetIgnored: (Long, Boolean) -> Unit,
    onDeleteAccount: (Long) -> Unit,
    onAssignEvent: (Long, Long) -> Unit,
    onDeleteAllUnassigned: () -> Unit,
    onCreateAccount: (String, BalanceAccountType, String?, String?, String) -> Unit,
    onEditBalance: (Long, Long, String?) -> Unit
) {
    var balancesVisible by remember { mutableStateOf(false) }
    var showAddAccount by remember { mutableStateOf(false) }
    var historyAccountId by remember { mutableStateOf<Long?>(null) }
    var accountToDelete by remember { mutableStateOf<BalanceAccount?>(null) }
    var confirmDeleteAllReadings by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    EInkCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Bank and wallet total", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                if (balancesVisible) MoneyFormatter.format(totals.totalPaise / 100.0) else "••••••",
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = LocalLedgerMonoFontFamily.current,
                fontWeight = FontWeight.Bold
            )
            Text(
                "${totals.accountCount} accounts included" +
                    (totals.oldestUpdatedAt?.let {
                        " · oldest updated ${dateFormat.format(Date(it))}"
                    } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!includeStale && totals.staleAccountCount > 0) {
                Text(
                    "Total excludes ${totals.staleAccountCount} stale accounts",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { balancesVisible = !balancesVisible }) {
                Text(if (balancesVisible) "Hide total" else "Show total")
            }
        }
    }

    if (unassignedEvents.isNotEmpty()) {
        EInkCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Balance SMS needs an account",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { confirmDeleteAllReadings = true }) {
                        Text("Delete all")
                    }
                }
                unassignedEvents.forEach { event ->
                    UnassignedBalanceRow(
                        event = event,
                        accounts = accounts,
                        dateFormat = dateFormat,
                        onAssign = { accountId -> onAssignEvent(event.id, accountId) },
                        onDelete = { onSuppressEvent(event.id, true) }
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Accounts", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = { showAddAccount = true }) { Text("Add account") }
    }

    if (accounts.isEmpty()) {
        EInkCard { Text("No balance accounts yet. Sync SMS or add an account to assign readings.") }
    }

    accounts.sortedByDescending { it.updatedAt ?: Long.MIN_VALUE }.forEach { account ->
        AccountBalanceCard(
            account = account,
            balancesVisible = balancesVisible,
            dateFormat = dateFormat,
            onHistory = { historyAccountId = account.id },
            onDeleteReading = { account.currentEvent?.let { onSuppressEvent(it.id, true) } },
            onSetIgnored = { onSetIgnored(account.id, it) },
            onDeleteAccount = { accountToDelete = account },
            onEditBalance = onEditBalance
        )
    }

    historyAccountId?.let { accountId ->
        val events by history(accountId).collectAsState(initial = emptyList())
        val account = accounts.firstOrNull { it.id == accountId }
        AlertDialog(
            onDismissRequest = { historyAccountId = null },
            title = { Text("${account?.displayName ?: "Balance"} history") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (events.isEmpty()) Text("No balance readings.")
                    events.forEach { event ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    MoneyFormatter.format(event.balancePaise / 100.0),
                                    fontFamily = LocalLedgerMonoFontFamily.current,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    dateFormat.format(Date(event.smsTimestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                event.rawSnippet?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                                }
                                if (event.needsCheck) {
                                    Text("Check this balance", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            TextButton(
                                onClick = { onSuppressEvent(event.id, !event.isSuppressed) }
                            ) {
                                Text(if (event.isSuppressed) "Restore" else "Delete")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { historyAccountId = null }) { Text("Close") }
            }
        )
    }

    if (confirmDeleteAllReadings) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAllReadings = false },
            title = { Text("Delete all unassigned readings?") },
            text = { Text("All current balance SMS readings waiting for an account will be deleted. You can undo this action briefly.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDeleteAllReadings = false
                        onDeleteAllUnassigned()
                    }
                ) { Text("Delete all") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAllReadings = false }) { Text("Cancel") }
            }
        )
    }

    accountToDelete?.let { account ->
        AlertDialog(
            onDismissRequest = { accountToDelete = null },
            title = { Text("Delete this account?") },
            text = {
                Text("Its balance will be removed from totals. SMS sync will not recreate this account.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAccount(account.id)
                        accountToDelete = null
                    }
                ) { Text("Delete account") }
            },
            dismissButton = {
                TextButton(onClick = { accountToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddAccount) {
        AddBalanceAccountDialog(
            onDismiss = { showAddAccount = false },
            onCreate = { bank, type, number, last4, display ->
                onCreateAccount(bank, type, number, last4, display)
                showAddAccount = false
            }
        )
    }
}

@Composable
private fun AccountBalanceCard(
    account: BalanceAccount,
    balancesVisible: Boolean,
    dateFormat: SimpleDateFormat,
    onHistory: () -> Unit,
    onDeleteReading: () -> Unit,
    onSetIgnored: (Boolean) -> Unit,
    onDeleteAccount: () -> Unit,
    onEditBalance: (Long, Long, String?) -> Unit
) {
    var menuExpanded by remember(account.id) { mutableStateOf(false) }
    var showEdit by remember(account.id) { mutableStateOf(false) }
    EInkCard(modifier = Modifier.alpha(if (account.isIgnored) 0.52f else 1f)) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(account.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${account.accountType.name.replace('_', ' ')} · ${maskAccount(account.accountNumberFull, account.maskedLast4)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    account.currentBalancePaise?.let {
                        if (balancesVisible) MoneyFormatter.format(it / 100.0) else "••••••"
                    } ?: "No balance yet",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = LocalLedgerMonoFontFamily.current,
                    fontWeight = FontWeight.Bold
                )
                Box {
                    TextButton(onClick = { menuExpanded = true }) { Text("⋮") }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Balance history") },
                            onClick = { menuExpanded = false; onHistory() }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = { menuExpanded = false; showEdit = true }
                        )
                        DropdownMenuItem(
                            text = { Text(if (account.isIgnored) "Include in totals" else "Ignore") },
                            onClick = { menuExpanded = false; onSetIgnored(!account.isIgnored) }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete account") },
                            onClick = { menuExpanded = false; onDeleteAccount() }
                        )
                    }
                }
            }
            account.currentEvent?.let { event ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Updated ${dateFormat.format(Date(event.smsTimestamp))}",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (account.isStale) BalanceStatusTag("Stale")
                    if (account.needsCheck) BalanceStatusTag("Check this balance")
                }
                if (event.rawSnippet != null) {
                    Text(
                        event.rawSnippet,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onDeleteReading) { Text("Delete reading") }
            }
            if (account.isIgnored) {
                Text("Ignored in totals", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    if (showEdit) {
        var amount by remember(account.id) {
            mutableStateOf(account.currentBalancePaise?.let { "%.2f".format(Locale.US, it / 100.0) }.orEmpty())
        }
        var name by remember(account.id) { mutableStateOf(account.displayName) }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text("Edit balance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Account name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Balance") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val paise = amount.toBigDecimalOrNull()
                            ?.movePointRight(2)
                            ?.setScale(0, java.math.RoundingMode.HALF_UP)
                            ?.longValueExact()
                        if (paise != null) {
                            onEditBalance(account.id, paise, name)
                            showEdit = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEdit = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BalanceStatusTag(label: String) {
    Text(
        label,
        modifier = Modifier
            .padding(start = 4.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelSmall
    )
}

@Composable
private fun UnassignedBalanceRow(
    event: BalanceEvent,
    accounts: List<BalanceAccount>,
    dateFormat: SimpleDateFormat,
    onAssign: (Long) -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember(event.id) { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(MoneyFormatter.format(event.balancePaise / 100.0), fontFamily = LocalLedgerMonoFontFamily.current)
            Text(
                "${event.senderId} · ${dateFormat.format(Date(event.smsTimestamp))}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            TextButton(onClick = { expanded = true }) { Text("Choose account") }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                accounts.filterNot(BalanceAccount::isDeleted).forEach { account ->
                    DropdownMenuItem(
                        text = { Text(account.displayName) },
                        onClick = { expanded = false; onAssign(account.id) }
                    )
                }
                if (accounts.isEmpty()) {
                    DropdownMenuItem(text = { Text("Add an account first") }, onClick = { expanded = false })
                }
            }
        }
        TextButton(onClick = onDelete) { Text("Delete") }
    }
}

@Composable
private fun AddBalanceAccountDialog(
    onDismiss: () -> Unit,
    onCreate: (String, BalanceAccountType, String?, String?, String) -> Unit
) {
    var bank by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var last4 by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(BalanceAccountType.BANK) }
    var typeMenu by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add balance account") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(bank, { bank = it }, label = { Text("Bank or provider") }, singleLine = true)
                OutlinedTextField(displayName, { displayName = it }, label = { Text("Display name") }, singleLine = true)
                OutlinedTextField(accountNumber, { accountNumber = it.filter(Char::isDigit) }, label = { Text("Full account number (optional)") }, singleLine = true)
                OutlinedTextField(last4, { last4 = it.filter(Char::isDigit).take(4) }, label = { Text("Last four digits (optional)") }, singleLine = true)
                Box {
                    TextButton(onClick = { typeMenu = true }) { Text(selectedType.name.replace('_', ' ')) }
                    DropdownMenu(typeMenu, onDismissRequest = { typeMenu = false }) {
                        BalanceAccountType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.name.replace('_', ' ')) },
                                onClick = { selectedType = type; typeMenu = false }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = bank.isNotBlank(),
                onClick = {
                    onCreate(
                        bank.trim(),
                        selectedType,
                        accountNumber.takeIf(String::isNotBlank),
                        last4.takeIf { it.length >= 3 },
                        displayName.trim()
                    )
                }
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun maskAccount(full: String?, last4: String?): String =
    "•••• ${last4 ?: full?.filter(Char::isDigit)?.takeLast(4).orEmpty()}"
