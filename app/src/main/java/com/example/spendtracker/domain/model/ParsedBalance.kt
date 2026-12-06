package com.example.spendtracker.domain.model

import java.util.Locale

data class ParsedBalance(
    val bankSenderId: String,
    val bankName: String,
    val accountIdentifier: String,
    val normalizedIdentifier: String,
    val accountType: AccountType,
    val balance: Double,
    val timestampMillis: Long
) {
    val uniqueKey: String
        get() = "${bankName.uppercase(Locale.ROOT)}_$normalizedIdentifier"
}
