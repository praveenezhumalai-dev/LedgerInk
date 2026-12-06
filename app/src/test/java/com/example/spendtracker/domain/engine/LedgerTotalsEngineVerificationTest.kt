package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.engine.LedgerTotalsEngine.isVerificationTransaction
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerTotalsEngineVerificationTest {
    @Test
    fun detectsTwentyRupeeUpiVerificationBySmsPattern() {
        val item = TransactionItem(
            id = 1L,
            amount = 20.0,
            type = TransactionType.DEBIT,
            merchant = "UPI",
            description = "UPI verification payment",
            category = TransactionCategory.UPI_VERIFICATION,
            dateMillis = 1_800_000_000_000L,
            originalSms = "Rs.20.00 debited for UPI verification"
        )

        assertTrue(item.isVerificationTransaction())
    }
}
