package com.example.spendtracker.domain.model

import java.nio.charset.StandardCharsets
import java.util.Base64

object ReceiptLineItemCodec {
    fun encode(items: List<ReceiptLineItem>): String = items.joinToString("\n") { item ->
        val description = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(item.description.toByteArray(StandardCharsets.UTF_8))
        "$description\t${item.amount}"
    }

    fun decode(encoded: String): List<ReceiptLineItem> {
        if (encoded.isBlank()) return emptyList()
        return encoded.lineSequence().map { row ->
            val parts = row.split('\t', limit = 2)
            require(parts.size == 2) { "Invalid stored receipt item." }
            val description = String(
                Base64.getUrlDecoder().decode(parts[0]),
                StandardCharsets.UTF_8
            )
            val amount = parts[1].toDoubleOrNull()
                ?: throw IllegalArgumentException("Invalid stored receipt item amount.")
            ReceiptLineItem(description, amount)
        }.toList()
    }
}
