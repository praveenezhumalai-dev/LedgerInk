package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.BalanceAccount
import com.example.spendtracker.domain.model.BalanceAccountType
import com.example.spendtracker.domain.model.BalanceEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class BalanceLedgerEngineTest {
    @Test
    fun suppressingNewestReadingFallsBackToNextNewest() {
        val older = event(id = 1L, timestamp = 100L, suppressed = false)
        val newestSuppressed = event(id = 2L, timestamp = 200L, suppressed = true)

        assertEquals(older, BalanceLedgerEngine.currentEvent(listOf(older, newestSuppressed)))
    }

    @Test
    fun totalsExcludeDeletedIgnoredAndCreditCardAccountsAndCanExcludeStale() {
        val accounts = listOf(
            account(1L, balance = 10_000L, updatedAt = 100L),
            account(2L, balance = 20_000L, updatedAt = 200L, stale = true),
            account(3L, balance = 30_000L, updatedAt = 300L, ignored = true),
            account(4L, balance = 40_000L, updatedAt = 400L, deleted = true),
            account(
                5L,
                balance = 50_000L,
                updatedAt = 500L,
                type = BalanceAccountType.CREDIT_CARD
            )
        )

        val excludingStale = BalanceLedgerEngine.totals(accounts, includeStale = false)
        assertEquals(10_000L, excludingStale.totalPaise)
        assertEquals(1, excludingStale.accountCount)
        assertEquals(1, excludingStale.staleAccountCount)
        assertEquals(100L, excludingStale.oldestUpdatedAt)

        val includingStale = BalanceLedgerEngine.totals(accounts, includeStale = true)
        assertEquals(30_000L, includingStale.totalPaise)
        assertEquals(2, includingStale.accountCount)
        assertEquals(0, includingStale.staleAccountCount)
    }

    private fun event(id: Long, timestamp: Long, suppressed: Boolean) = BalanceEvent(
        id = id,
        accountId = 1L,
        balancePaise = id * 100L,
        smsTimestamp = timestamp,
        smsId = id.toString(),
        senderId = "HDFCBK",
        bodyHash = "hash-$id",
        rawSnippet = null,
        isSuppressed = suppressed,
        createdAt = timestamp
    )

    private fun account(
        id: Long,
        balance: Long,
        updatedAt: Long,
        stale: Boolean = false,
        ignored: Boolean = false,
        deleted: Boolean = false,
        type: BalanceAccountType = BalanceAccountType.BANK
    ) = BalanceAccount(
        id = id,
        bankName = "HDFC Bank",
        accountType = type,
        accountNumberFull = null,
        maskedLast4 = null,
        displayName = "Account $id",
        isIgnored = ignored,
        isDeleted = deleted,
        createdAt = 0L,
        currentEvent = event(id, updatedAt, suppressed = false).copy(balancePaise = balance),
        isStale = stale,
        needsCheck = false
    )
}
