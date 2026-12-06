package com.example.spendtracker.domain.model

enum class CategoryConfidence {
    HIGH,
    MEDIUM,
    LOW;

    companion object {
        fun fromString(value: String): CategoryConfidence =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LOW

        fun fromScore(score: Int): CategoryConfidence = when {
            score >= 80 -> HIGH
            score >= 40 -> MEDIUM
            else -> LOW
        }
    }
}
