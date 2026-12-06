package com.example.spendtracker.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.paging.PagingSource
import com.example.spendtracker.data.local.entity.TransactionEntity
import com.example.spendtracker.domain.model.TransactionExplorerFilters
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM ledger_transactions ORDER BY dateMillis DESC")
    fun getAllTransactionsFlow(): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT t.* FROM ledger_transactions AS t
        WHERE t.id IN (SELECT id FROM totals_eligible_transaction_ids)
        ORDER BY t.dateMillis DESC
        """
    )
    fun getTotalsEligibleTransactionsFlow(): Flow<List<TransactionEntity>>

    @Query("SELECT id FROM totals_eligible_transaction_ids")
    fun getTotalsEligibleIdsFlow(): Flow<List<Long>>

    @Query("SELECT * FROM ledger_transactions ORDER BY dateMillis DESC")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM ledger_transactions WHERE id > :afterId ORDER BY id ASC LIMIT :limit")
    suspend fun getTransactionsAfterId(afterId: Long, limit: Int): List<TransactionEntity>

    @Query("SELECT * FROM ledger_transactions WHERE id IN (:ids)")
    suspend fun getTransactionsByIds(ids: List<Long>): List<TransactionEntity>

    @Query("SELECT * FROM ledger_transactions WHERE dateMillis BETWEEN :startMillis AND :endMillis ORDER BY dateMillis DESC")
    fun getTransactionsInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>

    @Query("""
        SELECT * FROM ledger_transactions
        WHERE dateMillis BETWEEN :startMillis AND :endMillis
            AND (:year IS NULL OR CAST(strftime('%Y', dateMillis / 1000, 'unixepoch', 'localtime') AS INTEGER) = :year)
            AND (:month IS NULL OR CAST(strftime('%m', dateMillis / 1000, 'unixepoch', 'localtime') AS INTEGER) = :month)
            AND (:type IS NULL OR type = :type)
            AND (:transactionKind IS NULL OR
                (:transactionKind = 'UPI' AND transactionKind LIKE 'UPI%') OR
                (:transactionKind = 'TRANSFER' AND transactionKind IN ('BANK_TRANSFER', 'ACCOUNT_TRANSFER', 'FUND_TRANSFER', 'WALLET_TRANSFER')) OR
                (:transactionKind = 'REFUND' AND (category = 'REFUNDS' OR transactionKind LIKE '%REFUND%' OR transactionKind LIKE '%REVERSAL%')))
            AND (
                :category IS NULL
                OR category = :category
                OR (:category = 'UNCATEGORIZED' AND category = 'OTHERS')
            )
            AND (:bankName IS NULL OR bankName LIKE '%' || :bankName || '%')
            AND (:merchant IS NULL OR merchant LIKE '%' || :merchant || '%' OR receiverName LIKE '%' || :merchant || '%')
            AND (:minimumAmount IS NULL OR amount >= :minimumAmount)
            AND (:maximumAmount IS NULL OR amount <= :maximumAmount)
            AND (
                :query = ''
                OR merchant LIKE '%' || :query || '%'
                OR receiverName LIKE '%' || :query || '%'
                OR description LIKE '%' || :query || '%'
            OR notes LIKE '%' || :query || '%'
            OR utrNumber LIKE '%' || :query || '%'
            OR transactionId LIKE '%' || :query || '%'
            OR transactionRef LIKE '%' || :query || '%'
            OR upiReferenceNumber LIKE '%' || :query || '%'
            OR bankName LIKE '%' || :query || '%'
                OR category LIKE '%' || :query || '%'
                OR category IN (:categoryNames)
                OR CAST(amount AS TEXT) LIKE '%' || :query || '%'
            )
        ORDER BY dateMillis DESC
            LIMIT 12
    """)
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
    ): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM ledger_transactions
        WHERE (:startMillis IS NULL OR dateMillis >= :startMillis)
            AND (:endMillis IS NULL OR dateMillis <= :endMillis)
            AND (:type IS NULL OR type = :type)
            AND (
                :category IS NULL
                OR category = :category
                OR (:category = 'UNCATEGORIZED' AND category = 'OTHERS')
            )
            AND (:transactionKind IS NULL OR
                (:transactionKind = 'UPI' AND transactionKind LIKE 'UPI%') OR
                (:transactionKind = 'TRANSFER' AND transactionKind IN ('BANK_TRANSFER', 'ACCOUNT_TRANSFER', 'FUND_TRANSFER', 'WALLET_TRANSFER')) OR
                (:transactionKind = 'REFUND' AND (category = 'REFUNDS' OR transactionKind LIKE '%REFUND%' OR transactionKind LIKE '%REVERSAL%')))
            AND (:bankName IS NULL OR bankName LIKE '%' || :bankName || '%')
            AND (:merchant IS NULL OR merchant LIKE '%' || :merchant || '%' OR receiverName LIKE '%' || :merchant || '%')
            AND (:minimumAmount IS NULL OR amount >= :minimumAmount)
            AND (:maximumAmount IS NULL OR amount <= :maximumAmount)
            AND (
                :query = ''
                OR merchant LIKE '%' || :query || '%'
                OR receiverName LIKE '%' || :query || '%'
                OR description LIKE '%' || :query || '%'
                OR notes LIKE '%' || :query || '%'
                OR category LIKE '%' || :query || '%'
                OR (:queryCategory IS NOT NULL AND category = :queryCategory)
                OR bankName LIKE '%' || :query || '%'
                OR accountNumber LIKE '%' || :query || '%'
                OR utrNumber LIKE '%' || :query || '%'
                OR transactionRef LIKE '%' || :query || '%'
                OR transactionId LIKE '%' || :query || '%'
                OR upiReferenceNumber LIKE '%' || :query || '%'
                OR CAST(amount AS TEXT) LIKE '%' || :query || '%'
            )
        ORDER BY dateMillis DESC, id DESC
        """
    )
    fun getExplorerPagingSource(
        startMillis: Long?,
        endMillis: Long?,
        type: String?,
        category: String?,
        transactionKind: String?,
        bankName: String?,
        merchant: String?,
        minimumAmount: Double?,
        maximumAmount: Double?,
        query: String,
        queryCategory: String?
    ): PagingSource<Int, TransactionEntity>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN type = 'DEBIT' AND dateMillis >= :monthStart AND dateMillis < :nowMillis THEN amount ELSE 0 END), 0.0) AS monthlyExpense,
            COALESCE(SUM(CASE WHEN type = 'CREDIT' AND dateMillis >= :monthStart AND dateMillis < :nowMillis THEN amount ELSE 0 END), 0.0) AS monthlyIncome,
            COALESCE(SUM(CASE WHEN type = 'DEBIT' AND dateMillis >= :todayStart AND dateMillis < :tomorrowStart THEN amount ELSE 0 END), 0.0) AS todayExpense,
            COALESCE(SUM(CASE WHEN type = 'CREDIT' AND dateMillis >= :todayStart AND dateMillis < :tomorrowStart THEN amount ELSE 0 END), 0.0) AS todayIncome,
            COALESCE(SUM(CASE WHEN type = 'CREDIT' THEN amount WHEN type = 'DEBIT' THEN -amount ELSE 0 END), 0.0) AS netBalance,
            COUNT(*) AS totalTransactionsCount
        FROM ledger_transactions
        WHERE id IN (SELECT id FROM totals_eligible_transaction_ids)
        """
    )
    fun observeSummaryAggregate(
        todayStart: Long,
        tomorrowStart: Long,
        monthStart: Long,
        nowMillis: Long
    ): Flow<LedgerSummaryAggregate>

    @Query("SELECT * FROM ledger_transactions WHERE dateMillis BETWEEN :startMillis AND :endMillis ORDER BY dateMillis DESC")
    suspend fun getTransactionsInRange(startMillis: Long, endMillis: Long): List<TransactionEntity>

    @Query(
        """
        SELECT
            category AS category,
            COALESCE(SUM(CASE WHEN dateMillis >= :currentStart AND dateMillis < :currentEnd THEN amount ELSE 0 END), 0.0) AS currentAmount,
            COUNT(CASE WHEN dateMillis >= :currentStart AND dateMillis < :currentEnd THEN 1 END) AS currentCount,
            COALESCE(SUM(CASE WHEN dateMillis >= :previousStart AND dateMillis < :previousEnd THEN amount ELSE 0 END), 0.0) AS previousAmount,
            COUNT(CASE WHEN dateMillis >= :previousStart AND dateMillis < :previousEnd THEN 1 END) AS previousCount,
            COALESCE(SUM(CASE WHEN dateMillis >= :twoPeriodsAgoStart AND dateMillis < :twoPeriodsAgoEnd THEN amount ELSE 0 END), 0.0) AS twoPeriodsAgoAmount,
            COUNT(CASE WHEN dateMillis >= :twoPeriodsAgoStart AND dateMillis < :twoPeriodsAgoEnd THEN 1 END) AS twoPeriodsAgoCount,
            COALESCE(SUM(CASE WHEN dateMillis >= :threePeriodsAgoStart AND dateMillis < :threePeriodsAgoEnd THEN amount ELSE 0 END), 0.0) AS threePeriodsAgoAmount,
            COUNT(CASE WHEN dateMillis >= :threePeriodsAgoStart AND dateMillis < :threePeriodsAgoEnd THEN 1 END) AS threePeriodsAgoCount
        FROM ledger_transactions AS t
        WHERE t.id IN (SELECT id FROM totals_eligible_transaction_ids)
            AND dateMillis >= :threePeriodsAgoStart
            AND dateMillis < :currentEnd
            AND type = 'DEBIT'
        GROUP BY category
        """
    )
    suspend fun getReportCategoryTotals(
        currentStart: Long,
        currentEnd: Long,
        previousStart: Long,
        previousEnd: Long,
        twoPeriodsAgoStart: Long,
        twoPeriodsAgoEnd: Long,
        threePeriodsAgoStart: Long,
        threePeriodsAgoEnd: Long
    ): List<ReportCategoryAggregate>

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN type = 'CREDIT' AND dateMillis >= :currentStart AND dateMillis < :currentEnd THEN amount ELSE 0 END), 0.0) AS currentIncome,
            COALESCE(SUM(CASE WHEN type = 'DEBIT' AND dateMillis >= :currentStart AND dateMillis < :currentEnd THEN amount ELSE 0 END), 0.0) AS currentExpense,
            COUNT(CASE WHEN dateMillis >= :currentStart AND dateMillis < :currentEnd THEN 1 END) AS currentCount,
            COALESCE(SUM(CASE WHEN type = 'CREDIT' AND dateMillis >= :previousStart AND dateMillis < :previousEnd THEN amount ELSE 0 END), 0.0) AS previousIncome,
            COALESCE(SUM(CASE WHEN type = 'DEBIT' AND dateMillis >= :previousStart AND dateMillis < :previousEnd THEN amount ELSE 0 END), 0.0) AS previousExpense,
            COUNT(CASE WHEN dateMillis >= :previousStart AND dateMillis < :previousEnd THEN 1 END) AS previousCount,
            COUNT(CASE WHEN dateMillis >= :twoPeriodsAgoStart AND dateMillis < :twoPeriodsAgoEnd THEN 1 END) AS twoPeriodsAgoCount,
            COUNT(CASE WHEN dateMillis >= :threePeriodsAgoStart AND dateMillis < :threePeriodsAgoEnd THEN 1 END) AS threePeriodsAgoCount,
            COUNT(CASE WHEN dateMillis >= :currentStart AND dateMillis < :currentEnd AND category IN ('UNCATEGORIZED', 'OTHERS') THEN 1 END) AS uncategorizedCount
        FROM ledger_transactions AS t
        WHERE t.id IN (SELECT id FROM totals_eligible_transaction_ids)
            AND dateMillis >= :threePeriodsAgoStart
            AND dateMillis < :currentEnd
        """
    )
    suspend fun getReportPeriodTotals(
        currentStart: Long,
        currentEnd: Long,
        previousStart: Long,
        previousEnd: Long,
        twoPeriodsAgoStart: Long,
        twoPeriodsAgoEnd: Long,
        threePeriodsAgoStart: Long,
        threePeriodsAgoEnd: Long
    ): ReportPeriodAggregate

    @Query(
        """
        SELECT
            COALESCE(NULLIF(trim(receiverName), ''), NULLIF(trim(merchant), ''), 'Unknown') AS name,
            COUNT(*) AS transactionCount,
            SUM(amount) AS totalAmount
        FROM ledger_transactions AS t
        WHERE t.id IN (SELECT id FROM totals_eligible_transaction_ids)
            AND dateMillis >= :startMillis AND dateMillis < :endMillis
            AND type = 'DEBIT'
        GROUP BY name COLLATE NOCASE
        ORDER BY totalAmount DESC, name COLLATE NOCASE ASC
        LIMIT 5
        """
    )
    suspend fun getReportTopReceivers(startMillis: Long, endMillis: Long): List<ReportReceiverAggregate>

    @Query(
        """
        SELECT
            COALESCE(NULLIF(trim(receiverName), ''), NULLIF(trim(merchant), ''), 'Unknown') AS name,
            COUNT(*) AS transactionCount,
            SUM(amount) AS totalAmount
        FROM ledger_transactions AS t
        WHERE t.id IN (SELECT id FROM totals_eligible_transaction_ids)
            AND dateMillis >= :startMillis AND dateMillis < :endMillis
            AND type = 'DEBIT' AND category = :category
        GROUP BY name COLLATE NOCASE
        ORDER BY totalAmount DESC, name COLLATE NOCASE ASC
        LIMIT 5
        """
    )
    suspend fun getReportCategoryMerchants(
        startMillis: Long,
        endMillis: Long,
        category: String
    ): List<ReportReceiverAggregate>

    @Query(
        """
        SELECT * FROM ledger_transactions AS t
        WHERE t.id IN (SELECT id FROM totals_eligible_transaction_ids)
            AND dateMillis >= :startMillis AND dateMillis < :endMillis
            AND type = 'DEBIT' AND category = :category
        ORDER BY amount DESC, dateMillis DESC
        LIMIT 1
        """
    )
    suspend fun getLargestCategoryExpense(
        startMillis: Long,
        endMillis: Long,
        category: String
    ): TransactionEntity?

    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN dateMillis >= :startMillis AND dateMillis < :endMillis THEN amount ELSE 0 END), 0.0) AS totalSpend,
            COUNT(CASE WHEN dateMillis >= :startMillis AND dateMillis < :endMillis THEN 1 END) AS transactionCount,
            COALESCE(AVG(CASE WHEN dateMillis >= :startMillis AND dateMillis < :endMillis THEN amount END), 0.0) AS averageOrderValue,
            COALESCE(MAX(CASE WHEN dateMillis >= :startMillis AND dateMillis < :endMillis THEN dateMillis END), 0) AS lastTransactionMillis,
            COALESCE(SUM(CASE WHEN dateMillis >= :previousStart AND dateMillis < :previousEnd THEN amount ELSE 0 END), 0.0) AS previousPeriodSpend
        FROM ledger_transactions AS t
        WHERE t.id IN (SELECT id FROM totals_eligible_transaction_ids)
            AND type = 'DEBIT' AND category = :category
            AND lower(COALESCE(NULLIF(trim(receiverName), ''), NULLIF(trim(merchant), ''), 'Unknown')) = lower(:merchant)
            AND dateMillis >= :previousStart AND dateMillis < :endMillis
        """
    )
    suspend fun getReportMerchantAggregate(
        startMillis: Long,
        endMillis: Long,
        previousStart: Long,
        previousEnd: Long,
        category: String,
        merchant: String
    ): ReportMerchantAggregate

    @Query(
        """
        SELECT * FROM ledger_transactions AS t
        WHERE t.id IN (SELECT id FROM totals_eligible_transaction_ids)
            AND dateMillis >= :startMillis AND dateMillis < :endMillis
            AND type = 'DEBIT'
        ORDER BY amount DESC, dateMillis DESC
        LIMIT 5
        """
    )
    suspend fun getReportLargestDebits(startMillis: Long, endMillis: Long): List<TransactionEntity>

    @Query(
        """
        SELECT * FROM ledger_transactions AS t
        WHERE t.id IN (SELECT id FROM totals_eligible_transaction_ids)
            AND dateMillis >= :startMillis AND dateMillis < :endMillis
            AND type = 'CREDIT'
        ORDER BY amount DESC, dateMillis DESC
        LIMIT 3
        """
    )
    suspend fun getReportLargestCredits(startMillis: Long, endMillis: Long): List<TransactionEntity>

    @Query("SELECT * FROM ledger_transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Query("UPDATE ledger_transactions SET isExcludedFromTotals = :excluded WHERE id = :id")
    suspend fun setExcludedFromTotals(id: Long, excluded: Boolean)

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM ledger_transactions
            WHERE lower(transactionRef) = lower(:reference)
                OR lower(transactionId) = lower(:reference)
                OR lower(utrNumber) = lower(:reference)
                OR lower(upiReferenceNumber) = lower(:reference)
        )
    """)
    suspend fun hasReference(reference: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM ledger_transactions WHERE smsId = :smsId AND smsId != '')")
    suspend fun hasSmsId(smsId: String): Boolean

    @Query("""
        SELECT EXISTS(
            SELECT 1 FROM ledger_transactions
            WHERE accountNumber = :accountNumber
                AND accountNumber != ''
                AND amount BETWEEN :minimumAmount AND :maximumAmount
                AND dateMillis = :dateMillis
        )
    """)
    suspend fun hasAccountAmountAndDate(
        accountNumber: String,
        minimumAmount: Double,
        maximumAmount: Double,
        dateMillis: Long
    ): Boolean

    @Query("SELECT * FROM ledger_transactions WHERE type = :type ORDER BY dateMillis DESC")
    fun getTransactionsByTypeFlow(type: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM ledger_transactions WHERE isVerified = 1 ORDER BY dateMillis DESC")
    fun getVerifiedTransactionsFlow(): Flow<List<TransactionEntity>>

    @Query("""
        SELECT * FROM ledger_transactions 
        WHERE (merchant LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%')
        ORDER BY dateMillis DESC
    """)
    fun searchTransactions(query: String): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>): List<Long>

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Update
    suspend fun updateAll(transactions: List<TransactionEntity>)
    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM ledger_transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        """UPDATE ledger_transactions
        SET category = :category,
            categoryConfidence = 'HIGH',
            categoryConfidenceScore = 100,
            isManualCategory = 1,
            ruleId = NULL,
            ruleName = '',
            isRuleApplied = 0,
            ruleAppliedAtMillis = NULL
        WHERE lower(receiverName) = lower(:receiverName)"""
    )
    suspend fun applyCategoryToReceiver(receiverName: String, category: String): Int

    @Query(
        """UPDATE ledger_transactions
        SET category = :category,
            categoryConfidence = 'HIGH',
            categoryConfidenceScore = 100,
            isManualCategory = 1,
            ruleId = NULL,
            ruleName = '',
            isRuleApplied = 0,
            ruleAppliedAtMillis = NULL
        WHERE lower(upiId) = lower(:upiId)"""
    )
    suspend fun applyCategoryToUpiId(upiId: String, category: String): Int

    @Query("DELETE FROM ledger_transactions")
    suspend fun clearAll()
}

data class ReportCategoryAggregate(
    val category: String,
    val currentAmount: Double,
    val currentCount: Int,
    val previousAmount: Double,
    val previousCount: Int,
    val twoPeriodsAgoAmount: Double,
    val twoPeriodsAgoCount: Int,
    val threePeriodsAgoAmount: Double,
    val threePeriodsAgoCount: Int
)

data class ReportPeriodAggregate(
    val currentIncome: Double,
    val currentExpense: Double,
    val currentCount: Int,
    val previousIncome: Double,
    val previousExpense: Double,
    val previousCount: Int,
    val twoPeriodsAgoCount: Int,
    val threePeriodsAgoCount: Int,
    val uncategorizedCount: Int
)

data class ReportReceiverAggregate(
    val name: String,
    val transactionCount: Int,
    val totalAmount: Double
)

data class ReportMerchantAggregate(
    val totalSpend: Double,
    val transactionCount: Int,
    val averageOrderValue: Double,
    val lastTransactionMillis: Long,
    val previousPeriodSpend: Double
)

data class LedgerSummaryAggregate(
    val monthlyExpense: Double,
    val monthlyIncome: Double,
    val todayExpense: Double,
    val todayIncome: Double,
    val netBalance: Double,
    val totalTransactionsCount: Int
)
