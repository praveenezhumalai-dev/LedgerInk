package com.example.spendtracker.domain.usecase

import com.example.spendtracker.domain.engine.DismissedSmsFingerprint
import com.example.spendtracker.domain.engine.StrictSmsClassifier
import com.example.spendtracker.domain.engine.IndianTransactionCategorizer
import com.example.spendtracker.domain.engine.TransactionValidationEngine
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.SmsInboxMessage
import com.example.spendtracker.domain.model.SmsCandidateSaveResult
import com.example.spendtracker.domain.repository.LedgerRepository
import com.example.spendtracker.data.local.entity.SmsImportLogEntity
import com.example.spendtracker.data.local.entity.SmsSyncTrackerEntity

data class SmsProcessSummary(
    val totalScanned: Int,
    val autoImported: Int,
    val addedToReviewQueue: Int,
    val duplicatesIgnored: Int,
    val invalidOrIgnored: Int,
    val failedCount: Int = 0
)

class ProcessSmsUseCase(
    private val repository: LedgerRepository
) {
    private companion object {
        const val DISMISSED_FINGERPRINT_BATCH_SIZE = 400
    }

    suspend operator fun invoke(
        messages: List<SmsInboxMessage>,
        syncSource: String = "manual",
        syncEndMillis: Long = System.currentTimeMillis(),
        historySinceMillis: Long? = null
    ): SmsProcessSummary {
        val startTime = System.currentTimeMillis()
        var autoImported = 0
        var addedToReview = 0
        var duplicates = 0
        var ignored = 0
        var failed = 0

        val existingTransactions = (
            if (historySinceMillis == null) {
                repository.getAllTransactions()
            } else {
                repository.getTransactionsInRange(historySinceMillis, syncEndMillis)
            }
        ).toMutableList()
        val smsFingerprints = messages.map { message ->
            DismissedSmsFingerprint.create(
                message.senderAddress,
                message.body,
                message.timestampMillis
            )
        }
        val dismissedSmsFingerprints = smsFingerprints
            .chunked(DISMISSED_FINGERPRINT_BATCH_SIZE)
            .flatMap { repository.getDismissedSmsFingerprints(it) }
            .toSet()
        for ((index, message) in messages.withIndex()) {
            val smsFingerprint = smsFingerprints[index]
            if (smsFingerprint in dismissedSmsFingerprints) {
                ignored++
                continue
            }

            val parseResult = StrictSmsClassifier.parse(
                message.body,
                message.senderAddress,
                message.timestampMillis
            )
            if (parseResult.isIgnored || parseResult.transaction == null) {
                ignored++
                continue
            }

            val parsedCandidate: TransactionItem = parseResult.transaction
            var learnedCategory: TransactionCategory? = null
            for (key in IndianTransactionCategorizer.mappingKeys(parsedCandidate.merchant, parsedCandidate.upiId)) {
                learnedCategory = repository.getPreferredMerchantCategory(key)
                if (learnedCategory != null) break
            }
            val categoryClassification = IndianTransactionCategorizer.classify(
                description = parsedCandidate.description,
                merchant = parsedCandidate.merchant,
                upiId = parsedCandidate.upiId,
                isIncome = parsedCandidate.type.isCredit,
                amount = parsedCandidate.amount,
                dateMillis = parsedCandidate.dateMillis,
                learnedCategory = learnedCategory,
                historicalTransactions = existingTransactions
            )
            val categorizedCandidate = parsedCandidate.copy(
                category = categoryClassification.category,
                categoryConfidence = categoryClassification.confidence,
                categoryConfidenceScore = categoryClassification.confidenceScore,
                isRecurring = categoryClassification.isRecurring
            )
            // Validate structure
            if (!TransactionValidationEngine.isValid(categorizedCandidate)) {
                failed++
                continue
            }

            when (val result = repository.saveSmsCandidate(categorizedCandidate, message)) {
                is SmsCandidateSaveResult.Imported -> {
                    existingTransactions.add(
                        result.transaction
                            ?: categorizedCandidate.copy(id = result.id, isVerified = true, smsId = message.smsId)
                    )
                    autoImported++
                }
                SmsCandidateSaveResult.AddedToReview -> addedToReview++
                SmsCandidateSaveResult.Duplicate -> duplicates++
            }
        }

        val endTime = System.currentTimeMillis()
        val previousTracker = repository.getSmsSyncTracker()
        repository.completeSmsSync(
            tracker = SmsSyncTrackerEntity(
                lastSyncTimestamp = syncEndMillis,
                lastProcessedSmsId = messages.lastOrNull()?.smsId
                    ?.takeIf(String::isNotBlank)
                    ?: previousTracker?.lastProcessedSmsId.orEmpty(),
                syncSource = syncSource,
                createdAt = previousTracker?.createdAt ?: endTime
            ),
            log = SmsImportLogEntity(
                importedCount = autoImported,
                duplicateCount = duplicates,
                failedCount = failed,
                startTime = startTime,
                endTime = endTime
            )
        )

        return SmsProcessSummary(
            totalScanned = messages.size,
            autoImported = autoImported,
            addedToReviewQueue = addedToReview,
            duplicatesIgnored = duplicates,
            invalidOrIgnored = ignored + failed,
            failedCount = failed
        )
    }
}
