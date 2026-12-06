package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionItem

object CreditCardStatementDetector {
    private val CREDIT_CARD_STATEMENT_PATTERN = Regex(
        """(?i)\bcredit\s*card\b[\s\S]{0,120}\b(?:e-?statement|statement)\b|\b(?:e-?statement|statement)\b[\s\S]{0,120}\bcredit\s*card\b"""
    )
    private val CREDIT_CARD_BILL_SUMMARY_PATTERN = Regex(
        """(?i)\bcredit\s*card\b[\s\S]{0,80}\b(?:bill|billing)\b[\s\S]{0,100}\b(?:generated|available|total|minimum|outstanding|amount\s+due|payment\s+due)\b|\b(?:bill|billing)\b[\s\S]{0,100}\b(?:generated|available|total|minimum|outstanding|amount\s+due|payment\s+due)\b[\s\S]{0,80}\bcredit\s*card\b"""
    )
    private val COMPLETED_BANK_PAYMENT_PATTERN = Regex(
        """(?i)\b(?:savings|salary|current|bank|account|a/c)\b[\s\S]{0,80}\b(?:was\s+)?(?:debited|deducted|paid)\b|\b(?:debited|deducted|paid)\b[\s\S]{0,80}\b(?:from|through|via|using)\s+(?:(?:your|my|the)\s+)?(?:[A-Za-z&.'-]+\s+){0,2}(?:savings|salary|current|bank|account|a/c)\b"""
    )

    fun isStatement(text: String): Boolean {
        val isStatement = CREDIT_CARD_STATEMENT_PATTERN.containsMatchIn(text) ||
            CREDIT_CARD_BILL_SUMMARY_PATTERN.containsMatchIn(text)
        return isStatement && !COMPLETED_BANK_PAYMENT_PATTERN.containsMatchIn(text)
    }
}

fun TransactionItem.isCreditCardStatement(): Boolean =
    CreditCardStatementDetector.isStatement("$originalSms $description")
