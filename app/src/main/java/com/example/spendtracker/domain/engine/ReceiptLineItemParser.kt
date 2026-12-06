package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.ReceiptLineItem

object ReceiptLineItemParser {
    private val LINE_ITEM_PATTERN =
        Regex("""^(.+?)\s+(?:(?:₹|INR|Rs\.?)\s*)?(\d[\d,]*(?:\.\d{1,2})?)$""", RegexOption.IGNORE_CASE)
    private val NON_ITEM_LINE_PATTERN =
        Regex(
            """\b(?:sub[\s-]?total|grand\s+total|total|tax|c?gst|sgst|igst|cess|vat|discount|round[\s-]?off|balance|amount\s+due|cash|change|tender|invoice|receipt|date|time|phone|gstin|service\s+charge|delivery\s+fee|packing\s+fee)\b""",
            RegexOption.IGNORE_CASE
        )

    fun parse(lines: List<String>): List<ReceiptLineItem> =
        lines.mapNotNull { rawLine ->
            val line = rawLine.trim()
            val match = LINE_ITEM_PATTERN.matchEntire(line) ?: return@mapNotNull null
            val description = match.groupValues[1].trim()
            if (description.length < 2 ||
                description.none(Char::isLetter) ||
                NON_ITEM_LINE_PATTERN.containsMatchIn(description)
            ) {
                return@mapNotNull null
            }

            val amount = match.groupValues[2].replace(",", "").toDoubleOrNull()
                ?: return@mapNotNull null
            if (!amount.isFinite() || amount <= 0.0) return@mapNotNull null
            ReceiptLineItem(description, amount)
        }
}
