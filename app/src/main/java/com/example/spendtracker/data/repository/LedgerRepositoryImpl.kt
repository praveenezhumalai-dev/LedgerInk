package com.example.spendtracker.data.repository

import com.example.spendtracker.data.local.dao.ReviewQueueDao
import com.example.spendtracker.data.local.dao.DismissedSmsDao
import com.example.spendtracker.data.local.dao.TransactionDao
import com.example.spendtracker.data.local.dao.LedgerSummaryAggregate
import com.example.spendtracker.data.local.dao.UserSettingsDao
import com.example.spendtracker.data.local.dao.MerchantCategoryMappingDao
import com.example.spendtracker.data.local.dao.TransactionRuleDao
import com.example.spendtracker.data.local.dao.RuleApplicationUndoDao
import com.example.spendtracker.data.local.entity.ReviewQueueEntity
import com.example.spendtracker.data.local.entity.DismissedSmsEntity
import com.example.spendtracker.data.local.entity.TransactionEntity
import com.example.spendtracker.data.local.entity.UserSettingsEntity
import com.example.spendtracker.data.local.entity.MerchantCategoryMappingEntity
import com.example.spendtracker.data.local.entity.TransactionFingerprintEntity
import com.example.spendtracker.data.local.entity.SmsSyncTrackerEntity
import com.example.spendtracker.data.local.entity.SmsImportLogEntity
import com.example.spendtracker.data.local.entity.SmsDuplicateEventEntity
import com.example.spendtracker.data.local.entity.TransactionRuleEntity
import com.example.spendtracker.data.local.entity.RuleApplicationBatchEntity
import com.example.spendtracker.data.local.entity.RuleApplicationUndoEntity
import com.example.spendtracker.data.local.LedgerDatabase
import com.example.spendtracker.domain.engine.DismissedSmsFingerprint
import com.example.spendtracker.domain.engine.isCreditCardStatement
import com.example.spendtracker.domain.model.LedgerSummary
import com.example.spendtracker.domain.model.ReceiptLineItemCodec
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionExplorerFilters
import com.example.spendtracker.domain.model.ReportCategoryTotals
import com.example.spendtracker.domain.model.ReportCategoryDetails
import com.example.spendtracker.domain.model.ReportMerchantDetails
import com.example.spendtracker.domain.model.ReportPeriodTotals
import com.example.spendtracker.domain.model.ReportPeriodWindows
import com.example.spendtracker.domain.model.ReportReceiver
import com.example.spendtracker.domain.model.ReportTimeRange
import com.example.spendtracker.domain.model.ReportsData
import com.example.spendtracker.domain.model.toDisplayTitleCase
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.CategoryConfidence
import com.example.spendtracker.domain.engine.IndianTransactionCategorizer
import com.example.spendtracker.domain.engine.TransactionFingerprintEngine
import com.example.spendtracker.domain.model.SmsInboxMessage
import com.example.spendtracker.domain.model.SmsCandidateSaveResult
import com.example.spendtracker.domain.model.TransactionRule
import com.example.spendtracker.domain.model.RuleApplicationPreview
import com.example.spendtracker.domain.model.RuleApplicationResult
import com.example.spendtracker.domain.model.RuleUndoResult
import com.example.spendtracker.domain.engine.TransactionRuleEngine
import com.example.spendtracker.domain.repository.LedgerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import java.util.Calendar
import java.util.Locale
import androidx.room.withTransaction
import java.util.UUID

private const val RULE_SCAN_PAGE_SIZE = 400
private const val RULE_UNDO_WINDOW_MILLIS = 30_000L

class LedgerRepositoryImpl(
    private val transactionDao: TransactionDao,
    private val reviewQueueDao: ReviewQueueDao,
    private val dismissedSmsDao: DismissedSmsDao,
    private val userSettingsDao: UserSettingsDao,
    private val merchantCategoryMappingDao: MerchantCategoryMappingDao,
    private val transactionRuleDao: TransactionRuleDao,
    private val ruleApplicationUndoDao: RuleApplicationUndoDao,
    private val database: LedgerDatabase
) : LedgerRepository {

    override fun getTransactionRulesFlow(): Flow<List<TransactionRule>> =
        transactionRuleDao.getAllFlow().map { rules -> rules.map { it.toDomain() } }

    override fun getAllTransactionsFlow(): Flow<List<TransactionItem>> {
        return transactionDao.getAllTransactionsFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getTotalsEligibleTransactionsFlow(): Flow<List<TransactionItem>> =
        transactionDao.getTotalsEligibleTransactionsFlow().map { entities ->
            entities.map { it.toDomain() }
        }

    override fun getTotalsEligibleIdsFlow(): Flow<Set<Long>> =
        transactionDao.getTotalsEligibleIdsFlow().map { it.toSet() }

    override fun getTransactionsInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<TransactionItem>> {
        return transactionDao.getTransactionsInRangeFlow(startMillis, endMillis).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getJournalPreviewFlow(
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
    ): Flow<List<TransactionItem>> =
        transactionDao.getJournalPreviewFlow(
            startMillis = startMillis,
            endMillis = endMillis,
            year = year,
            month = month,
            type = type,
            transactionKind = transactionKind,
            category = category,
            bankName = bankName,
            merchant = merchant,
            minimumAmount = minimumAmount,
            maximumAmount = maximumAmount,
            query = query,
            categoryNames = categoryNames
        ).map { entities -> entities.map { it.toDomain() } }

    override fun getExplorerTransactions(
        query: String,
        queryCategory: String?,
        filters: TransactionExplorerFilters
    ): Flow<PagingData<TransactionItem>> =
        Pager(
            config = PagingConfig(
                pageSize = 50,
                prefetchDistance = 15,
                enablePlaceholders = false
            ),
            pagingSourceFactory = {
                transactionDao.getExplorerPagingSource(
                    startMillis = filters.startMillis,
                    endMillis = filters.endMillis,
                    type = filters.type?.name,
                    category = filters.category?.name,
                    transactionKind = filters.transactionKind,
                    bankName = filters.bankName?.trim()?.takeIf(String::isNotBlank),
                    merchant = filters.merchant?.trim()?.takeIf(String::isNotBlank),
                    minimumAmount = filters.minimumAmount,
                    maximumAmount = filters.maximumAmount,
                    query = query.trim(),
                    queryCategory = queryCategory
                )
            }
        ).flow.map { page -> page.map(TransactionEntity::toDomain) }

    override fun getSummaryFlow(): Flow<LedgerSummary> {
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance().apply { timeInMillis = now }
        val todayStart = (calendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monthStart = (calendar.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return transactionDao.observeSummaryAggregate(
            todayStart = todayStart,
            tomorrowStart = todayStart + 24L * 60L * 60L * 1000L,
            monthStart = monthStart,
            nowMillis = now
        ).combine(getUserSettingsFlow()) { aggregate, settings ->
            LedgerSummary(
                todayExpense = aggregate.todayExpense,
                todayIncome = aggregate.todayIncome,
                monthlyExpense = aggregate.monthlyExpense,
                monthlyIncome = aggregate.monthlyIncome,
                netBalance = aggregate.netBalance,
                monthlyBudget = settings.monthlyBudget,
                budgetRemaining = settings.monthlyBudget - aggregate.monthlyExpense,
                totalTransactionsCount = aggregate.totalTransactionsCount
            )
        }
    }

    override fun searchTransactions(query: String): Flow<List<TransactionItem>> {
        return transactionDao.searchTransactions(query).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getReviewQueueFlow(): Flow<List<TransactionItem>> {
        return reviewQueueDao.getAllReviewItemsFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getUserSettingsFlow(): Flow<UserSettingsEntity> {
        return userSettingsDao.getSettingsFlow().map { it ?: UserSettingsEntity() }
    }

    override suspend fun getTransactionById(id: Long): TransactionItem? {
        return transactionDao.getTransactionById(id)?.toDomain()
    }

    override suspend fun getAllTransactions(): List<TransactionItem> {
        return transactionDao.getAllTransactions().map { it.toDomain() }
    }

    override suspend fun getTransactionsInRange(
        startMillis: Long,
        endMillis: Long
    ): List<TransactionItem> =
        transactionDao.getTransactionsInRange(startMillis, endMillis).map { it.toDomain() }

    override suspend fun getReportsData(windows: ReportPeriodWindows): ReportsData {
        val current = windows.current
        val previous = windows.previous
        val twoPeriodsAgo = windows.twoPeriodsAgo
        val threePeriodsAgo = windows.threePeriodsAgo
        val rangeArguments = arrayOf(
            current.startInclusiveMillis,
            current.endExclusiveMillis,
            previous.startInclusiveMillis,
            previous.endExclusiveMillis,
            twoPeriodsAgo.startInclusiveMillis,
            twoPeriodsAgo.endExclusiveMillis,
            threePeriodsAgo.startInclusiveMillis,
            threePeriodsAgo.endExclusiveMillis
        )
        val categories = transactionDao.getReportCategoryTotals(
            currentStart = rangeArguments[0],
            currentEnd = rangeArguments[1],
            previousStart = rangeArguments[2],
            previousEnd = rangeArguments[3],
            twoPeriodsAgoStart = rangeArguments[4],
            twoPeriodsAgoEnd = rangeArguments[5],
            threePeriodsAgoStart = rangeArguments[6],
            threePeriodsAgoEnd = rangeArguments[7]
        )
        val totals = transactionDao.getReportPeriodTotals(
            currentStart = current.startInclusiveMillis,
            currentEnd = current.endExclusiveMillis,
            previousStart = previous.startInclusiveMillis,
            previousEnd = previous.endExclusiveMillis,
            twoPeriodsAgoStart = twoPeriodsAgo.startInclusiveMillis,
            twoPeriodsAgoEnd = twoPeriodsAgo.endExclusiveMillis,
            threePeriodsAgoStart = threePeriodsAgo.startInclusiveMillis,
            threePeriodsAgoEnd = threePeriodsAgo.endExclusiveMillis
        )
        val receivers = transactionDao.getReportTopReceivers(
            current.startInclusiveMillis,
            current.endExclusiveMillis
        )
        val largestTransactions = (
            transactionDao.getReportLargestDebits(current.startInclusiveMillis, current.endExclusiveMillis) +
                transactionDao.getReportLargestCredits(current.startInclusiveMillis, current.endExclusiveMillis)
            ).map { it.toDomain() }

        return ReportsData(
            categories = categories.map {
                ReportCategoryTotals(
                    category = TransactionCategory.fromString(it.category),
                    currentAmount = it.currentAmount,
                    currentCount = it.currentCount,
                    previousAmount = it.previousAmount,
                    previousCount = it.previousCount,
                    twoPeriodsAgoAmount = it.twoPeriodsAgoAmount,
                    threePeriodsAgoAmount = it.threePeriodsAgoAmount
                )
            },
            totals = ReportPeriodTotals(
                currentIncome = totals.currentIncome,
                currentExpense = totals.currentExpense,
                currentCount = totals.currentCount,
                previousIncome = totals.previousIncome,
                previousExpense = totals.previousExpense,
                previousCount = totals.previousCount,
                twoPeriodsAgoCount = totals.twoPeriodsAgoCount,
                threePeriodsAgoCount = totals.threePeriodsAgoCount,
                uncategorizedCount = totals.uncategorizedCount
            ),
            topReceivers = receivers.map {
                ReportReceiver(
                    name = it.name.toDisplayTitleCase(),
                    transactionCount = it.transactionCount,
                    totalAmount = it.totalAmount
                )
            },
            largestTransactions = largestTransactions
        )
    }

    override suspend fun getReportCategoryDetails(
        category: TransactionCategory,
        range: ReportTimeRange
    ): ReportCategoryDetails {
        val merchants = transactionDao.getReportCategoryMerchants(
            startMillis = range.startInclusiveMillis,
            endMillis = range.endExclusiveMillis,
            category = category.name
        ).map {
            ReportReceiver(
                name = it.name.toDisplayTitleCase(),
                transactionCount = it.transactionCount,
                totalAmount = it.totalAmount
            )
        }
        val largestExpense = transactionDao.getLargestCategoryExpense(
            startMillis = range.startInclusiveMillis,
            endMillis = range.endExclusiveMillis,
            category = category.name
        )?.toDomain()
        return ReportCategoryDetails(merchants, largestExpense)
    }

    override suspend fun getReportMerchantDetails(
        category: TransactionCategory,
        range: ReportTimeRange,
        merchant: String
    ): ReportMerchantDetails {
        val duration = range.endExclusiveMillis - range.startInclusiveMillis
        val aggregate = transactionDao.getReportMerchantAggregate(
            startMillis = range.startInclusiveMillis,
            endMillis = range.endExclusiveMillis,
            previousStart = range.startInclusiveMillis - duration,
            previousEnd = range.startInclusiveMillis,
            category = category.name,
            merchant = merchant
        )
        return ReportMerchantDetails(
            totalSpend = aggregate.totalSpend,
            transactionCount = aggregate.transactionCount,
            averageOrderValue = aggregate.averageOrderValue,
            lastTransactionMillis = aggregate.lastTransactionMillis,
            previousPeriodSpend = aggregate.previousPeriodSpend
        )
    }

    override suspend fun addTransaction(item: TransactionItem): Long {
        return transactionDao.insert(TransactionEntity.fromDomain(item))
    }

    override suspend fun saveSmsCandidate(
        item: TransactionItem,
        message: SmsInboxMessage
    ): SmsCandidateSaveResult = database.withTransaction {
        val fingerprint = TransactionFingerprintEngine.create(item, message)
        val normalizedAccount = item.accountNumber.trim().uppercase(Locale.ROOT)
        val minimumAmount = item.amount - 0.001
        val maximumAmount = item.amount + 0.001
        val duplicateReason = when {
            database.transactionFingerprintDao().hasHash(fingerprint.hash) -> "fingerprint hash"
            message.smsId.isNotBlank() &&
                (database.transactionFingerprintDao().hasSmsId(message.smsId) || transactionDao.hasSmsId(message.smsId)) ->
                "SMS ID"
            fingerprint.reference.isNotBlank() &&
                (database.transactionFingerprintDao().hasReference(fingerprint.reference) ||
                    transactionDao.hasReference(fingerprint.reference)) -> "transaction reference"
            normalizedAccount.isNotBlank() &&
                (database.transactionFingerprintDao().hasAccountAmountAndDate(
                    normalizedAccount,
                    minimumAmount,
                    maximumAmount,
                    item.dateMillis
                ) || transactionDao.hasAccountAmountAndDate(
                    normalizedAccount,
                    minimumAmount,
                    maximumAmount,
                    item.dateMillis
                )) -> "account, amount, and date"
            else -> null
        }
        if (duplicateReason != null) {
            database.smsDuplicateEventDao().insert(
                SmsDuplicateEventEntity(
                    fingerprintHash = fingerprint.hash,
                    smsId = message.smsId,
                    matchReason = duplicateReason
                )
            )
            return@withTransaction SmsCandidateSaveResult.Duplicate
        }

        val savedItem = item.copy(
            smsId = message.smsId,
            fingerprintHash = fingerprint.hash,
            accountNumber = normalizedAccount
        )
        val insertedFingerprint = database.transactionFingerprintDao().insert(
            TransactionFingerprintEntity(
                smsId = message.smsId,
                smsTimestamp = message.timestampMillis,
                senderAddress = message.senderAddress,
                transactionReference = fingerprint.reference,
                transactionType = item.type.name,
                accountNumber = normalizedAccount,
                amount = item.amount,
                transactionDate = item.dateMillis,
                fingerprintHash = fingerprint.hash
            )
        )
        if (insertedFingerprint == -1L) return@withTransaction SmsCandidateSaveResult.Duplicate

        if (savedItem.confidence.isAutoImportable) {
            val ruleCategorized = applyFutureRulesInTransaction(savedItem.copy(isVerified = true))
            val id = transactionDao.insert(TransactionEntity.fromDomain(ruleCategorized))
            SmsCandidateSaveResult.Imported(id, ruleCategorized.copy(id = id))
        } else {
            addToReviewQueue(savedItem)
            SmsCandidateSaveResult.AddedToReview
        }
    }

    override suspend fun getSmsSyncTracker(): SmsSyncTrackerEntity? = database.smsSyncTrackerDao().get()

    override suspend fun completeSmsSync(tracker: SmsSyncTrackerEntity, log: SmsImportLogEntity) {
        database.withTransaction {
            database.smsSyncTrackerDao().save(tracker)
            database.smsImportLogDao().insert(log)
        }
    }

    override suspend fun updateTransaction(item: TransactionItem) {
        val current = transactionDao.getTransactionById(item.id)
        val categoryChanged = current != null && current.category != item.category.name
        val updatedItem = if (categoryChanged) {
            item.copy(
                isManualCategory = true,
                ruleId = null,
                ruleName = "",
                isRuleApplied = false,
                ruleAppliedAtMillis = null
            )
        } else {
            item.copy(isManualCategory = item.isManualCategory || current?.isManualCategory == true)
        }
        transactionDao.update(TransactionEntity.fromDomain(updatedItem))
    }

    override suspend fun setTransactionExcludedFromTotals(id: Long, excluded: Boolean) {
        transactionDao.setExcludedFromTotals(id, excluded)
    }

    override suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteById(id)
    }

    override suspend fun clearAllTransactions() {
        database.withTransaction {
            transactionDao.clearAll()
            transactionRuleDao.clearAll()
            ruleApplicationUndoDao.clearSnapshots()
            ruleApplicationUndoDao.clearBatches()
        }
    }

    override suspend fun getPreferredMerchantCategory(merchantKey: String): TransactionCategory? =
        merchantCategoryMappingDao.get(IndianTransactionCategorizer.normalizeMerchantKey(merchantKey))
            ?.category
            ?.let(TransactionCategory::fromString)

    override suspend fun saveMerchantCategoryPreference(
        merchant: String,
        category: TransactionCategory
    ) {
        val normalizedMerchant = IndianTransactionCategorizer.normalizeMerchantKey(merchant)
        if (normalizedMerchant.isBlank()) return
        merchantCategoryMappingDao.save(
            MerchantCategoryMappingEntity(
                normalizedMerchant = normalizedMerchant,
                merchantName = merchant.trim(),
                category = category.name
            )
        )
    }

    override suspend fun applyCategoryToMerchantTransactions(
        merchant: String,
        category: TransactionCategory
    ) {
        val merchantKey = IndianTransactionCategorizer.normalizeMerchantKey(merchant)
        if (merchantKey.isBlank()) return
        transactionDao.getAllTransactions()
            .filter { IndianTransactionCategorizer.normalizeMerchantKey(it.merchant) == merchantKey }
            .forEach { entity ->
                transactionDao.update(
                    entity.copy(
                        category = category.name,
                        categoryConfidence = CategoryConfidence.HIGH.name,
                        categoryConfidenceScore = 100,
                        isManualCategory = true,
                        ruleId = null,
                        ruleName = "",
                        isRuleApplied = false,
                        ruleAppliedAtMillis = null
                    )
                )
            }
    }

    override suspend fun applyCategoryToReceiverTransactions(
        receiverName: String,
        category: TransactionCategory
    ) {
        if (receiverName.isBlank()) return
        transactionDao.applyCategoryToReceiver(receiverName.trim(), category.name)
    }

    override suspend fun applyCategoryToUpiTransactions(
        upiId: String,
        category: TransactionCategory
    ) {
        if (upiId.isBlank()) return
        transactionDao.applyCategoryToUpiId(upiId.trim(), category.name)
    }

    override suspend fun rebuildAutomaticCategories(): Int {
        val entities = transactionDao.getAllTransactions()
        val transactions = entities.map { it.toDomain() }
        val historyByMerchant = transactions
            .groupBy { IndianTransactionCategorizer.normalizeMerchantKey(it.merchant) }
            .mapValues { (_, history) -> history.sortedBy(TransactionItem::dateMillis) }

        fun recentMerchantHistory(merchant: String, dateMillis: Long): List<TransactionItem> {
            val history = historyByMerchant[IndianTransactionCategorizer.normalizeMerchantKey(merchant)]
                ?: return emptyList()
            var low = 0
            var high = history.size
            while (low < high) {
                val middle = (low + high) ushr 1
                if (history[middle].dateMillis < dateMillis) low = middle + 1 else high = middle
            }
            return history.subList((low - 50).coerceAtLeast(0), low)
        }

        var updatedCount = 0
        entities.chunked(RULE_SCAN_PAGE_SIZE).forEach { page ->
            val updates = page.mapNotNull { entity ->
                val transaction = entity.toDomain()
                if (
                    transaction.source != TransactionSource.SMS ||
                    transaction.isManualCategory ||
                    transaction.isRuleApplied
                ) return@mapNotNull null

                val classification = IndianTransactionCategorizer.classify(
                    description = transaction.description,
                    merchant = transaction.merchant,
                    upiId = transaction.upiId,
                    isIncome = transaction.type.isCredit,
                    amount = transaction.amount,
                    dateMillis = transaction.dateMillis,
                    historicalTransactions = recentMerchantHistory(
                        transaction.merchant,
                        transaction.dateMillis
                    )
                )
                if (
                    entity.category == classification.category.name &&
                    entity.categoryConfidence == classification.confidence.name &&
                    entity.categoryConfidenceScore == classification.confidenceScore &&
                    entity.isRecurring == classification.isRecurring
                ) {
                    null
                } else {
                    entity.copy(
                        category = classification.category.name,
                        categoryConfidence = classification.confidence.name,
                        categoryConfidenceScore = classification.confidenceScore,
                        isRecurring = classification.isRecurring
                    )
                }
            }
            if (updates.isNotEmpty()) {
                transactionDao.updateAll(updates)
                updatedCount += updates.size
            }
        }
        return updatedCount
    }

    override suspend fun getTransactionRules(): List<TransactionRule> =
        transactionRuleDao.getAll().map { it.toDomain() }

    override suspend fun saveTransactionRule(rule: TransactionRule): Long =
        transactionRuleDao.save(TransactionRuleEntity.fromDomain(rule))

    override suspend fun deleteTransactionRule(id: Long) {
        transactionRuleDao.deleteById(id)
    }

    override suspend fun previewTransactionRule(rule: TransactionRule): RuleApplicationPreview {
        val target = rule.copy(applyToExisting = true, enabled = true)
        val applicableRules = transactionRuleDao.getEnabledForExisting()
            .map { it.toDomain() }
            .filterNot { it.id == target.id } + target
        var matches = 0
        var manualOverrides = 0
        var higherPriority = 0
        var afterId = 0L
        while (true) {
            val page = transactionDao.getTransactionsAfterId(afterId, RULE_SCAN_PAGE_SIZE)
            if (page.isEmpty()) break
            page.forEach { entity ->
                val transaction = entity.toDomain()
                if (TransactionRuleEngine.matches(target, transaction)) {
                    matches++
                    val winner = TransactionRuleEngine.winningRule(applicableRules, transaction)
                    if (winner?.id != target.id) {
                        higherPriority++
                    } else if (transaction.isManualCategory) {
                        manualOverrides++
                    }
                }
            }
            afterId = page.last().id
        }
        return RuleApplicationPreview(matches, manualOverrides, higherPriority)
    }

    override suspend fun applyTransactionRule(
        rule: TransactionRule,
        allowManualCategoryOverride: Boolean
    ): RuleApplicationResult = database.withTransaction {
        val now = System.currentTimeMillis()
        val wasSaved = if (rule.id > 0) transactionRuleDao.getById(rule.id) else null
        val candidate = rule.copy(updatedAtMillis = now)
        val savedId = transactionRuleDao.save(TransactionRuleEntity.fromDomain(candidate))
        val savedRule = candidate.copy(id = if (candidate.id > 0) candidate.id else savedId)
        val applicableRules = transactionRuleDao.getEnabledForExisting()
            .map { it.toDomain() }
            .filterNot { it.id == savedRule.id } +
            savedRule.copy(enabled = true, applyToExisting = true)

        val batchId = UUID.randomUUID().toString()
        var matchCount = 0
        var appliedCount = 0
        var manualSkipped = 0
        var prioritySkipped = 0
        var afterId = 0L
        ruleApplicationUndoDao.deleteExpiredBatches(now)
        ruleApplicationUndoDao.deleteOrphanSnapshots()
        while (true) {
            val page = transactionDao.getTransactionsAfterId(afterId, RULE_SCAN_PAGE_SIZE)
            if (page.isEmpty()) break
            val updates = ArrayList<TransactionEntity>()
            val snapshots = ArrayList<RuleApplicationUndoEntity>()
            page.forEach { entity ->
                val transaction = entity.toDomain()
                if (!TransactionRuleEngine.matches(savedRule, transaction)) return@forEach
                matchCount++
                val winner = TransactionRuleEngine.winningRule(applicableRules, transaction)
                if (!TransactionRuleEngine.canApply(
                        savedRule,
                        applicableRules,
                        transaction,
                        allowManualCategoryOverride
                    )
                ) {
                    if (winner?.id != savedRule.id) prioritySkipped++
                    else if (transaction.isManualCategory && !allowManualCategoryOverride) manualSkipped++
                    return@forEach
                }

                snapshots += RuleApplicationUndoEntity(
                    batchId = batchId,
                    transactionId = entity.id,
                    previousCategory = entity.category,
                    previousRuleId = entity.ruleId,
                    previousRuleName = entity.ruleName,
                    previousIsRuleApplied = entity.isRuleApplied,
                    previousRuleAppliedAtMillis = entity.ruleAppliedAtMillis,
                    previousIsManualCategory = entity.isManualCategory,
                    appliedRuleId = savedRule.id,
                    appliedAtMillis = now
                )
                updates += entity.copy(
                    category = savedRule.category.name,
                    ruleId = savedRule.id,
                    ruleName = savedRule.name,
                    isRuleApplied = true,
                    ruleAppliedAtMillis = now,
                    isManualCategory = false
                )
            }
            if (snapshots.isNotEmpty()) {
                ruleApplicationUndoDao.saveSnapshots(snapshots)
                transactionDao.updateAll(updates)
                appliedCount += updates.size
            }
            afterId = page.last().id
        }

        val skippedCount = manualSkipped + prioritySkipped
        val skipReason = buildList {
            if (manualSkipped > 0) add("Manual Category Override")
            if (prioritySkipped > 0) add("Higher Priority Rule")
        }.joinToString("; ")
        transactionRuleDao.save(
            TransactionRuleEntity.fromDomain(
                savedRule.copy(
                    matchCount = matchCount,
                    appliedCount = appliedCount,
                    skippedCount = skippedCount,
                    lastSkipReason = skipReason,
                    lastRunAtMillis = now
                )
            )
        )
        if (appliedCount > 0) {
            ruleApplicationUndoDao.saveBatch(
                RuleApplicationBatchEntity(
                    batchId = batchId,
                    ruleId = savedRule.id,
                    expiresAtMillis = System.currentTimeMillis() + RULE_UNDO_WINDOW_MILLIS,
                    previousMatchCount = wasSaved?.matchCount ?: 0,
                    previousAppliedCount = wasSaved?.appliedCount ?: 0,
                    previousSkippedCount = wasSaved?.skippedCount ?: 0,
                    previousSkipReason = wasSaved?.lastSkipReason.orEmpty()
                )
            )
        } else {
            ruleApplicationUndoDao.deleteBatch(batchId)
        }
        RuleApplicationResult(
            batchId = batchId.takeIf { appliedCount > 0 },
            matchCount = matchCount,
            appliedCount = appliedCount,
            skippedCount = skippedCount,
            skipReason = skipReason
        )
    }

    override suspend fun applyFutureRules(item: TransactionItem): TransactionItem =
        database.withTransaction { applyFutureRulesInTransaction(item) }

    private suspend fun applyFutureRulesInTransaction(item: TransactionItem): TransactionItem {
        if (item.isManualCategory) return item
        val rules = transactionRuleDao.getEnabledForFuture().map { it.toDomain() }
        val matchingRules = rules.filter { TransactionRuleEngine.matches(it, item) }
        val winner = TransactionRuleEngine.winningRule(matchingRules, item)
        if (matchingRules.isEmpty()) return item

        val now = System.currentTimeMillis()
        matchingRules.forEach { rule ->
            val applied = rule.id == winner?.id
            transactionRuleDao.save(
                TransactionRuleEntity.fromDomain(
                    rule.copy(
                        matchCount = rule.matchCount + 1,
                        appliedCount = rule.appliedCount + if (applied) 1 else 0,
                        skippedCount = rule.skippedCount + if (applied) 0 else 1,
                        lastSkipReason = if (applied) rule.lastSkipReason else "Higher Priority Rule",
                        lastRunAtMillis = now
                    )
                )
            )
        }
        return winner?.let {
            item.copy(
                category = it.category,
                ruleId = it.id,
                ruleName = it.name,
                isRuleApplied = true,
                ruleAppliedAtMillis = now
            )
        } ?: item
    }

    override suspend fun undoTransactionRuleApplication(batchId: String): RuleUndoResult? =
        database.withTransaction {
            val now = System.currentTimeMillis()
            val batch = ruleApplicationUndoDao.getBatch(batchId) ?: return@withTransaction null
            if (batch.expiresAtMillis < now) {
                ruleApplicationUndoDao.deleteSnapshots(batchId)
                ruleApplicationUndoDao.deleteBatch(batchId)
                return@withTransaction null
            }

            var restored = 0
            var afterSnapshotId = 0L
            while (true) {
                val snapshotPage = ruleApplicationUndoDao.getSnapshotsAfterId(
                    batchId = batchId,
                    afterId = afterSnapshotId,
                    limit = RULE_SCAN_PAGE_SIZE
                )
                if (snapshotPage.isEmpty()) break
                val transactions = transactionDao.getTransactionsByIds(
                    snapshotPage.map { it.transactionId }
                ).associateBy { it.id }
                val updates = snapshotPage.mapNotNull { snapshot ->
                    val current = transactions[snapshot.transactionId] ?: return@mapNotNull null
                    if (
                        current.ruleId != snapshot.appliedRuleId ||
                        current.ruleAppliedAtMillis != snapshot.appliedAtMillis ||
                        current.isManualCategory
                    ) return@mapNotNull null
                    current.copy(
                        category = snapshot.previousCategory,
                        ruleId = snapshot.previousRuleId,
                        ruleName = snapshot.previousRuleName,
                        isRuleApplied = snapshot.previousIsRuleApplied,
                        ruleAppliedAtMillis = snapshot.previousRuleAppliedAtMillis,
                        isManualCategory = snapshot.previousIsManualCategory
                    )
                }
                if (updates.isNotEmpty()) {
                    transactionDao.updateAll(updates)
                    restored += updates.size
                }
                afterSnapshotId = snapshotPage.last().id
            }
            transactionRuleDao.getById(batch.ruleId)?.let { rule ->
                transactionRuleDao.save(
                    rule.copy(
                        matchCount = batch.previousMatchCount,
                        appliedCount = batch.previousAppliedCount,
                        skippedCount = batch.previousSkippedCount,
                        lastSkipReason = batch.previousSkipReason
                    )
                )
            }
            ruleApplicationUndoDao.deleteSnapshots(batchId)
            ruleApplicationUndoDao.deleteBatch(batchId)
            RuleUndoResult(restored)
        }

    override suspend fun addToReviewQueue(item: TransactionItem): Long {
        val entity = ReviewQueueEntity(
            amount = item.amount,
            type = item.type.name,
            category = item.category.name,
            categoryConfidence = item.categoryConfidence.name,
            categoryConfidenceScore = item.categoryConfidenceScore,
            isRecurring = item.isRecurring,
            merchant = item.merchant,
            rawSms = item.description,
            senderAddress = item.smsSenderId,
            dateMillis = item.dateMillis,
            transactionRef = item.transactionRef,
            confidenceScore = item.confidence.score,
            reviewNotes = "Flagged for manual confirmation",
            transactionKind = item.transactionKind.name,
            transactionId = item.transactionId,
            utrNumber = item.utrNumber,
            upiReferenceNumber = item.upiReferenceNumber,
            senderName = item.senderName,
            receiverName = item.receiverName,
            upiId = item.upiId,
            bankName = item.bankName,
            accountNumber = item.accountNumber,
            smsSenderId = item.smsSenderId,
            smsId = item.smsId,
            fingerprintHash = item.fingerprintHash,
            originalSms = item.originalSms,
            receiptImageUri = item.receiptImageUri,
            balanceAfterTransaction = item.balanceAfterTransaction,
            notes = item.notes,
            receiptLineItemsData = ReceiptLineItemCodec.encode(item.receiptLineItems)
        )
        return reviewQueueDao.insert(entity)
    }

    override suspend fun approveReviewItem(item: TransactionItem) {
        database.withTransaction {
            val verified = applyFutureRulesInTransaction(item.copy(isVerified = true))
            transactionDao.insert(TransactionEntity.fromDomain(verified))
            reviewQueueDao.deleteById(item.id)
        }
    }

    override suspend fun dismissReviewItem(id: Long) {
        val item = reviewQueueDao.getReviewItem(id) ?: return
        dismissedSmsDao.insertAll(listOf(item.toDismissedSmsEntity()))
        reviewQueueDao.deleteById(id)
    }

    override suspend fun dismissAllReviewItems() {
        val dismissedItems = reviewQueueDao.getAllReviewItems()
            .map { it.toDismissedSmsEntity() }
        if (dismissedItems.isNotEmpty()) {
            dismissedSmsDao.insertAll(dismissedItems)
        }
        reviewQueueDao.clearAll()
    }

    override suspend fun getDismissedSmsFingerprints(fingerprints: List<String>): Set<String> =
        dismissedSmsDao.getFingerprints(fingerprints).toSet()

    override suspend fun updateUserSettings(settings: UserSettingsEntity) {
        userSettingsDao.saveSettings(settings)
    }

    override suspend fun getUserSettings(): UserSettingsEntity {
        return userSettingsDao.getSettings() ?: UserSettingsEntity()
    }

    private fun ReviewQueueEntity.toDismissedSmsEntity(): DismissedSmsEntity =
        DismissedSmsEntity(
            fingerprint = DismissedSmsFingerprint.create(
                senderAddress = senderAddress,
                body = originalSms.ifBlank { rawSms },
                dateMillis = dateMillis
            ),
            dismissedAtMillis = System.currentTimeMillis()
        )

}
