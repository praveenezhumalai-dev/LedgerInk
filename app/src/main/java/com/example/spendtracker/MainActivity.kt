@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.spendtracker

import android.Manifest
import android.app.AlertDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.speech.RecognizerIntent
import android.widget.Toast
import android.graphics.Color as AndroidColor
import androidx.biometric.BiometricPrompt
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import dagger.hilt.android.AndroidEntryPoint
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.example.spendtracker.core.theme.LedgerInkTheme
import com.example.spendtracker.core.theme.GenZTheme
import com.example.spendtracker.domain.model.GenZFontChoice
import com.example.spendtracker.domain.model.GenZTextScale
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.model.DebtType
import com.example.spendtracker.domain.model.SmsInboxMessage
import com.example.spendtracker.presentation.navigation.BottomNavItems
import com.example.spendtracker.presentation.navigation.Screen
import com.example.spendtracker.presentation.screens.AddEntryScreen
import com.example.spendtracker.presentation.screens.AnalyticsScreen
import com.example.spendtracker.presentation.screens.ApprovalsScreen
import com.example.spendtracker.presentation.screens.BanksScreen
import com.example.spendtracker.presentation.screens.DashboardScreen
import com.example.spendtracker.presentation.screens.JournalScreen
import com.example.spendtracker.presentation.screens.LentBorrowedScreen
import com.example.spendtracker.presentation.screens.SettingsScreen
import com.example.spendtracker.presentation.screens.RuleManagementScreen
import com.example.spendtracker.presentation.screens.GlobalSearchDialog
import com.example.spendtracker.presentation.screens.unreadNotificationCount
import com.example.spendtracker.presentation.screens.TransactionDraftDialog
import com.example.spendtracker.presentation.viewmodel.LedgerViewModel
import com.example.spendtracker.presentation.viewmodel.SmsSyncStage
import com.example.spendtracker.presentation.viewmodel.UiEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val EXTRA_OPEN_BALANCE_ACCOUNTS = "open_balance_accounts"
private const val BALANCE_NOTIFICATION_CHANNEL = "balance_account_matching"
private const val BALANCE_NOTIFICATION_ID = 1801

@Composable
private fun SelectedLedgerTheme(
    isGenZTheme: Boolean,
    darkTheme: Boolean,
    genZFontChoice: GenZFontChoice,
    genZTextScale: GenZTextScale,
    genZBoldText: Boolean,
    content: @Composable () -> Unit
) {
    if (isGenZTheme) {
        GenZTheme(
            darkTheme = darkTheme,
            fontChoice = genZFontChoice,
            textScale = genZTextScale,
            boldText = genZBoldText,
            content = content
        )
    } else {
        LedgerInkTheme(darkTheme = darkTheme, content = content)
    }
}

@AndroidEntryPoint(FragmentActivity::class)
class MainActivity : Hilt_MainActivity() {

    private val viewModel: LedgerViewModel by viewModels()
    private val isAppUnlocked = mutableStateOf(false)
    private var smsScanJob: Job? = null
    private var manualPermissionRequestInProgress = false
    private var pendingRecentSmsPermission = false
    private var manualSmsSyncRunning = false
    private var manualSmsSyncPending = false
    private var biometricPromptActive = false
    private var pendingVoiceLaunch = false
    private val balanceNotificationNavigationRequest = mutableStateOf(0)

    // Voice recognition launcher
    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                viewModel.handleVoiceResult(spokenText)
            }
        }
    }

    private val receiptImageLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::handleReceiptUri)
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                postUnassignedBalanceNotification()
            } else {
                Toast.makeText(
                    this,
                    "Balance SMS needs an account",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    // SMS permission launcher
    private val smsPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        manualPermissionRequestInProgress = false
        if (granted) {
            if (pendingRecentSmsPermission) {
                pendingRecentSmsPermission = false
                readAndProcessRecentSms()
            } else {
                readAndProcessSmsInbox()
            }
        } else {
            pendingRecentSmsPermission = false
            Toast.makeText(this, "SMS permission required for auto-import.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        setContent {
            val settings by viewModel.settings.collectAsState()

            SelectedLedgerTheme(
                isGenZTheme = settings.isGenZTheme,
                darkTheme = settings.isDarkMode,
                genZFontChoice = GenZFontChoice.fromStorageKey(settings.genZFontChoice),
                genZTextScale = GenZTextScale.fromPercent(settings.genZTextScalePercent),
                genZBoldText = settings.genZBoldText
            ) {
                SideEffect {
                    WindowInsetsControllerCompat(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !settings.isDarkMode
                        isAppearanceLightNavigationBars = !settings.isDarkMode
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    LedgerInkApp(
                        viewModel = viewModel,
                        onVoiceClick = ::launchVoiceRecognition,
                        onReceiptScanClick = { receiptImageLauncher.launch(arrayOf("image/*")) },
                        onScanSmsClick = ::checkAndScanSms,
                        onRecentSmsRefresh = ::checkAndRefreshRecentSms,
                        balanceNotificationNavigationRequest =
                            balanceNotificationNavigationRequest.value
                    )
                    if (!isAppUnlocked.value) {
                        BiometricLockScreen(onUnlockClick = ::requestBiometricUnlock)
                    }
                }
            }
        }

        pendingVoiceLaunch = intent?.getBooleanExtra("START_VOICE", false) == true
        if (intent?.getBooleanExtra(EXTRA_OPEN_BALANCE_ACCOUNTS, false) == true) {
            balanceNotificationNavigationRequest.value++
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_BALANCE_ACCOUNTS, false)) {
            balanceNotificationNavigationRequest.value++
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            if (viewModel.isBiometricLockEnabled()) {
                isAppUnlocked.value = false
                requestBiometricUnlock()
            } else {
                onAppUnlocked()
            }
        }
    }

    override fun onStop() {
        isAppUnlocked.value = false
        super.onStop()
    }

    private fun requestBiometricUnlock() {
        if (biometricPromptActive) return
        biometricPromptActive = true
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    biometricPromptActive = false
                    onAppUnlocked()
                }

                override fun onAuthenticationFailed() {
                    Toast.makeText(this@MainActivity, "Fingerprint not recognized.", Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    biometricPromptActive = false
                    if (
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        Toast.makeText(this@MainActivity, errString, Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Ledger Ink")
            .setSubtitle("Authenticate with your device biometric")
            .setNegativeButtonText("Cancel")
            .build()
        prompt.authenticate(promptInfo)
    }

    private fun onAppUnlocked() {
        isAppUnlocked.value = true
        checkForNewSmsOnLaunch()
        if (pendingVoiceLaunch) {
            pendingVoiceLaunch = false
            launchVoiceRecognition()
        }
    }

    private fun launchVoiceRecognition() {
        AlertDialog.Builder(this)
            .setTitle("Speak in")
            .setItems(arrayOf("English (India)", "தமிழ் (இந்தியா)")) { _, selected ->
                startVoiceRecognition(if (selected == 1) "ta-IN" else "en-IN")
            }
            .show()
    }

    private fun startVoiceRecognition(languageTag: String) {
        val prompt = if (languageTag == "ta-IN") {
            "தமிழில் பரிவர்த்தனையைச் சொல்லுங்கள். உதாரணம்: காபிக்கு 200 ரூபாய் செலவு செய்தேன்."
        } else {
            "Say a transaction in Indian English (e.g. 'Spent 200 rupees for coffee')."
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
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
            manualPermissionRequestInProgress = true
            smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
        }
    }

    private fun checkAndRefreshRecentSms() {
        if (checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            readAndProcessRecentSms()
        } else {
            manualPermissionRequestInProgress = true
            pendingRecentSmsPermission = true
            smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
        }
    }

    private fun readAndProcessSmsInbox() {
        if (smsScanJob?.isActive == true) {
            if (!manualSmsSyncRunning) manualSmsSyncPending = true
            return
        }
        manualSmsSyncRunning = true
        viewModel.setSmsScanInProgress(true, isFullSync = true)
        viewModel.setSmsSyncStage(SmsSyncStage.SCANNING_MESSAGES)
        val scanEndMillis = System.currentTimeMillis()
        smsScanJob = lifecycleScope.launch {
            try {
                val messages = withContext(Dispatchers.IO) {
                    readSmsInbox(startExclusiveMillis = null, endInclusiveMillis = scanEndMillis)
                }
                viewModel.setSmsSyncStage(SmsSyncStage.APPLYING_RULES)
                viewModel.processSmsBatch(
                    messages = messages,
                    syncSource = "manual_full_inbox",
                    syncEndMillis = scanEndMillis
                )
                viewModel.rebuildAutomaticCategories()
                viewModel.reprocessExistingRules()
                viewModel.setSmsSyncStage(SmsSyncStage.UPDATING_BALANCES)
                val unassignedCount = viewModel.processBankBalanceMessages(
                    messages,
                    fullSync = true
                )
                if (unassignedCount > 0) showUnassignedBalanceNotification()
                viewModel.setSmsSyncStage(SmsSyncStage.COMPLETE)
                delay(1_000)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Failed to sync SMS: ${e.message ?: "unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                viewModel.setSmsScanInProgress(false)
                manualSmsSyncRunning = false
                smsScanJob = null
                if (manualSmsSyncPending) {
                    manualSmsSyncPending = false
                    readAndProcessSmsInbox()
                }
            }
        }
    }

    private fun readAndProcessRecentSms() {
        if (smsScanJob?.isActive == true) return
        viewModel.setSmsScanInProgress(true)
        val scanEndMillis = System.currentTimeMillis()
        smsScanJob = lifecycleScope.launch {
            try {
                val tracker = viewModel.getSmsSyncTracker()
                val rollingWindowStart = scanEndMillis - 24L * 60 * 60 * 1000
                val lastSync = tracker?.lastSyncTimestamp
                val scanStartMillis = maxOf(rollingWindowStart, lastSync ?: rollingWindowStart)
                val lastProcessedSmsId = tracker
                    ?.takeIf { lastSync != null && lastSync >= rollingWindowStart }
                    ?.lastProcessedSmsId
                val messages = withContext(Dispatchers.IO) {
                    readSmsInbox(
                        startExclusiveMillis = scanStartMillis,
                        endInclusiveMillis = scanEndMillis,
                        lastProcessedSmsId = lastProcessedSmsId
                    )
                }
                val unassignedCount = viewModel.processBankBalanceMessages(messages)
                if (unassignedCount > 0) showUnassignedBalanceNotification()
                val result = viewModel.processSmsBatch(
                    messages = messages,
                    showCompletionMessage = false,
                    syncSource = "pull_refresh",
                    syncEndMillis = scanEndMillis,
                    historySinceMillis = scanEndMillis - 90L * 24 * 60 * 60 * 1000
                )
                Toast.makeText(
                    this@MainActivity,
                    "Recent refresh complete: ${result.autoImported} new transactions.",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Recent refresh failed: ${e.message ?: "unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                viewModel.setSmsScanInProgress(false)
                smsScanJob = null
                if (manualSmsSyncPending) {
                    manualSmsSyncPending = false
                    readAndProcessSmsInbox()
                }
            }
        }
    }

    private fun checkForNewSmsOnLaunch() {
        if (manualPermissionRequestInProgress) return
        if (!viewModel.settings.value.autoScanSmsOnLaunch) return
        if (checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) return
        if (smsScanJob?.isActive == true) return

        val scanEndMillis = System.currentTimeMillis()

        smsScanJob = lifecycleScope.launch {
            viewModel.setSmsScanInProgress(true)
            try {
                val tracker = viewModel.getSmsSyncTracker()
                val rollingWindowStart = scanEndMillis - 24L * 60 * 60 * 1000
                val lastSync = tracker?.lastSyncTimestamp
                val scanStartMillis = maxOf(rollingWindowStart, lastSync ?: rollingWindowStart)
                val lastProcessedSmsId = tracker
                    ?.takeIf { lastSync != null && lastSync >= rollingWindowStart }
                    ?.lastProcessedSmsId
                val messages = withContext(Dispatchers.IO) {
                    readSmsInbox(
                        startExclusiveMillis = scanStartMillis,
                        lastProcessedSmsId = lastProcessedSmsId,
                        endInclusiveMillis = scanEndMillis
                    )
                }
                scanBankBalancesFromInbox(
                    syncMessages = messages
                )
                viewModel.processSmsBatch(
                    messages = messages,
                    showCompletionMessage = false,
                    syncSource = "app_open",
                    syncEndMillis = scanEndMillis
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Automatic SMS check failed: ${e.message ?: "unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                viewModel.setSmsScanInProgress(false)
                smsScanJob = null
                if (manualSmsSyncPending) {
                    manualSmsSyncPending = false
                    readAndProcessSmsInbox()
                }
            }
        }
    }

    private suspend fun scanBankBalancesFromInbox(
        syncMessages: List<SmsInboxMessage>
    ) {
        val unassignedCount = viewModel.processBankBalanceMessages(syncMessages)
        if (unassignedCount > 0) showUnassignedBalanceNotification()
    }

    private fun showUnassignedBalanceNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        postUnassignedBalanceNotification()
    }

    private fun postUnassignedBalanceNotification() {
        val message = "Balance SMS needs an account"
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(
                    BALANCE_NOTIFICATION_CHANNEL,
                    "Balance account matching",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val openBalancesIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_BALANCE_ACCOUNTS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            BALANCE_NOTIFICATION_ID,
            openBalancesIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, BALANCE_NOTIFICATION_CHANNEL)
            .setSmallIcon(com.example.spendtracker.R.mipmap.ic_launcher)
            .setContentTitle(message)
            .setContentText("Tap to choose an account for the balance SMS.")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(this).notify(BALANCE_NOTIFICATION_ID, notification)
    }

    private fun readSmsInbox(
        startExclusiveMillis: Long?,
        endInclusiveMillis: Long,
        lastProcessedSmsId: String? = null
    ): List<SmsInboxMessage> {
        val selection: String
        val selectionArgs: Array<String>
        if (startExclusiveMillis == null) {
            selection = "date <= ?"
            selectionArgs = arrayOf(endInclusiveMillis.toString())
        } else if (lastProcessedSmsId.isNullOrBlank()) {
            selection = "date >= ? AND date <= ?"
            selectionArgs = arrayOf(startExclusiveMillis.toString(), endInclusiveMillis.toString())
        } else {
            selection = "(date > ? OR (date = ? AND _id > ?)) AND date <= ?"
            selectionArgs = arrayOf(
                startExclusiveMillis.toString(),
                startExclusiveMillis.toString(),
                lastProcessedSmsId,
                endInclusiveMillis.toString()
            )
        }
        val cursor = contentResolver.query(
            Uri.parse("content://sms/inbox"),
            arrayOf("_id", "address", "date", "body"),
            selection,
            selectionArgs,
            "date ASC, _id ASC"
        ) ?: throw IllegalStateException("SMS inbox could not be queried.")

        return cursor.use {
            val idIdx = it.getColumnIndexOrThrow("_id")
            val addressIdx = it.getColumnIndexOrThrow("address")
            val dateIdx = it.getColumnIndexOrThrow("date")
            val bodyIdx = it.getColumnIndexOrThrow("body")
            buildList {
                while (it.moveToNext()) {
                    val address = it.getString(addressIdx) ?: ""
                    val date = it.getLong(dateIdx)
                    val body = it.getString(bodyIdx) ?: ""
                    add(
                        SmsInboxMessage(
                            smsId = it.getString(idIdx) ?: "",
                            body = body,
                            senderAddress = address,
                            timestampMillis = date
                        )
                    )
                }
            }
        }
    }

}

@Composable
private fun BiometricLockScreen(onUnlockClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable { }
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "LEDGER INK LOCKED",
            style = MaterialTheme.typography.titleLarge
        )
        Button(onClick = onUnlockClick) {
            Text("UNLOCK")
        }
    }
}

@Composable
fun LedgerInkApp(
    viewModel: LedgerViewModel,
    onVoiceClick: () -> Unit,
    onReceiptScanClick: () -> Unit,
    onScanSmsClick: () -> Unit,
    onRecentSmsRefresh: () -> Unit,
    balanceNotificationNavigationRequest: Int
) {
    val navController = rememberNavController()
    LaunchedEffect(balanceNotificationNavigationRequest) {
        if (balanceNotificationNavigationRequest > 0) {
            navController.navigateSafely(Screen.Banks.route, topLevel = true)
        }
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val searchTransactions by viewModel.allTransactions.collectAsState()
    val searchRules by viewModel.transactionRules.collectAsState()
    val searchDebts by viewModel.debtRecords.collectAsState()
    val appSummary by viewModel.summary.collectAsState()
    val appSettings by viewModel.settings.collectAsState()
    val lastSyncedAt by viewModel.lastSyncedAt.collectAsState()
    val notificationViewedAt by viewModel.notificationCenterViewedAt.collectAsState()
    val lastNewTransactionsAt by viewModel.lastNewTransactionsAt.collectAsState()
    val lastBankBalanceRemovedAt by viewModel.lastBankBalanceRemovedAt.collectAsState()
    val unreadCount = unreadNotificationCount(
        records = searchDebts,
        monthlyExpense = appSummary.monthlyExpense,
        budget = appSettings.monthlyBudget,
        rules = searchRules,
        lastSyncedAt = lastSyncedAt,
        viewedAt = notificationViewedAt,
        lastNewTransactionsAt = lastNewTransactionsAt,
        lastBankBalanceRemovedAt = lastBankBalanceRemovedAt
    )
    var showGlobalSearch by rememberSaveable { mutableStateOf(false) }
    var showAddOptions by rememberSaveable { mutableStateOf(false) }
    var initialEntryType by rememberSaveable { mutableStateOf(TransactionType.DEBIT.name) }
    var scrolledContentDistance by remember { mutableStateOf(0f) }
    val contentScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                scrolledContentDistance =
                    (scrolledContentDistance - consumed.y).coerceAtLeast(0f)
                return Offset.Zero
            }
        }
    }
    val showMainFab = currentRoute != Screen.AddEntry.route &&
        currentRoute != Screen.Approvals.route &&
        currentRoute != Screen.LentBorrowed.route &&
        currentRoute != Screen.TransactionExplorer.route &&
        currentRoute != Screen.Settings.route

    // Listen for UI events (toasts, duplicate alerts, drafts)
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (currentRoute != Screen.AddEntry.route) {
                InkLedgerTopBar(
                    showSearch = currentRoute != Screen.TransactionExplorer.route,
                    unreadCount = unreadCount,
                    contentScrolled = scrolledContentDistance > 0f,
                    onSearchClick = { showGlobalSearch = true },
                    onNotificationsClick = {
                        viewModel.markNotificationCenterViewed()
                        viewModel.requestNotificationCenter()
                        navController.navigateSafely(Screen.LentBorrowed.route, topLevel = true)
                    }
                )
            }
        },
        floatingActionButton = {
            if (showMainFab) {
                FloatingActionButton(
                    onClick = { showAddOptions = true },
                    modifier = Modifier
                    .size(56.dp)
                        .border(
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            CircleShape
                        ),
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface,
                    elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                        focusedElevation = 0.dp,
                        hoveredElevation = 0.dp
                    )
                ) {
                    Icon(
                        imageVector = Screen.AddEntry.icon,
                        contentDescription = "Choose what to add"
                    )
                }
            }
        },
        bottomBar = {
            if (currentRoute != Screen.AddEntry.route) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        BottomNavItems.forEach { screen ->
                            val isSelected = currentRoute == screen.route ||
                                (screen == Screen.Transactions && currentRoute == Screen.TransactionExplorer.route)
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    if (currentRoute != screen.route) {
                                        navController.navigateSafely(screen.route, topLevel = true)
                                    }
                                },
                                icon = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(2.dp)
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.onSurface
                                                    else MaterialTheme.colorScheme.surface
                                                )
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Icon(
                                            screen.icon,
                                            contentDescription = screen.title,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = screen.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) {
                                            androidx.compose.ui.text.font.FontWeight.Bold
                                        } else {
                                            androidx.compose.ui.text.font.FontWeight.Normal
                                        }
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.surface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(contentScrollConnection)
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route,
                enterTransition = { fadeIn(animationSpec = tween(160)) },
                exitTransition = { fadeOut(animationSpec = tween(160)) },
                popEnterTransition = { fadeIn(animationSpec = tween(160)) },
                popExitTransition = { fadeOut(animationSpec = tween(160)) }
            ) {
                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        viewModel = viewModel,
                        onNavigateToJournal = { navController.navigateSafely(Screen.Transactions.route) },
                        onNavigateToTransactionDetails = { transactionId ->
                            viewModel.requestTransactionDetails(transactionId)
                            navController.navigateSafely(Screen.Transactions.route, singleTop = true)
                        },
                        onNavigateToBanks = { navController.navigateSafely(Screen.Banks.route) },
                        onScanSmsClick = onScanSmsClick,
                        onRecentSmsRefresh = onRecentSmsRefresh,
                        onNavigateToCategory = { category ->
                            viewModel.openDashboardCategory(category)
                            navController.navigateSafely(Screen.Transactions.route)
                        },
                        onNavigateToApprovals = { navController.navigateSafely(Screen.Approvals.route) }
                    )
                }

                composable(Screen.Approvals.route) {
                    ApprovalsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.Transactions.route) {
                    JournalScreen(
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        onOpenRuleBuilder = {
                            navController.navigateSafely(Screen.RuleManagement.route)
                        },
                        onOpenExplorer = {
                            navController.navigateSafely(Screen.TransactionExplorer.route)
                        },
                        onOpenReports = {
                            navController.navigateSafely(Screen.Analytics.route, topLevel = true)
                        },
                        onVoiceClick = onVoiceClick,
                        onReceiptScanClick = onReceiptScanClick
                    )
                }
                composable(Screen.TransactionExplorer.route) {
                    com.example.spendtracker.presentation.screens.TransactionExplorerScreen(
                        viewModel = viewModel,
                        snackbarHostState = snackbarHostState,
                        onBack = { navController.popBackStack() },
                        onOpenRuleBuilder = {
                            navController.navigateSafely(Screen.RuleManagement.route)
                        }
                    )
                }
                composable(Screen.LentBorrowed.route) {
                    LentBorrowedScreen(viewModel = viewModel)
                }
                composable(Screen.AddEntry.route) {
                    AddEntryScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onVoiceClick = onVoiceClick,
                        onReceiptScanClick = onReceiptScanClick,
                        initialType = TransactionType.valueOf(initialEntryType)
                    )
                }
                composable(Screen.Analytics.route) {
                    AnalyticsScreen(
                        viewModel = viewModel,
                        onOpenTransactions = { range, category, receiver ->
                            viewModel.openReportFilter(range, category, receiver)
                            navController.navigateSafely(Screen.TransactionExplorer.route)
                        },
                        onOpenTransaction = { transactionId ->
                            viewModel.requestTransactionDetails(transactionId)
                            navController.navigateSafely(Screen.Transactions.route)
                        }
                    )
                }
                composable(Screen.Banks.route) {
                    BanksScreen(
                        viewModel = viewModel,
                        onScanSmsClick = onScanSmsClick
                    )
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        viewModel = viewModel,
                        onManageRules = { navController.navigateSafely(Screen.RuleManagement.route) }
                    )
                }
                composable(Screen.RuleManagement.route) {
                    RuleManagementScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

        }
    }

    if (showAddOptions) {
        ModalBottomSheet(onDismissRequest = { showAddOptions = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Add to your ledger", style = MaterialTheme.typography.titleLarge)
                TextButton(
                    onClick = {
                        initialEntryType = TransactionType.DEBIT.name
                        showAddOptions = false
                        navController.navigateSafely(Screen.AddEntry.route)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Expense") }
                TextButton(
                    onClick = {
                        showAddOptions = false
                        onVoiceClick()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Voice Entry") }
                TextButton(
                    onClick = {
                        initialEntryType = TransactionType.CREDIT.name
                        showAddOptions = false
                        navController.navigateSafely(Screen.AddEntry.route)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Income") }
                TextButton(
                    onClick = {
                        showAddOptions = false
                        viewModel.requestDebtEntry(DebtType.LENT)
                        navController.navigateSafely(Screen.LentBorrowed.route, topLevel = true)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Lent Record") }
                TextButton(
                    onClick = {
                        showAddOptions = false
                        viewModel.requestDebtEntry(DebtType.BORROWED)
                        navController.navigateSafely(Screen.LentBorrowed.route, topLevel = true)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Borrowed Record") }
                TextButton(
                    onClick = {
                        showAddOptions = false
                        onReceiptScanClick()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Scan Receipt") }
            }
        }
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            transactions = searchTransactions,
            rules = searchRules,
            debtRecords = searchDebts,
            onDismiss = { showGlobalSearch = false },
            onTransactionSelected = { id ->
                showGlobalSearch = false
                viewModel.requestTransactionDetails(id)
                navController.navigateSafely(Screen.Transactions.route, topLevel = true)
            },
            onRuleSelected = { id ->
                showGlobalSearch = false
                viewModel.requestRule(id)
                navController.navigateSafely(Screen.RuleManagement.route)
            },
            onDebtSelected = { record ->
                showGlobalSearch = false
                viewModel.selectDebtType(record.type)
                viewModel.requestDebtRecord(record.id)
                navController.navigateSafely(Screen.LentBorrowed.route, topLevel = true)
            }
        )
    }

    // Duplicate Detection Alert Dialog
    if (duplicateCandidate != null) {
        val candidate = duplicateCandidate!!
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { duplicateCandidate = null },
            title = { Text("Duplicate Transaction Found", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    text = "A matching entry of ${com.example.spendtracker.core.format.MoneyFormatter.format(candidate.amount)} for '${candidate.displayName}' already exists in your ledger.\n\nWould you like to skip or add anyway?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        viewModel.addDraftTransaction(candidate, skipDuplicate = true)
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

    // Voice / OCR confirmation and edit-before-save dialog
    if (voiceDraftCandidate != null) {
        val (draft, feedback) = voiceDraftCandidate!!
        TransactionDraftDialog(
            draft = draft,
            feedback = feedback,
            onDismiss = { voiceDraftCandidate = null },
            onSave = {
                viewModel.addDraftTransaction(it)
                voiceDraftCandidate = null
            }
        )
    }
}

@Composable
private fun InkLedgerTopBar(
    showSearch: Boolean,
    unreadCount: Int,
    contentScrolled: Boolean,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit
) {
    Column {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(
                                MaterialTheme.colorScheme.primary,
                                androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Ink Ledger",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            },
            actions = {
                Row(
                    modifier = Modifier.padding(end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showSearch) {
                        IconButton(
                            onClick = onSearchClick,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                    }
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.onSurface,
                                    contentColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.padding(top = 3.dp, end = 3.dp)
                                ) {
                                    Text(
                                        if (unreadCount > 9) "9+" else unreadCount.toString(),
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = onNotificationsClick,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            ),
            windowInsets = TopAppBarDefaults.windowInsets
        )
        if (contentScrolled) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InkLedgerTopBarPreview() {
    LedgerInkTheme(darkTheme = false) {
        InkLedgerTopBar(
            showSearch = true,
            unreadCount = 3,
            contentScrolled = true,
            onSearchClick = {},
            onNotificationsClick = {}
        )
    }
}

private fun NavHostController.navigateSafely(
    route: String,
    topLevel: Boolean = false,
    singleTop: Boolean = true
) {
    try {
        navigate(route) {
            launchSingleTop = singleTop || topLevel
            if (topLevel) {
                popUpTo(graph.findStartDestination().id) { saveState = true }
                restoreState = true
            }
        }
    } catch (exception: IllegalArgumentException) {
        Log.e("LedgerNavigation", "No destination found for route: $route", exception)
    } catch (exception: IllegalStateException) {
        Log.e("LedgerNavigation", "Navigation failed for route: $route", exception)
    }
}
