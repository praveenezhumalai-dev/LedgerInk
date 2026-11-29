package com.example.spendtracker.domain.model

enum class ConfidenceScore(val score: Int, val description: String) {
    VERIFIED(100, "Verified"),
    LIKELY_VALID(75, "Likely Valid"),
    NEEDS_REVIEW(50, "Needs Review"),
    INVALID(0, "Invalid");

    val isAutoImportable: Boolean get() = score >= 90

    companion object {
        fun fromScore(score: Int): ConfidenceScore = when {
            score >= 90 -> VERIFIED
            score >= 70 -> LIKELY_VALID
            score >= 40 -> NEEDS_REVIEW
            else -> INVALID
        }
    }
}
