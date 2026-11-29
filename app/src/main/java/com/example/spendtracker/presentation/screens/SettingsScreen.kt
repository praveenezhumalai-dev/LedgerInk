package com.example.spendtracker.presentation.screens

import android.content.Context
import android.content.Intent
import android.content.ActivityNotFoundException
import android.widget.Toast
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.spendtracker.domain.export.LedgerExporter
import com.example.spendtracker.presentation.components.EInkButton
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.EInkSectionHeader
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.File

@Composable
fun SettingsScreen(
    viewModel: LedgerViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsState()
    val transactions by viewModel.allTransactions.collectAsState()

    var showBudgetDialog by remember { mutableStateOf(false) }
    var budgetInput by remember { mutableStateOf("") }
    var showClearDataDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(
            text = "SYSTEM SETTINGS",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "PREFERENCES & DATA MANAGEMENT",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 1. Appearance / E-Ink Inversion
        EInkSectionHeader(title = "Display Mode")
        EInkCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Dark Mode Inversion",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Inverts black ink on white paper to white on black",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.isDarkMode,
                    onCheckedChange = { viewModel.toggleDarkMode(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Budget Settings
        EInkSectionHeader(title = "Monthly Budget")
        EInkCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monthly Spending Cap",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Current: ₹${settings.monthlyBudget.toInt()}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                EInkButton(
                    text = "EDIT",
                    onClick = {
                        budgetInput = settings.monthlyBudget.toInt().toString()
                        showBudgetDialog = true
                    },
                    isPrimary = false
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Export Data (CSV and Excel .xlsx)
        EInkSectionHeader(title = "Verified Data Export")
        EInkCard {
            Column {
                Text(
                    text = "Export Verified Ledger Entries",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Generates standalone CSV file or 3-sheet Excel (.xlsx) accounting workbook with monthly & category summaries.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EInkButton(
                        text = "EXPORT CSV",
                        onClick = {
                            launchExport(
                                scope = scope,
                                context = context,
                                format = "CSV",
                                mimeType = "text/csv"
                            ) { LedgerExporter.exportToCsv(context, transactions) }
                        },
                        isPrimary = false,
                        modifier = Modifier.weight(1f)
                    )
                    EInkButton(
                        text = "EXPORT EXCEL (.XLSX)",
                        onClick = {
                            launchExport(
                                scope = scope,
                                context = context,
                                format = "Excel",
                                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                            ) { LedgerExporter.exportToExcel(context, transactions) }
                        },
                        isPrimary = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Privacy & Offline Ledger Security
        EInkSectionHeader(title = "Privacy & Storage")
        EInkCard {
            Column {
                Text(
                    text = "100% Offline & Private",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "LedgerInk has no analytics trackers, no advertising SDKs, and no cloud server connections. All SMS scans and voice transcripts are parsed strictly on-device using local regular expressions and Android ML Kit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                EInkButton(
                    text = "PURGE ALL LEDGER DATA",
                    onClick = { showClearDataDialog = true },
                    isPrimary = false
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }

    // Budget Edit Dialog
    if (showBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Update Monthly Budget", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = budgetInput,
                    onValueChange = { budgetInput = it },
                    placeholder = { Text("e.g. 25000") },
                    shape = RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val num = budgetInput.toDoubleOrNull()
                        if (num != null && num > 0) {
                            viewModel.updateBudget(num)
                        }
                        showBudgetDialog = false
                    }
                ) {
                    Text("SAVE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("CANCEL")
                }
            },
            shape = RectangleShape,
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // Clear Data Confirmation Dialog
    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text("Purge All Ledger Data?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This permanently deletes all transaction records and review queue items from the local Room database.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllData()
                        showClearDataDialog = false
                    }
                ) {
                    Text("DELETE ALL", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("CANCEL")
                }
            },
            shape = RectangleShape,
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

private fun shareExportedFile(context: Context, file: File, mimeType: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Ledger Export"))
}

private fun launchExport(
    scope: CoroutineScope,
    context: Context,
    format: String,
    mimeType: String,
    createFile: () -> File
) {
    scope.launch {
        val file = try {
            withContext(Dispatchers.IO) { createFile() }
        } catch (error: IOException) {
            Toast.makeText(context, "$format export failed: ${error.localizedMessage ?: "I/O error"}", Toast.LENGTH_LONG).show()
            return@launch
        } catch (error: IllegalArgumentException) {
            Toast.makeText(context, "$format export failed: ${error.localizedMessage ?: "invalid export data"}", Toast.LENGTH_LONG).show()
            return@launch
        } catch (error: IllegalStateException) {
            Toast.makeText(context, "$format export failed: ${error.localizedMessage ?: "export could not be completed"}", Toast.LENGTH_LONG).show()
            return@launch
        }

        try {
            shareExportedFile(context, file, mimeType)
        } catch (error: ActivityNotFoundException) {
            Toast.makeText(context, "No app is available to share the $format export.", Toast.LENGTH_LONG).show()
        } catch (error: IllegalArgumentException) {
            Toast.makeText(context, "$format export could not be shared: ${error.localizedMessage ?: "invalid file"}", Toast.LENGTH_LONG).show()
        } catch (error: SecurityException) {
            Toast.makeText(context, "$format export could not be shared because access was denied.", Toast.LENGTH_LONG).show()
        }
    }
}
