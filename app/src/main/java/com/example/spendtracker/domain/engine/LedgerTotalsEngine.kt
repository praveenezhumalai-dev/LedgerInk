package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.CategoryAllocationInput
import com.example.spendtracker.domain.model.LedgerTotals
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionType
import com.example.spendtracker.domain.engine.isCreditCardStatement

object LedgerTotalsEngine {
    fun calculate(
        filteredTransactions: List<TransactionItem>,
        eligibleTransactionIds: Set<Long>
    ): LedgerTotals {
        val eligible = filteredTransactions.filter { it.id in eligibleTransactionIds }
        val categories = eligible.asSequence()
            .filter { it.type == TransactionType.DEBIT }
            .groupingBy { it.category }
            .fold(0.0 to 0) { (amount, count), transaction ->
                amount + transaction.amount to count + 1
            }
            .map { (category, totals) ->
                CategoryAllocationInput(
                    category = category,
                    amount = totals.first,
                    count = totals.second
                )
            }
            .sortedByDescending { it.amount }

        return LedgerTotals(
            debit = eligible.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount },
            credit = eligible.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount },
            verificationCount = filteredTransactions.count {
                it.id !in eligibleTransactionIds && it.isVerificationTransaction()
            },
            categories = categories
        )
    }

    fun TransactionItem.isVerificationTransaction(): Boolean =
        category.name == "UPI_VERIFICATION" ||
            category.name == "TEST_TRANSACTIONS" ||
            transactionKind.name.contains("VERIFY", ignoreCase = true) ||
            "$originalSms $description".contains("upi verification", ignoreCase = true) ||
            "$originalSms $description".contains("verify upi", ignoreCase = true) ||
            "$originalSms $description".contains("test transaction", ignoreCase = true) ||
            "$originalSms $description".contains("verification payment", ignoreCase = true)
}
