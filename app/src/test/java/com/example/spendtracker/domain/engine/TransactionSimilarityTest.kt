package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionSimilarityTest {
    @Test
    fun matchesSenderRecipientAndMerchantAcrossTransactionRoles() {
        val selected = transaction(id = 1, receiver = "Mr. Arivazhagan")
        val matchingSender = transaction(id = 2, sender = "Arivazhagan")
        val matchingMerchant = transaction(id = 3, merchant = "Arivazhagan Stores")
        val unrelated = transaction(id = 4, receiver = "Jeevanandham")

        assertEquals(
            listOf(2L, 3L),
            TransactionSimilarity.findSimilarTransactions(
                selected,
                listOf(selected, matchingSender, matchingMerchant, unrelated)
            ).map { it.id }
        )
    }

    @Test
    fun doesNotTreatPaymentAppAsASharedCounterparty() {
        val selected = transaction(id = 1, merchant = "PhonePe")
        val other = transaction(id = 2, merchant = "PhonePe")

        assertEquals(
            emptyList<Long>(),
            TransactionSimilarity.findSimilarTransactions(selected, listOf(selected, other)).map { it.id }
        )
    }

    @Test
    fun ranksSimilarTransactionsByCombinedSignalsAndReturnsScores() {
        val selected = transaction(id = 1, receiver = "Ravi Stores").copy(amount = 1_000.0)
        val closer = transaction(id = 2, receiver = "Ravi Stores").copy(amount = 900.0)
        val farther = transaction(id = 3, receiver = "Ravi Stores").copy(amount = 300.0)

        val ranked = TransactionSimilarity.rankSimilarTransactions(
            selected,
            listOf(selected, farther, closer)
        )

        assertEquals(2L, ranked.first().transaction.id)
        assertTrue(ranked.first().scorePercentage > ranked.last().scorePercentage)
        assertTrue(ranked.all { it.scorePercentage in 25..100 })
    }

    @Test
    fun findsTransactionsByUpiIdEvenWhenCounterpartyNamesAreMissing() {
        val selected = transaction(id = 1).copy(upiId = "ravi@upi", merchant = "")
        val matching = transaction(id = 2).copy(upiId = "RAVI@UPI", merchant = "")

        assertEquals(
            listOf(2L),
            TransactionSimilarity.findSimilarTransactions(selected, listOf(selected, matching))
                .map { it.id }
        )
    }

    private fun transaction(
        id: Long,
        sender: String = "",
        receiver: String = "",
        merchant: String = ""
    ) = TransactionItem(
        id = id,
        amount = 100.0,
        type = TransactionType.DEBIT,
        category = TransactionCategory.OTHERS,
        merchant = merchant,
        description = "",
        dateMillis = 1_800_000_000_000L,
        senderName = sender,
        receiverName = receiver
    )
}
