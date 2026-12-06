package com.example.spendtracker.data.local.view

import androidx.room.DatabaseView

@DatabaseView(
    viewName = "totals_eligible_transaction_ids",
    value = """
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
            )
    """
)
data class TotalsEligibleTransactionId(val id: Long)
