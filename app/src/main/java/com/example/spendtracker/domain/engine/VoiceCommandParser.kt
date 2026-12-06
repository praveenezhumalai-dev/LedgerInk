package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.ConfidenceScore
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionType
import java.util.Locale

data class VoiceParseResult(
    val transaction: TransactionItem?,
    val isRecognized: Boolean,
    val rawText: String,
    val feedback: String
)

object VoiceCommandParser {

    private val AMOUNT_PATTERN = Regex("""(?i)(?:rs\.?|inr|₹|rupees|amount)?\s*(\d+(?:\.\d{1,2})?)\s*(?:rs\.?|inr|₹|rupees)?""")

    private val INCOME_INDICATORS = listOf(
        "received", "got", "earned", "credited", "salary", "refund", "cashback", "dividend", "income", "bonus"
    )

    private val EXPENSE_INDICATORS = listOf(
        "spent", "paid", "debited", "bought", "purchased", "expense", "gave", "ordered"
    )
    private val TRANSACTION_ACTIONS = listOf(
        "received", "got", "earned", "credited", "refund",
        "spent", "paid", "debited", "bought", "purchased", "gave", "ordered"
    )
    private val ACTION_WORD_PATTERN = Regex(
        """(?i)\b(?:spent|paid|received|got|earned|credited|debited|bought|purchased|gave|ordered|expense|salary|refund)\b"""
    )

    fun parse(speechText: String): VoiceParseResult {
        val trimmed = speechText.trim()
        if (trimmed.isBlank()) {
            return VoiceParseResult(null, false, speechText, "No speech input detected.")
        }

        val translatedText = TamilVoiceCommandTranslator.translateToEnglish(trimmed)
        val lower = translatedText.lowercase(Locale.ROOT)
        val containsTamil = TamilVoiceCommandTranslator.containsTamil(trimmed)

        if (
            containsTamil &&
            TRANSACTION_ACTIONS.none { lower.contains(it) }
        ) {
            return VoiceParseResult(
                transaction = null,
                isRecognized = false,
                rawText = speechText,
                feedback = "Could not identify a Tamil transaction action. Say what happened, the amount, and the item or payee."
            )
        }

        // 1. Extract Amount
        val amountMatch = AMOUNT_PATTERN.findAll(lower).mapNotNull { match ->
            match.groupValues[1].toDoubleOrNull()
        }.firstOrNull { it > 0.0 }

        if (amountMatch == null) {
            return VoiceParseResult(
                transaction = null,
                isRecognized = false,
                rawText = speechText,
                feedback = "Could not identify an amount. Please say something like 'Spent 500 on groceries'."
            )
        }

        // 2. Determine Type (Credit / Debit)
        val hasIncomeWord = INCOME_INDICATORS.any { lower.contains(it) }
        val hasExpenseWord = EXPENSE_INDICATORS.any { lower.contains(it) }

        val type = if (hasIncomeWord && !hasExpenseWord) {
            TransactionType.CREDIT
        } else {
            TransactionType.DEBIT
        }

        // 3. Determine Category
        val category = StrictSmsClassifier.deduceCategory(lower, "", type.isCredit)

        // 4. Determine Merchant / Description
        // Clean common prefixes to create clean merchant/note
        val cleanedDesc = lower
            .replace(ACTION_WORD_PATTERN, " ")
            .replace(Regex("""(?i)\s*(?:rs\.?|inr|₹|rupees)?\s*\d+(?:\.\d{1,2})?\s*(?:rs\.?|inr|₹|rupees)?"""), "")
            .replace(Regex("""(?i)^(on|for|from|as|in)\s+"""), "")
            .replace(Regex("""(?i)\b(?:on|for|from|as|in)\b"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .replaceFirstChar { it.uppercase() }

        val merchant = if (cleanedDesc.isNotBlank()) cleanedDesc else category.displayName

        val transaction = TransactionItem(
            amount = amountMatch,
            type = type,
            category = category,
            merchant = merchant,
            description = speechText,
            dateMillis = System.currentTimeMillis(),
            source = TransactionSource.VOICE,
            confidence = ConfidenceScore.VERIFIED,
            isVerified = true
        )

        return VoiceParseResult(
            transaction = transaction,
            isRecognized = true,
            rawText = speechText,
            feedback = buildString {
                if (translatedText != trimmed) {
                    append("Interpreted as: $translatedText. ")
                }
                append("Identified: ${type.display} of ${com.example.spendtracker.core.format.MoneyFormatter.format(amountMatch)} under ${category.displayName}")
            }
        )
    }
}
