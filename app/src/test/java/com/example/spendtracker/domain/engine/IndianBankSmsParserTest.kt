package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.AccountType
import com.example.spendtracker.domain.model.BankSmsMessage
import com.example.spendtracker.domain.model.SmsInboxMessage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class IndianBankSmsParserTest {
    private val parser = IndianBankSmsParser()

    @Test
    fun acceptsDltTransactionalAndLegacyHeadersButRejectsPromotionalAndMobileSenders() {
        assertEquals(
            "HDFCBK",
            parse("AD-HDFCBK-S", "A/c XX1234 Avl Bal: Rs. 10,000")?.bankSenderId
        )
        assertEquals(
            "SBIINB",
            parse("VM-SBIINB", "A/c XX1234 Available Balance: Rs. 10,000")?.bankSenderId
        )
        assertNull(parse("AD-HDFCBK-P", "A/c XX1234 Avl Bal: Rs. 10,000"))
        assertNull(parse("9876543210", "A/c XX1234 Avl Bal: Rs. 10,000"))
        assertNull(parse("AD-HDFCBK-X", "A/c XX1234 Avl Bal: Rs. 10,000"))
    }

    @Test
    fun parsesHdfcSbiIciciAndAxisBalanceFormatsWithoutUsingTransactionAmounts() {
        val hdfc = parse(
            "AD-HDFCBK-S",
            "A/c XX1234 Avl Bal: Rs. 45,670.00"
        )
        val sbi = parse(
            "VM-SBIINB-T",
            "A/c XXXX9876 debited Rs 500.00. Available Balance is INR 1,25,000.50"
        )
        val icici = parse(
            "AD-ICICIB-S",
            "Account ending with 712 Clear Bal - ₹45,670.00"
        )
        val axis = parse(
            "AD-AXISBK-T",
            "Acct **5678 Updated Bal is Rs 1,25,000.50"
        )

        assertEquals(45670.0, hdfc?.balance)
        assertEquals("HDFC Bank", hdfc?.bankName)
        assertEquals(125000.5, sbi?.balance)
        assertEquals("9876", sbi?.normalizedIdentifier)
        assertEquals(45670.0, icici?.balance)
        assertEquals("712", icici?.normalizedIdentifier)
        assertEquals(125000.5, axis?.balance)
        assertEquals("5678", axis?.normalizedIdentifier)
    }

    @Test
    fun parsesBankOfIndiaAndPunjabNationalBankHeaders() {
        val boi = parse(
            "BK-BOIIND-S",
            "A/c XX4321 Closing Bal as on date 30-11-2026: INR 9,876.50"
        )
        val pnb = parse(
            "AD-PUNBXX-T",
            "Account XX7654 Net Bal - Rs. 1,25,000.50"
        )

        assertEquals("Bank of India", boi?.bankName)
        assertEquals(9876.5, boi?.balance)
        assertEquals("Punjab National Bank", pnb?.bankName)
        assertEquals(125000.5, pnb?.balance)
    }

    @Test
    fun classifiesCreditCardLimitsSeparatelyFromBankCash() {
        val card = parse(
            "AD-ICICIB-S",
            "Payment received on Credit Card XX1234. Available Limit: Rs. 75,000.00"
        )
        val bank = parse(
            "AD-ICICIB-S",
            "A/c XX1234 Available Balance: Rs. 25,000.00"
        )

        assertEquals(AccountType.CREDIT_CARD, card?.accountType)
        assertEquals(AccountType.BANK_ACCOUNT, bank?.accountType)
        assertEquals(card?.uniqueKey, bank?.uniqueKey)
        assertFalse(card?.accountType == bank?.accountType)
        assertEquals(75000.0, card?.balance)
        assertNull(
            BalanceSmsParser.parse(
                SmsInboxMessage(
                    smsId = "card-limit",
                    body = "Credit Card XX1234 Available Limit: Rs. 75,000.00",
                    senderAddress = "AD-ICICIB-S",
                    timestampMillis = TIMESTAMP
                ),
                keepOriginalSms = false
            )
        )
    }

    @Test
    fun parsesIndianLakhAndCroreCommaGroups() {
        val lakh = parse("AD-HDFCBK-S", "A/c XX1234 Avail Bal INR 1,25,000.50")
        val crore = parse("AD-HDFCBK-S", "A/c XX1234 Current Bal: Rs 1,23,45,678.90")

        assertEquals(125000.5, lakh?.balance)
        assertEquals(12345678.9, crore?.balance)
    }

    @Test
    fun requiresAnExplicitBalanceAnchorAndAllowsFailedMessageOnlyWithUpdatedBalance() {
        val failedWithoutBalance = parse(
            "AD-HDFCBK-S",
            "Transaction failed. A/c XX1234 debited Rs 500.00."
        )
        val failedWithBalance = parse(
            "AD-HDFCBK-S",
            "Transaction failed. A/c XX1234 updated balance: Rs 4,500.00."
        )
        val upiAlert = parse(
            "AD-HDFCBK-S",
            "UPI payment of Rs 500.00 to merchant@upi completed."
        )

        assertNull(failedWithoutBalance)
        assertEquals(4500.0, failedWithBalance?.balance)
        assertNull(upiAlert)
    }

    @Test
    fun returnsNewestBalancePerAccountAndCardInTimestampOrder() {
        val results = parser.parseLatestBalances(
            listOf(
                sms("AD-HDFCBK-S", "A/c XX1234 Avl Bal Rs 1,000", 100L),
                sms("AD-HDFCBK-S", "A/c XX1234 Avl Bal Rs 1,500", 300L),
                sms("AD-HDFCBK-S", "A/c XX5678 Avl Bal Rs 2,000", 200L),
                sms("AD-HDFCBK-S", "Credit Card XX1234 Avl Lmt Rs 9,000", 250L),
                sms("AD-HDFCBK-P", "A/c XX9999 Avl Bal Rs 7,000", 400L)
            )
        )

        assertEquals(3, results.size)
        assertEquals(listOf(300L, 250L, 200L), results.map { it.timestampMillis })
        assertEquals(listOf(1500.0, 9000.0, 2000.0), results.map { it.balance })
        assertTrue(results[0].uniqueKey == results[1].uniqueKey)
        assertFalse(results[0].accountType == results[1].accountType)
    }

    @Test
    fun supportsThreeVisibleDigitsForAnAccountIdentifier() {
        val balance = parse(
            "AD-HDFCBK-S",
            "Card ending with 321 Avl Lmt Rs 5,000"
        )

        assertEquals("321", balance?.normalizedIdentifier)
        assertEquals(AccountType.CREDIT_CARD, balance?.accountType)
    }

    private fun parse(sender: String, body: String) =
        parser.parse(sender, body, TIMESTAMP)

    private fun sms(sender: String, body: String, timestamp: Long) =
        BankSmsMessage(sender, body, timestamp)

    private companion object {
        const val TIMESTAMP = 1_800_000_000_000L
    }
}
