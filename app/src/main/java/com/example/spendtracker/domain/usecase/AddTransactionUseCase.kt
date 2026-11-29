package com.example.spendtracker.domain.usecase

import com.example.spendtracker.domain.engine.DuplicateCheckResult
import com.example.spendtracker.domain.engine.DuplicateDetectionEngine
import com.example.spendtracker.domain.engine.TransactionValidationEngine
import com.example.spendtracker.domain.engine.ValidationResult
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.repository.LedgerRepository

sealed class AddTransactionResult {
    data class Success(val id: Long) : AddTransactionResult()
    data class ValidationError(val reason: String) : AddTransactionResult()
    data class DuplicateFound(val checkResult: DuplicateCheckResult, val candidate: TransactionItem) : AddTransactionResult()
}

class AddTransactionUseCase(
    private val repository: LedgerRepository
) {
    suspend operator fun invoke(
        candidate: TransactionItem,
        skipDuplicateCheck: Boolean = false
    ): AddTransactionResult {
        // 1. Transaction Validation Engine
        when (val validation = TransactionValidationEngine.validate(candidate)) {
            is ValidationResult.Invalid -> return AddTransactionResult.ValidationError(validation.reason)
            ValidationResult.Valid -> {}
        }

        // 2. Duplicate Detection Engine
        if (!skipDuplicateCheck) {
            val existing = repository.getAllTransactions()
            val duplicateCheck = DuplicateDetectionEngine.checkDuplicate(candidate, existing)
            if (duplicateCheck.isDuplicate) {
                return AddTransactionResult.DuplicateFound(duplicateCheck, candidate)
            }
        }

        // 3. Persist verified transaction
        val insertedId = repository.addTransaction(candidate)
        return AddTransactionResult.Success(insertedId)
    }
}
