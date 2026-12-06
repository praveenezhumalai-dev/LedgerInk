package com.example.spendtracker.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.spendtracker.domain.model.ReceiptLineItem
import com.example.spendtracker.domain.model.CategoryConfidence
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType

@Composable
fun TransactionDraftDialog(
    draft: TransactionItem,
    feedback: String,
    onDismiss: () -> Unit,
    onSave: (TransactionItem) -> Unit
) {
    var editing by remember(draft) { mutableStateOf(false) }
    var amountText by remember(draft) { mutableStateOf(draft.amount.toString()) }
    var merchant by remember(draft) { mutableStateOf(draft.merchant) }
    var description by remember(draft) { mutableStateOf(draft.description) }
    var type by remember(draft) { mutableStateOf(draft.type) }
    var category by remember(draft) { mutableStateOf(draft.category) }
    var rememberCategoryForMerchant by remember(draft) { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf(false) }

    val lineDescriptions = remember(draft) {
        mutableStateListOf<String>().apply {
            addAll(draft.receiptLineItems.map { it.description })
        }
    }
    val lineAmounts = remember(draft) {
        mutableStateListOf<String>().apply {
            addAll(draft.receiptLineItems.map { it.amount.toString() })
        }
    }

    val availableCategories = if (type == TransactionType.DEBIT) {
        TransactionCategory.defaultExpenseList()
    } else {
        TransactionCategory.defaultIncomeList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (editing) "Edit Before Saving" else "Confirm Identified Entry")
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = feedback, style = MaterialTheme.typography.bodyMedium)

                if (editing) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; validationError = false },
                        label = { Text("Total amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = merchant,
                        onValueChange = { merchant = it },
                        label = { Text("Payee / Merchant") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                type = TransactionType.DEBIT
                                if (category !in TransactionCategory.defaultExpenseList()) {
                                    category = TransactionCategory.FOOD_DINING
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (type == TransactionType.DEBIT) "✓ DEBIT" else "DEBIT")
                        }
                        TextButton(
                            onClick = {
                                type = TransactionType.CREDIT
                                if (category !in TransactionCategory.defaultIncomeList()) {
                                    category = TransactionCategory.SALARY
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (type == TransactionType.CREDIT) "✓ CREDIT" else "CREDIT")
                        }
                    }
                    TextButton(onClick = { showCategoryPicker = true }) {
                        Text("CATEGORY: ${category.displayName}")
                    }
                    if (category != draft.category && merchant.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = rememberCategoryForMerchant,
                                onCheckedChange = { rememberCategoryForMerchant = it }
                            )
                            Text(
                                "Apply this category to future transactions from $merchant",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description / Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = "Amount: ${com.example.spendtracker.core.format.MoneyFormatter.format(draft.amount)}\nType: ${draft.type.display}\nCategory: ${draft.category.displayName}\nEntity: ${draft.merchant}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                if (draft.source.name == "OCR_RECEIPT") {
                    Text(
                        text = "RECEIPT LINE ITEMS",
                        style = MaterialTheme.typography.labelLarge
                    )
                    if (lineDescriptions.isEmpty()) {
                        Text(
                            text = "No individual items were detected. Use EDIT BEFORE SAVING to add them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        lineDescriptions.indices.forEach { index ->
                            if (editing) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    OutlinedTextField(
                                        value = lineDescriptions[index],
                                        onValueChange = { lineDescriptions[index] = it },
                                        label = { Text("Item") },
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    OutlinedTextField(
                                        value = lineAmounts[index],
                                        onValueChange = {
                                            lineAmounts[index] = it
                                            validationError = false
                                        },
                                        label = { Text("₹") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(0.7f)
                                    )
                                    IconButton(onClick = {
                                        lineDescriptions.removeAt(index)
                                        lineAmounts.removeAt(index)
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove item")
                                    }
                                }
                            } else {
                                val amountText = lineAmounts[index].toDoubleOrNull()
                                    ?.let(com.example.spendtracker.core.format.MoneyFormatter::format)
                                    ?: lineAmounts[index]
                                Text(
                                    text = "${lineDescriptions[index]} — $amountText",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    if (editing) {
                        TextButton(
                            onClick = {
                                lineDescriptions.add("")
                                lineAmounts.add("")
                            }
                        ) {
                            Text("ADD LINE ITEM")
                        }
                    }
                }

                if (validationError) {
                    Text(
                        text = "Check the total and ensure each receipt item has a name and positive amount.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (!editing) {
                        onSave(draft)
                    } else {
                        val amount = amountText.toDoubleOrNull()
                        val parsedItems = lineDescriptions.indices.map { index ->
                            val itemAmount = lineAmounts[index].toDoubleOrNull()
                            if (lineDescriptions[index].isBlank() || itemAmount == null ||
                                !itemAmount.isFinite() || itemAmount <= 0.0
                            ) {
                                null
                            } else {
                                ReceiptLineItem(lineDescriptions[index].trim(), itemAmount)
                            }
                        }
                        if (amount == null || !amount.isFinite() || amount <= 0.0 ||
                            amount > 100_000_000.0 || merchant.isBlank() || parsedItems.any { it == null }
                        ) {
                            validationError = true
                        } else {
                            onSave(
                                draft.copy(
                                    amount = amount,
                                    type = type,
                                    category = category,
                                    categoryConfidence = if (category != draft.category) {
                                        CategoryConfidence.HIGH
                                    } else {
                                        draft.categoryConfidence
                                    },
                                    categoryConfidenceScore = if (category != draft.category) {
                                        100
                                    } else {
                                        draft.categoryConfidenceScore
                                    },
                                    rememberCategoryForMerchant = category != draft.category &&
                                        rememberCategoryForMerchant,
                                    merchant = merchant.trim(),
                                    description = description,
                                    receiptLineItems = parsedItems.filterNotNull()
                                )
                            )
                        }
                    }
                }
            ) {
                Text("SAVE TO LEDGER")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("CANCEL") }
                if (!editing) {
                    TextButton(onClick = { editing = true }) {
                        Text("EDIT BEFORE SAVING")
                    }
                }
            }
        },
        shape = androidx.compose.ui.graphics.RectangleShape,
        containerColor = MaterialTheme.colorScheme.surface
    )

    if (showCategoryPicker) {
        AlertDialog(
            onDismissRequest = { showCategoryPicker = false },
            title = { Text("Select Category") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    availableCategories.forEach { option ->
                        TextButton(
                            onClick = {
                                category = option
                                showCategoryPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(option.displayName)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryPicker = false }) { Text("CLOSE") }
            }
        )
    }
}
