package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.BalanceAccount
import com.example.spendtracker.domain.model.BalanceAccountType
import org.junit.Assert.assertEquals
import org.junit.Test

class BalanceAccountMatcherTest {
    @Test
    fun fullNumberMatchPrecedesMaskedSuffixMatch() {
        val full = account(1L, full = "123456789012", last4 = "9012")
        val otherMasked = account(2L, full = null, last4 = "9012")

        assertEquals(
            BalanceAccountMatch.Existing(1L),
            BalanceAccountMatcher.match(
                listOf(full, otherMasked),
                "HDFC Bank",
                "123456789012",
                "9012"
            )
        )
    }

    @Test
    fun maskedSuffixRequiresMatchingBankAndSingleCandidate() {
        val expected = account(1L, bank = "HDFC Bank", full = "123456789012", last4 = "9012")
        val wrongBank = account(2L, bank = "ICICI Bank", full = null, last4 = "9012")
        val duplicate = account(3L, bank = "HDFC", full = null, last4 = "9012")

        assertEquals(
            BalanceAccountMatch.Existing(1L),
            BalanceAccountMatcher.match(listOf(expected, wrongBank), "HDFC Bank", null, "9012")
        )
        assertEquals(
            BalanceAccountMatch.Unassigned,
            BalanceAccountMatcher.match(listOf(expected, duplicate), "HDFC Bank", null, "9012")
        )
    }

    @Test
    fun bankOnlyFallbackRequiresExactlyOneCandidate() {
        val only = account(1L, full = null, last4 = null)
        val another = account(2L, full = "12345678", last4 = "5678")

        assertEquals(
            BalanceAccountMatch.Existing(1L),
            BalanceAccountMatcher.match(listOf(only), "HDFC Bank", null, null)
        )
        assertEquals(
            BalanceAccountMatch.Unassigned,
            BalanceAccountMatcher.match(listOf(only, another), "HDFC Bank", null, null)
        )
    }

    @Test
    fun createsAccountOnlyWhenBankAndNumberIdentifyANewAccount() {
        assertEquals(
            BalanceAccountMatch.CreateNew,
            BalanceAccountMatcher.match(emptyList(), "HDFC Bank", "1234567890", "7890")
        )
        assertEquals(
            BalanceAccountMatch.Unassigned,
            BalanceAccountMatcher.match(emptyList(), "HDFC Bank", null, null)
        )
        assertEquals(
            BalanceAccountMatch.Unassigned,
            BalanceAccountMatcher.match(emptyList(), null, "1234567890", "7890")
        )
    }

    private fun account(
        id: Long,
        bank: String = "HDFC Bank",
        full: String?,
        last4: String?
    ) = BalanceAccount(
        id = id,
        bankName = bank,
        accountType = BalanceAccountType.BANK,
        accountNumberFull = full,
        maskedLast4 = last4,
        displayName = bank,
        isIgnored = false,
        isDeleted = false,
        createdAt = 0L,
        currentEvent = null,
        isStale = false,
        needsCheck = false
    )
}
