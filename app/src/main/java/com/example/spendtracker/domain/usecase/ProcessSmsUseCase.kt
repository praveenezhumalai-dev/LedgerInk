package com.example.spendtracker.domain.usecase

import com.example.spendtracker.domain.engine.DuplicateDetectionEngine
import com.example.spendtracker.domain.engine.StrictSmsClassifier
import com.example.spendtracker.domain.engine.TransactionValidationEngine
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.repository.LedgerRepository

data class SmsProcessSummary(
    val totalScanned: Int,
    val autoImported: Int,
    val addedToReviewQueue: Int,
    val duplicatesIgnored: Int,
    val invalidOrIgnored: Int
)

class ProcessSmsUseCase(
    private val repository: LedgerRepository
) {
    suspend operator fun invoke(
        messages: List<Triple<String, String, Long>> // body, sender, dateMillis
    ): SmsProcessSummary {
        var autoImported = 0
        var addedToReview = 0
        var duplicates = 0
        var ignored = 0

        val existingTransactions = repository.getAllTransactions().toMutableList()

        for ((body, sender, dateMillis) in messages) {
            val parseResult = StrictSmsClassifier.parse(body, sender, dateMillis)
            if (parseResult.isIgnored || parseResult.transaction == null) {
                ignored++
                continue
            }

            val candidate: TransactionItem = parseResult.transaction

            // Validate structure
            if (!TransactionValidationEngine.isValid(candidate)) {
                ignored++
                continue
            }

            // Check duplicate against existing
            val dupCheck = DuplicateDetectionEngine.checkDuplicate(candidate, existingTransactions)
            if (dupCheck.isDuplicate) {
                duplicates++
                continue
            }

            // Route based on confidence score: >= 90 goes to auto-import, otherwise review queue
            if (candidate.confidence.isAutoImportable) {
                val newId = repository.addTransaction(candidate.copy(isVerified = true))
                existingTransactions.add(candidate.copy(id = newId, isVerified = true))
                autoImported++
            } else {
                repository.addToReviewQueue(candidate)
                addedToReview++
            }
        }

        return SmsProcessSummary(
            totalScanned = messages.size,
            autoImported = autoImported,
            addedToReviewQueue = addedToReview,
            duplicatesIgnored = duplicates,
            invalidOrIgnored = ignored
        )
    }
}
