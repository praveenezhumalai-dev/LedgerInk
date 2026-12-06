package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.CategoryConfidence
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class IndianTransactionCategorizerTest {
    private fun classify(description: String, isIncome: Boolean) =
        IndianTransactionCategorizer.classify(
            description = description,
            merchant = "",
            upiId = "",
            isIncome = isIncome
        )

    @Test
    fun recognizesRequestedMerchantsAndUpiHandlesWithHighConfidence() {
        val swiggy = IndianTransactionCategorizer.classify(
            description = "UPI payment completed",
            merchant = "Swiggy",
            upiId = "swiggy@axis",
            isIncome = false
        )
        val amazon = IndianTransactionCategorizer.classify(
            description = "UPI payment completed",
            merchant = "UPI Transfer",
            upiId = "amazon@apl",
            isIncome = false
        )

        assertEquals(TransactionCategory.FOOD_DELIVERY, swiggy.category)
        assertEquals(CategoryConfidence.HIGH, swiggy.confidence)
        assertEquals(TransactionCategory.SHOPPING, amazon.category)
        assertEquals(CategoryConfidence.HIGH, amazon.confidence)
    }

    @Test
    fun detectsSalaryTransfersAndRefundsFromDescriptions() {
        val salary = classify("Salary credited via NEFT", isIncome = true)
        val transfer = classify("Money transferred via IMPS", isIncome = false)
        val refund = classify("Refund received and credited", isIncome = true)

        assertEquals(TransactionCategory.SALARY, salary.category)
        assertEquals(TransactionCategory.TRANSFERS, transfer.category)
        assertEquals(TransactionCategory.REFUNDS, refund.category)
        assertEquals(CategoryConfidence.MEDIUM, refund.confidence)
    }

    @Test
    fun learnedMerchantCorrectionOverridesRuleAndUnknownsAreFlagged() {
        val corrected = IndianTransactionCategorizer.classify(
            description = "Paid to Amazon",
            merchant = "Amazon",
            upiId = "",
            isIncome = false,
            learnedCategory = TransactionCategory.FOOD_DINING
        )
        val unknown = IndianTransactionCategorizer.classify(
            description = "Account debited",
            merchant = "Local Store",
            upiId = "",
            isIncome = false
        )

        assertEquals(TransactionCategory.FOOD_DINING, corrected.category)
        assertEquals(CategoryConfidence.HIGH, corrected.confidence)
        assertEquals(TransactionCategory.OTHERS, unknown.category)
        assertEquals(CategoryConfidence.LOW, unknown.confidence)
    }

    @Test
    fun amountAndDatePredictionsAreExplicitlyMediumConfidence() {
        val microUpi = IndianTransactionCategorizer.classify(
            description = "UPI payment",
            merchant = "",
            upiId = "",
            isIncome = false,
            amount = 25.0
        )
        val monthStartCredit = IndianTransactionCategorizer.classify(
            description = "Incoming payment",
            merchant = "",
            upiId = "",
            isIncome = true,
            amount = 20_000.0,
            dateMillis = timestamp(2026, Calendar.APRIL, 3)
        )
        val midMonthDebit = IndianTransactionCategorizer.classify(
            description = "Payment completed",
            merchant = "",
            upiId = "",
            isIncome = false,
            amount = 5_000.0,
            dateMillis = timestamp(2026, Calendar.APRIL, 15)
        )

        assertEquals(TransactionCategory.UPI_VERIFICATION, microUpi.category)
        assertEquals(CategoryConfidence.MEDIUM, microUpi.confidence)
        assertEquals(TransactionCategory.SALARY, monthStartCredit.category)
        assertEquals(CategoryConfidence.MEDIUM, monthStartCredit.confidence)
        assertEquals(TransactionCategory.BILLS_UTILITIES, midMonthDebit.category)
        assertEquals(CategoryConfidence.MEDIUM, midMonthDebit.confidence)
    }

    @Test
    fun recurringRequiresSimilarMerchantAmountAndDatesInTwoPriorMonths() {
        val history = listOf(
            previousTransaction(timestamp(2026, Calendar.APRIL, 5)),
            previousTransaction(timestamp(2026, Calendar.MAY, 6))
        )
        val classification = IndianTransactionCategorizer.classify(
            description = "Payment completed",
            merchant = "ABC Vendor",
            upiId = "",
            isIncome = false,
            amount = 499.0,
            dateMillis = timestamp(2026, Calendar.JUNE, 5),
            historicalTransactions = history
        )

        assertEquals(TransactionCategory.GROCERIES, classification.category)
        assertEquals(56, classification.confidenceScore)
        assertTrue(classification.isRecurring)
    }

    @Test
    fun onePriorMonthDoesNotMarkTransactionRecurring() {
        val classification = IndianTransactionCategorizer.classify(
            description = "Payment completed",
            merchant = "ABC Vendor",
            upiId = "",
            isIncome = false,
            amount = 499.0,
            dateMillis = timestamp(2026, Calendar.MAY, 5),
            historicalTransactions = listOf(previousTransaction(timestamp(2026, Calendar.APRIL, 5)))
        )

        assertFalse(classification.isRecurring)
    }

    @Test
    fun knownMerchantAndSubscriptionRulesCoverExpandedMerchantCatalog() {
        val dining = IndianTransactionCategorizer.classify(
            description = "Card payment",
            merchant = "A2B Restaurant",
            upiId = "",
            isIncome = false
        )
        val subscription = IndianTransactionCategorizer.classify(
            description = "Recurring payment",
            merchant = "Spotify",
            upiId = "",
            isIncome = false
        )

        assertEquals(TransactionCategory.FOOD_DINING, dining.category)
        assertEquals(TransactionCategory.SUBSCRIPTION, subscription.category)
        assertTrue(subscription.isRecurring)
    }

    private fun previousTransaction(dateMillis: Long) = TransactionItem(
        amount = 499.0,
        type = TransactionType.DEBIT,
        category = TransactionCategory.GROCERIES,
        merchant = "ABC Vendor",
        description = "Payment completed",
        dateMillis = dateMillis
    )

    private fun timestamp(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, 12, 0)
        }.timeInMillis
}
