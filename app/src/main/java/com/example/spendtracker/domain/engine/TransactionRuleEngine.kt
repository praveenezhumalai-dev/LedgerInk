package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.RuleCondition
import com.example.spendtracker.domain.model.RuleMatchLogic
import com.example.spendtracker.domain.model.TransactionRule
import com.example.spendtracker.domain.model.TransactionRuleType
import java.text.Normalizer
import java.util.Locale
import java.text.SimpleDateFormat
import java.text.ParseException
import java.util.Date

object TransactionRuleEngine {
    fun matches(rule: TransactionRule, transaction: TransactionItem): Boolean {
        val conditions = rule.conditions.ifEmpty {
            listOf(RuleCondition(rule.type, rule.matchValue))
        }
        val outcomes = conditions.map { matchesCondition(it, transaction) }
        return when (rule.matchLogic) {
            RuleMatchLogic.ALL -> outcomes.isNotEmpty() && outcomes.all { it }
            RuleMatchLogic.ANY -> outcomes.any { it }
            RuleMatchLogic.NONE -> outcomes.none { it }
            RuleMatchLogic.CUSTOM -> evaluateCustomLogic(rule.customLogic, outcomes)
        }
    }

    fun isValidCustomLogic(expression: String, conditionCount: Int): Boolean = try {
        val sample = List(conditionCount) { false }
        evaluateCustomLogic(expression, sample)
        true
    } catch (_: IllegalArgumentException) {
        false
    }

    private fun matchesCondition(
        condition: RuleCondition,
        transaction: TransactionItem
    ): Boolean {
        val needle = normalize(condition.value)
        return when (condition.type) {
            TransactionRuleType.SMS_CONTAINS_TEXT ->
                needle.isNotBlank() &&
                    containsNormalized(needle, transaction.description, transaction.originalSms)
            TransactionRuleType.RECEIVER_CONTAINS ->
                needle.isNotBlank() &&
                    containsNormalized(needle, transaction.receiverName, transaction.merchant)
            TransactionRuleType.MERCHANT_CONTAINS ->
                needle.isNotBlank() && containsNormalized(needle, transaction.merchant)
            TransactionRuleType.UPI_ID_CONTAINS ->
                needle.isNotBlank() && containsNormalized(needle, transaction.upiId)
            TransactionRuleType.SENDER_CONTAINS ->
                needle.isNotBlank() &&
                    containsNormalized(needle, transaction.senderName, transaction.smsSenderId)
            TransactionRuleType.BANK_NAME_CONTAINS ->
                needle.isNotBlank() && containsNormalized(needle, transaction.bankName)
            TransactionRuleType.AMOUNT_GREATER_THAN ->
                parseAmount(condition.value)?.let { transaction.amount > it } ?: false
            TransactionRuleType.AMOUNT_LESS_THAN ->
                parseAmount(condition.value)?.let { transaction.amount < it } ?: false
            TransactionRuleType.AMOUNT_BETWEEN -> {
                val minimum = parseAmount(condition.value)
                val maximum = parseAmount(condition.secondValue)
                minimum != null && maximum != null && minimum <= maximum &&
                    transaction.amount in minimum..maximum
            }
            TransactionRuleType.DATE_RANGE -> {
                val start = parseDate(condition.value)
                val end = parseDate(condition.secondValue)
                start != null && end != null && !start.after(end) &&
                    transaction.dateMillis in start.time..(end.time + DAY_MILLIS - 1)
            }
            TransactionRuleType.CATEGORY_EQUALS ->
                transaction.category == TransactionCategory.fromString(condition.value)
        }
    }

    fun winningRule(
        rules: List<TransactionRule>,
        transaction: TransactionItem
    ): TransactionRule? = rules.asSequence()
        .filter { it.enabled && matches(it, transaction) }
        .sortedWith(
            compareBy<TransactionRule> { priority(it) }
                .thenByDescending { it.createdAtMillis }
                .thenByDescending { it.id }
        )
        .firstOrNull()

    fun canApply(
        rule: TransactionRule,
        rules: List<TransactionRule>,
        transaction: TransactionItem,
        allowManualOverride: Boolean
    ): Boolean =
        winningRule(rules, transaction)?.id == rule.id &&
            (!transaction.isManualCategory || allowManualOverride)

    fun priority(type: TransactionRuleType): Int = when (type) {
        TransactionRuleType.RECEIVER_CONTAINS,
        TransactionRuleType.MERCHANT_CONTAINS -> 1
        TransactionRuleType.UPI_ID_CONTAINS -> 2
        TransactionRuleType.SMS_CONTAINS_TEXT,
        TransactionRuleType.SENDER_CONTAINS,
        TransactionRuleType.BANK_NAME_CONTAINS -> 3
        TransactionRuleType.AMOUNT_GREATER_THAN,
        TransactionRuleType.AMOUNT_LESS_THAN,
        TransactionRuleType.AMOUNT_BETWEEN,
        TransactionRuleType.DATE_RANGE,
        TransactionRuleType.CATEGORY_EQUALS -> 4
    }

    fun priority(rule: TransactionRule): Int {
        val conditions = rule.conditions.ifEmpty {
            listOf(RuleCondition(rule.type, rule.matchValue))
        }
        return conditions.minOf { priority(it.type) }
    }

    fun normalize(value: String): String {
        val plain = Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
        return plain.filter(Char::isLetterOrDigit)
    }

    private fun containsNormalized(needle: String, vararg values: String): Boolean =
        values.any { value -> normalize(value).contains(needle) }

    private fun parseAmount(value: String): Double? =
        value.replace(",", "")
            .filterIndexed { index, char ->
                char.isDigit() || char == '.' || (char == '-' && index == 0)
            }
            .toDoubleOrNull()

    private fun parseDate(value: String): Date? = try {
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }.parse(value)
    } catch (_: ParseException) {
        null
    }

    private fun evaluateCustomLogic(expression: String, values: List<Boolean>): Boolean {
        val tokens = Regex("\\d+|AND|OR|NOT|\\(|\\)", RegexOption.IGNORE_CASE)
            .findAll(expression)
            .map { it.value.uppercase(Locale.ROOT) }
            .toList()
        val compactExpression = expression.filterNot(Char::isWhitespace).uppercase(Locale.ROOT)
        require(tokens.joinToString("") == compactExpression) {
            "Custom logic may only use condition numbers, AND, OR, NOT, and parentheses."
        }
        require(tokens.isNotEmpty()) { "Custom logic is empty." }
        return CustomLogicParser(tokens, values).parse()
    }

    private class CustomLogicParser(
        private val tokens: List<String>,
        private val values: List<Boolean>
    ) {
        private var index = 0

        fun parse(): Boolean {
            val result = parseOr()
            require(index == tokens.size) { "Unexpected token in custom logic." }
            return result
        }

        private fun parseOr(): Boolean {
            var value = parseAnd()
            while (tokens.getOrNull(index) == "OR") {
                index++
                val next = parseAnd()
                value = value || next
            }
            return value
        }

        private fun parseAnd(): Boolean {
            var value = parsePrimary()
            while (tokens.getOrNull(index) == "AND") {
                index++
                val next = parsePrimary()
                value = value && next
            }
            return value
        }

        private fun parsePrimary(): Boolean {
            val token = tokens.getOrNull(index++)
                ?: throw IllegalArgumentException("Unexpected end of custom logic.")
            if (token == "NOT") return !parsePrimary()
            if (token == "(") {
                val value = parseOr()
                require(tokens.getOrNull(index++) == ")") { "Unclosed parenthesis in custom logic." }
                return value
            }
            val conditionNumber = token.toIntOrNull()
                ?: throw IllegalArgumentException("Expected a condition number in custom logic.")
            require(conditionNumber in 1..values.size) {
                "Custom logic references condition $conditionNumber, but only ${values.size} exist."
            }
            return values[conditionNumber - 1]
        }
    }

    private const val DAY_MILLIS = 24 * 60 * 60 * 1000L
}
