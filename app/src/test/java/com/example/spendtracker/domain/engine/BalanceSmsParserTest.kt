package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.SmsInboxMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceSmsParserTest {
    @Test
    fun parsesRequestedFixtureMessages() {
        val icici = parse(
            "ICICI Bank Acc XX712 debited Rs. 10,540.67 on 11-Oct-23 InfoBIL*000737027.Avl Bal Rs. 2,92,859.46.To dispute",
            sender = "JM-ICICIB"
        )
        assertEquals("ICICI Bank", icici?.bankName)
        assertEquals("712", icici?.maskedLast4)
        assertEquals(29_285_946L, icici?.balancePaise)

        val indus = parse(
            "Sent Rs.3650.00 from A/c *1506 on 26-11-26 to SARANYA S.RRN 320044343599.Avl Bal Rs.558747.83.Not",
            sender = "AX-INOBNK"
        )
        assertEquals("IndusInd Bank", indus?.bankName)
        assertEquals("1506", indus?.maskedLast4)
        assertEquals(55_874_783L, indus?.balancePaise)
    }
    @Test
    fun parsesExplicitIndianBalancePhrasesIntoPaise() {
        val samples = listOf(
            "Avl Bal: Rs. 2,92,859.46" to 29_285_946L,
            "Available Balance INR 558747.83." to 55_874_783L,
            "Bal: INR 1,234.00." to 123_400L,
            "Balance: Rs.558747.83" to 55_874_783L,
            "Avl. Bal Rs 99." to 9_900L
        )

        samples.forEachIndexed { index, (text, expected) ->
            val event = parse(text, sender = "JM-ICICIB", smsId = index.toString())
            assertEquals(expected, event?.balancePaise)
        }
    }

    @Test
    fun mapsKnownSenderIdsAndSeparatesFullNumbersFromMaskedLastFour() {
        val full = parse(
            "A/c 123456789012 Available Balance Rs. 2,500.00",
            sender = "JM-ICICIB"
        )
        val masked = parse(
            "A/c XXXX9012 Avl Bal Rs. 1,500",
            sender = "AX-INOBNK"
        )

        assertEquals("ICICI Bank", full?.bankName)
        assertEquals("123456789012", full?.accountNumberFull)
        assertEquals("IndusInd Bank", masked?.bankName)
        assertNull(masked?.accountNumberFull)
        assertEquals("9012", masked?.maskedLast4)
    }

    @Test
    fun filtersCreditCardLoanOtpPromotionalAndNonBalanceMessages() {
        val excluded = listOf(
            "Credit Card Avl Bal Rs. 2,000",
            "Loan account Balance Rs. 2,000",
            "EMI balance Rs. 2,000",
            "OTP for account Balance Rs. 2,000",
            "Account Avl limit INR 50,000, Available Balance INR 2,000",
            "Limited time offer, Avl Bal Rs. 2,000",
            "Your account has a transaction of Rs. 2,000"
        )

        excluded.forEach { body -> assertNull(parse(body)) }
    }

    @Test
    fun storesOnlyOptionalShortSnippetAndDedupesWhitespaceNormalizedBodies() {
        val body = "Available Balance: Rs. 2,500.00"
        val kept = parse(body, keepOriginalSms = true)
        val omitted = parse(body, keepOriginalSms = false)
        val sameBody = parse(" Available   Balance: Rs. 2,500.00 ")

        assertEquals(body, kept?.rawSnippet)
        assertNull(omitted?.rawSnippet)
        assertEquals(kept?.bodyHash, sameBody?.bodyHash)
        assertTrue(kept?.bodyHash?.isNotBlank() == true)
        assertFalse(kept?.bodyHash == "sms-1")
    }

    private fun parse(
        body: String,
        sender: String = "AD-HDFCBK-S",
        smsId: String = "sms-1",
        keepOriginalSms: Boolean = false
    ) = BalanceSmsParser.parse(
        SmsInboxMessage(
            smsId = smsId,
            body = body,
            senderAddress = sender,
            timestampMillis = 1_800_000_000_000L
        ),
        keepOriginalSms = keepOriginalSms
    )
}
