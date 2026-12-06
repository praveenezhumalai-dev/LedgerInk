package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.model.TransactionKind
import com.example.spendtracker.domain.model.SmsInboxMessage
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
    fun extractionConfidenceAccumulatesTheOriginalEvidenceWeights() {
        val accountOnly = StrictSmsClassifier.parse(
            smsBody = "Your account XX1234 is debited by INR 500.",
            senderAddress = "PHONEPE",
            dateMillis = System.currentTimeMillis()
        )
        val amountOnly = StrictSmsClassifier.parse(
            smsBody = "Paid Rs. 500 to Ravi.",
            senderAddress = "PHONEPE",
            dateMillis = System.currentTimeMillis()
        )
        val withReference = StrictSmsClassifier.parse(
            smsBody = "Paid Rs. 500 to Ravi. Ref No 123456789.",
            senderAddress = "PHONEPE",
            dateMillis = System.currentTimeMillis()
        )

        assertEquals(75, accountOnly.confidence.score)
        assertFalse(accountOnly.confidence.isAutoImportable)
        assertEquals(75, amountOnly.confidence.score)
        assertFalse(amountOnly.confidence.isAutoImportable)
        assertEquals(100, withReference.confidence.score)
        assertTrue(withReference.confidence.isAutoImportable)
    }

    @Test
    fun ignoresPaymentsReceivedOnCreditCardAccounts() {
        val result = StrictSmsClassifier.parse(
            smsBody = "Payment of Rs 75,131.58 has been received on your ICICI Bank Credit Card XX0001 through Bharat Bill Payment System on 12-OCT-26.",
            senderAddress = "AX-ICICIT-S",
            dateMillis = System.currentTimeMillis()
        )
        val directCredit = parse("INR 500 has been credited to your credit card XX0001.")

        assertTrue(result.isIgnored)
        assertNull(result.transaction)
        assertTrue(directCredit.isIgnored)
        assertNull(directCredit.transaction)
    }

    @Test
    fun ignoresCreditCardStatementMessagesInsteadOfImportingTheStatementTotalAsExpense() {
        val result = parse(
            "ICICI Bank Credit Card XX0001 Statement is sent to user@gmail.com. " +
                "Total of Rs 40,891.51 or minimum of Rs 19,040.00 is due by 21-OCT-26."
        )

        assertTrue(result.isIgnored)
        assertNull(result.transaction)
    }

    @Test
    fun recognizesCreditCardPurchasesAsDebitsAndKeepsBankAccountBillPayments() {
        val cardUsed = parse(
            "Your HDFC Bank Credit Card XX0001 was used for INR 1,234.50 at Amazon."
        )
        val cardTransaction = parse(
            "Transaction of INR 845.00 on your HDFC Bank Credit Card XX0001 at Swiggy was approved."
        )
        val billPayment = parse(
            "Your savings account XX1234 was debited by INR 500.00 for your credit card bill payment."
        )

        assertEquals(TransactionType.DEBIT, cardUsed.transaction?.type)
        assertEquals(TransactionType.DEBIT, cardTransaction.transaction?.type)
        assertEquals(TransactionType.DEBIT, billPayment.transaction?.type)
    }

    @Test
    fun importsIciciCreditCardDebitAlertsFromTheBankSender() {
        val messages = listOf(
            "ICICI Bank Credit Card XX3000 debited for INR 539.20 on 05-Dec-26 for " +
                "UPI-670534284872-BALAKRIS. To dispute call 18001080/SMS BLOCK 3000 to 9215676766",
            "ICICI Bank Credit Card XX3000 debited for INR 20.00 on 06-Dec-26 for " +
                "UPI-670635667671-SATHEESH. To dispute call 18001080/SMS BLOCK 3000 to 9215676766"
        )

        val results = messages.map { body ->
            StrictSmsClassifier.parse(
                smsBody = body,
                senderAddress = "BP-ICICIT-S",
                dateMillis = System.currentTimeMillis()
            )
        }

        assertTrue(results.all { it.transaction?.type == TransactionType.DEBIT })
        assertTrue(results.all { it.confidence.isAutoImportable })
        assertTrue(
            results.all { result ->
                result.transaction?.let(TransactionValidationEngine::isValid) == true
            }
        )
        assertEquals(listOf(539.20, 20.00), results.mapNotNull { it.transaction?.amount })
    }

    @Test
    fun ignoresCreditsAppliedToCreditCardFromBankAccount() {
        val result = parse(
            "INR 500.00 has been credited to your credit card from your savings account XX1234."
        )

        assertTrue(result.isIgnored)
        assertNull(result.transaction)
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

    @Test
    fun detectsUpiTransferDetailsAndMasksAreAvailableForTheJournal() {
        val result = StrictSmsClassifier.parse(
            smsBody = "Paid INR 500 to alex@okaxis via UPI. UPI Ref No 123456789012. Txn ID TXN123456789012.",
            senderAddress = "PHONEPE",
            dateMillis = System.currentTimeMillis()
        )

        assertEquals(TransactionKind.UPI_PAYMENT, result.transaction?.transactionKind)
        assertEquals(TransactionType.DEBIT, result.transaction?.type)
        assertEquals("alex@okaxis", result.transaction?.upiId)
        assertEquals("123456789012", result.transaction?.upiReferenceNumber)
        assertEquals("TXN123456789012", result.transaction?.transactionId)
        assertEquals("alex", result.transaction?.merchant)
        assertEquals("alex", result.transaction?.receiverName)
        assertEquals("Alex", result.transaction?.displayName)
        assertEquals("PHONEPE", result.transaction?.smsSenderId)
        assertTrue(result.transaction?.originalSms?.contains("Paid INR 500") == true)
    }

    @Test
    fun recognizesImpsDebitAndSalaryNeftCredit() {
        val imps = parse("Money transferred via IMPS for INR 2,000. UTR 123456789012.")
        val salary = parse("Salary INR 50,000 credited via NEFT. UTR 987654321012.")

        assertEquals(TransactionKind.IMPS, imps.transaction?.transactionKind)
        assertEquals(TransactionType.DEBIT, imps.transaction?.type)
        assertEquals(TransactionKind.NEFT, salary.transaction?.transactionKind)
        assertEquals(TransactionType.CREDIT, salary.transaction?.type)
        assertEquals("987654321012", salary.transaction?.utrNumber)
    }

    @Test
    fun failedPendingAndCollectRequestMessagesNeverBecomeTransactions() {
        val failed = parse("UPI payment of INR 500 failed. Transaction ID ABC123456789.")
        val pending = parse("Your IMPS transfer of INR 500 is pending.")
        val collect = parse("UPI collect request for INR 500 from alex@okaxis.")

        assertNull(failed.transaction)
        assertNull(pending.transaction)
        assertNull(collect.transaction)
        assertTrue(failed.isIgnored)
        assertTrue(pending.isIgnored)
        assertTrue(collect.isIgnored)
        assertEquals(TransactionKind.UPI_COLLECT_REQUEST, collect.detectedKind)
    }

    @Test
    fun scheduledAutopayIsIgnoredButCompletedPaymentIsDebit() {
        val scheduled = parse("UPI Autopay of INR 500 is scheduled for tomorrow.")
        val completed = parse("UPI Autopay of INR 500 completed successfully.")

        assertNull(scheduled.transaction)
        assertEquals(TransactionType.DEBIT, completed.transaction?.type)
        assertEquals(TransactionKind.UPI_AUTOPAY, completed.transaction?.transactionKind)
    }

    @Test
    fun completedRefundIsClassifiedAsCredit() {
        val result = parse("UPI refund of INR 500 has been credited to your account.")
        val unconfirmed = parse("Refund of INR 500 requested.")

        assertEquals(TransactionType.CREDIT, result.transaction?.type)
        assertEquals(TransactionKind.UPI_REFUND, result.transaction?.transactionKind)
        assertNull(unconfirmed.transaction)
    }

    @Test
    fun reversalWithOriginalPaymentReferenceIsNotDeduplicatedAsThePayment() {
        val payment = parse("Paid INR 500 via UPI. UPI Ref No 123456789012.")
        val reversal = parse("UPI payment of INR 500 was reversed. UPI Ref No 123456789012.")
        val paymentItem = payment.transaction!!
        val reversalItem = reversal.transaction!!

        assertFalse(
            DuplicateDetectionEngine.checkDuplicate(
                reversalItem,
                listOf(paymentItem)
            ).isDuplicate
        )
        assertTrue(
            DuplicateDetectionEngine.checkDuplicate(
                reversalItem,
                listOf(reversalItem)
            ).isDuplicate
        )
    }

    @Test
    fun treatsBeneficiaryCreditAsOutgoingAndIgnoresBeneficiaryAdvice() {
        val upiDebit = StrictSmsClassifier.parse(
            smsBody = "ICICI Bank Acct XX712 debited for Rs 3175.00 on 29-Nov-26; Mr Arivazhagan credited. UPI:221622135014.",
            senderAddress = "AD-ICICIT-S",
            dateMillis = System.currentTimeMillis()
        )
        val neftAdvice = StrictSmsClassifier.parse(
            smsBody = "ICICI BANK NEFT Transaction with reference number IN12633466239074 for Rs. 10000.00 has been credited to the beneficiary account on 30-11-2026 at 10:35:47",
            senderAddress = "JX-ICICIT-S",
            dateMillis = System.currentTimeMillis()
        )

        assertEquals(TransactionType.DEBIT, upiDebit.transaction?.type)
        assertEquals("Mr Arivazhagan", upiDebit.transaction?.receiverName)
        assertEquals("Mr Arivazhagan", upiDebit.transaction?.merchant)
        assertEquals("Mr Arivazhagan", upiDebit.transaction?.displayName)
        assertEquals("221622135014", upiDebit.transaction?.upiReferenceNumber)
        assertTrue(neftAdvice.isIgnored)
        assertNull(neftAdvice.transaction)
    }

    @Test
    fun usesUpiPayeeNameInsteadOfBankOrPaymentAppAsMerchant() {
        val result = StrictSmsClassifier.parse(
            smsBody = "Paid INR 500 to alex@okaxis via UPI. UPI Ref No 123456789012.",
            senderAddress = "PHONEPE",
            dateMillis = System.currentTimeMillis()
        )

        assertEquals("alex", result.transaction?.receiverName)
        assertEquals("alex", result.transaction?.merchant)
        assertEquals("alex@okaxis", result.transaction?.upiId)
    }

    @Test
    fun extractsLatestBankBalanceButNotCardAvailableLimit() {
        val balance = BalanceSmsParser.parse(
            SmsInboxMessage(
                "sms-1",
                "ICICI Bank Savings Account A/c XX712 Avl Bal INR 12,345.67",
                "AD-ICICIT-S",
                1_800_000_000_000L
            ),
            keepOriginalSms = false
        )
        val cardLimit = BalanceSmsParser.parse(
            SmsInboxMessage(
                "sms-2",
                "ICICI Bank Credit Card XX3000 Avl Limit: INR 97,763.01",
                "JX-ICICIT-S",
                1_800_000_000_000L
            ),
            keepOriginalSms = false
        )

        assertEquals("ICICI Bank", balance?.bankName)
        assertEquals(1_234_567L, balance?.balancePaise)
        assertNull(cardLimit)
    }

    private fun parse(body: String) = StrictSmsClassifier.parse(
        smsBody = body,
        senderAddress = "HDFCBK",
        dateMillis = System.currentTimeMillis()
    )
}
