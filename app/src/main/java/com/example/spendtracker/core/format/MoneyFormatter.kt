package com.example.spendtracker.core.format

import java.text.FieldPosition
import java.text.NumberFormat
import java.text.ParsePosition
import java.math.BigDecimal
import java.math.RoundingMode

object MoneyFormatter {
    fun create(): NumberFormat = IndianCurrencyNumberFormat()

    fun format(amount: Number): String {
        val value = amount.toDouble()
        require(value.isFinite()) { "Money amount must be finite." }
        return formatValue(value)
    }

    private fun formatValue(value: Double): String {
        require(value.isFinite()) { "Money amount must be finite." }
        val rounded = BigDecimal.valueOf(kotlin.math.abs(value))
            .setScale(2, RoundingMode.HALF_UP)
            .toPlainString()
        val integer = rounded.substringBefore('.')
        val groupedInteger = when {
            integer.length <= 3 -> integer
            else -> {
                val finalGroup = integer.takeLast(3)
                val precedingGroups = integer.dropLast(3)
                    .reversed()
                    .chunked(2)
                    .joinToString(",")
                    .reversed()
                "$precedingGroups,$finalGroup"
            }
        }
        val sign = if (value < 0.0) "-" else ""
        return "$sign₹$groupedInteger.${rounded.substringAfter('.')}"
    }

    private class IndianCurrencyNumberFormat : NumberFormat() {
        override fun format(
            number: Double,
            toAppendTo: StringBuffer,
            pos: FieldPosition
        ): StringBuffer = toAppendTo.append(formatValue(number))

        override fun format(
            number: Long,
            toAppendTo: StringBuffer,
            pos: FieldPosition
        ): StringBuffer = toAppendTo.append(formatValue(number.toDouble()))

        override fun parse(source: String, pos: ParsePosition): Number? {
            val start = pos.index
            val content = source.substring(start)
                .removePrefix("-₹")
                .removePrefix("₹")
                .replace(",", "")
            val parsed = content.toBigDecimalOrNull()
            if (parsed == null) {
                pos.errorIndex = start
                return null
            }
            pos.index = source.length
            return if (source.startsWith("-₹", start)) parsed.negate() else parsed
        }
    }
}
