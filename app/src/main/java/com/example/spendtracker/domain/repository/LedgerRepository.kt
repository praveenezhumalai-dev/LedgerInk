package com.example.spendtracker.domain.repository

import com.example.spendtracker.data.local.entity.UserSettingsEntity
import com.example.spendtracker.domain.model.LedgerSummary
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.ReportPeriodWindows
import com.example.spendtracker.domain.model.ReportsData
import com.example.spendtracker.domain.model.ReportCategoryDetails
import com.example.spendtracker.domain.model.ReportMerchantDetails
import com.example.spendtracker.domain.model.ReportTimeRange
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionRule
import com.example.spendtracker.domain.model.TransactionExplorerFilters
import com.example.spendtracker.domain.model.RuleApplicationPreview
import com.example.spendtracker.domain.model.RuleApplicationResult
import com.example.spendtracker.domain.model.RuleUndoResult
import com.example.spendtracker.domain.model.SmsInboxMessage
import com.example.spendtracker.domain.model.SmsCandidateSaveResult
import com.example.spendtracker.data.local.entity.SmsSyncTrackerEntity
import com.example.spendtracker.data.local.entity.SmsImportLogEntity
import kotlinx.coroutines.flow.Flow
import androidx.paging.PagingData

interface LedgerRepository {
    fun getAllTransactionsFlow(): Flow<List<TransactionItem>>
    fun getTotalsEligibleTransactionsFlow(): Flow<List<TransactionItem>>
    fun getTotalsEligibleIdsFlow(): Flow<Set<Long>>
    fun getTransactionsInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<TransactionItem>>
    fun getJournalPreviewFlow(
        startMillis: Long,
        endMillis: Long,
        year: Int?,
        month: Int?,
        type: String?,
        transactionKind: String?,
        category: String?,
        bankName: String?,
        merchant: String?,
        minimumAmount: Double?,
        maximumAmount: Double?,
        query: String,
        categoryNames: List<String>
    ): Flow<List<TransactionItem>>
    fun getExplorerTransactions(
        query: String,
        queryCategory: String?,
        filters: TransactionExplorerFilters
    ): Flow<PagingData<TransactionItem>>
    fun getSummaryFlow(): Flow<LedgerSummary>
    fun searchTransactions(query: String): Flow<List<TransactionItem>>
    fun getReviewQueueFlow(): Flow<List<TransactionItem>>
    fun getUserSettingsFlow(): Flow<UserSettingsEntity>
    fun getTransactionRulesFlow(): Flow<List<TransactionRule>>

    suspend fun getTransactionById(id: Long): TransactionItem?
    suspend fun getAllTransactions(): List<TransactionItem>
    suspend fun getTransactionsInRange(startMillis: Long, endMillis: Long): List<TransactionItem>
    suspend fun getReportsData(windows: ReportPeriodWindows): ReportsData
    suspend fun getReportCategoryDetails(
        category: TransactionCategory,
        range: ReportTimeRange
    ): ReportCategoryDetails
    suspend fun getReportMerchantDetails(
        category: TransactionCategory,
        range: ReportTimeRange,
        merchant: String
    ): ReportMerchantDetails
    suspend fun addTransaction(item: TransactionItem): Long
    suspend fun saveSmsCandidate(item: TransactionItem, message: SmsInboxMessage): SmsCandidateSaveResult
    suspend fun getSmsSyncTracker(): SmsSyncTrackerEntity?
    suspend fun completeSmsSync(tracker: SmsSyncTrackerEntity, log: SmsImportLogEntity)
    suspend fun updateTransaction(item: TransactionItem)
    suspend fun setTransactionExcludedFromTotals(id: Long, excluded: Boolean)
    suspend fun deleteTransaction(id: Long)
    suspend fun clearAllTransactions()
    suspend fun getPreferredMerchantCategory(merchantKey: String): TransactionCategory?
    suspend fun saveMerchantCategoryPreference(merchant: String, category: TransactionCategory)
    suspend fun applyCategoryToMerchantTransactions(merchant: String, category: TransactionCategory)
    suspend fun applyCategoryToReceiverTransactions(receiverName: String, category: TransactionCategory)
    suspend fun applyCategoryToUpiTransactions(upiId: String, category: TransactionCategory)
    suspend fun rebuildAutomaticCategories(): Int

    suspend fun addToReviewQueue(item: TransactionItem): Long
    suspend fun approveReviewItem(item: TransactionItem)
    suspend fun dismissReviewItem(id: Long)
    suspend fun dismissAllReviewItems()
    suspend fun getDismissedSmsFingerprints(fingerprints: List<String>): Set<String>

    suspend fun updateUserSettings(settings: UserSettingsEntity)
    suspend fun getUserSettings(): UserSettingsEntity
    suspend fun getTransactionRules(): List<TransactionRule>
    suspend fun saveTransactionRule(rule: TransactionRule): Long
    suspend fun deleteTransactionRule(id: Long)
    suspend fun previewTransactionRule(rule: TransactionRule): RuleApplicationPreview
    suspend fun applyTransactionRule(
        rule: TransactionRule,
        allowManualCategoryOverride: Boolean
    ): RuleApplicationResult
    suspend fun applyFutureRules(item: TransactionItem): TransactionItem
    suspend fun undoTransactionRuleApplication(batchId: String): RuleUndoResult?
}
