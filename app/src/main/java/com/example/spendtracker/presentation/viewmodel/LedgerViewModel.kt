package com.example.spendtracker.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spendtracker.data.local.entity.UserSettingsEntity
import com.example.spendtracker.domain.engine.DuplicateCheckResult
import com.example.spendtracker.domain.engine.OcrScanResult
import com.example.spendtracker.domain.engine.ReceiptOcrScanner
import com.example.spendtracker.domain.engine.VoiceCommandParser
import com.example.spendtracker.domain.engine.VoiceParseResult
import com.example.spendtracker.domain.model.LedgerSummary
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.repository.LedgerRepository
import com.example.spendtracker.domain.usecase.AddTransactionUseCase
import com.example.spendtracker.domain.usecase.AddTransactionResult
import com.example.spendtracker.domain.usecase.ProcessSmsUseCase
import com.example.spendtracker.domain.usecase.SmsProcessSummary
import com.example.spendtracker.presentation.components.CategoryShare
import com.example.spendtracker.presentation.components.ChartBarData
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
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

@HiltViewModel
class LedgerViewModel @Inject constructor(
    @param:ApplicationContext private val applicationContext: Context,
    private val repository: LedgerRepository,
    private val addTransactionUseCase: AddTransactionUseCase,
    private val processSmsUseCase: ProcessSmsUseCase
) : ViewModel() {

    // Summary & Settings
    val summary: StateFlow<LedgerSummary> = repository.getSummaryFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LedgerSummary())

    val settings: StateFlow<UserSettingsEntity> = repository.getUserSettingsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettingsEntity())

    // All Verified Transactions
    val allTransactions: StateFlow<List<TransactionItem>> = repository.getAllTransactionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Review Queue
    val reviewQueue: StateFlow<List<TransactionItem>> = repository.getReviewQueueFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search query & filtering
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _typeFilter = MutableStateFlow<TransactionType?>(null)
    val typeFilter = _typeFilter.asStateFlow()

    private val _categoryFilter = MutableStateFlow<TransactionCategory?>(null)
    val categoryFilter = _categoryFilter.asStateFlow()

    // Filtered transaction list for Journal Screen
    val filteredTransactions: StateFlow<List<TransactionItem>> = combine(
        allTransactions,
        _searchQuery,
        _typeFilter,
        _categoryFilter
    ) { list, query, type, category ->
        list.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.merchant.contains(query, ignoreCase = true) ||
                item.description.contains(query, ignoreCase = true) ||
                item.category.displayName.contains(query, ignoreCase = true) ||
                item.amount.toString().contains(query)

            val matchesType = type == null || item.type == type
            val matchesCat = category == null || item.category == category

            matchesQuery && matchesType && matchesCat
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Weekly Analytics Chart Data
    val weeklyChartData: StateFlow<List<ChartBarData>> = allTransactions.combine(_typeFilter) { txList, _ ->
        val result = mutableListOf<ChartBarData>()
        val cal = Calendar.getInstance()
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())

        for (i in 6 downTo 0) {
            val dayCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -i)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfDay = dayCal.timeInMillis
            val endOfDay = startOfDay + 24L * 60 * 60 * 1000 - 1

            val dayTotal = txList.filter { it.dateMillis in startOfDay..endOfDay && it.type == TransactionType.DEBIT }
                .sumOf { it.amount }

            result.add(
                ChartBarData(
                    label = dayFormat.format(dayCal.time),
                    value = dayTotal,
                    isHighlighted = i == 0
                )
            )
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Category Breakdown Share List
    val categoryShares: StateFlow<List<CategoryShare>> = allTransactions.combine(_typeFilter) { txList, _ ->
        val debits = txList.filter { it.type == TransactionType.DEBIT }
        val totalDebit = debits.sumOf { it.amount }

        if (totalDebit <= 0.0) {
            emptyList()
        } else {
            debits.groupBy { it.category }
                .map { (cat, items) ->
                    val sum = items.sumOf { it.amount }
                    val pct = ((sum / totalDebit) * 100.0).toFloat()
                    CategoryShare(cat.displayName, sum, pct)
                }
                .sortedByDescending { it.amount }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiEvents = MutableSharedFlow<UiEvent>()
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun onTypeFilterChanged(newType: TransactionType?) {
        _typeFilter.value = if (_typeFilter.value == newType) null else newType
    }

    fun onCategoryFilterChanged(newCat: TransactionCategory?) {
        _categoryFilter.value = if (_categoryFilter.value == newCat) null else newCat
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

            when (val result = addTransactionUseCase(candidate, skipDuplicateCheck = skipDuplicate)) {
                is AddTransactionResult.Success -> {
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
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            _uiEvents.emit(UiEvent.ShowToast("Transaction removed from ledger."))
        }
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
            val scanResult: OcrScanResult = ReceiptOcrScanner.processReceiptUri(applicationContext, uri)
            if (scanResult.isSuccess && scanResult.transaction != null) {
                _uiEvents.emit(UiEvent.OcrDraftReady(scanResult.transaction, scanResult.feedback))
            } else {
                _uiEvents.emit(UiEvent.ShowToast(scanResult.feedback))
            }
        }
    }

    // SMS Processing
    fun processSmsBatch(messages: List<Triple<String, String, Long>>) {
        viewModelScope.launch {
            val summaryResult: SmsProcessSummary = processSmsUseCase(messages)
            _uiEvents.emit(
                UiEvent.ShowToast(
                    "SMS Scan Complete: ${summaryResult.autoImported} auto-imported, ${summaryResult.addedToReviewQueue} in review queue, ${summaryResult.duplicatesIgnored} duplicates ignored."
                )
            )
        }
    }

    // Review Queue actions
    fun approveReviewItem(item: TransactionItem) {
        viewModelScope.launch {
            repository.approveReviewItem(item)
            _uiEvents.emit(UiEvent.ShowToast("Approved and added to ledger: ${item.merchant}"))
        }
    }

    fun dismissReviewItem(id: Long) {
        viewModelScope.launch {
            repository.dismissReviewItem(id)
            _uiEvents.emit(UiEvent.ShowToast("Dismissed item from review queue."))
        }
    }

    // Settings Updates
    fun updateBudget(newBudget: Double) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(monthlyBudget = newBudget))
            _uiEvents.emit(UiEvent.ShowToast("Budget updated to ₹$newBudget"))
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getUserSettings()
            repository.updateUserSettings(current.copy(isDarkMode = enabled))
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllTransactions()
            _uiEvents.emit(UiEvent.ShowToast("All ledger records wiped."))
        }
    }
}
