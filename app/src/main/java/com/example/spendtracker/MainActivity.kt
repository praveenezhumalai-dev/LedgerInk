package com.example.spendtracker

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.GetContent
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.spendtracker.core.theme.LedgerInkTheme
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.presentation.navigation.BottomNavItems
import com.example.spendtracker.presentation.navigation.Screen
import com.example.spendtracker.presentation.screens.AddEntryScreen
import com.example.spendtracker.presentation.screens.AnalyticsScreen
import com.example.spendtracker.presentation.screens.DashboardScreen
import com.example.spendtracker.presentation.screens.JournalScreen
import com.example.spendtracker.presentation.screens.SettingsScreen
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import com.example.spendtracker.presentation.viewmodel.UiEvent

@AndroidEntryPoint(androidx.activity.ComponentActivity::class)
class MainActivity : Hilt_MainActivity() {

    private val viewModel: LedgerViewModel by viewModels()

    // Voice recognition launcher
    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                viewModel.handleVoiceResult(spokenText)
            }
        }
    }

    private val receiptImageLauncher = registerForActivityResult(GetContent()) { uri ->
        uri?.let(viewModel::handleReceiptUri)
    }

    // SMS permission launcher
    private val smsPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            readAndProcessSmsInbox()
        } else {
            Toast.makeText(this, "SMS permission required for auto-import.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val settings by viewModel.settings.collectAsState()

            LedgerInkTheme(darkTheme = settings.isDarkMode) {
                LedgerInkApp(
                    viewModel = viewModel,
                    onVoiceClick = ::launchVoiceRecognition,
                    onReceiptScanClick = { receiptImageLauncher.launch("image/*") },
                    onScanSmsClick = ::checkAndScanSms
                )
            }
        }

        // Handle navigation or voice triggers from widget
        if (intent?.getBooleanExtra("START_VOICE", false) == true) {
            launchVoiceRecognition()
        }
    }

    private fun launchVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say expense or income (e.g. 'Spent 200 for coffee')")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Speech recognition unavailable on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkAndScanSms() {
        if (checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            readAndProcessSmsInbox()
        } else {
            smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
        }
    }

    private fun readAndProcessSmsInbox() {
        val cutoff = System.currentTimeMillis() - (90L * 24 * 60 * 60 * 1000) // 90 days window
        val messages = mutableListOf<Triple<String, String, Long>>()

        try {
            val cursor = contentResolver.query(
                Uri.parse("content://sms/inbox"),
                arrayOf("address", "date", "body"),
                "date >= ?",
                arrayOf(cutoff.toString()),
                "date DESC"
            )
            cursor?.use {
                val addressIdx = it.getColumnIndexOrThrow("address")
                val dateIdx = it.getColumnIndexOrThrow("date")
                val bodyIdx = it.getColumnIndexOrThrow("body")

                while (it.moveToNext()) {
                    val address = it.getString(addressIdx) ?: ""
                    val date = it.getLong(dateIdx)
                    val body = it.getString(bodyIdx) ?: ""
                    messages.add(Triple(body, address, date))
                }
            }
            viewModel.processSmsBatch(messages)
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to read SMS: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun LedgerInkApp(
    viewModel: LedgerViewModel,
    onVoiceClick: () -> Unit,
    onReceiptScanClick: () -> Unit,
    onScanSmsClick: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Listen for UI events (toasts, duplicate alerts, drafts)
    val context = androidx.compose.ui.platform.LocalContext.current
    var duplicateCandidate by remember { mutableStateOf<TransactionItem?>(null) }
    var voiceDraftCandidate by remember { mutableStateOf<Pair<TransactionItem, String>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is UiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is UiEvent.DuplicateDetected -> {
                    duplicateCandidate = event.candidate
                }
                is UiEvent.VoiceDraftReady -> {
                    voiceDraftCandidate = event.transaction to event.feedback
                }
                is UiEvent.OcrDraftReady -> {
                    voiceDraftCandidate = event.transaction to event.feedback
                }
                is UiEvent.ExportReady -> {
                    Toast.makeText(context, "Export ready: ${event.file.name}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), RectangleShape)
            ) {
                BottomNavItems.forEach { screen ->
                    val isSelected = currentRoute == screen.route
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            if (currentRoute != screen.route) {
                                navController.navigate(screen.route) {
                                    popUpTo(Screen.Dashboard.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = {
                            Text(
                                text = screen.title.uppercase(),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route
            ) {
                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        viewModel = viewModel,
                        onNavigateToAdd = { navController.navigate(Screen.AddEntry.route) },
                        onNavigateToJournal = { navController.navigate(Screen.Transactions.route) },
                        onNavigateToAnalytics = { navController.navigate(Screen.Analytics.route) },
                        onScanSmsClick = onScanSmsClick
                    )
                }
                composable(Screen.Transactions.route) {
                    JournalScreen(viewModel = viewModel)
                }
                composable(Screen.AddEntry.route) {
                    AddEntryScreen(
                        viewModel = viewModel,
                        onVoiceClick = onVoiceClick,
                        onReceiptScanClick = onReceiptScanClick
                    )
                }
                composable(Screen.Analytics.route) {
                    AnalyticsScreen(viewModel = viewModel)
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(viewModel = viewModel)
                }
            }
        }
    }

    // Duplicate Detection Alert Dialog
    if (duplicateCandidate != null) {
        val candidate = duplicateCandidate!!
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { duplicateCandidate = null },
            title = { Text("Duplicate Transaction Found", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    text = "A matching entry of ₹${candidate.amount} for '${candidate.merchant}' already exists in your ledger.\n\nWould you like to skip or add anyway?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        viewModel.addManualTransaction(
                            amount = candidate.amount,
                            type = candidate.type,
                            category = candidate.category,
                            merchant = candidate.merchant,
                            description = candidate.description,
                            dateMillis = candidate.dateMillis,
                            skipDuplicate = true
                        )
                        duplicateCandidate = null
                    }
                ) {
                    Text("ADD ANYWAY", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { duplicateCandidate = null }) {
                    Text("SKIP")
                }
            },
            shape = RectangleShape,
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    // Voice / OCR Confirmation Dialog
    if (voiceDraftCandidate != null) {
        val (draft, feedback) = voiceDraftCandidate!!
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { voiceDraftCandidate = null },
            title = { Text("Confirm Identified Entry", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column {
                    Text(text = feedback, style = MaterialTheme.typography.bodyMedium)
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 8.dp))
                    Text(
                        text = "Amount: ₹${draft.amount}\nType: ${draft.type.display}\nCategory: ${draft.category.displayName}\nEntity: ${draft.merchant}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        viewModel.addManualTransaction(
                            amount = draft.amount,
                            type = draft.type,
                            category = draft.category,
                            merchant = draft.merchant,
                            description = draft.description,
                            dateMillis = draft.dateMillis
                        )
                        voiceDraftCandidate = null
                    }
                ) {
                    Text("SAVE TO LEDGER", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { voiceDraftCandidate = null }) {
                    Text("CANCEL")
                }
            },
            shape = RectangleShape,
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}
