package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.ParsedBalanceEvent
import com.example.spendtracker.domain.model.SmsInboxMessage
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest

object BalanceSmsParser {
    private val endingPattern = Regex(
        """(?i)\bending(?:\s+with|\s+in)?\s*[:#-]?\s*((?:X{2,}|\*{2,})?\d{3,20})\b"""
    )

    fun parse(message: SmsInboxMessage, keepOriginalSms: Boolean): ParsedBalanceEvent? {
        if (BalancePatterns.excluded.containsMatchIn(message.body)) return null
        if (BalancePatterns.promo.containsMatchIn(message.body)) return null
        val balanceText = BalancePatterns.balancePhrase.find(message.body)?.groupValues?.getOrNull(1) ?: return null
        val amount = balanceText.replace(",", "").toBigDecimalOrNull() ?: return null
        val paise = try {
            amount.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact()
        } catch (_: ArithmeticException) {
            return null
        }
        val bankName = BankSenderIdMapping.bankNameFor(message.senderAddress)
        val identifier = (
            Regex("""(?i)\b(?:a\s*/\s*c|acc(?:ount)?|acct)(?:\s*(?:no\.?|number))?\s*[:#-]?\s*([Xx*]{1,20}\d{3,20}|\d{3,20})""").find(message.body)
                ?: BalancePatterns.account.find(message.body)
                ?: BalancePatterns.alternateAccount.find(message.body)
                ?: endingPattern.find(message.body)
                ?: Regex("""(?i)((?:X{2,}|\*{2,})[0-9]{3,20})""").find(message.body)
        )
            ?.groupValues?.getOrNull(1)
            .orEmpty()
        val digits = identifier.filter(Char::isDigit)
        val isMasked = identifier.any { it == 'X' || it == 'x' || it == '*' }
        val full = digits.takeIf { it.length > 4 && !isMasked }
        val last4 = digits.takeLast(4).takeIf { it.length >= 3 }
        val normalizedBody = message.body.trim().replace(Regex("\\s+"), " ")
        val bodyHash = MessageDigest.getInstance("SHA-256")
            .digest(normalizedBody.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return ParsedBalanceEvent(
            bankName = bankName,
            accountNumberFull = full,
            maskedLast4 = last4,
            balancePaise = paise,
            smsTimestamp = message.timestampMillis,
            smsId = message.smsId,
            senderId = message.senderAddress,
            bodyHash = bodyHash,
            rawSnippet = if (keepOriginalSms) message.body.take(160) else null
        )
    }

    fun parseAll(messages: List<SmsInboxMessage>, keepOriginalSms: Boolean): List<ParsedBalanceEvent> =
        messages.mapNotNull { parse(it, keepOriginalSms) }
}
