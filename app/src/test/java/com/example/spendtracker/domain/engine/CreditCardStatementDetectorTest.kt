package com.example.spendtracker.domain.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditCardStatementDetectorTest {
    @Test
    fun detectsStatementsButNotActualCardPayments() {
        assertTrue(
            CreditCardStatementDetector.isStatement(
                "ICICI Bank Credit Card XX0001 Statement is sent. Total Rs 40,891.51 is due."
            )
        )
        assertTrue(
            CreditCardStatementDetector.isStatement(
                "Your ICICI credit card statement shows a total due of Rs 40,891.51. " +
                    "A previous payment was successfully received."
            )
        )
        assertFalse(
            CreditCardStatementDetector.isStatement(
                "Credit card payment of Rs 1,000 was debited from savings account XX1234."
            )
        )
        assertFalse(
            CreditCardStatementDetector.isStatement(
                "Your savings account XX1234 was debited by INR 500 for your credit card bill payment."
            )
        )
        assertFalse(
            CreditCardStatementDetector.isStatement(
                "Credit card statement payment of INR 500 was debited from savings account XX1234."
            )
        )
    }
}
