package com.example.spendtracker.presentation.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.presentation.components.EInkButton
import com.example.spendtracker.presentation.components.EInkCard
import com.example.spendtracker.presentation.components.EInkSectionHeader
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AddEntryScreen(
    viewModel: LedgerViewModel,
    onVoiceClick: () -> Unit,
    onReceiptScanClick: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var amountText by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf(TransactionType.DEBIT) }
    var selectedCategory by remember { mutableStateOf(TransactionCategory.FOOD_DINING) }
    var merchant by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val dateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "POST TRANSACTION",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "RECORD IN LOCAL LEDGER",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.5.sp
                )
            }

            Row {
                IconButton(onClick = onVoiceClick) {
                    Icon(Icons.Default.Mic, contentDescription = "Voice Entry")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Input Method Banner: Voice & Receipt OCR
        EInkCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EInkButton(
                    text = "🎤 VOICE ENTRY",
                    onClick = onVoiceClick,
                    isPrimary = false,
                    modifier = Modifier.weight(1f)
                )
                EInkButton(
                    text = "📷 SCAN RECEIPT",
                    onClick = onReceiptScanClick,
                    isPrimary = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 1. Transaction Type Toggle (Debit vs Credit)
        EInkSectionHeader(title = "Type")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(
                        BorderStroke(
                            1.dp,
                            if (selectedType == TransactionType.DEBIT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        RectangleShape
                    )
                    .background(
                        if (selectedType == TransactionType.DEBIT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        RectangleShape
                    )
                    .clickable {
                        selectedType = TransactionType.DEBIT
                        selectedCategory = TransactionCategory.FOOD_DINING
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "DEBIT (EXPENSE)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedType == TransactionType.DEBIT) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(
                        BorderStroke(
                            1.dp,
                            if (selectedType == TransactionType.CREDIT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        RectangleShape
                    )
                    .background(
                        if (selectedType == TransactionType.CREDIT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        RectangleShape
                    )
                    .clickable {
                        selectedType = TransactionType.CREDIT
                        selectedCategory = TransactionCategory.SALARY
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "CREDIT (INCOME)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedType == TransactionType.CREDIT) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Amount Input
        EInkSectionHeader(title = "Amount (₹)")
        OutlinedTextField(
            value = amountText,
            onValueChange = {
                amountText = it
                amountError = null
            },
            placeholder = { Text("0.00") },
            textStyle = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = amountError != null,
            supportingText = amountError?.let { message -> { Text(message) } },
            shape = RectangleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Category Selection
        EInkSectionHeader(title = "Category")
        val availableCategories = if (selectedType == TransactionType.DEBIT) {
            TransactionCategory.defaultExpenseList()
        } else {
            TransactionCategory.defaultIncomeList()
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            availableCategories.chunked(2).forEach { rowCats ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowCats.forEach { cat ->
                        val isSelected = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .weight(1f)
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
                                .clickable { selectedCategory = cat }
                                .padding(vertical = 8.dp, horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (rowCats.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 4. Merchant / Payee
        EInkSectionHeader(title = "Payee / Merchant / Entity")
        OutlinedTextField(
            value = merchant,
            onValueChange = { merchant = it },
            placeholder = { Text("e.g. Starbucks, Swiggy, Employer, Landlord") },
            shape = RectangleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 5. Description / Accounting Note
        EInkSectionHeader(title = "Journal Description / Note")
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            placeholder = { Text("Optional memo or purpose of transaction") },
            shape = RectangleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 6. Date Picker
        EInkSectionHeader(title = "Posting Date")
        EInkCard(
            modifier = Modifier.clickable {
                val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                DatePickerDialog(
                    context,
                    { _, y, m, d ->
                        cal.set(Calendar.YEAR, y)
                        cal.set(Calendar.MONTH, m)
                        cal.set(Calendar.DAY_OF_MONTH, d)
                        dateMillis = cal.timeInMillis
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateFormat.format(Date(dateMillis)),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace
                )
                Icon(Icons.Default.DateRange, contentDescription = "Pick Date")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Save Button
        EInkButton(
            text = "POST TRANSACTION TO LEDGER",
            onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                if (amt.isFinite() && amt > 0.0) {
                    viewModel.addManualTransaction(
                        amount = amt,
                        type = selectedType,
                        category = selectedCategory,
                        merchant = merchant,
                        description = description,
                        dateMillis = dateMillis
                    )
                    // Reset fields
                    amountText = ""
                    merchant = ""
                    description = ""
                } else {
                    amountError = "Enter a valid amount greater than zero."
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(30.dp))
    }
}
