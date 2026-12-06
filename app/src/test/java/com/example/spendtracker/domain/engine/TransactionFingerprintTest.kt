package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.CategoryConfidence
import com.example.spendtracker.domain.model.SmsInboxMessage
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionFingerprintTest {
    @Test
    fun transactionReferenceHasPriorityOverSmsIdAndTransactionDetails() {
        val first = TransactionFingerprintEngine.create(
            candidate(reference = "123ABC", amount = 500.0),
            message(id = "100", dateMillis = 1_000)
        )
        val replay = TransactionFingerprintEngine.create(
            candidate(reference = "123abc", amount = 900.0),
            message(id = "200", dateMillis = 2_000)
        )

        assertEquals(first.hash, replay.hash)
        assertEquals(64, first.hash.length)
    }

    @Test
    fun smsIdAndAccountFallbacksProduceStableDistinctHashes() {
        val bySmsId = TransactionFingerprintEngine.create(
            candidate(),
            message(id = "sms-1", dateMillis = 1_000)
        )
        val byDifferentSmsId = TransactionFingerprintEngine.create(
            candidate(),
            message(id = "sms-2", dateMillis = 1_000)
        )
        val withoutSmsId = TransactionFingerprintEngine.create(
            candidate(account = "XX1234"),
            message(id = "", dateMillis = 1_000)
        )
        val sameAccountFallback = TransactionFingerprintEngine.create(
            candidate(account = "xx1234"),
            message(id = "", dateMillis = 1_000)
        )

        assertNotEquals(bySmsId.hash, byDifferentSmsId.hash)
        assertEquals(withoutSmsId.hash, sameAccountFallback.hash)
        assertTrue(withoutSmsId.hash.matches(Regex("[a-f0-9]{64}")))
    }

    private fun candidate(
        reference: String = "",
        amount: Double = 500.0,
        account: String = ""
    ) = TransactionItem(
        amount = amount,
        type = TransactionType.DEBIT,
        category = TransactionCategory.OTHERS,
        categoryConfidence = CategoryConfidence.MEDIUM,
        merchant = "Ravi",
        description = "SMS transaction",
        dateMillis = 1_000,
        transactionRef = reference,
        accountNumber = account
    )

    private fun message(id: String, dateMillis: Long) = SmsInboxMessage(
        smsId = id,
        body = "SMS body",
        senderAddress = "BANK",
        timestampMillis = dateMillis
    )
}
