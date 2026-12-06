package com.example.spendtracker.domain.engine

import java.security.MessageDigest
import java.util.Locale

object DismissedSmsFingerprint {
    fun create(senderAddress: String, body: String, dateMillis: Long): String {
        val normalizedSender = senderAddress.trim().uppercase(Locale.ROOT)
        val source = "$normalizedSender\u0000$dateMillis\u0000${body.trim()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(source.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { it.toInt().and(0xff).toString(16).padStart(2, '0') }
    }
}
