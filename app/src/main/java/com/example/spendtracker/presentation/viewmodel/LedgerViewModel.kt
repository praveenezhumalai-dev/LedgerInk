package com.example.spendtracker.presentation.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spendtracker.data.local.entity.UserSettingsEntity
import com.example.spendtracker.domain.engine.DuplicateCheckResult
import com.example.spendtracker.domain.engine.BalanceSmsParser
import com.example.spendtracker.domain.engine.OcrScanResult
import com.example.spendtracker.domain.engine.ReceiptOcrScanner
import com.example.spendtracker.domain.engine.VoiceCommandParser
import com.example.spendtracker.domain.engine.VoiceParseResult
import com.example.spendtracker.domain.model.LedgerSummary
import com.example.spendtracker.domain.model.GenZFontChoice
import com.example.spendtracker.domain.model.GenZTextScale
import com.example.spendtracker.domain.model.BalanceAccount
import com.example.spendtracker.domain.model.BalanceAccountType
import com.example.spendtracker.domain.model.BalanceTotals
import com.example.spendtracker.domain.model.DebtPayment
import com.example.spendtracker.domain.model.DebtRecord
import com.example.spendtracker.domain.model.DebtStatus
import com.example.spendtracker.domain.model.DebtSummary
import com.example.spendtracker.domain.model.DebtSortOrder
import com.example.spendtracker.domain.model.DebtType
import com.example.spendtracker.domain.model.CategorySpend
import com.example.spendtracker.domain.model.LedgerTotals
import com.example.spendtracker.domain.engine.LedgerTotalsEngine
import com.example.spendtracker.domain.model.AnalyticsChartPoint
import com.example.spendtracker.presentation.components.CategoryShare
import com.example.spendtracker.domain.model.AnalyticsPeriod
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionDateFilter
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionExplorerFilters
import com.example.spendtracker.domain.model.ReportsData
import com.example.spendtracker.domain.model.ReportCategoryDetails
import com.example.spendtracker.domain.model.ReportMerchantDetails
import com.example.spendtracker.domain.model.ReportTimeRange
import com.example.spendtracker.domain.model.ReportPeriodLogic
import com.example.spendtracker.domain.model.ReportPeriodWindows
import com.example.spendtracker.domain.model.ReportsPeriod
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.model.SmsInboxMessage
import com.example.spendtracker.domain.model.TransactionRule
import com.example.spendtracker.domain.model.RuleApplicationPreview
import com.example.spendtracker.domain.model.RuleApplicationResult
import com.example.spendtracker.domain.model.RuleUndoResult
import com.example.spendtracker.data.local.entity.SmsSyncTrackerEntity
import com.example.spendtracker.domain.repository.LedgerRepository
import com.example.spendtracker.domain.repository.BalanceRepository
import com.example.spendtracker.domain.repository.DebtRepository
import com.example.spendtracker.data.reminder.DebtReminderScheduler
import com.example.spendtracker.domain.engine.SpendingChartEngine
import com.example.spendtracker.domain.engine.DebtLedgerCalculator
import com.example.spendtracker.domain.engine.isCreditCardStatement
import com.example.spendtracker.domain.usecase.AddTransactionUseCase
import com.example.spendtracker.domain.usecase.AddTransactionResult
import com.example.spendtracker.domain.usecase.ProcessSmsUseCase
import com.example.spendtracker.domain.usecase.SmsProcessSummary
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import androidx.paging.cachedIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.Calendar
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

sealed class UiEvent {
    data class ShowToast(val message: String) : UiEvent()
    data class DuplicateDetected(val candidate: TransactionItem, val checkResult: DuplicateCheckResult) : UiEvent()
    data class VoiceDraftReady(val transaction: TransactionItem, val feedback: String) : UiEvent()
    data class OcrDraftReady(val transaction: TransactionItem, val feedback: String) : UiEvent()
    data class ExportReady(val file: File, val format: String) : UiEvent()
}

enum class SmsSyncStage(val label: String) {
    SCANNING_MESSAGES("Scanning messages..."),
    APPLYING_RULES("Applying rules..."),
    UPDATING_BALANCES("Updating balances..."),
    COMPLETE("Sync Complete")
}

data class JournalDayGroup(
    val dayStartMillis: Long,
    val transactions: List<TransactionItem>,
    val creditTotal: Double,
    val debitTotal: Double
)

data class CategoryReportSelection(
    val category: TransactionCategory,
    val range: ReportTimeRange,
    val details: ReportCategoryDetails? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val selectedMerchant: String? = null,
    val merchantDetails: ReportMerchantDetails? = null,
    val isMerchantLoading: Boolean = false,
    val merchantError: String? = null
)

sealed interface ReportsUiState {
    data object Loading : ReportsUiState
    data class Loaded(
        val period: ReportsPeriod,
        val windows: ReportPeriodWindows,
        val data: ReportsData,
        val fixedCategories: Set<TransactionCategory>
    ) : ReportsUiState
    data class Failed(val message: String) : ReportsUiState
}

@HiltViewModel
class LedgerViewModel @Inject constructor(
    @param:ApplicationContext private val applicationContext: Context,
    private val repository: LedgerRepository,
    private val balanceRepository: BalanceRepository,
    private val debtRepository: DebtRepository,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val processSmsUseCase: ProcessSmsUseCase
) : ViewModel() {

    // Summary & Settings
    val summary: StateFlow<LedgerSummary> = repository.getSummaryFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LedgerSummary())

    val settings: StateFlow<UserSettingsEntity> = repository.getUserSettingsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettingsEntity())

    private val categoryBudgetPreferences =
        applicationContext.getSharedPreferences("category_budgets", Context.MODE_PRIVATE)
    private val _categoryBudgets = MutableStateFlow(
        TransactionCategory.entries.mapNotNull { category ->
            categoryBudgetPreferences.getString(category.name, null)?.toDoubleOrNull()
                ?.takeIf { it > 0.0 }
                ?.let { category to it }
        }.toMap()
    )
    val categoryBudgets: StateFlow<Map<TransactionCategory, Double>> = _categoryBudgets.asStateFlow()

    private val _categoryReportSelection = MutableStateFlow<CategoryReportSelection?>(null)
    val categoryReportSelection = _categoryReportSelection.asStateFlow()

    fun setCategoryBudget(category: TransactionCategory, amount: Double) {
        require(amount.isFinite() && amount >= 0.0) { "Budget must be a non-negative amount." }
        val updated = _categoryBudgets.value.toMutableMap()
        if (amount == 0.0) {
            updated.remove(category)
            categoryBudgetPreferences.edit().remove(category.name).apply()
        } else {
            updated[category] = amount
            categoryBudgetPreferences.edit().putString(category.name, amount.toString()).apply()
        }
        _categoryBudgets.value = updated
    }

    fun openCategoryReport(category: TransactionCategory, range: ReportTimeRange) {
        _categoryReportSelection.value = CategoryReportSelection(category, range, isLoading = true)
        viewModelScope.launch {
            try {
                val details = withContext(Dispatchers.IO) {
                    repository.getReportCategoryDetails(category, range)
                }
                if (_categoryReportSelection.value?.category == category &&
                    _categoryReportSelection.value?.range == range
                ) {
                    _categoryReportSelection.value =
                        CategoryReportSelection(category, range, details = details)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _categoryReportSelection.value = CategoryReportSelection(
                    category = category,
                    range = range,
                    error = "Could not load category details: ${error.localizedMessage ?: "storage error"}"
                )
            }
        }
    }

    fun closeCategoryReport() {
        _categoryReportSelection.value = null
    }

    fun openReportMerchant(merchant: String) {
        val current = _categoryReportSelection.value ?: return
        _categoryReportSelection.value = current.copy(
            selectedMerchant = merchant,
            merchantDetails = null,
            isMerchantLoading = true,
            merchantError = null
        )
        viewModelScope.launch {
            try {
                val details = withContext(Dispatchers.IO) {
                    repository.getReportMerchantDetails(
                        current.category,
                        current.range,
                        merchant
                    )
                }
                if (_categoryReportSelection.value?.selectedMerchant == merchant) {
                    _categoryReportSelection.value = _categoryReportSelection.value?.copy(
                        merchantDetails = details,
                        isMerchantLoading = false
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _categoryReportSelection.value = _categoryReportSelection.value?.copy(
                    isMerchantLoading = false,
                    merchantError = "Could not load merchant details: ${error.localizedMessage ?: "storage error"}"
                )
            }
        }
    }

    fun closeReportMerchant() {
        _categoryReportSelection.value = _categoryReportSelection.value?.copy(
            selectedMerchant = null,
            merchantDetails = null,
            isMerchantLoading = false,
            merchantError = null
        )
    }

    // All Verified Transactions
    val allTransactions: StateFlow<List<TransactionItem>> = repository.getAllTransactionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun transactionById(id: Long): TransactionItem? =
        withContext(Dispatchers.IO) { repository.getTransactionById(id) }

    val bankBalances: StateFlow<List<BalanceAccount>> = balanceRepository.observeAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val balanceTotals: StateFlow<BalanceTotals> = balanceRepository.observeTotals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BalanceTotals())

    val unassignedBalanceEvents = balanceRepository.observeUnassignedEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun balanceHistory(accountId: Long) = balanceRepository.observeHistory(accountId)

    suspend fun setBalanceEventSuppressed(eventId: Long, suppressed: Boolean) =
        withContext(Dispatchers.IO) { balanceRepository.setEventSuppressed(eventId, suppressed) }

    suspend fun suppressAllUnassignedBalanceEvents(): List<Long> =
        withContext(Dispatchers.IO) { balanceRepository.suppressAllUnassigned() }

    suspend fun restoreSuppressedBalanceEvents(eventIds: List<Long>) =
        withContext(Dispatchers.IO) { balanceRepository.restoreSuppressed(eventIds) }

    suspend fun assignBalanceEvent(eventId: Long, accountId: Long) =
        withContext(Dispatchers.IO) { balanceRepository.assignEvent(eventId, accountId) }

    suspend fun setBalanceAccountIgnored(accountId: Long, ignored: Boolean) =
        withContext(Dispatchers.IO) { balanceRepository.setAccountIgnored(accountId, ignored) }

    suspend fun editBalanceAccount(
        accountId: Long,
        amountPaise: Long,
        displayName: String?
    ) = withContext(Dispatchers.IO) {
        balanceRepository.editBalance(accountId, amountPaise, displayName)
    }

    suspend fun deleteBalanceAccount(accountId: Long) {
        val balance = bankBalances.value.firstOrNull { it.id == accountId }
        withContext(Dispatchers.IO) { balanceRepository.deleteAccount(accountId) }
        val now = System.currentTimeMillis()
        val accountSuffix = balance?.accountNumberFull?.takeLast(4)
            ?: balance?.maskedLast4.orEmpty()
        val label = "${balance?.bankName ?: "Balance account"} · account ending $accountSuffix"
        _lastBankBalanceRemovedAt.value = now
        _lastBankBalanceRemovedName.value = label
        debtPreferences.edit()
            .putLong("last_bank_balance_removed_at", now)
            .putString("last_bank_balance_removed_name", label)
            .apply()
    }

    suspend fun restoreBalanceAccount(accountId: Long) =
        withContext(Dispatchers.IO) { balanceRepository.restoreAccount(accountId) }

    suspend fun createBalanceAccount(
        bankName: String,
        accountType: BalanceAccountType,
        accountNumberFull: String?,
        maskedLast4: String?,
        displayName: String
    ): Long = withContext(Dispatchers.IO) {
        balanceRepository.createAccount(
            bankName = bankName,
            accountType = accountType,
            accountNumberFull = accountNumberFull,
            maskedLast4 = maskedLast4,
            displayName = displayName
        )
    }

    fun setIncludeStaleBalances(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(includeStaleBalancesInTotal = enabled))
        }
    }

    fun setKeepOriginalBalanceSms(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(keepOriginalBalanceSms = enabled))
        }
    }

    val transactionRules: StateFlow<List<TransactionRule>> = repository.getTransactionRulesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debtRecords: StateFlow<List<DebtRecord>> = debtRepository.getDebtRecordsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debtSummary: StateFlow<DebtSummary> = debtRepository.getDebtSummaryFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DebtSummary())

    private val debtPreferences = applicationContext.getSharedPreferences("debt_tracker", Context.MODE_PRIVATE)
    private val _selectedDebtType = MutableStateFlow(
        if (debtPreferences.getString("selected_type", DebtType.LENT.name) == DebtType.BORROWED.name) {
            DebtType.BORROWED
        } else {
            DebtType.LENT
        }
    )
    val selectedDebtType = _selectedDebtType.asStateFlow()

    private val _debtSearchQuery = MutableStateFlow("")
    val debtSearchQuery = _debtSearchQuery.asStateFlow()

    private val _debtStatusFilter = MutableStateFlow<DebtStatus?>(null)
    val debtStatusFilter = _debtStatusFilter.asStateFlow()

    private val _debtSortOrder = MutableStateFlow(DebtSortOrder.LATEST)
    val debtSortOrder = _debtSortOrder.asStateFlow()

    private val _notificationCenterViewedAt = MutableStateFlow(
        debtPreferences.getLong("notification_center_viewed_at", 0L)
    )
    val notificationCenterViewedAt = _notificationCenterViewedAt.asStateFlow()
    private val _lastImportedTransactionCount = MutableStateFlow(
        debtPreferences.getInt("last_imported_transaction_count", 0)
    )
    val lastImportedTransactionCount = _lastImportedTransactionCount.asStateFlow()
    private val _lastNewTransactionsAt = MutableStateFlow(
        debtPreferences.getLong("last_new_transactions_at", 0L).takeIf { it > 0L }
    )
    val lastNewTransactionsAt = _lastNewTransactionsAt.asStateFlow()
    private val _lastBankBalanceRemovedAt = MutableStateFlow(
        debtPreferences.getLong("last_bank_balance_removed_at", 0L).takeIf { it > 0L }
    )
    val lastBankBalanceRemovedAt = _lastBankBalanceRemovedAt.asStateFlow()
    private val _lastBankBalanceRemovedName = MutableStateFlow(
        debtPreferences.getString("last_bank_balance_removed_name", null)
    )
    val lastBankBalanceRemovedName = _lastBankBalanceRemovedName.asStateFlow()
    private val _notificationCenterRequested = MutableStateFlow(false)
    val notificationCenterRequested = _notificationCenterRequested.asStateFlow()
    private val _requestedDebtEntryType = MutableStateFlow<DebtType?>(null)
    val requestedDebtEntryType = _requestedDebtEntryType.asStateFlow()
    private val _requestedDebtRecordId = MutableStateFlow<Long?>(null)
    val requestedDebtRecordId = _requestedDebtRecordId.asStateFlow()
    private val _requestedRuleId = MutableStateFlow<Long?>(null)
    val requestedRuleId = _requestedRuleId.asStateFlow()
    private val _requestedRuleDraft = MutableStateFlow<TransactionRule?>(null)
    val requestedRuleDraft = _requestedRuleDraft.asStateFlow()

    fun requestNotificationCenter() {
        _notificationCenterRequested.value = true
    }

    fun clearNotificationCenterRequest() {
        _notificationCenterRequested.value = false
    }

    fun requestDebtEntry(type: DebtType) {
        selectDebtType(type)
        _requestedDebtEntryType.value = type
    }

    fun clearDebtEntryRequest() {
        _requestedDebtEntryType.value = null
    }

    fun requestDebtRecord(id: Long) {
        _requestedDebtRecordId.value = id
    }

    fun clearDebtRecordRequest() {
        _requestedDebtRecordId.value = null
    }

    fun requestRule(id: Long) {
        _requestedRuleId.value = id
    }

    fun clearRuleRequest() {
        _requestedRuleId.value = null
    }

    fun requestRuleDraft(rule: TransactionRule) {
        _requestedRuleDraft.value = rule
    }

    fun clearRuleDraftRequest() {
        _requestedRuleDraft.value = null
    }

    val visibleDebtRecords: StateFlow<List<DebtRecord>> = combine(
        debtRecords,
        _selectedDebtType,
        _debtSearchQuery,
        _debtStatusFilter,
        _debtSortOrder
    ) { records, type, query, status, sortOrder ->
        DebtLedgerCalculator.filterRecords(records, type, query, status, sortOrder)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _lastSyncedAt = MutableStateFlow<Long?>(null)
    val lastSyncedAt: StateFlow<Long?> = _lastSyncedAt.asStateFlow()

    init {
        viewModelScope.launch {
            _lastSyncedAt.value = repository.getSmsSyncTracker()?.lastSyncTimestamp
        }
        viewModelScope.launch(Dispatchers.IO) {
            debtRepository.markOverdueDebtRecords()
        }
    }

    fun selectDebtType(type: DebtType) {
        _selectedDebtType.value = type
        debtPreferences.edit().putString("selected_type", type.name).apply()
    }

    fun onDebtSearchChanged(query: String) {
        _debtSearchQuery.value = query
    }

    fun onDebtStatusFilterChanged(status: DebtStatus?) {
        _debtStatusFilter.value = status
    }

    fun onDebtSortChanged(sortOrder: DebtSortOrder) {
        _debtSortOrder.value = sortOrder
    }

    fun markNotificationCenterViewed() {
        val now = System.currentTimeMillis()
        _notificationCenterViewedAt.value = now
        debtPreferences.edit().putLong("notification_center_viewed_at", now).apply()
    }

    fun debtPaymentsFlow(debtRecordId: Long) =
        debtRepository.getDebtPaymentsFlow(debtRecordId)

    suspend fun refreshDebtStatuses() = withContext(Dispatchers.IO) {
        debtRepository.markOverdueDebtRecords()
    }

    suspend fun saveDebtRecord(record: DebtRecord): Long = withContext(Dispatchers.IO) {
        val id = debtRepository.addDebtRecord(record)
        DebtReminderScheduler.schedule(applicationContext, record.copy(id = id))
        id
    }

    suspend fun updateDebtRecord(record: DebtRecord) = withContext(Dispatchers.IO) {
        val updated = debtRepository.updateDebtRecord(record)
        DebtReminderScheduler.schedule(applicationContext, updated)
    }

    suspend fun recordDebtPayment(payment: DebtPayment) = withContext(Dispatchers.IO) {
        debtRepository.recordDebtPayment(payment)
        debtRepository.getDebtRecord(payment.debtRecordId)?.let {
            DebtReminderScheduler.schedule(applicationContext, it)
        }
    }

    suspend fun markDebtSettled(record: DebtRecord) =
        recordDebtPayment(
            DebtPayment(
                debtRecordId = record.id,
                amount = record.outstandingAmount,
                paymentDate = System.currentTimeMillis(),
                notes = "Marked settled"
            )
        )

    suspend fun deleteDebtRecord(id: Long) = withContext(Dispatchers.IO) {
        debtRepository.deleteDebtRecord(id)
        DebtReminderScheduler.cancel(applicationContext, id)
    }

    // Review Queue
    val reviewQueue: StateFlow<List<TransactionItem>> = repository.getReviewQueueFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isSmsScanInProgress = MutableStateFlow(false)
    val isSmsScanInProgress = _isSmsScanInProgress.asStateFlow()

    private val _isFullSmsSync = MutableStateFlow(false)
    val isFullSmsSync = _isFullSmsSync.asStateFlow()

    private val _smsSyncStage = MutableStateFlow<SmsSyncStage?>(null)
    val smsSyncStage = _smsSyncStage.asStateFlow()

    fun setSmsScanInProgress(isInProgress: Boolean, isFullSync: Boolean = false) {
        _isSmsScanInProgress.value = isInProgress
        _isFullSmsSync.value = isInProgress && isFullSync
        if (!isInProgress) _smsSyncStage.value = null
    }

    fun setSmsSyncStage(stage: SmsSyncStage) {
        _smsSyncStage.value = stage
    }

    // Search query & filtering
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _explorerQuery = MutableStateFlow("")
    val explorerQuery = _explorerQuery.asStateFlow()
    private val _explorerFilters = MutableStateFlow(TransactionExplorerFilters())
    val explorerFilters = _explorerFilters.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val explorerTransactions = combine(_explorerQuery, _explorerFilters) { query, filters ->
        query.trim() to filters
    }.flatMapLatest { (query, filters) ->
        val queryCategory = TransactionCategory.entries.firstOrNull {
            it.name.contains(query, ignoreCase = true) ||
                it.displayName.contains(query, ignoreCase = true)
        }?.name
        repository.getExplorerTransactions(query, queryCategory, filters)
    }.cachedIn(viewModelScope)

    fun onExplorerQueryChanged(query: String) {
        _explorerQuery.value = query
    }

    fun onExplorerFiltersChanged(filters: TransactionExplorerFilters) {
        _explorerFilters.value = filters.copy(
            startMillis = filters.startMillis?.let(::startOfDay),
            endMillis = filters.endMillis?.let(::endOfDay)
        )
    }

    fun clearExplorerFilters() {
        _explorerFilters.value = TransactionExplorerFilters()
        _explorerQuery.value = ""
        _typeFilter.value = null
        _categoryFilter.value = null
        clearDateFilters()
    }

    private val _typeFilter = MutableStateFlow<TransactionType?>(null)
    val typeFilter = _typeFilter.asStateFlow()

    private val _categoryFilter = MutableStateFlow<TransactionCategory?>(null)
    val categoryFilter = _categoryFilter.asStateFlow()

    private val defaultJournalDateFilter = TransactionDateFilter()

    private val _yearFilter = MutableStateFlow<Int?>(defaultJournalDateFilter.year)
    val yearFilter = _yearFilter.asStateFlow()

    private val _monthFilter = MutableStateFlow<Int?>(defaultJournalDateFilter.month)
    val monthFilter = _monthFilter.asStateFlow()

    private val _dateRangeStart = MutableStateFlow<Long?>(null)
    val dateRangeStart = _dateRangeStart.asStateFlow()

    private val _dateRangeEnd = MutableStateFlow<Long?>(null)
    val dateRangeEnd = _dateRangeEnd.asStateFlow()

    private val _requestedTransactionId = MutableStateFlow<Long?>(null)
    val requestedTransactionId = _requestedTransactionId.asStateFlow()

    private val dateFilter = combine(
        _yearFilter,
        _monthFilter,
        _dateRangeStart,
        _dateRangeEnd
    ) { year, month, start, end ->
        TransactionDateFilter(year, month, start, end)
    }

    private val searchedTransactions = combine(
        allTransactions,
        _searchQuery.debounce(180),
        _typeFilter,
        _categoryFilter
    ) { list, query, type, category ->
        list.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.merchant.contains(query, ignoreCase = true) ||
                item.receiverName.contains(query, ignoreCase = true) ||
                item.description.contains(query, ignoreCase = true) ||
                item.category.displayName.contains(query, ignoreCase = true) ||
                item.amount.toString().contains(query)

            val matchesType = type == null || item.type == type
            val matchesCat = category == null ||
                item.category == category ||
                (category == TransactionCategory.UNCATEGORIZED &&
                    item.category == TransactionCategory.OTHERS)

            matchesQuery && matchesType && matchesCat
        }
    }.flowOn(Dispatchers.Default)

    val filteredTransactions: StateFlow<List<TransactionItem>> = combine(
        searchedTransactions,
        dateFilter
    ) { transactions, dateFilters ->
        transactions.filter { dateFilters.matches(it.dateMillis) }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalsEligibleTransactionIds: StateFlow<Set<Long>> =
        repository.getTotalsEligibleIdsFlow()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val ledgerTotals: StateFlow<LedgerTotals> = combine(
        filteredTransactions,
        totalsEligibleTransactionIds
    ) { transactions, eligibleIds ->
        LedgerTotalsEngine.calculate(transactions, eligibleIds)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LedgerTotals())

    val categoryShares: StateFlow<List<CategoryShare>> = ledgerTotals
        .map { totals ->
            val spending = totals.categories.sumOf { it.amount }
            if (spending <= 0.0) {
                emptyList()
            } else {
                totals.categories.map { category ->
                    CategoryShare(
                        categoryName = category.category.displayName,
                        amount = category.amount,
                        percentage = (category.amount / spending * 100.0).toFloat()
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val journalDayGroups: StateFlow<List<JournalDayGroup>> = filteredTransactions
        .map { transactions ->
            transactions
                .groupBy { startOfDay(it.dateMillis) }
                .toSortedMap(reverseOrder())
                .map { (dayStart, dayTransactions) ->
                    val eligibleTransactions = dayTransactions.filterNot { it.isCreditCardStatement() }
                    JournalDayGroup(
                        dayStartMillis = dayStart,
                        transactions = dayTransactions,
                        creditTotal = eligibleTransactions
                            .filter { it.type == TransactionType.CREDIT }
                            .sumOf { it.amount },
                        debitTotal = eligibleTransactions
                            .filter { it.type == TransactionType.DEBIT }
                            .sumOf { it.amount }
                    )
                }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topSpendingCategories: StateFlow<List<CategorySpend>> = combine(
        allTransactions,
        dateFilter
    ) { transactions, dateFilters ->
        transactions.asSequence()
            .filter {
                it.type == TransactionType.DEBIT &&
                    !it.isCreditCardStatement() &&
                    it.category != TransactionCategory.UPI_VERIFICATION &&
                    dateFilters.matches(it.dateMillis)
            }
            .groupingBy { it.category }
            .fold(0.0) { total, transaction -> total + transaction.amount }
            .map { (category, amount) -> CategorySpend(category, amount) }
            .sortedByDescending(CategorySpend::amount)
            .take(5)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val journalPreviewTransactions: StateFlow<List<TransactionItem>> = combine(
        dateFilter,
        _searchQuery,
        _typeFilter,
        _categoryFilter,
        _explorerFilters
    ) { dateFilters, query, type, category, filters ->
        PreviewQuery(dateFilters, query, type, category, filters)
    }.flatMapLatest { filter ->
        repository.getJournalPreviewFlow(
            startMillis = filter.filters.startMillis
                ?: filter.dateFilter.queryStartMillis()
                ?: Long.MIN_VALUE,
            endMillis = filter.filters.endMillis
                ?: filter.dateFilter.queryEndMillis()
                ?: Long.MAX_VALUE,
            year = filter.dateFilter.year.takeUnless { filter.filters.startMillis != null || filter.filters.endMillis != null },
            month = filter.dateFilter.month.takeUnless { filter.filters.startMillis != null || filter.filters.endMillis != null },
            type = filter.type?.name ?: filter.filters.type?.name,
            transactionKind = filter.filters.transactionKind,
            category = filter.category?.name ?: filter.filters.category?.name,
            bankName = filter.filters.bankName,
            merchant = filter.filters.merchant,
            minimumAmount = filter.filters.minimumAmount,
            maximumAmount = filter.filters.maximumAmount,
            query = filter.query.takeUnless(String::isBlank).orEmpty(),
            categoryNames = if (filter.query.isBlank()) {
                emptyList()
            } else {
                TransactionCategory.values()
                    .filter { it.displayName.contains(filter.query, ignoreCase = true) }
                    .map { it.name }
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _analyticsPeriod = MutableStateFlow(AnalyticsPeriod.WEEK)
    val analyticsPeriod = _analyticsPeriod.asStateFlow()

    private val _reportsPeriod = MutableStateFlow(ReportsPeriod.MONTH)
    val reportsPeriod = _reportsPeriod.asStateFlow()
    private val _reportsAnchorMillis = MutableStateFlow(System.currentTimeMillis())
    private val fixedCategoryUpdatesMutex = Mutex()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val reportsUiState: StateFlow<ReportsUiState> = combine(
        _reportsPeriod,
        _reportsAnchorMillis,
        settings,
        summary
    ) { period, anchorMillis, userSettings, _ ->
        val windows = ReportPeriodLogic.windows(period, anchorMillis)
        val fixedCategories = userSettings.fixedCategoryNames
            .split(',')
            .map(String::trim)
            .mapNotNull { name ->
                TransactionCategory.entries.firstOrNull { it.name == name }
            }
            .toSet()
        Triple(period, windows, fixedCategories)
    }.flatMapLatest { (period, windows, fixedCategories) ->
        flow {
            emit(ReportsUiState.Loading)
            val data = withContext(Dispatchers.IO) { repository.getReportsData(windows) }
            emit(ReportsUiState.Loaded(period, windows, data, fixedCategories))
        }.catch { error ->
            if (error is CancellationException) throw error
            emit(ReportsUiState.Failed("Could not load reports: ${error.localizedMessage ?: "storage error"}"))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportsUiState.Loading)

    val analyticsChartData: StateFlow<List<AnalyticsChartPoint>> = combine(
        allTransactions,
        _analyticsPeriod
    ) { transactions, period ->
        SpendingChartEngine.build(transactions, period)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiEvents = MutableSharedFlow<UiEvent>()
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun setTransactionExcludedFromTotals(id: Long, excluded: Boolean) {
        viewModelScope.launch {
            try {
                repository.setTransactionExcludedFromTotals(id, excluded)
                _uiEvents.emit(
                    UiEvent.ShowToast(
                        if (excluded) "Transaction ignored in totals." else "Transaction included in totals."
                    )
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiEvents.emit(
                    UiEvent.ShowToast(
                        "Could not update transaction totals: ${error.localizedMessage ?: "storage error"}"
                    )
                )
            }
        }
    }

    fun onTypeFilterChanged(newType: TransactionType?) {
        val selected = if (_typeFilter.value == newType) null else newType
        _typeFilter.value = selected
        _explorerFilters.value = _explorerFilters.value.copy(
            type = selected,
            transactionKind = null
        )
    }

    fun onJournalQuickFilterChanged(filter: String) {
        _typeFilter.value = null
        _explorerFilters.value = _explorerFilters.value.copy(
            type = null,
            transactionKind = when (filter) {
                "UPI" -> "UPI"
                "Transfer" -> "TRANSFER"
                "Refund" -> "REFUND"
                else -> null
            }
        )
    }

    fun onAnalyticsPeriodChanged(period: AnalyticsPeriod) {
        _analyticsPeriod.value = period
    }

    fun onReportsPeriodChanged(period: ReportsPeriod) {
        _reportsPeriod.value = period
        _reportsAnchorMillis.value = System.currentTimeMillis()
    }

    fun shiftReportsPeriod(offset: Int) {
        require(offset == -1 || offset == 1) { "Reports period offset must be -1 or 1." }
        val period = _reportsPeriod.value
        val currentWindow = ReportPeriodLogic.windows(period, _reportsAnchorMillis.value).current
        val field = when (period) {
            ReportsPeriod.WEEK -> Calendar.WEEK_OF_YEAR
            ReportsPeriod.MONTH -> Calendar.MONTH
            ReportsPeriod.YEAR -> Calendar.YEAR
        }
        _reportsAnchorMillis.value = Calendar.getInstance().apply {
            timeInMillis = currentWindow.startInclusiveMillis
            add(field, offset)
        }.timeInMillis
    }

    fun updateFixedCategories(categories: Set<TransactionCategory>) {
        viewModelScope.launch {
            try {
                fixedCategoryUpdatesMutex.withLock {
                    val current = repository.getUserSettings()
                    repository.updateUserSettings(
                        current.copy(
                            fixedCategoryNames = categories
                                .map(TransactionCategory::name)
                                .sorted()
                                .joinToString(",")
                        )
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiEvents.emit(
                    UiEvent.ShowToast(
                        "Could not save fixed categories: ${error.localizedMessage ?: "storage error"}"
                    )
                )
            }
        }
    }

    fun setFixedCategory(category: TransactionCategory, fixed: Boolean) {
        viewModelScope.launch {
            try {
                fixedCategoryUpdatesMutex.withLock {
                    val current = repository.getUserSettings()
                    val categories = current.fixedCategoryNames
                        .split(',')
                        .map(String::trim)
                        .mapNotNull { name ->
                            TransactionCategory.entries.firstOrNull { it.name == name }
                        }
                        .toMutableSet()
                    if (fixed) categories.add(category) else categories.remove(category)
                    repository.updateUserSettings(
                        current.copy(
                            fixedCategoryNames = categories
                                .map(TransactionCategory::name)
                                .sorted()
                                .joinToString(",")
                        )
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiEvents.emit(
                    UiEvent.ShowToast(
                        "Could not save fixed categories: ${error.localizedMessage ?: "storage error"}"
                    )
                )
            }
        }
    }

    fun openReportFilter(
        range: com.example.spendtracker.domain.model.ReportTimeRange,
        category: TransactionCategory? = null,
        receiverName: String? = null
    ) {
        _yearFilter.value = null
        _monthFilter.value = null
        _dateRangeStart.value = range.startInclusiveMillis
        _dateRangeEnd.value = range.endExclusiveMillis - 1L
        _categoryFilter.value = category
        _searchQuery.value = receiverName.orEmpty()
        _typeFilter.value = null
        _explorerFilters.value = TransactionExplorerFilters(
            startMillis = range.startInclusiveMillis,
            endMillis = range.endExclusiveMillis - 1L,
            category = category,
            merchant = receiverName
        )
        _explorerQuery.value = ""
    }

    fun onCategoryFilterChanged(newCat: TransactionCategory?) {
        val selected = if (_categoryFilter.value == newCat) null else newCat
        _categoryFilter.value = selected
        _explorerFilters.value = _explorerFilters.value.copy(category = selected)
    }

    fun applyJournalCategoryFilter(category: TransactionCategory?) {
        _categoryFilter.value = category
        _explorerFilters.value = _explorerFilters.value.copy(category = category)
    }

    fun applyJournalTypeFilter(type: TransactionType?) {
        _typeFilter.value = type
        _explorerFilters.value = _explorerFilters.value.copy(type = type, transactionKind = null)
    }

    fun prepareExplorerFromJournal() {
        _explorerQuery.value = _searchQuery.value
        _explorerFilters.value = _explorerFilters.value.copy(
            type = _typeFilter.value ?: _explorerFilters.value.type,
            category = _categoryFilter.value ?: _explorerFilters.value.category,
            startMillis = _dateRangeStart.value ?: _explorerFilters.value.startMillis,
            endMillis = _dateRangeEnd.value ?: _explorerFilters.value.endMillis
        )
    }

    fun prepareExplorerForBank(bankName: String?) {
        _explorerQuery.value = ""
        _typeFilter.value = null
        _categoryFilter.value = null
        clearDateFilters()
        _explorerFilters.value = TransactionExplorerFilters(
            bankName = bankName
        )
    }

    fun openDashboardCategory(category: TransactionCategory) {
        _categoryFilter.value = category
        _searchQuery.value = ""
        _typeFilter.value = null
    }

    fun onYearFilterChanged(year: Int?) {
        _yearFilter.value = year
        _dateRangeStart.value = null
        _dateRangeEnd.value = null
    }

    fun onMonthFilterChanged(month: Int?) {
        _monthFilter.value = month
        _dateRangeStart.value = null
        _dateRangeEnd.value = null
    }

    fun onDateRangeStartChanged(dateMillis: Long?) {
        _dateRangeStart.value = dateMillis?.let(::startOfDay)
        _yearFilter.value = null
        _monthFilter.value = null
    }

    fun onDateRangeEndChanged(dateMillis: Long?) {
        _dateRangeEnd.value = dateMillis?.let(::endOfDay)
        _yearFilter.value = null
        _monthFilter.value = null
    }

    fun clearDateFilters() {
        _yearFilter.value = null
        _monthFilter.value = null
        _dateRangeStart.value = null
        _dateRangeEnd.value = null
    }

    fun clearAllFilters() {
        _searchQuery.value = ""
        _typeFilter.value = null
        _categoryFilter.value = null
        _explorerFilters.value = TransactionExplorerFilters()
        _explorerQuery.value = ""
        clearDateFilters()
    }

    private fun startOfDay(dateMillis: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun endOfDay(dateMillis: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

    private data class PreviewQuery(
        val dateFilter: TransactionDateFilter,
        val query: String,
        val type: TransactionType?,
        val category: TransactionCategory?,
        val filters: TransactionExplorerFilters
    )

    fun requestTransactionDetails(id: Long) {
        _requestedTransactionId.value = id
    }

    fun clearTransactionDetailsRequest() {
        _requestedTransactionId.value = null
    }

    fun addManualTransaction(
        amount: Double,
        type: TransactionType,
        category: TransactionCategory,
        merchant: String,
        description: String,
        dateMillis: Long,
        skipDuplicate: Boolean = false
    ) {
        viewModelScope.launch {
            val candidate = TransactionItem(
                amount = amount,
                type = type,
                category = category,
                merchant = merchant.ifBlank { category.displayName },
                description = description,
                dateMillis = dateMillis,
                isVerified = true
            )

            submitTransaction(candidate, skipDuplicate)
        }
    }

    fun addDraftTransaction(item: TransactionItem, skipDuplicate: Boolean = false) {
        viewModelScope.launch {
            submitTransaction(item.copy(isVerified = true), skipDuplicate)
        }
    }

    private suspend fun submitTransaction(candidate: TransactionItem, skipDuplicate: Boolean) {
        when (val result = addTransactionUseCase(candidate, skipDuplicateCheck = skipDuplicate)) {
            is AddTransactionResult.Success -> {
                if (candidate.rememberCategoryForMerchant) {
                    rememberCategoryCorrection(candidate)
                }
                _uiEvents.emit(UiEvent.ShowToast("Transaction recorded successfully in ledger."))
            }
            is AddTransactionResult.ValidationError -> {
                _uiEvents.emit(UiEvent.ShowToast("Validation failed: ${result.reason}"))
            }
            is AddTransactionResult.DuplicateFound -> {
                _uiEvents.emit(UiEvent.DuplicateDetected(candidate, result.checkResult))
            }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            _uiEvents.emit(UiEvent.ShowToast("Transaction removed from ledger."))
        }
    }

    fun updateTransaction(
        item: TransactionItem,
        rememberMerchantCategory: Boolean = false,
        applyToAllMerchantTransactions: Boolean = false,
        applyToReceiverTransactions: Boolean = false,
        applyToUpiTransactions: Boolean = false
    ) {
        viewModelScope.launch {
            repository.updateTransaction(item)
            if (rememberMerchantCategory || applyToAllMerchantTransactions) {
                rememberCategoryCorrection(item)
            }

            if (applyToAllMerchantTransactions) {
                repository.applyCategoryToMerchantTransactions(item.merchant, item.category)
                item.upiId.substringBefore('@')
                    .takeIf(String::isNotBlank)
                    ?.let { handle ->
                        repository.applyCategoryToMerchantTransactions(handle, item.category)
                    }
            }
            if (applyToReceiverTransactions) {
                repository.applyCategoryToReceiverTransactions(item.receiverName, item.category)
            }
            if (applyToUpiTransactions) {
                repository.applyCategoryToUpiTransactions(item.upiId, item.category)
            }
            _uiEvents.emit(UiEvent.ShowToast("Transaction updated."))
        }
    }

    suspend fun updateTransactionNow(item: TransactionItem) {
        withContext(Dispatchers.IO) { repository.updateTransaction(item) }
    }

    suspend fun saveTransactionRule(rule: TransactionRule): Long =
        withContext(Dispatchers.IO) { repository.saveTransactionRule(rule) }

    suspend fun previewTransactionRule(rule: TransactionRule): RuleApplicationPreview =
        withContext(Dispatchers.IO) { repository.previewTransactionRule(rule) }

    suspend fun applyTransactionRule(
        rule: TransactionRule,
        allowManualCategoryOverride: Boolean
    ): RuleApplicationResult = withContext(Dispatchers.IO) {
        repository.applyTransactionRule(rule, allowManualCategoryOverride)
    }

    suspend fun reprocessExistingRules(): Pair<Int, Int> = withContext(Dispatchers.IO) {
        repository.getTransactionRules()
            .filter { it.enabled && it.applyToExisting }
            .fold(0 to 0) { totals, rule ->
                val result = repository.applyTransactionRule(rule, allowManualCategoryOverride = false)
                (totals.first + result.appliedCount) to (totals.second + result.skippedCount)
            }
    }

    suspend fun rebuildAutomaticCategories(): Int = withContext(Dispatchers.IO) {
        repository.rebuildAutomaticCategories()
    }

    suspend fun deleteTransactionRule(id: Long) {
        withContext(Dispatchers.IO) { repository.deleteTransactionRule(id) }
    }

    suspend fun setTransactionRuleEnabled(rule: TransactionRule, enabled: Boolean) {
        withContext(Dispatchers.IO) {
            repository.saveTransactionRule(
                rule.copy(
                    enabled = enabled,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun undoTransactionRuleApplication(batchId: String): RuleUndoResult? =
        withContext(Dispatchers.IO) {
            repository.undoTransactionRuleApplication(batchId)
        }

    private suspend fun rememberCategoryCorrection(item: TransactionItem) {
        repository.saveMerchantCategoryPreference(item.merchant, item.category)
        item.upiId.substringBefore('@')
            .takeIf(String::isNotBlank)
            ?.let { handle -> repository.saveMerchantCategoryPreference(handle, item.category) }
    }

    // Voice Entry
    fun handleVoiceResult(speechText: String) {
        viewModelScope.launch {
            val parseResult: VoiceParseResult = VoiceCommandParser.parse(speechText)
            if (parseResult.isRecognized && parseResult.transaction != null) {
                _uiEvents.emit(UiEvent.VoiceDraftReady(parseResult.transaction, parseResult.feedback))
            } else {
                _uiEvents.emit(UiEvent.ShowToast(parseResult.feedback))
            }
        }
    }

    // OCR Receipt Scan
    fun handleReceiptUri(uri: Uri) {
        viewModelScope.launch {
            applicationContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            val scanResult: OcrScanResult = ReceiptOcrScanner.processReceiptUri(applicationContext, uri)
            if (scanResult.isSuccess && scanResult.transaction != null) {
                _uiEvents.emit(
                    UiEvent.OcrDraftReady(
                        scanResult.transaction.copy(receiptImageUri = uri.toString()),
                        scanResult.feedback
                    )
                )
            } else {
                _uiEvents.emit(UiEvent.ShowToast(scanResult.feedback))
            }
        }
    }

    // SMS Processing
    suspend fun processSmsBatch(
        messages: List<SmsInboxMessage>,
        showCompletionMessage: Boolean = true,
        syncSource: String = "manual",
        syncEndMillis: Long = System.currentTimeMillis(),
        historySinceMillis: Long? = null
    ): SmsProcessSummary {
        val summaryResult = withContext(Dispatchers.IO) {
            processSmsUseCase(messages, syncSource, syncEndMillis, historySinceMillis)
        }
        _lastSyncedAt.value = syncEndMillis
        if (summaryResult.autoImported > 0) {
            _lastImportedTransactionCount.value = summaryResult.autoImported
            _lastNewTransactionsAt.value = syncEndMillis
            debtPreferences.edit()
                .putInt("last_imported_transaction_count", summaryResult.autoImported)
                .putLong("last_new_transactions_at", syncEndMillis)
                .apply()
        }
        if (showCompletionMessage) {
            _uiEvents.emit(
                UiEvent.ShowToast(
                    "SMS Sync Complete: ${summaryResult.autoImported} new, ${summaryResult.addedToReviewQueue} in review, ${summaryResult.duplicatesIgnored} duplicates skipped, ${summaryResult.failedCount} failed."
                )
            )
        }
        return summaryResult
    }

    suspend fun getSmsSyncTracker(): SmsSyncTrackerEntity? = repository.getSmsSyncTracker()

    suspend fun processBankBalanceMessages(
        messages: List<SmsInboxMessage>,
        fullSync: Boolean = false
    ): Int = withContext(Dispatchers.IO) {
        val parsed = BalanceSmsParser.parseAll(
            messages = messages,
            keepOriginalSms = settings.value.keepOriginalBalanceSms
        )
        balanceRepository.ingest(parsed, fullSync)
    }

    // Review Queue actions
    fun approveReviewItem(item: TransactionItem) {
        viewModelScope.launch {
            repository.approveReviewItem(item)
            _uiEvents.emit(UiEvent.ShowToast("Approved and added to ledger: ${item.displayName}"))
        }
    }

    fun dismissReviewItem(id: Long) {
        viewModelScope.launch {
            repository.dismissReviewItem(id)
            _uiEvents.emit(UiEvent.ShowToast("Dismissed item from review queue."))
        }
    }

    fun dismissAllReviewItems() {
        viewModelScope.launch {
            repository.dismissAllReviewItems()
            _uiEvents.emit(UiEvent.ShowToast("All pending review messages dismissed."))
        }
    }

    // Settings Updates
    fun updateBudget(newBudget: Double) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(monthlyBudget = newBudget))
            _uiEvents.emit(
                UiEvent.ShowToast(
                    "Budget updated to ${com.example.spendtracker.core.format.MoneyFormatter.format(newBudget)}"
                )
            )
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(isDarkMode = enabled))
        }
    }

    fun setGenZTheme(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(isGenZTheme = enabled))
        }
    }

    fun setGenZFontChoice(choice: GenZFontChoice) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(genZFontChoice = choice.storageKey))
        }
    }

    fun setGenZTextScale(scale: GenZTextScale) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(genZTextScalePercent = scale.percent))
        }
    }

    fun setGenZBoldText(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(genZBoldText = enabled))
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(biometricEnabled = enabled))
        }
    }

    suspend fun isBiometricLockEnabled(): Boolean =
        repository.getUserSettings().biometricEnabled

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllTransactions()
            _uiEvents.emit(UiEvent.ShowToast("All ledger records wiped."))
        }
    }
}
