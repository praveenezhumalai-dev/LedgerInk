package com.example.spendtracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.spendtracker.data.local.dao.ReviewQueueDao
import com.example.spendtracker.data.local.dao.DismissedSmsDao
import com.example.spendtracker.data.local.dao.BalanceDao
import com.example.spendtracker.data.local.dao.TransactionDao
import com.example.spendtracker.data.local.dao.UserSettingsDao
import com.example.spendtracker.data.local.dao.MerchantCategoryMappingDao
import com.example.spendtracker.data.local.dao.TransactionFingerprintDao
import com.example.spendtracker.data.local.dao.SmsSyncTrackerDao
import com.example.spendtracker.data.local.dao.SmsImportLogDao
import com.example.spendtracker.data.local.dao.SmsDuplicateEventDao
import com.example.spendtracker.data.local.dao.TransactionRuleDao
import com.example.spendtracker.data.local.dao.RuleApplicationUndoDao
import com.example.spendtracker.data.local.dao.DebtRecordDao
import com.example.spendtracker.data.local.dao.DebtPaymentDao
import com.example.spendtracker.data.local.entity.ReviewQueueEntity
import com.example.spendtracker.data.local.entity.DismissedSmsEntity
import com.example.spendtracker.data.local.entity.BalanceAccountEntity
import com.example.spendtracker.data.local.entity.BalanceEventEntity
import com.example.spendtracker.data.local.entity.AccountTombstoneEntity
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
import com.example.spendtracker.data.local.entity.DebtRecordEntity
import com.example.spendtracker.data.local.entity.DebtPaymentEntity
import com.example.spendtracker.data.local.view.TotalsEligibleTransactionId

@Database(
    entities = [
        TransactionEntity::class,
        BalanceAccountEntity::class,
        BalanceEventEntity::class,
        AccountTombstoneEntity::class,
        ReviewQueueEntity::class,
        DismissedSmsEntity::class,
        UserSettingsEntity::class,
        MerchantCategoryMappingEntity::class,
        TransactionFingerprintEntity::class,
        SmsSyncTrackerEntity::class,
        SmsImportLogEntity::class,
        SmsDuplicateEventEntity::class,
        TransactionRuleEntity::class,
        RuleApplicationBatchEntity::class,
        RuleApplicationUndoEntity::class,
        DebtRecordEntity::class,
        DebtPaymentEntity::class
    ],
    views = [TotalsEligibleTransactionId::class],
    version = 23,
    exportSchema = false
)
abstract class LedgerDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun balanceDao(): BalanceDao
    abstract fun reviewQueueDao(): ReviewQueueDao
    abstract fun dismissedSmsDao(): DismissedSmsDao
    abstract fun userSettingsDao(): UserSettingsDao
    abstract fun merchantCategoryMappingDao(): MerchantCategoryMappingDao
    abstract fun transactionFingerprintDao(): TransactionFingerprintDao
    abstract fun smsSyncTrackerDao(): SmsSyncTrackerDao
    abstract fun smsImportLogDao(): SmsImportLogDao
    abstract fun smsDuplicateEventDao(): SmsDuplicateEventDao
    abstract fun transactionRuleDao(): TransactionRuleDao
    abstract fun ruleApplicationUndoDao(): RuleApplicationUndoDao
    abstract fun debtRecordDao(): DebtRecordDao
    abstract fun debtPaymentDao(): DebtPaymentDao

    companion object {
        const val DATABASE_NAME = "ledger_ink.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN transactionKind TEXT NOT NULL DEFAULT 'OTHER'")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN transactionId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN utrNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN upiReferenceNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN senderName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN receiverName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN upiId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN bankName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN accountNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN smsSenderId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN originalSms TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN receiptImageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN balanceAfterTransaction REAL")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN transactionKind TEXT NOT NULL DEFAULT 'OTHER'")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN transactionId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN utrNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN upiReferenceNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN senderName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN receiverName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN upiId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN bankName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN accountNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN smsSenderId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN originalSms TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN receiptImageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN balanceAfterTransaction REAL")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS bank_balances (
                        bankName TEXT NOT NULL,
                        accountNumber TEXT NOT NULL,
                        balance REAL NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        smsSenderId TEXT NOT NULL,
                        PRIMARY KEY(bankName, accountNumber)
                    )"""
                )
            }
        }
        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE balance_events ADD COLUMN effectiveAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE balance_events ADD COLUMN source TEXT NOT NULL DEFAULT 'SMS'")
                db.execSQL("UPDATE balance_events SET effectiveAt = smsTimestamp WHERE effectiveAt = 0")
                db.execSQL("DROP VIEW IF EXISTS totals_eligible_transaction_ids")
                db.execSQL(
                """CREATE VIEW totals_eligible_transaction_ids AS
                    SELECT t.id
                    FROM ledger_transactions AS t
                    WHERE t.isVerified = 1
                        AND t.isExcludedFromTotals = 0
                        AND t.category != 'UPI_VERIFICATION'
                        AND t.category != 'TEST_TRANSACTIONS'
                        AND lower(t.originalSms || ' ' || t.description) NOT LIKE '%upi verification%'
                        AND lower(t.originalSms || ' ' || t.description) NOT LIKE '%verify upi%'
                        AND lower(t.originalSms || ' ' || t.description) NOT LIKE '%test transaction%'
                        AND lower(t.originalSms || ' ' || t.description) NOT LIKE '%verification payment%'
                        AND NOT (
                            lower(t.originalSms || ' ' || t.description) LIKE '%credit card%'
                            AND (
                                lower(t.originalSms || ' ' || t.description) LIKE '%statement%'
                                OR lower(t.originalSms || ' ' || t.description) LIKE '%billing%'
                                OR lower(t.originalSms || ' ' || t.description) LIKE '%bill%'
                            )
                        )"""
                )
            }

        }

        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_transactions_dateMillis_id ON ledger_transactions(dateMillis, id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_transactions_transactionKind ON ledger_transactions(transactionKind)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_transactions_bankName ON ledger_transactions(bankName)")
            }
        }

        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_settings ADD COLUMN isGenZTheme INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE user_settings ADD COLUMN genZFontChoice TEXT NOT NULL DEFAULT 'brand_pairing'"
                )
            }
        }

        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE user_settings ADD COLUMN genZTextScalePercent INTEGER NOT NULL DEFAULT 100"
                )
                db.execSQL(
                    "ALTER TABLE user_settings ADD COLUMN genZBoldText INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN receiptLineItemsData TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN receiptLineItemsData TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE bank_balances_new (
                        bankName TEXT NOT NULL,
                        accountNumber TEXT NOT NULL,
                        accountType TEXT NOT NULL DEFAULT 'UNKNOWN',
                        balance REAL NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        smsSenderId TEXT NOT NULL,
                        confidenceScore INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(bankName, accountNumber, accountType)
                    )"""
                )
                db.execSQL(
                    """INSERT INTO bank_balances_new
                        (bankName, accountNumber, accountType, balance, updatedAtMillis, smsSenderId, confidenceScore)
                        SELECT bankName, accountNumber, 'UNKNOWN', balance, updatedAtMillis, smsSenderId, 0
                        FROM bank_balances"""
                )
                db.execSQL("DROP TABLE bank_balances")
                db.execSQL("ALTER TABLE bank_balances_new RENAME TO bank_balances")
            }

        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS dismissed_sms (
                        fingerprint TEXT NOT NULL PRIMARY KEY,
                        dismissedAtMillis INTEGER NOT NULL
                    )"""
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE bank_balances ADD COLUMN sourceMessage TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN categoryConfidence TEXT NOT NULL DEFAULT 'MEDIUM'")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN categoryConfidence TEXT NOT NULL DEFAULT 'MEDIUM'")
                db.execSQL(
                    """CREATE TABLE merchant_category_mappings (
                        normalizedMerchant TEXT NOT NULL PRIMARY KEY,
                        merchantName TEXT NOT NULL,
                        category TEXT NOT NULL
                    )"""
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN categoryConfidenceScore INTEGER NOT NULL DEFAULT 70")
                db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN isRecurring INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN categoryConfidenceScore INTEGER NOT NULL DEFAULT 70")
                db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN isRecurring INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN smsId TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN fingerprintHash TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN smsId TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE sms_review_queue ADD COLUMN fingerprintHash TEXT NOT NULL DEFAULT ''")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_transactions_smsId ON ledger_transactions(smsId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_transactions_fingerprintHash ON ledger_transactions(fingerprintHash)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_transactions_accountNumber ON ledger_transactions(accountNumber)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_transactions_accountNumber_dateMillis_amount ON ledger_transactions(accountNumber, dateMillis, amount)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_transactions_upiId ON ledger_transactions(upiId)")
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS transaction_fingerprints (
                            fingerprintId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            smsId TEXT NOT NULL,
                            smsTimestamp INTEGER NOT NULL,
                            senderAddress TEXT NOT NULL,
                            transactionReference TEXT NOT NULL,
                            transactionType TEXT NOT NULL,
                            accountNumber TEXT NOT NULL,
                            amount REAL NOT NULL,
                            transactionDate INTEGER NOT NULL,
                            fingerprintHash TEXT NOT NULL,
                            createdAt INTEGER NOT NULL
                        )"""
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_fingerprints_smsId ON transaction_fingerprints(smsId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_fingerprints_transactionReference ON transaction_fingerprints(transactionReference)")
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transaction_fingerprints_fingerprintHash ON transaction_fingerprints(fingerprintHash)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_fingerprints_transactionDate ON transaction_fingerprints(transactionDate)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_fingerprints_accountNumber ON transaction_fingerprints(accountNumber)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_fingerprints_accountNumber_transactionDate_amount ON transaction_fingerprints(accountNumber, transactionDate, amount)")
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS sms_sync_tracker (
                            trackerId INTEGER NOT NULL PRIMARY KEY,
                            lastSyncTimestamp INTEGER,
                            lastProcessedSmsId TEXT NOT NULL,
                            syncSource TEXT NOT NULL,
                            createdAt INTEGER NOT NULL
                        )"""
                    )
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS sms_import_logs (
                            logId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            importedCount INTEGER NOT NULL,
                            duplicateCount INTEGER NOT NULL,
                            failedCount INTEGER NOT NULL,
                            startTime INTEGER NOT NULL,
                            endTime INTEGER NOT NULL
                        )"""
                    )
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS sms_duplicate_events (
                            eventId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            fingerprintHash TEXT NOT NULL,
                            smsId TEXT NOT NULL,
                            matchReason TEXT NOT NULL,
                            detectedAt INTEGER NOT NULL
                        )"""
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_duplicate_events_smsId ON sms_duplicate_events(smsId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_sms_duplicate_events_detectedAt ON sms_duplicate_events(detectedAt)")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN ruleId INTEGER")
                    db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN ruleName TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN isRuleApplied INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN ruleAppliedAtMillis INTEGER")
                    db.execSQL("ALTER TABLE ledger_transactions ADD COLUMN isManualCategory INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_transactions_amount ON ledger_transactions(amount)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_ledger_transactions_ruleId ON ledger_transactions(ruleId)")
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS transaction_rules (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            name TEXT NOT NULL,
                            type TEXT NOT NULL,
                            matchValue TEXT NOT NULL,
                            category TEXT NOT NULL,
                            enabled INTEGER NOT NULL,
                            applyToExisting INTEGER NOT NULL,
                            applyToFuture INTEGER NOT NULL,
                            createdAtMillis INTEGER NOT NULL,
                            updatedAtMillis INTEGER NOT NULL,
                            matchCount INTEGER NOT NULL,
                            appliedCount INTEGER NOT NULL,
                            skippedCount INTEGER NOT NULL,
                            lastSkipReason TEXT NOT NULL,
                            lastRunAtMillis INTEGER
                        )"""
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_rules_enabled_applyToExisting ON transaction_rules(enabled, applyToExisting)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_transaction_rules_enabled_applyToFuture ON transaction_rules(enabled, applyToFuture)")
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS rule_application_batches (
                            batchId TEXT NOT NULL PRIMARY KEY,
                            ruleId INTEGER NOT NULL,
                            expiresAtMillis INTEGER NOT NULL,
                            previousMatchCount INTEGER NOT NULL,
                            previousAppliedCount INTEGER NOT NULL,
                            previousSkippedCount INTEGER NOT NULL,
                            previousSkipReason TEXT NOT NULL
                        )"""
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_rule_application_batches_expiresAtMillis ON rule_application_batches(expiresAtMillis)")
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS rule_application_undo (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            batchId TEXT NOT NULL,
                            transactionId INTEGER NOT NULL,
                            previousCategory TEXT NOT NULL,
                            previousRuleId INTEGER,
                            previousRuleName TEXT NOT NULL,
                            previousIsRuleApplied INTEGER NOT NULL,
                            previousRuleAppliedAtMillis INTEGER,
                            previousIsManualCategory INTEGER NOT NULL,
                            appliedRuleId INTEGER NOT NULL,
                            appliedAtMillis INTEGER NOT NULL
                        )"""
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_rule_application_undo_batchId_id ON rule_application_undo(batchId, id)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_rule_application_undo_transactionId ON rule_application_undo(transactionId)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE debt_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        type TEXT NOT NULL,
                        personName TEXT NOT NULL,
                        phoneNumber TEXT NOT NULL,
                        originalAmount REAL NOT NULL,
                        outstandingAmount REAL NOT NULL,
                        dateCreated INTEGER NOT NULL,
                        dueDate INTEGER,
                        status TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        isReminderEnabled INTEGER NOT NULL,
                        reminderTiming TEXT NOT NULL,
                        customReminderDate INTEGER,
                        photoUri TEXT,
                        createdDate INTEGER NOT NULL,
                        modifiedDate INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    "CREATE INDEX index_debt_records_type_status_dueDate ON debt_records(type, status, dueDate)"
                )
                db.execSQL("CREATE INDEX index_debt_records_dueDate ON debt_records(dueDate)")
                db.execSQL(
                    """CREATE TABLE debt_payments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        debtRecordId INTEGER NOT NULL,
                        amount REAL NOT NULL,
                        paymentDate INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        FOREIGN KEY(debtRecordId) REFERENCES debt_records(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )"""
                )
                db.execSQL("CREATE INDEX index_debt_payments_debtRecordId ON debt_payments(debtRecordId)")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE bank_balances ADD COLUMN isIgnored INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE transaction_rules ADD COLUMN conditionsSerialized TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE transaction_rules ADD COLUMN matchLogic TEXT NOT NULL DEFAULT 'ALL'"
                )
                db.execSQL(
                    "ALTER TABLE transaction_rules ADD COLUMN customLogic TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bank_balances ADD COLUMN latestSmsId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bank_balances ADD COLUMN latestSmsTimestamp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bank_balances ADD COLUMN balanceUpdatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE bank_balances SET latestSmsTimestamp = updatedAtMillis, balanceUpdatedAt = updatedAtMillis"
                )
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE user_settings ADD COLUMN fixedCategoryNames TEXT NOT NULL DEFAULT 'RENT,BILLS_UTILITIES,EMI'"
                )
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE ledger_transactions ADD COLUMN isExcludedFromTotals INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """CREATE VIEW IF NOT EXISTS totals_eligible_transaction_ids AS
                        SELECT t.id
                        FROM ledger_transactions AS t
                        WHERE t.isVerified = 1
                            AND t.isExcludedFromTotals = 0
                            AND t.category != 'UPI_VERIFICATION'
                            AND NOT (
                                t.amount = 1.0
                                AND lower(t.originalSms || ' ' || t.description) LIKE '%verification%'
                            )
                            AND NOT (
                                lower(t.originalSms || ' ' || t.description) LIKE '%credit card%'
                                AND (
                                    lower(t.originalSms || ' ' || t.description) LIKE '%statement%'
                                    OR lower(t.originalSms || ' ' || t.description) LIKE '%billing%'
                                    OR lower(t.originalSms || ' ' || t.description) LIKE '%bill%'
                                )
                            )
                            AND NOT EXISTS (
                                SELECT 1
                                FROM bank_balances AS ignored
                                WHERE ignored.isIgnored = 1
                                    AND ignored.accountNumber != ''
                                    AND t.accountNumber != ''
                                    AND replace(replace(upper(ignored.accountNumber), ' ', ''), '-', '') =
                                        replace(replace(upper(t.accountNumber), ' ', ''), '-', '')
                            )"""
                )
            }
        }

        val MIGRATION_17_18 = object : Migration(17, 18) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("DROP VIEW IF EXISTS totals_eligible_transaction_ids")
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS accounts (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            bankName TEXT NOT NULL,
                            accountType TEXT NOT NULL,
                            accountNumberFull TEXT,
                            maskedLast4 TEXT,
                            displayName TEXT NOT NULL,
                            isIgnored INTEGER NOT NULL DEFAULT 0,
                            isDeleted INTEGER NOT NULL DEFAULT 0,
                            createdAt INTEGER NOT NULL
                        )"""
                    )
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS balance_events (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            accountId INTEGER,
                            balancePaise INTEGER NOT NULL,
                            smsTimestamp INTEGER NOT NULL,
                            smsId TEXT NOT NULL,
                            senderId TEXT NOT NULL,
                            bodyHash TEXT NOT NULL,
                            rawSnippet TEXT,
                            isSuppressed INTEGER NOT NULL DEFAULT 0,
                            createdAt INTEGER NOT NULL,
                            needsCheck INTEGER NOT NULL DEFAULT 0,
                            FOREIGN KEY(accountId) REFERENCES accounts(id) ON UPDATE NO ACTION ON DELETE SET NULL
                        )"""
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_balance_events_accountId_smsTimestamp ON balance_events(accountId, smsTimestamp)")
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_balance_events_bodyHash ON balance_events(bodyHash)")
                    db.execSQL(
                        """CREATE TABLE IF NOT EXISTS account_tombstones (
                            matchKey TEXT NOT NULL PRIMARY KEY,
                            deletedAt INTEGER NOT NULL
                        )"""
                    )
                    db.query("SELECT * FROM bank_balances").use { cursor ->
                        val bankIndex = cursor.getColumnIndexOrThrow("bankName")
                        val accountIndex = cursor.getColumnIndexOrThrow("accountNumber")
                        val balanceIndex = cursor.getColumnIndexOrThrow("balance")
                        val updatedIndex = cursor.getColumnIndexOrThrow("updatedAtMillis")
                        val senderIndex = cursor.getColumnIndexOrThrow("smsSenderId")
                        val ignoredIndex = cursor.getColumnIndexOrThrow("isIgnored")
                        val typeIndex = cursor.getColumnIndexOrThrow("accountType")
                        val smsIdIndex = cursor.getColumnIndexOrThrow("latestSmsId")
                        val smsTimestampIndex = cursor.getColumnIndexOrThrow("latestSmsTimestamp")
                        val createdIndex = cursor.getColumnIndexOrThrow("balanceUpdatedAt")
                        while (cursor.moveToNext()) {
                            val bankName = cursor.getString(bankIndex).orEmpty()
                            val accountNumber = cursor.getString(accountIndex).orEmpty()
                            val accountType = when (
                                cursor.getString(typeIndex).orEmpty().uppercase(java.util.Locale.ROOT)
                            ) {
                                "WALLET" -> "WALLET"
                                "CREDIT_CARD", "CREDITCARD", "CARD" -> "CREDIT_CARD"
                                else -> "BANK"
                            }
                            val digits = accountNumber.filter(Char::isDigit)
                            val fullNumber = digits.takeIf {
                                it.length > 4 && accountNumber.none { char ->
                                    char == 'X' || char == 'x' || char == '*'
                                }
                            }
                            val last4 = digits.takeLast(4).takeIf { it.length >= 3 }
                            val suffix = last4?.let { " · ending $it" }.orEmpty()
                            val timestamp = cursor.getLong(smsTimestampIndex)
                                .takeIf { it > 0L } ?: cursor.getLong(updatedIndex)
                            val createdAt = cursor.getLong(createdIndex)
                                .takeIf { it > 0L } ?: timestamp
                            db.execSQL(
                                """INSERT INTO accounts
                                    (bankName, accountType, accountNumberFull, maskedLast4, displayName,
                                     isIgnored, isDeleted, createdAt)
                                    VALUES (?, ?, ?, ?, ?, ?, 0, ?)""",
                                arrayOf(
                                    bankName,
                                    accountType,
                                    fullNumber,
                                    last4,
                                    bankName + suffix,
                                    cursor.getInt(ignoredIndex),
                                    createdAt
                                )
                            )
                            val accountId = db.query("SELECT last_insert_rowid()").use { idCursor ->
                                idCursor.moveToFirst()
                                idCursor.getLong(0)
                            }
                            val balancePaise = java.math.BigDecimal.valueOf(cursor.getDouble(balanceIndex))
                                .movePointRight(2)
                                .setScale(0, java.math.RoundingMode.HALF_UP)
                                .longValueExact()
                            val legacyId = cursor.getString(smsIdIndex).orEmpty()
                            val sender = cursor.getString(senderIndex).orEmpty()
                            val hashSource = "$accountId|$bankName|$accountNumber|$timestamp|$balancePaise|$legacyId"
                            val bodyHash = java.security.MessageDigest.getInstance("SHA-256")
                                .digest(hashSource.toByteArray(Charsets.UTF_8))
                                .joinToString("") { "%02x".format(it) }
                            db.execSQL(
                                """INSERT INTO balance_events
                                    (accountId, balancePaise, smsTimestamp, smsId, senderId, bodyHash,
                                     rawSnippet, isSuppressed, createdAt, needsCheck)
                                    VALUES (?, ?, ?, ?, ?, ?, NULL, 0, ?, 0)""",
                                arrayOf(
                                    accountId,
                                    balancePaise,
                                    timestamp,
                                    legacyId,
                                    sender,
                                    bodyHash,
                                    createdAt
                                )
                            )
                        }
                    }
                    db.execSQL("DROP TABLE bank_balances")
                    db.execSQL(
                        "ALTER TABLE user_settings ADD COLUMN includeStaleBalancesInTotal INTEGER NOT NULL DEFAULT 1"
                    )
                    db.execSQL(
                        "ALTER TABLE user_settings ADD COLUMN keepOriginalBalanceSms INTEGER NOT NULL DEFAULT 0"
                    )
                    db.execSQL(
                        """CREATE VIEW IF NOT EXISTS totals_eligible_transaction_ids AS
                            SELECT t.id
                            FROM ledger_transactions AS t
                            WHERE t.isVerified = 1
                                AND t.isExcludedFromTotals = 0
                                AND t.category != 'UPI_VERIFICATION'
                                AND NOT (
                                    t.amount = 1.0
                                    AND lower(t.originalSms || ' ' || t.description) LIKE '%verification%'
                                )
                                AND NOT (
                                    lower(t.originalSms || ' ' || t.description) LIKE '%credit card%'
                                    AND (
                                        lower(t.originalSms || ' ' || t.description) LIKE '%statement%'
                                        OR lower(t.originalSms || ' ' || t.description) LIKE '%billing%'
                                        OR lower(t.originalSms || ' ' || t.description) LIKE '%bill%'
                                    )
                                )
                                AND NOT EXISTS (
                                    SELECT 1
                                    FROM accounts AS ignored
                                    WHERE ignored.isIgnored = 1
                                        AND ignored.isDeleted = 0
                                        AND ignored.accountNumberFull IS NOT NULL
                                        AND t.accountNumber != ''
                                        AND replace(replace(upper(ignored.accountNumberFull), ' ', ''), '-', '') =
                                            replace(replace(upper(t.accountNumber), ' ', ''), '-', '')
                                )"""
                    )
            }
        }
    }
}
