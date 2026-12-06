package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionItem
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

data class SimilarTransactionMatch(
    val transaction: TransactionItem,
    val scorePercentage: Int
)

object TransactionSimilarity {
    private val GENERIC_PARTIES = setOf(
        "phonepe",
        "googlepay",
        "gpay",
        "paytm",
        "bhim",
        "amazonpay",
        "upitransfer",
        "banktransfer",
        "banksms",
        "storemerchant"
    )
    private val HONORIFIC_PATTERN =
        Regex("""^(?:mr|mrs|ms|miss|dr|shri|smt)\.?\s+""", RegexOption.IGNORE_CASE)

    fun rankSimilarTransactions(
        transaction: TransactionItem,
        allTransactions: List<TransactionItem>
    ): List<SimilarTransactionMatch> {
        val targetNames = identityNames(transaction)
        if (targetNames.isEmpty() && normalize(transaction.upiId).isBlank()) return emptyList()
        val identitiesById = allTransactions.associate { it.id to identityNames(it) }
        val frequencyByName = mutableMapOf<String, Int>()
        identitiesById.values.forEach { names ->
            names.forEach { name -> frequencyByName[name] = (frequencyByName[name] ?: 0) + 1 }
        }
        val targetFrequency = targetNames.maxOfOrNull { frequencyByName[it] ?: 0 } ?: 0

        return allTransactions.asSequence()
            .filter { it.id != transaction.id }
            .mapNotNull { candidate ->
                val receiver = nameSimilarity(transaction.receiverName, candidate.receiverName)
                val candidateNames = identitiesById[candidate.id].orEmpty()
                val senderOverlap = targetNames.maxOfOrNull { target ->
                    candidateNames.maxOfOrNull { candidateName -> nameSimilarity(target, candidateName) } ?: 0.0
                } ?: 0.0
                val upi = textSimilarity(transaction.upiId, candidate.upiId)
                val merchant = maxOf(
                    nameSimilarity(transaction.merchant, candidate.merchant),
                    senderOverlap
                )
                val category = if (transaction.category == candidate.category) 1.0 else 0.0
                val amount = amountSimilarity(transaction.amount, candidate.amount)
                val datePattern = datePatternSimilarity(transaction.dateMillis, candidate.dateMillis)
                val candidateFrequency =
                    candidateNames.maxOfOrNull { frequencyByName[it] ?: 0 } ?: 0
                val maxFrequency = maxOf(targetFrequency, candidateFrequency)
                val frequency = if (maxFrequency == 0) 0.0 else
                    1.0 - abs(targetFrequency - candidateFrequency).toDouble() / maxFrequency

                val identityStrength = maxOf(receiver, upi, merchant)
                if (identityStrength < 0.35) {
                    null
                } else {
                    val score = (
                        receiver * 30 +
                            upi * 25 +
                            merchant * 20 +
                            category * 10 +
                            amount * 7 +
                            datePattern * 4 +
                            frequency * 4
                        ).toInt().coerceIn(0, 100)
                    SimilarTransactionMatch(candidate, score)
                }
            }
            .filter { it.scorePercentage >= 25 }
            .sortedWith(
                compareByDescending<SimilarTransactionMatch> { it.scorePercentage }
                    .thenByDescending { it.transaction.dateMillis }
            )
            .take(10)
            .toList()
    }

    fun findSimilarTransactions(
        transaction: TransactionItem,
        allTransactions: List<TransactionItem>
    ): List<TransactionItem> =
        rankSimilarTransactions(transaction, allTransactions).map { it.transaction }

    private fun identityNames(transaction: TransactionItem): Set<String> =
        listOf(transaction.senderName, transaction.receiverName, transaction.merchant)
            .mapNotNull { name ->
                val withoutHonorific = HONORIFIC_PATTERN.replaceFirst(name.trim(), "")
                normalize(withoutHonorific).takeIf {
                    it.length >= 3 &&
                        it !in GENERIC_PARTIES &&
                        it != normalize(transaction.bankName)
                }
            }
            .toSet()

    private fun nameSimilarity(first: String, second: String): Double {
        val left = normalize(HONORIFIC_PATTERN.replaceFirst(first.trim(), ""))
        val right = normalize(HONORIFIC_PATTERN.replaceFirst(second.trim(), ""))
        if (left.length < 3 || right.length < 3 ||
            left in GENERIC_PARTIES || right in GENERIC_PARTIES
        ) return 0.0
        if (left == right) return 1.0
        if (minOf(left.length, right.length) >= 5 &&
            (left.contains(right) || right.contains(left))
        ) return 0.75
        val leftTokens = tokens(first)
        val rightTokens = tokens(second)
        if (leftTokens.isEmpty() || rightTokens.isEmpty()) return 0.0
        val intersection = leftTokens.intersect(rightTokens).size.toDouble()
        return (intersection / leftTokens.union(rightTokens).size).coerceIn(0.0, 1.0)
    }

    private fun textSimilarity(first: String, second: String): Double {
        val left = normalize(first)
        val right = normalize(second)
        if (left.length < 3 || right.length < 3) return 0.0
        return when {
            left == right -> 1.0
            left.contains(right) || right.contains(left) -> 0.75
            else -> 0.0
        }
    }

    private fun amountSimilarity(first: Double, second: Double): Double {
        val scale = maxOf(abs(first), abs(second), 1.0)
        return (1.0 - abs(first - second) / scale).coerceIn(0.0, 1.0)
    }

    private fun datePatternSimilarity(firstMillis: Long, secondMillis: Long): Double {
        val first = Calendar.getInstance().apply { timeInMillis = firstMillis }
        val second = Calendar.getInstance().apply { timeInMillis = secondMillis }
        return if (first.get(Calendar.DAY_OF_WEEK) == second.get(Calendar.DAY_OF_WEEK)) 1.0 else 0.0
    }

    private fun tokens(value: String): Set<String> =
        value.lowercase(Locale.ROOT)
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .map(String::trim)
            .filter { it.length >= 3 && it !in GENERIC_PARTIES }
            .toSet()

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
            .filter(Char::isLetterOrDigit)
}
