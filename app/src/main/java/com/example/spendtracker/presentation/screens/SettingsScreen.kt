package com.example.spendtracker.presentation.screens

import android.content.Context
import android.content.Intent
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.spendtracker.core.theme.LocalLedgerMonoFontFamily
import com.example.spendtracker.domain.export.LedgerExporter
import com.example.spendtracker.R
import com.example.spendtracker.domain.model.GenZFontChoice
import com.example.spendtracker.domain.model.GenZTextScale
import com.example.spendtracker.presentation.components.EInkButton
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.EInkScreenHeader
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
    viewModel: LedgerViewModel,
    onManageRules: () -> Unit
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
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp)
    ) {
        EInkScreenHeader(title = "Settings", subtitle = "Preferences and data management")

        Spacer(modifier = Modifier.height(10.dp))

        EInkSectionHeader(title = stringResource(R.string.appearance_style_title))
        EInkCard {
            Column {
                Text(
                    text = stringResource(R.string.appearance_style_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !settings.isGenZTheme,
                        onClick = { viewModel.setGenZTheme(false) },
                        label = { Text(stringResource(R.string.appearance_style_eink)) }
                    )
                    FilterChip(
                        selected = settings.isGenZTheme,
                        onClick = { viewModel.setGenZTheme(true) },
                        label = { Text(stringResource(R.string.appearance_style_genz)) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        EInkSectionHeader(title = stringResource(R.string.appearance_font_title))
        EInkCard {
            Column {
                Text(
                    text = stringResource(R.string.appearance_font_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GenZFontChoice.values().forEach { choice ->
                        val label = when (choice) {
                            GenZFontChoice.BRAND_PAIRING -> R.string.font_choice_brand_pairing
                            GenZFontChoice.MANROPE -> R.string.font_choice_manrope
                            GenZFontChoice.DM_SANS -> R.string.font_choice_dm_sans
                            GenZFontChoice.PLUS_JAKARTA_SANS -> R.string.font_choice_plus_jakarta_sans
                            GenZFontChoice.SPACE_GROTESK -> R.string.font_choice_space_grotesk
                            GenZFontChoice.INSTRUMENT_SANS -> R.string.font_choice_instrument_sans
                            GenZFontChoice.SYSTEM_SANS -> R.string.font_choice_system_sans
                            GenZFontChoice.SERIF -> R.string.font_choice_serif
                        }
                        FilterChip(
                            selected = settings.genZFontChoice == choice.storageKey,
                            onClick = { viewModel.setGenZFontChoice(choice) },
                            label = { Text(stringResource(label)) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.appearance_text_size),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GenZTextScale.values().forEach { scale ->
                        val label = when (scale) {
                            GenZTextScale.STANDARD -> R.string.font_scale_standard
                            GenZTextScale.LARGE -> R.string.font_scale_large
                            GenZTextScale.EXTRA_LARGE -> R.string.font_scale_extra_large
                        }
                        FilterChip(
                            selected = settings.genZTextScalePercent == scale.percent,
                            onClick = { viewModel.setGenZTextScale(scale) },
                            label = { Text(stringResource(label)) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.appearance_bold_text),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Switch(
                        checked = settings.genZBoldText,
                        onCheckedChange = viewModel::setGenZBoldText
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(9.dp))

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
                        text = "Dark appearance",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Use Ledger Ink's low-glare dark theme",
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

        Spacer(modifier = Modifier.height(9.dp))

        EInkSectionHeader(title = "Transaction Rules")
        EInkCard {
            Column {
                Text(
                    text = "Automatic categorization",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Create rules for SMS text, receiver, UPI ID, sender, bank, amount, or category.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                EInkButton(
                    text = "MANAGE RULES",
                    onClick = onManageRules,
                    isPrimary = false
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        EInkSectionHeader(title = "Fixed categories")
        EInkCard {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Spend changes in these categories are labeled Changed instead of High.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val fixedCategories = remember(settings.fixedCategoryNames) {
                    settings.fixedCategoryNames
                        .split(',')
                        .map(String::trim)
                        .mapNotNull { name ->
                            com.example.spendtracker.domain.model.TransactionCategory.entries
                                .firstOrNull { it.name == name }
                        }
                        .toSet()
                }
                com.example.spendtracker.domain.model.TransactionCategory.entries
                    .filter {
                        !it.isIncomeCategory &&
                            !it.isSharedCategory &&
                            it != com.example.spendtracker.domain.model.TransactionCategory.UPI_VERIFICATION
                    }
                    .forEach { category ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = category in fixedCategories,
                                onCheckedChange = { checked ->
                                    viewModel.setFixedCategory(category, checked)
                                }
                            )
                            Text(
                                category.displayName,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        viewModel.setFixedCategory(category, category !in fixedCategories)
                                    }
                            )
                        }
                    }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        EInkSectionHeader(title = "App Lock")
        EInkCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fingerprint / biometric lock",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Require device biometrics to open Ledger Ink",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.biometricEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            viewModel.setBiometricLockEnabled(false)
                        } else {
                            val availability = BiometricManager.from(context)
                                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                            if (availability == BiometricManager.BIOMETRIC_SUCCESS) {
                                viewModel.setBiometricLockEnabled(true)
                            } else {
                                Toast.makeText(
                                    context,
                                    "Set up device biometrics before enabling the app lock.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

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
                        text = "Current: ${com.example.spendtracker.core.format.MoneyFormatter.format(settings.monthlyBudget)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = LocalLedgerMonoFontFamily.current,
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

        Spacer(modifier = Modifier.height(9.dp))

        EInkSectionHeader(title = "Balance privacy and totals")
        EInkCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Include stale balances in total", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Balances older than 30 days are tagged stale.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.includeStaleBalancesInTotal,
                        onCheckedChange = viewModel::setIncludeStaleBalances
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Keep original SMS", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Store up to 160 characters with each balance reading.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.keepOriginalBalanceSms,
                        onCheckedChange = viewModel::setKeepOriginalBalanceSms
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        // 3. Export Data (CSV)
        EInkSectionHeader(title = "Verified Data Export")
        EInkCard {
            Column {
                Text(
                    text = "Export Verified Ledger Entries",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Generates a standalone CSV file with verified ledger entries.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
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
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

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
                    text = "Ledger Ink has no analytics trackers, no advertising SDKs, and no cloud server connections. All SMS scans and voice transcripts are parsed strictly on-device using local regular expressions and Android ML Kit.",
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

        Spacer(modifier = Modifier.height(18.dp))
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
                    shape = RoundedCornerShape(12.dp),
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
            shape = RoundedCornerShape(12.dp),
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
            shape = RoundedCornerShape(12.dp),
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
