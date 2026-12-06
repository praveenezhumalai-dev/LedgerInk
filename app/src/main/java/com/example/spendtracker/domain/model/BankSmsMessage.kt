package com.example.spendtracker.domain.model

data class BankSmsMessage(
    val sender: String,
    val body: String,
    val timestampMillis: Long
)
