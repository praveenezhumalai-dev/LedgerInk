package com.example.spendtracker.domain.model

enum class TransactionSource(val label: String) {
    MANUAL("Manual Entry"),
    SMS("SMS Auto-Import"),
    VOICE("Voice Entry"),
    OCR_RECEIPT("Receipt Scan");

    companion object {
        fun fromString(value: String): TransactionSource {
            return entries.find { it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true) }
                ?: MANUAL
        }
    }
}
