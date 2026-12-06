package com.example.spendtracker.domain.model

data class TransactionExplorerFilters(
    val startMillis: Long? = null,
    val endMillis: Long? = null,
    val type: TransactionType? = null,
    val category: TransactionCategory? = null,
    val transactionKind: String? = null,
    val bankName: String? = null,
    val merchant: String? = null,
    val minimumAmount: Double? = null,
    val maximumAmount: Double? = null
)
