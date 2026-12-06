package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionItem
import kotlin.math.abs

data class DuplicateCheckResult(
    val isDuplicate: Boolean,
    val matchedTransaction: TransactionItem? = null,
    val matchReason: String = ""
)

object DuplicateDetectionEngine {

    // Default comparison window: 24 hours in milliseconds
    const val DEFAULT_WINDOW_MILLIS = 24L * 60 * 60 * 1000

    fun checkDuplicate(
        candidate: TransactionItem,
        existingList: List<TransactionItem>,
        windowMillis: Long = DEFAULT_WINDOW_MILLIS
    ): DuplicateCheckResult {

        for (existing in existingList) {
            val candidateReferences = listOf(
                candidate.transactionRef,
                candidate.transactionId,
                candidate.utrNumber,
                candidate.upiReferenceNumber
            ).filter(String::isNotBlank)
            val existingReferences = listOf(
                existing.transactionRef,
                existing.transactionId,
                existing.utrNumber,
                existing.upiReferenceNumber
            ).filter(String::isNotBlank)
            val matchingReference = candidateReferences.firstOrNull { candidateRef ->
                existingReferences.any { it.equals(candidateRef, ignoreCase = true) }
            }
            if (matchingReference != null && candidate.type == existing.type) {
                return DuplicateCheckResult(
                    isDuplicate = true,
                    matchedTransaction = existing,
                    matchReason = "Identical Transaction Reference ID ($matchingReference)"
                )
            }

            // 2. Same Amount and Same Type
            val isSameAmount = abs(candidate.amount - existing.amount) < 0.001
            val isSameType = candidate.type == existing.type

            if (isSameAmount && isSameType) {
                // Check time window
                val timeDifference = abs(candidate.dateMillis - existing.dateMillis)
                val isWithinWindow = timeDifference <= windowMillis

                if (isWithinWindow) {
                    // Check merchant similarity
                    val candidateMerchant = candidate.merchant.trim().lowercase()
                    val existingMerchant = existing.merchant.trim().lowercase()

                    val merchantMatches = candidateMerchant == existingMerchant ||
                            (candidateMerchant.length > 3 && existingMerchant.contains(candidateMerchant)) ||
                            (existingMerchant.length > 3 && candidateMerchant.contains(existingMerchant))

                    if (merchantMatches) {
                        return DuplicateCheckResult(
                            isDuplicate = true,
                            matchedTransaction = existing,
                            matchReason = "Same amount (${candidate.amount}) and merchant ($candidateMerchant) within 24h"
                        )
                    }
                }
            }
        }

        return DuplicateCheckResult(isDuplicate = false)
    }
}
