package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrictSmsClassifierTest {

    @Test
    fun conditionalRefundIsNotAddedAsIncome() {
        val result = parse(
            "Your refund of Rs. 1,200 will be credited if the UPI transaction fails."
        )

        assertTrue(result.isIgnored)
        assertNull(result.transaction)
    }

    @Test
    fun futureRefundAndUnconfirmedRefundAreIgnored() {
        val futureRefund = parse(
            "You will receive a refund of INR 1,200 if your transaction fails."
        )
        val initiatedRefund = parse(
            "Refund of INR 1,200 has been initiated."
        )

        assertTrue(futureRefund.isIgnored)
        assertNull(futureRefund.transaction)
        assertTrue(initiatedRefund.isIgnored)
        assertNull(initiatedRefund.transaction)
    }

    @Test
    fun confirmedBankAccountCreditIsRecognized() {
        val result = parse(
            "INR 1,200.00 has been credited to your HDFC Bank account XX1234. Ref No 123456789."
        )

        assertFalse(result.isIgnored)
        assertNotNull(result.transaction)
        assertEquals(TransactionType.CREDIT, result.transaction?.type)
        assertTrue(result.confidence.isAutoImportable)
    }

    @Test
    fun bankAccountDebitPhrasingIsRecognized() {
        val debited = parse(
            "Your savings account XX1234 is debited by INR 2,450.00. Ref No 987654321."
        )
        val debitTransaction = parse(
            "Debit transaction of INR 780.00 from A/c XX1234 is complete."
        )

        assertEquals(TransactionType.DEBIT, debited.transaction?.type)
        assertEquals(TransactionType.DEBIT, debitTransaction.transaction?.type)
    }

    private fun parse(body: String) = StrictSmsClassifier.parse(
        smsBody = body,
        senderAddress = "HDFCBK",
        dateMillis = System.currentTimeMillis()
    )
}
