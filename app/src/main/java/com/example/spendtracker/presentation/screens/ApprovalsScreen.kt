package com.example.spendtracker.presentation.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.toDisplayTitleCase
import com.example.spendtracker.domain.model.TransactionKind
import com.example.spendtracker.presentation.components.EInkButton
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ApprovalsScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit
) {
    val reviewQueue by viewModel.reviewQueue.collectAsState()
    val reviewDateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    val scrollState = rememberScrollState()
    var expandedReviewItemId by remember { mutableStateOf<Long?>(null) }
    var showDismissAllConfirmation by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "SMS APPROVALS",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "Review each proposed transaction before adding it to your ledger.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
        )

        if (reviewQueue.isEmpty()) {
            EInkCard {
                Text(
                    text = "No messages awaiting approval.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            EInkCard(borderColor = MaterialTheme.colorScheme.outline) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${reviewQueue.size} PENDING",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { showDismissAllConfirmation = true }) {
                            Text("DISMISS ALL")
                        }
                    }

                    reviewQueue.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        ReviewQueueEntry(
                            item = item,
                            dateFormat = reviewDateFormat,
                            isExpanded = expandedReviewItemId == item.id,
                            onToggle = {
                                expandedReviewItemId = if (expandedReviewItemId == item.id) {
                                    null
                                } else {
                                    item.id
                                }
                            },
                            onApprove = {
                                expandedReviewItemId = null
                                viewModel.approveReviewItem(item)
                            },
                            onDismiss = {
                                expandedReviewItemId = null
                                viewModel.dismissReviewItem(item.id)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showDismissAllConfirmation) {
        AlertDialog(
            onDismissRequest = { showDismissAllConfirmation = false },
            title = { Text("Dismiss all pending messages?") },
            text = {
                Text(
                    "This removes all ${reviewQueue.size} messages awaiting approval. None will be added to your ledger."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissAllReviewItems()
                        expandedReviewItemId = null
                        showDismissAllConfirmation = false
                    }
                ) {
                    Text("DISMISS ALL")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDismissAllConfirmation = false }) {
                    Text("CANCEL")
                }
            },
            shape = RectangleShape
        )
    }
}

@Composable
private fun ReviewQueueEntry(
    item: TransactionItem,
    dateFormat: SimpleDateFormat,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onApprove: () -> Unit,
    onDismiss: () -> Unit
) {
    val direction = if (item.type.isDebit) "DEBIT" else "CREDIT"
    val party = if (item.type.isDebit) {
        item.receiverName.ifBlank { item.merchant }.toDisplayTitleCase()
    } else {
        item.senderName.ifBlank { item.merchant }.toDisplayTitleCase()
    }
    val partyDescription = when {
        party.isBlank() -> ""
        item.type.isDebit -> " to $party"
        else -> " from $party"
    }
    val kindDescription = item.transactionKind.displayName
        .takeUnless { item.transactionKind == TransactionKind.OTHER }
        ?: "Bank transaction"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Proposed $direction · ${com.example.spendtracker.core.format.MoneyFormatter.format(item.amount)}$partyDescription",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$kindDescription · ${item.category.displayName} · ${dateFormat.format(Date(item.dateMillis))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = if (isExpanded) "HIDE DETAILS" else "REVIEW",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }

    if (isExpanded) {
        Text(
            text = "Match confidence ${item.confidence.score}%. Check the original message before adding it to the ledger.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (item.smsSenderId.isNotBlank()) {
            Text(
                text = "SENDER: ${item.smsSenderId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Text(
            text = item.originalSms.ifBlank {
                item.description.ifBlank { "Original SMS message is unavailable." }
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EInkButton(
                text = "ADD TO LEDGER",
                onClick = onApprove,
                modifier = Modifier.weight(1f)
            )
            EInkButton(
                text = "DISMISS",
                onClick = onDismiss,
                isPrimary = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
