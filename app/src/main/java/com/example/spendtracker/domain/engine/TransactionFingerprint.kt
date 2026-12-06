package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.SmsInboxMessage
import com.example.spendtracker.domain.model.TransactionItem
import java.security.MessageDigest
import java.util.Locale

data class TransactionFingerprint(
    val hash: String,
    val reference: String
)

object TransactionFingerprintEngine {
    fun create(transaction: TransactionItem, message: SmsInboxMessage): TransactionFingerprint {
        val reference = sequenceOf(
            transaction.transactionRef,
            transaction.transactionId,
            transaction.utrNumber,
            transaction.upiReferenceNumber
        ).firstOrNull(String::isNotBlank).orEmpty().normalize()

        val payload = when {
            reference.isNotBlank() -> "reference:$reference"
            message.smsId.isNotBlank() ->
                "sms:${message.smsId.normalize()}|${transaction.amount.canonical()}|${transaction.dateMillis}"
            else ->
                "account:${transaction.accountNumber.normalize()}|${transaction.amount.canonical()}|" +
                    "${transaction.dateMillis}|${transaction.type.name}"
        }

        return TransactionFingerprint(
            hash = sha256(payload),
            reference = reference
        )
    }

    private fun String.normalize(): String = trim().uppercase(Locale.ROOT)

    private fun Double.canonical(): String = java.math.BigDecimal.valueOf(this)
        .stripTrailingZeros()
        .toPlainString()

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { byte -> "%02x".format(byte) }
}
