package com.example.spendtracker.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.spendtracker.domain.model.DebtRecord
import com.example.spendtracker.domain.model.RuleCondition
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionRule

@Composable
fun GlobalSearchDialog(
    transactions: List<TransactionItem>,
    rules: List<TransactionRule>,
    debtRecords: List<DebtRecord>,
    onDismiss: () -> Unit,
    onTransactionSelected: (Long) -> Unit,
    onRuleSelected: (Long) -> Unit,
    onDebtSelected: (DebtRecord) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val matchingTransactions = remember(query, transactions) {
        transactions.filter { transaction ->
            listOf(
                transaction.receiverName,
                transaction.senderName,
                transaction.upiId,
                transaction.merchant,
                transaction.category.displayName,
                transaction.amount.toString(),
                transaction.notes
            ).any { it.contains(query, ignoreCase = true) }
        }.take(8)
    }
    val matchingRules = remember(query, rules) {
        rules.filter { rule ->
            val conditions = rule.conditions.ifEmpty {
                listOf(RuleCondition(rule.type, rule.matchValue))
            }
            rule.name.contains(query, ignoreCase = true) ||
                rule.customLogic.contains(query, ignoreCase = true) ||
                conditions.any { condition ->
                    condition.value.contains(query, ignoreCase = true) ||
                        condition.secondValue.contains(query, ignoreCase = true) ||
                        condition.type.label.contains(query, ignoreCase = true)
                }
        }.take(8)
    }
    val matchingDebts = remember(query, debtRecords) {
        debtRecords.filter { record ->
            listOf(
                record.personName,
                record.phoneNumber,
                record.originalAmount.toString(),
                record.outstandingAmount.toString(),
                record.notes
            ).any { it.contains(query, ignoreCase = true) }
        }.take(8)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Search Ink Ledger", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Transactions, rules and lending") }
                )
                if (query.isBlank()) {
                    Text(
                        "Search merchants, receivers, UPI IDs, categories, amounts, notes, rules, or people.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (matchingTransactions.isNotEmpty()) {
                            item { SearchGroupHeader("TRANSACTIONS") }
                            items(matchingTransactions, key = { "transaction-${it.id}" }) { transaction ->
                                SearchResult(
                                    title = transaction.displayName,
                                    subtitle = "${transaction.type.display} · ${com.example.spendtracker.core.format.MoneyFormatter.format(transaction.amount)} · ${transaction.category.displayName}",
                                    onClick = { onTransactionSelected(transaction.id) }
                                )
                            }
                        }
                        if (matchingRules.isNotEmpty()) {
                            item { SearchGroupHeader("RULES") }
                            items(matchingRules, key = { "rule-${it.id}" }) { rule ->
                                SearchResult(
                                    title = rule.name,
                                    subtitle = "${rule.matchLogic.label} · ${rule.category.displayName}",
                                    onClick = { onRuleSelected(rule.id) }
                                )
                            }
                        }
                        if (matchingDebts.isNotEmpty()) {
                            item { SearchGroupHeader("LENDING") }
                            items(matchingDebts, key = { "debt-${it.id}" }) { record ->
                                SearchResult(
                                    title = record.personName,
                                    subtitle = "${record.type.name} · outstanding ${record.outstandingAmount}",
                                    onClick = { onDebtSelected(record) }
                                )
                            }
                        }
                        if (matchingTransactions.isEmpty() && matchingRules.isEmpty() && matchingDebts.isEmpty()) {
                            item {
                                Text(
                                    "No matching records.",
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun SearchGroupHeader(title: String) {
    Text(
        title,
        modifier = Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SearchResult(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
