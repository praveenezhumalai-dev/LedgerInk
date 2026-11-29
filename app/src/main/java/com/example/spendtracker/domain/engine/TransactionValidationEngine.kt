package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionItem

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val reason: String) : ValidationResult()
}

object TransactionValidationEngine {

    fun validate(item: TransactionItem): ValidationResult {
        // 1. Amount Exists & > 0
        if (item.amount.isNaN() || item.amount.isInfinite() || item.amount <= 0.0) {
            return ValidationResult.Invalid("Amount must be a positive number greater than zero.")
        }

        // Amount upper sanity check (e.g. 100,000,000 max)
        if (item.amount > 100_000_000.0) {
            return ValidationResult.Invalid("Amount exceeds allowable accounting threshold.")
        }

        // 2. Date Exists and within sensible range (not before 2000, not more than 2 days in the future)
        val minEpoch = 946684800000L // 2000-01-01
        val maxEpoch = System.currentTimeMillis() + (2L * 24 * 60 * 60 * 1000)
        if (item.dateMillis < minEpoch || item.dateMillis > maxEpoch) {
            return ValidationResult.Invalid("Transaction date is invalid or out of acceptable range.")
        }

        // 3. Merchant / Description length sanity
        if (item.merchant.isBlank() && item.description.isBlank()) {
            return ValidationResult.Invalid("Either merchant or description must be provided.")
        }

        return ValidationResult.Valid
    }

    fun isValid(item: TransactionItem): Boolean = validate(item) is ValidationResult.Valid
}
