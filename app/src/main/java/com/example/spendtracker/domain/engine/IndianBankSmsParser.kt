package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.AccountType
import com.example.spendtracker.domain.model.BankSmsMessage
import com.example.spendtracker.domain.model.ParsedBalance
import java.util.Locale

/**
 * Parses Indian bank DLT messages using explicit balance anchors, never transaction amounts.
 * Credit-card limit notices are returned with a separate account type from bank cash balances.
 */
class IndianBankSmsParser {
    fun parse(message: BankSmsMessage): ParsedBalance? =
        parse(message.sender, message.body, message.timestampMillis)

    fun parse(sender: String, body: String, timestampMillis: Long): ParsedBalance? {
        if (PROMOTIONAL_PATTERN.containsMatchIn(body)) return null
        val senderHeader = sender.trim().uppercase(Locale.ROOT)
        val senderMatch = DLT_SENDER_PATTERN.matchEntire(senderHeader) ?: return null
        val bankSenderId = senderMatch.groupValues[1]

        val bank = BankNormalizationEngine.resolve(bankSenderId)
            ?: BankNormalizationEngine.resolve(body)
        val bankName = bank?.displayName ?: bankSenderId

        val balance = extractBalance(body) ?: return null
        val accountIdentifier = extractAccountIdentifier(body).orEmpty()
        val normalizedIdentifier = BankNormalizationEngine.canonicalAccountKey(accountIdentifier)

        val accountType = if (CREDIT_CARD_PATTERN.containsMatchIn(body)) {
            AccountType.CREDIT_CARD
        } else {
            AccountType.BANK_ACCOUNT
        }

        return ParsedBalance(
            bankSenderId = bankSenderId,
            bankName = bankName,
            accountIdentifier = accountIdentifier,
            normalizedIdentifier = normalizedIdentifier,
            accountType = accountType,
            balance = balance,
            timestampMillis = timestampMillis
        )
    }

    /**
     * Returns the newest record for each bank-sender ID, visible account suffix, and account type.
     */
    fun parseLatestBalances(messages: List<BankSmsMessage>): List<ParsedBalance> =
        messages.mapNotNull(::parse)
            .groupBy { it.accountType to it.uniqueKey }
            .values
            .mapNotNull { accountBalances ->
                accountBalances.sortedByDescending { it.timestampMillis }.firstOrNull()
            }
            .sortedByDescending { it.timestampMillis }

    private fun extractAccountIdentifier(body: String): String? =
        LABELED_IDENTIFIER_PATTERN.find(body)?.groupValues?.get(1)
            ?: ENDING_IDENTIFIER_PATTERN.find(body)?.groupValues?.get(1)
            ?: MASKED_IDENTIFIER_PATTERN.find(body)?.groupValues?.get(1)

    private fun extractBalance(body: String): Double? {
        for (anchor in BALANCE_ANCHOR_PATTERN.findAll(body)) {
            val afterAnchor = body.substring(
                (anchor.range.last + 1).coerceAtMost(body.length),
                (anchor.range.last + 1 + MAX_ANCHOR_VALUE_LENGTH).coerceAtMost(body.length)
            )
            val amountText = AMOUNT_AFTER_ANCHOR_PATTERN.find(afterAnchor)
                ?.groupValues
                ?.get(1)
                ?: continue
            val amount = amountText.replace(",", "").toDoubleOrNull() ?: continue
            if (amount.isFinite() && amount >= 0.0) return amount
        }
        return null
    }

    private companion object {
        const val MAX_ANCHOR_VALUE_LENGTH = 100

        val DLT_SENDER_PATTERN =
            Regex("""^[A-Z]{2}-([A-Z0-9]{6})(?:-([ST]))?$""")
        val BALANCE_ANCHOR_PATTERN = Regex(
            """(?i)\b(?:available\s+balance|avail\.?\s+bal(?:ance)?|avl\.?\s+bal(?:ance)?|clear\s+bal(?:ance)?|updated\s+bal(?:ance)?|closing\s+bal(?:ance)?|current\s+bal(?:ance)?|net\s+bal(?:ance)?|account\s+balance|ledger\s+balance|available\s+funds|balance\s+after\s+(?:the\s+)?transaction|avl\.?\s*lmt|available\s+limit)\b"""
        )
        val AMOUNT_AFTER_ANCHOR_PATTERN = Regex(
            """(?i)^\s*(?:(?:is|was)\s+|[:=\-]\s*|as\s+(?:on|of)(?:\s+date)?\s*)*(?:\d{1,2}[-/][A-Za-z0-9]{2,9}[-/]\d{2,4}\s*[:=\-]?\s*)?(?:(?:INR\b|Rs\.?)\s*|₹\s*)?([0-9][0-9,]*(?:\.\d{1,2})?)"""
        )
        val LABELED_IDENTIFIER_PATTERN = Regex(
            """(?i)\b(?:a\s*/\s*c|acct|account|card)\b\s*(?:(?:no\.?|number|is|ending(?:\s+with|\s+in)?|ends?\s+with)\s*)?[:#-]?\s*([X*]*\d{3,20})\b"""
        )
        val ENDING_IDENTIFIER_PATTERN = Regex(
            """(?i)\bending(?:\s+with|\s+in)?\s*[:#-]?\s*([X*]*\d{3,20})\b"""
        )
        val MASKED_IDENTIFIER_PATTERN = Regex(
            """(?i)\b((?:X{2,}|\*{2,})\d{3,20})\b"""
        )
        val CREDIT_CARD_PATTERN = Regex(
            """(?i)\bcredit\s*card\b|\bavl\.?\s*lmt\b|\bavailable\s+limit\b"""
        )
        val PROMOTIONAL_PATTERN = Regex(
            """(?i)\b(?:promotional\s+message|offer|discount|shop\s+now|subscribe|limited\s+time|apply\s+now|win\s+(?:cash|prizes?)|claim\s+your|pre[\s-]?approved\s+loan)\b"""
        )
    }
}
