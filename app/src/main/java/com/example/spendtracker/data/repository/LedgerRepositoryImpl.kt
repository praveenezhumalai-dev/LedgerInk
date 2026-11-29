package com.example.spendtracker.data.repository

import com.example.spendtracker.data.local.dao.ReviewQueueDao
import com.example.spendtracker.data.local.dao.TransactionDao
import com.example.spendtracker.data.local.dao.UserSettingsDao
import com.example.spendtracker.data.local.entity.ReviewQueueEntity
import com.example.spendtracker.data.local.entity.TransactionEntity
import com.example.spendtracker.data.local.entity.UserSettingsEntity
import com.example.spendtracker.domain.model.LedgerSummary
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.repository.LedgerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Calendar

class LedgerRepositoryImpl(
    private val transactionDao: TransactionDao,
    private val reviewQueueDao: ReviewQueueDao,
    private val userSettingsDao: UserSettingsDao
) : LedgerRepository {

    override fun getAllTransactionsFlow(): Flow<List<TransactionItem>> {
        return transactionDao.getAllTransactionsFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getTransactionsInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<TransactionItem>> {
        return transactionDao.getTransactionsInRangeFlow(startMillis, endMillis).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getSummaryFlow(): Flow<LedgerSummary> {
        val txFlow = transactionDao.getAllTransactionsFlow()
        val settingsFlow = getUserSettingsFlow()

        return combine(txFlow, settingsFlow) { txEntities, settings ->
            val calendar = Calendar.getInstance()
            val now = calendar.timeInMillis

            // Today bounds
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            val startOfToday = calendar.timeInMillis
            val endOfToday = startOfToday + 24L * 60 * 60 * 1000 - 1

            // Month bounds
            calendar.set(Calendar.DAY_OF_MONTH, 1)
            val startOfMonth = calendar.timeInMillis

            var todayExpense = 0.0
            var todayIncome = 0.0
            var monthlyExpense = 0.0
            var monthlyIncome = 0.0
            var totalExpense = 0.0
            var totalIncome = 0.0

            for (tx in txEntities) {
                // Smart Accounting System: Calculate only verified transactions
                if (!tx.isVerified) continue

                val isCredit = tx.type.equals("CREDIT", ignoreCase = true)
                val amount = tx.amount

                if (isCredit) {
                    totalIncome += amount
                    if (tx.dateMillis in startOfMonth..now) {
                        monthlyIncome += amount
                    }
                    if (tx.dateMillis in startOfToday..endOfToday) {
                        todayIncome += amount
                    }
                } else {
                    totalExpense += amount
                    if (tx.dateMillis in startOfMonth..now) {
                        monthlyExpense += amount
                    }
                    if (tx.dateMillis in startOfToday..endOfToday) {
                        todayExpense += amount
                    }
                }
            }

            val netBalance = totalIncome - totalExpense
            val budgetRemaining = (settings.monthlyBudget - monthlyExpense).coerceAtLeast(0.0)

            LedgerSummary(
                todayExpense = todayExpense,
                todayIncome = todayIncome,
                monthlyExpense = monthlyExpense,
                monthlyIncome = monthlyIncome,
                netBalance = netBalance,
                monthlyBudget = settings.monthlyBudget,
                budgetRemaining = budgetRemaining,
                totalTransactionsCount = txEntities.size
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

    override suspend fun addTransaction(item: TransactionItem): Long {
        return transactionDao.insert(TransactionEntity.fromDomain(item))
    }

    override suspend fun updateTransaction(item: TransactionItem) {
        transactionDao.update(TransactionEntity.fromDomain(item))
    }

    override suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteById(id)
    }

    override suspend fun clearAllTransactions() {
        transactionDao.clearAll()
    }

    override suspend fun addToReviewQueue(item: TransactionItem): Long {
        val entity = ReviewQueueEntity(
            amount = item.amount,
            type = item.type.name,
            category = item.category.name,
            merchant = item.merchant,
            rawSms = item.description,
            senderAddress = item.merchant,
            dateMillis = item.dateMillis,
            transactionRef = item.transactionRef,
            confidenceScore = item.confidence.score,
            reviewNotes = "Flagged for manual confirmation"
        )
        return reviewQueueDao.insert(entity)
    }

    override suspend fun approveReviewItem(item: TransactionItem) {
        val verified = item.copy(isVerified = true)
        addTransaction(verified)
        reviewQueueDao.deleteById(item.id)
    }

    override suspend fun dismissReviewItem(id: Long) {
        reviewQueueDao.deleteById(id)
    }

    override suspend fun updateUserSettings(settings: UserSettingsEntity) {
        userSettingsDao.saveSettings(settings)
    }

    override suspend fun getUserSettings(): UserSettingsEntity {
        return userSettingsDao.getSettings() ?: UserSettingsEntity()
    }
}
