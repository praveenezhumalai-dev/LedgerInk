@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.spendtracker.presentation.screens

import android.database.sqlite.SQLiteException
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.spendtracker.domain.model.RuleApplyMode
import com.example.spendtracker.domain.model.RuleApplicationPreview
import com.example.spendtracker.domain.model.RuleCondition
import com.example.spendtracker.domain.model.RuleMatchLogic
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionRule
import com.example.spendtracker.domain.model.TransactionRuleType
import com.example.spendtracker.domain.engine.TransactionRuleEngine
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.EInkSelectionChip
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.format.DateTimeParseException

private sealed interface RuleOperationResult<out T> {
    data class Success<T>(val value: T) : RuleOperationResult<T>
    data object Failed : RuleOperationResult<Nothing>
}

@Composable
fun RuleManagementScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit
) {
    val rules by viewModel.transactionRules.collectAsState()
    val requestedRuleId by viewModel.requestedRuleId.collectAsState()
    val requestedRuleDraft by viewModel.requestedRuleDraft.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var editingRule by remember { mutableStateOf<TransactionRule?>(null) }
    var showNewRuleEditor by remember { mutableStateOf(false) }
    var pendingRule by remember { mutableStateOf<TransactionRule?>(null) }
    var pendingPreview by remember { mutableStateOf<RuleApplicationPreview?>(null) }
    var allowManualOverride by remember { mutableStateOf(false) }
    var ruleToDelete by remember { mutableStateOf<TransactionRule?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    LaunchedEffect(requestedRuleId, rules) {
        requestedRuleId?.let { id ->
            rules.firstOrNull { it.id == id }?.let { rule ->
                editingRule = rule
                showNewRuleEditor = true
                viewModel.clearRuleRequest()
            }
        }
    }

    LaunchedEffect(requestedRuleDraft) {
        requestedRuleDraft?.let { draft ->
            editingRule = draft
            showNewRuleEditor = true
            viewModel.clearRuleDraftRequest()
        }
    }

    fun preview(rule: TransactionRule) {
        scope.launch {
            isBusy = true
            pendingRule = rule
            try {
                val result = withRuleErrorSnackbar(
                    snackbarHostState,
                    "Could not scan transactions"
                ) {
                    viewModel.previewTransactionRule(rule)
                }
                if (result is RuleOperationResult.Success) {
                    pendingPreview = result.value
                } else {
                    pendingRule = null
                }
                allowManualOverride = false
            } finally {
                isBusy = false
            }
        }
    }

    fun saveRuleWithMode(rule: TransactionRule, mode: RuleApplyMode) {
        val configuredRule = rule.copy(
            applyToExisting = mode.applyToExisting,
            applyToFuture = mode.applyToFuture
        )
        if (mode == RuleApplyMode.FUTURE_ONLY) {
            scope.launch {
                isBusy = true
                try {
                    val saved = withRuleErrorSnackbar(
                        snackbarHostState,
                        "Could not save rule"
                    ) {
                        viewModel.saveTransactionRule(configuredRule)
                    }
                    if (saved is RuleOperationResult.Success) {
                        pendingRule = null
                        editingRule = null
                        snackbarHostState.showSnackbar("Rule saved for future transactions.")
                    } else {
                        editingRule = configuredRule
                        showNewRuleEditor = true
                        pendingRule = null
                    }
                } finally {
                    isBusy = false
                }
            }
        } else {
            scope.launch {
                isBusy = true
                try {
                    val result = withRuleErrorSnackbar(
                        snackbarHostState,
                        "Could not scan transactions"
                    ) {
                        viewModel.previewTransactionRule(configuredRule)
                    }
                    if (result is RuleOperationResult.Success) {
                        pendingRule = configuredRule
                        pendingPreview = result.value
                        allowManualOverride = false
                    } else {
                        editingRule = configuredRule
                        showNewRuleEditor = true
                        pendingRule = null
                    }
                } finally {
                    isBusy = false
                }
            }
        }
    }

    if (isBusy) {
        androidx.compose.material3.LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary
        )
    }

    fun applyPendingRule() {
        val rule = pendingRule ?: return
        scope.launch {
            isBusy = true
            val operationResult = try {
                withRuleErrorSnackbar(snackbarHostState, "Could not apply rule") {
                    viewModel.applyTransactionRule(rule, allowManualOverride)
                }
            } finally {
                isBusy = false
            }
            val result = (operationResult as? RuleOperationResult.Success)?.value ?: return@launch
            pendingRule = null
            pendingPreview = null
            val batchId = result.batchId
            if (batchId == null) {
                snackbarHostState.showSnackbar(
                    "${result.matchCount} matched · ${result.appliedCount} updated · ${result.skippedCount} skipped" +
                        result.skipReason.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                )
                return@launch
            }

            val action = withTimeoutOrNull(30_000L) {
                snackbarHostState.showSnackbar(
                    message = "${result.appliedCount} transactions updated.",
                    actionLabel = "Undo",
                    withDismissAction = true,
                    duration = SnackbarDuration.Indefinite
                )
            }
            if (action == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                val undoResult = withRuleErrorSnackbar(snackbarHostState, "Could not undo rule") {
                    viewModel.undoTransactionRuleApplication(batchId)
                }
                if (undoResult is RuleOperationResult.Success) {
                    snackbarHostState.showSnackbar(
                        undoResult.value?.let { "${it.restoredCount} transactions restored." }
                            ?: "Undo period expired."
                    )
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(insets)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to settings")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Transaction rules",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Categorize matching transactions automatically",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        editingRule = null
                        showNewRuleEditor = true
                    },
                    enabled = !isBusy
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add rule")
                }
            }

            if (rules.isEmpty()) {
                EInkCard {
                    Text(
                        text = "No rules yet. Add one to categorize transactions during future SMS imports or apply it to your existing ledger.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            rules.forEach { rule ->
                val ruleConditions = rule.conditions.ifEmpty {
                    listOf(RuleCondition(rule.type, rule.matchValue))
                }
                val conditionDescription = ruleConditions.joinToString(" ${rule.matchLogic.name} ") {
                    "${it.type.label}: ${it.value}" +
                        it.secondValue.takeIf(String::isNotBlank)?.let { second -> " – $second" }.orEmpty()
                }
                EInkCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$conditionDescription → ${rule.category.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { enabled ->
                                    scope.launch {
                                        withRuleErrorSnackbar(
                                            snackbarHostState,
                                            "Could not update rule"
                                        ) {
                                            viewModel.setTransactionRuleEnabled(rule, enabled)
                                        }
                                    }
                                },
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                        Text(
                            text = "Matches ${rule.matchCount}  ·  Applied ${rule.appliedCount}  ·  Skipped ${rule.skippedCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (rule.lastSkipReason.isNotBlank()) {
                            Text(
                                text = "Reason: ${rule.lastSkipReason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { preview(rule) },
                                enabled = !isBusy
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Text("Re-run")
                            }
                            TextButton(
                                onClick = {
                                    editingRule = rule
                                    showNewRuleEditor = true
                                },
                                enabled = !isBusy
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null)
                                Text("Edit")
                            }
                            TextButton(
                                onClick = { ruleToDelete = rule },
                                enabled = !isBusy
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null)
                                Text("Delete")
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(72.dp))
        }
    }

    if (showNewRuleEditor) {
        RuleEditorSheet(
            viewModel = viewModel,
            initialRule = editingRule,
            onDismiss = {
                showNewRuleEditor = false
                editingRule = null
            },
            onSave = { rule, mode ->
                showNewRuleEditor = false
                saveRuleWithMode(rule, mode)
            }
        )
    }

    if (pendingRule != null && pendingPreview != null) {
        RuleApplicationPreviewDialog(
            rule = pendingRule!!,
            preview = pendingPreview!!,
            allowManualOverride = allowManualOverride,
            isBusy = isBusy,
            onManualOverrideChanged = { allowManualOverride = it },
            onDismiss = {
                pendingRule = null
                pendingPreview = null
                editingRule = null
            },
            onApply = ::applyPendingRule
        )
    }

    ruleToDelete?.let { rule ->
        AlertDialog(
            onDismissRequest = { ruleToDelete = null },
            title = { Text("Delete ${rule.name}?") },
            text = { Text("Existing transactions keep their current categories. This rule will no longer affect future imports.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            val deleted = withRuleErrorSnackbar(
                                snackbarHostState,
                                "Could not delete rule"
                            ) {
                                viewModel.deleteTransactionRule(rule.id)
                                true
                            }
                            if (deleted is RuleOperationResult.Success) ruleToDelete = null
                        }
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { ruleToDelete = null }) { Text("Cancel") }
            },
            shape = RoundedCornerShape(8.dp)
        )
    }
}

private suspend fun <T> withRuleErrorSnackbar(
    snackbarHostState: SnackbarHostState,
    actionDescription: String,
    operation: suspend () -> T
): RuleOperationResult<T> = try {
    RuleOperationResult.Success(operation())
} catch (error: SQLiteException) {
    snackbarHostState.showSnackbar(
        "$actionDescription: ${error.localizedMessage ?: "database error"}"
    )
    RuleOperationResult.Failed
} catch (error: IllegalStateException) {
    snackbarHostState.showSnackbar(
        "$actionDescription: ${error.localizedMessage ?: "invalid rule state"}"
    )
    RuleOperationResult.Failed
} catch (error: IllegalArgumentException) {
    snackbarHostState.showSnackbar(
        "$actionDescription: ${error.localizedMessage ?: "invalid rule data"}"
    )
    RuleOperationResult.Failed
}

@Composable
private fun RuleEditorSheet(
    viewModel: LedgerViewModel,
    initialRule: TransactionRule?,
    onDismiss: () -> Unit,
    onSave: (TransactionRule, RuleApplyMode) -> Unit
) {
    var name by remember(initialRule) { mutableStateOf(initialRule?.name.orEmpty()) }
    var conditions by remember(initialRule) {
        mutableStateOf(
            initialRule?.conditions?.takeIf { it.isNotEmpty() }
                ?: listOf(
                    RuleCondition(
                        initialRule?.type ?: TransactionRuleType.SMS_CONTAINS_TEXT,
                        initialRule?.matchValue.orEmpty()
                    )
                )
        )
    }
    var matchLogic by remember(initialRule) {
        mutableStateOf(initialRule?.matchLogic ?: RuleMatchLogic.ALL)
    }
    var customLogic by remember(initialRule) { mutableStateOf(initialRule?.customLogic.orEmpty()) }
    var selectedCategory by remember(initialRule) {
        mutableStateOf(initialRule?.category ?: TransactionCategory.FOOD_DINING)
    }
    var selectedApplyMode by remember(initialRule) {
        mutableStateOf(
            when {
                initialRule?.applyToExisting == false && initialRule.applyToFuture ->
                    RuleApplyMode.FUTURE_ONLY
                initialRule?.applyToExisting == true && !initialRule.applyToFuture ->
                    RuleApplyMode.EXISTING_ONLY
                else -> RuleApplyMode.EXISTING_AND_FUTURE
            }
        )
    }
    var validationMessage by remember(initialRule) { mutableStateOf<String?>(null) }
    val allTransactions by remember { viewModel.allTransactions }.collectAsState()
    val previewRule = remember(
        initialRule,
        name,
        conditions,
        matchLogic,
        customLogic,
        selectedCategory
    ) {
        val firstCondition = conditions.firstOrNull()
            ?: RuleCondition(TransactionRuleType.SMS_CONTAINS_TEXT, "")
        (initialRule ?: TransactionRule(
            name = name.trim(),
            type = firstCondition.type,
            matchValue = firstCondition.value,
            category = selectedCategory
        )).copy(
            name = name.trim(),
            type = firstCondition.type,
            matchValue = firstCondition.value,
            category = selectedCategory,
            conditions = conditions,
            matchLogic = matchLogic,
            customLogic = customLogic.trim()
        )
    }
    var previewMatchCount by remember { mutableStateOf(0) }
    LaunchedEffect(allTransactions, previewRule) {
        previewMatchCount = withContext(Dispatchers.Default) {
            val validLogic = matchLogic != RuleMatchLogic.CUSTOM ||
                TransactionRuleEngine.isValidCustomLogic(customLogic, conditions.size)
            if (name.isBlank() || conditions.isEmpty() ||
                conditions.any { !isValidCondition(it) } || !validLogic
            ) {
                0
            } else {
                allTransactions.count { TransactionRuleEngine.matches(previewRule, it) }
            }
        }
    }

    fun saveRule() {
        val validConditions = conditions.isNotEmpty() && conditions.all(::isValidCondition)
        val validLogic = matchLogic != RuleMatchLogic.CUSTOM ||
            TransactionRuleEngine.isValidCustomLogic(customLogic, conditions.size)
        if (name.isBlank() || !validConditions) {
            validationMessage = "Enter a name and valid values for every condition."
        } else if (!validLogic) {
            validationMessage = "Check the custom logic and condition numbers."
        } else {
            val now = System.currentTimeMillis()
            val firstCondition = conditions.first()
            onSave(
                (initialRule ?: TransactionRule(
                    name = name.trim(),
                    type = firstCondition.type,
                    matchValue = firstCondition.value,
                    category = selectedCategory
                )).copy(
                    name = name.trim(),
                    type = firstCondition.type,
                    matchValue = firstCondition.value,
                    category = selectedCategory,
                    conditions = conditions,
                    matchLogic = matchLogic,
                    customLogic = customLogic.trim(),
                    updatedAtMillis = now
                ),
                selectedApplyMode
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.78f)
                .border(
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    if (initialRule == null || initialRule.id == 0L) "New rule" else "Edit rule",
                    style = MaterialTheme.typography.titleLarge
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Rule name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                RuleOptionField(
                    label = "Rule logic",
                    value = matchLogic,
                    options = RuleMatchLogic.entries,
                    optionLabel = { it.label },
                    onSelect = { matchLogic = it }
                )
                conditions.forEachIndexed { index, condition ->
                    EInkCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Condition ${index + 1}",
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (conditions.size > 1) {
                                    IconButton(
                                        onClick = {
                                            conditions = conditions.filterIndexed { i, _ -> i != index }
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove condition")
                                    }
                                }
                            }
                            RuleOptionField(
                                label = "Condition type",
                                value = condition.type,
                                options = TransactionRuleType.entries,
                                optionLabel = { it.label },
                                onSelect = { selected ->
                                    conditions = conditions.toMutableList().also {
                                        it[index] = RuleCondition(selected, "", "")
                                    }
                                }
                            )
                            when (condition.type) {
                                TransactionRuleType.CATEGORY_EQUALS -> {
                                    val conditionCategory =
                                        TransactionCategory.fromString(condition.value)
                                    RuleOptionField(
                                        label = "Category equals",
                                        value = conditionCategory,
                                        options = TransactionCategory.entries,
                                        optionLabel = { it.displayName },
                                        onSelect = { category ->
                                            conditions = conditions.toMutableList().also {
                                                it[index] = condition.copy(value = category.name)
                                            }
                                        }
                                    )
                                }
                                TransactionRuleType.AMOUNT_BETWEEN,
                                TransactionRuleType.DATE_RANGE -> {
                                    val labels = if (condition.type == TransactionRuleType.DATE_RANGE) {
                                        "Start date (yyyy-MM-dd)" to "End date (yyyy-MM-dd)"
                                    } else {
                                        "Minimum amount" to "Maximum amount"
                                    }
                                    OutlinedTextField(
                                        value = condition.value,
                                        onValueChange = { value ->
                                            conditions = conditions.toMutableList().also {
                                                it[index] = condition.copy(value = value)
                                            }
                                        },
                                        label = { Text(labels.first) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = condition.secondValue,
                                        onValueChange = { value ->
                                            conditions = conditions.toMutableList().also {
                                                it[index] = condition.copy(secondValue = value)
                                            }
                                        },
                                        label = { Text(labels.second) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                else -> {
                                    OutlinedTextField(
                                        value = condition.value,
                                        onValueChange = { value ->
                                            conditions = conditions.toMutableList().also {
                                                it[index] = condition.copy(value = value)
                                            }
                                        },
                                        label = {
                                            Text(
                                                if (condition.type == TransactionRuleType.AMOUNT_GREATER_THAN ||
                                                    condition.type == TransactionRuleType.AMOUNT_LESS_THAN
                                                ) "Amount" else "Value to match"
                                            )
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = {
                        conditions = conditions + RuleCondition(
                            TransactionRuleType.SMS_CONTAINS_TEXT,
                            ""
                        )
                    }
                ) { Text("+ Add condition") }
                if (matchLogic == RuleMatchLogic.CUSTOM) {
                    OutlinedTextField(
                        value = customLogic,
                        onValueChange = { customLogic = it },
                        label = { Text("Custom logic, e.g. 1 AND (2 OR 3)") },
                        supportingText = { Text("Use condition numbers with AND, OR, NOT and parentheses.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                RuleOptionField(
                    label = "Apply category",
                    value = selectedCategory,
                    options = TransactionCategory.entries.toList(),
                    optionLabel = { it.displayName },
                    onSelect = { selectedCategory = it }
                )
                Text(
                    "Matches $previewMatchCount transactions",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text("Apply to:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleApplyMode.entries.forEach { mode ->
                        EInkSelectionChip(
                            label = when (mode) {
                                RuleApplyMode.FUTURE_ONLY -> "Future only"
                                RuleApplyMode.EXISTING_ONLY -> "Existing only"
                                RuleApplyMode.EXISTING_AND_FUTURE -> "Existing + Future"
                            },
                            selected = selectedApplyMode == mode,
                            onClick = { selectedApplyMode = mode }
                        )
                    }
                }
                validationMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(onClick = ::saveRule) { Text("Save rule") }
            }
        }
    }
}

private fun isValidCondition(condition: RuleCondition): Boolean {
    if (condition.value.isBlank()) return false
    return when (condition.type) {
        TransactionRuleType.AMOUNT_GREATER_THAN,
        TransactionRuleType.AMOUNT_LESS_THAN ->
            condition.value.replace(",", "").toDoubleOrNull()?.isFinite() == true
        TransactionRuleType.AMOUNT_BETWEEN -> {
            val minimum = condition.value.replace(",", "").toDoubleOrNull()
            val maximum = condition.secondValue.replace(",", "").toDoubleOrNull()
            minimum != null && maximum != null && minimum.isFinite() &&
                maximum.isFinite() && minimum <= maximum
        }
        TransactionRuleType.DATE_RANGE -> {
            val start = parseLocalDate(condition.value)
            val end = parseLocalDate(condition.secondValue)
            start != null && end != null && !start.isAfter(end)
        }
        else -> true
    }
}

private fun parseLocalDate(value: String): LocalDate? = try {
    LocalDate.parse(value)
} catch (_: DateTimeParseException) {
    null
}

@Composable
private fun RuleApplicationPreviewDialog(
    rule: TransactionRule,
    preview: RuleApplicationPreview,
    allowManualOverride: Boolean,
    isBusy: Boolean,
    onManualOverrideChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review rule matches") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val conditions = rule.conditions.ifEmpty {
                    listOf(RuleCondition(rule.type, rule.matchValue))
                }
                Text(
                    "Rule: ${conditions.joinToString(" ${rule.matchLogic.name} ") { condition ->
                        "${condition.type.label} ${condition.value}" +
                            condition.secondValue.takeIf(String::isNotBlank)?.let { " – $it" }.orEmpty()
                    }}"
                )
                Text("Category: ${rule.category.displayName}")
                Text(
                    "Found ${preview.matchCount} matching transactions " +
                        "(${preview.higherPriorityCount} handled by a higher-priority rule)."
                )
                Text(
                    "${preview.manualOverrideCount} have manual categories and will be skipped unless you choose to override them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = preview.manualOverrideCount > 0) {
                            onManualOverrideChanged(!allowManualOverride)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = allowManualOverride,
                        onCheckedChange = onManualOverrideChanged,
                        enabled = preview.manualOverrideCount > 0
                    )
                    Text(
                        text = "Reapply rules over manual categories",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onApply, enabled = !isBusy) {
                Text(if (isBusy) "Applying…" else "Apply")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") } },
        shape = RoundedCornerShape(8.dp)
    )
}

@Composable
private fun <T> RuleOptionField(
    label: String,
    value: T,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = optionLabel(value),
            onValueChange = {},
            label = { Text(label) },
            readOnly = true,
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Choose $label")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
