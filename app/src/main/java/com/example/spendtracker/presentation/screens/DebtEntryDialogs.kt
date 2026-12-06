@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.spendtracker.presentation.screens

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.spendtracker.domain.model.DebtPayment
import com.example.spendtracker.domain.model.DebtRecord
import com.example.spendtracker.domain.model.DebtReminderTiming
import com.example.spendtracker.domain.model.DebtType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DebtRecordFormDialog(
    record: DebtRecord?,
    type: DebtType,
    onDismiss: () -> Unit,
    onSave: (DebtRecord) -> Unit
) {
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var personName by remember(record) { mutableStateOf(record?.personName.orEmpty()) }
    var phoneNumber by remember(record) { mutableStateOf(record?.phoneNumber.orEmpty()) }
    var amountText by remember(record) {
        mutableStateOf(record?.originalAmount?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var dateCreated by remember(record) {
        mutableLongStateOf(record?.dateCreated ?: startOfToday())
    }
    var dueDate by remember(record) { mutableStateOf(record?.dueDate) }
    var notes by remember(record) { mutableStateOf(record?.notes.orEmpty()) }
    var reminderEnabled by remember(record) { mutableStateOf(record?.isReminderEnabled ?: false) }
    var reminderTiming by remember(record) {
        mutableStateOf(record?.reminderTiming ?: DebtReminderTiming.ONE_DAY_BEFORE)
    }
    var customReminderDate by remember(record) { mutableStateOf(record?.customReminderDate) }
    var photoUri by remember(record) { mutableStateOf(record?.photoUri) }
    var showTimingOptions by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
        if (!granted) {
            Toast.makeText(context, "Notification permission is needed for reminders.", Toast.LENGTH_LONG).show()
        }
    }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                photoUri = uri.toString()
            } catch (exception: SecurityException) {
                Toast.makeText(context, exception.message ?: "Photo permission was not granted.", Toast.LENGTH_LONG).show()
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                if (record == null) "Add ${type.label()} entry" else "Edit entry",
                style = MaterialTheme.typography.titleLarge
            )
                OutlinedTextField(
                    value = personName,
                    onValueChange = { personName = it; formError = null },
                    label = { Text("Person name *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; formError = null },
                    label = { Text("Amount *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                TextButton(
                    onClick = {
                        showDebtDatePicker(context, dateCreated) { dateCreated = it }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "${if (type == DebtType.LENT) "Date given" else "Date borrowed"}: ${
                            dateFormat.format(Date(dateCreated))
                        }"
                    )
                }
                TextButton(
                    onClick = {
                        showDebtDatePicker(context, dueDate ?: dateCreated) { dueDate = it }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val dueDateLabel = if (type == DebtType.LENT) {
                        "Expected return"
                    } else {
                        "Expected repayment"
                    }
                    Text(
                        dueDate?.let { "$dueDateLabel: ${dateFormat.format(Date(it))}" }
                            ?: "Set $dueDateLabel date"
                    )
                }
                if (dueDate != null) {
                    TextButton(onClick = { dueDate = null }, modifier = Modifier.fillMaxWidth()) {
                        Text("CLEAR EXPECTED DATE")
                    }
                }
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Phone number") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Reminder enabled")
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { enabled ->
                            if (!enabled) {
                                reminderEnabled = false
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                reminderEnabled = true
                            }
                        }
                    )
                }
                if (reminderEnabled) {
                    Column {
                        TextButton(onClick = { showTimingOptions = true }) {
                            Text("Reminder timing: ${reminderTiming.label()}")
                        }
                        DropdownMenu(
                            expanded = showTimingOptions,
                            onDismissRequest = { showTimingOptions = false }
                        ) {
                            DebtReminderTiming.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label()) },
                                    onClick = {
                                        reminderTiming = option
                                        showTimingOptions = false
                                    }
                                )
                            }
                        }
                        if (reminderTiming == DebtReminderTiming.CUSTOM_DATE) {
                            TextButton(
                                onClick = {
                                    showDebtDatePicker(
                                        context,
                                        customReminderDate ?: dueDate ?: dateCreated
                                    ) { customReminderDate = it }
                                }
                            ) {
                                Text(
                                    customReminderDate?.let {
                                        "Custom reminder: ${dateFormat.format(Date(it))}"
                                    } ?: "Choose custom reminder date"
                                )
                            }
                        }
                    }
                }
                if (type == DebtType.LENT) {
                    TextButton(
                        onClick = { photoPicker.launch(arrayOf("image/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (photoUri == null) "ATTACH PHOTO (OPTIONAL)" else "CHANGE ATTACHED PHOTO")
                    }
                }
                formError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("CANCEL") }
                TextButton(
                    onClick = {
                        val amount = amountText.toDoubleOrNull()
                        when {
                            personName.isBlank() -> formError = "Person name is required."
                            amount == null || !amount.isFinite() || amount <= 0 ->
                                formError = "Enter a finite amount greater than zero."
                            reminderEnabled && dueDate == null -> formError = "Set an expected date to enable reminders."
                            reminderEnabled && reminderTiming == DebtReminderTiming.CUSTOM_DATE &&
                                customReminderDate == null -> formError = "Choose a custom reminder date."
                            else -> {
                                val now = System.currentTimeMillis()
                                onSave(
                                    (record ?: DebtRecord(
                                        type = type,
                                        personName = personName.trim(),
                                        originalAmount = amount,
                                        dateCreated = dateCreated
                                    )).copy(
                                        type = type,
                                        personName = personName.trim(),
                                        phoneNumber = phoneNumber.trim(),
                                        originalAmount = amount,
                                        outstandingAmount = record?.outstandingAmount ?: amount,
                                        dateCreated = dateCreated,
                                        dueDate = dueDate,
                                        notes = notes.trim(),
                                        isReminderEnabled = reminderEnabled,
                                        reminderTiming = reminderTiming,
                                        customReminderDate = customReminderDate,
                                        photoUri = photoUri,
                                        modifiedDate = now
                                    )
                                )
                            }
                        }
                    }
                ) { Text("SAVE") }
            }
        }
    }
}

@Composable
fun DebtPaymentDialog(
    record: DebtRecord,
    onDismiss: () -> Unit,
    onSave: (DebtPayment) -> Unit
) {
    val context = LocalContext.current
    var amountText by remember(record.id) { mutableStateOf("") }
    var paymentDate by remember(record.id) { mutableLongStateOf(startOfToday()) }
    var notes by remember(record.id) { mutableStateOf("") }
    var error by remember(record.id) { mutableStateOf<String?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (record.type == DebtType.LENT) "Record received payment" else "Record repayment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Outstanding: ${com.example.spendtracker.core.format.MoneyFormatter.format(record.outstandingAmount)}")
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("Payment amount *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                TextButton(
                    onClick = {
                        showDebtDatePicker(context, paymentDate) { paymentDate = it }
                    }
                ) {
                    Text("Payment date: ${dateFormat.format(Date(paymentDate))}")
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amount = amountText.toDoubleOrNull()
                when {
                    amount == null || !amount.isFinite() || amount <= 0 ->
                        error = "Enter a finite payment greater than zero."
                    amount > record.outstandingAmount + 0.00001 -> error = "Payment exceeds outstanding balance."
                    else -> onSave(
                        DebtPayment(
                            debtRecordId = record.id,
                            amount = amount,
                            paymentDate = paymentDate,
                            notes = notes.trim()
                        )
                    )
                }
            }) { Text("SAVE PAYMENT") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } }
    )
}

private fun showDebtDatePicker(
    context: android.content.Context,
    initialDate: Long,
    onDateSelected: (Long) -> Unit
) {
    val calendar = Calendar.getInstance().apply { timeInMillis = initialDate }
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            calendar.set(year, month, dayOfMonth, 0, 0, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            onDateSelected(calendar.timeInMillis)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}

private fun startOfToday(): Long =
    Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun DebtType.label(): String = if (this == DebtType.LENT) "lent" else "borrowed"

private fun DebtReminderTiming.label(): String = when (this) {
    DebtReminderTiming.ONE_DAY_BEFORE -> "1 day before"
    DebtReminderTiming.THREE_DAYS_BEFORE -> "3 days before"
    DebtReminderTiming.SEVEN_DAYS_BEFORE -> "7 days before"
    DebtReminderTiming.ON_DUE_DATE -> "On due date"
    DebtReminderTiming.CUSTOM_DATE -> "Custom date"
}
