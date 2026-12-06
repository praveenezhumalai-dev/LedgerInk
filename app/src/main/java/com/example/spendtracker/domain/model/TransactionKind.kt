package com.example.spendtracker.domain.model

enum class TransactionKind(val displayName: String) {
    UPI_PAYMENT("UPI Payment"),
    UPI_RECEIVE("UPI Receive"),
    UPI_COLLECT_REQUEST("UPI Collect Request"),
    UPI_REFUND("UPI Refund"),
    UPI_REVERSAL("UPI Reversal"),
    UPI_AUTOPAY("UPI Autopay"),
    UPI_MANDATE("UPI Mandate"),
    NEFT("NEFT"),
    IMPS("IMPS"),
    RTGS("RTGS"),
    BANK_TRANSFER("Bank Transfer"),
    ACCOUNT_TRANSFER("Account Transfer"),
    FUND_TRANSFER("Fund Transfer"),
    WALLET_TRANSFER("Wallet Transfer"),
    OTHER("Other");

    companion object {
        fun fromString(value: String): TransactionKind =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: OTHER
    }
}
