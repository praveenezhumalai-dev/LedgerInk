package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.ConfidenceScore
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionKind
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionType
import java.util.Locale

data class ParsedSmsResult(
    val transaction: TransactionItem?,
    val isIgnored: Boolean,
    val ignoreReason: String = "",
    val confidence: ConfidenceScore = ConfidenceScore.INVALID,
    val detectedKind: TransactionKind? = null
)

object StrictSmsClassifier {

    fun detectBankName(sender: String, body: String): String = detectBank(sender, body)
    fun detectBankNameFromSender(sender: String): String = detectBank(sender, "")

    private val IGNORE_KEYWORDS = listOf(
        "otp",
        "one time password",
        "verification code",
        "available balance",
        "avl bal",
        "current balance",
        "cur bal",
        "mini statement",
        "promotion",
        "advertisement",
        "loan offer",
        "credit card offer",
        "pre-approved",
        "congratulations",
        "apply now",
        "win cash",
        "claim your"
    )

    private val DEBIT_KEYWORDS = listOf(
        "debited",
        "debit of",
        "debit transaction",
        "spent",
        "withdrawn",
        "withdrawal",
        "paid",
        "purchase",
        "sent",
        "upi payment",
        "dr transaction",
        "dr txn",
        "charged",
        "auto debit",
        "deducted",
        "transfer to",
        "transferred to"
    )

    private val CREDIT_KEYWORDS = listOf(
        "credited",
        "received",
        "deposited",
        "cr transaction",
        "cr txn",
        "refunded"
    )

    private val IGNORE_PATTERNS = IGNORE_KEYWORDS.map(::keywordPattern)
    private val DEBIT_PATTERNS = DEBIT_KEYWORDS.map(::keywordPattern)
    private val CREDIT_PATTERNS = CREDIT_KEYWORDS.map(::keywordPattern)

    private val NON_FINAL_STATUS_PATTERNS = listOf(
        Regex("""\b(?:pending|processing|initiated|scheduled|queued|submitted|requested|in\s+progress|under\s+(?:process|review)|awaiting)\b"""),
        Regex(
            """\b(?:will|may|might|could|would|can)\s+(?:(?:be\s+)?(?:credited|refunded|returned|reversed|debited|withdrawn|processed|issued|reflected|paid|settled|transferred|deducted)|(?:get|receive)\s+(?:a\s+)?(?:refund|cashback|credit|reversal)|refund(?:\s+you)?|(?:automatically\s+)?debit)\b"""
        ),
        Regex("""\b(?:if|in\s+case|incase)\b.{0,120}\b(?:fail\w*|unsuccessful|declin\w*)\b"""),
        Regex("""\b(?:refund|reversal)\s+(?:request(?:ed)?|claim)\b"""),
        Regex(
            """\b(?:not|never|did\s+not|does\s+not|has\s+not|have\s+not|was\s+not|hasn't|haven't|wasn't|isn't)\b.{0,40}\b(?:credited|received|deposited|debited|refunded|reversed|paid)\b"""
        )
    )

    private val FAILED_STATUS_PATTERN =
        Regex("""\b(?:failed|failure|declined|unsuccessful|cancelled|canceled|rejected)\b""")
    private val COLLECT_REQUEST_PATTERN =
        Regex("""\b(?:collect\s+request|request\s+to\s+pay|upi\s+request)\b""")
    private val REFUND_PATTERN = Regex("""\b(?:refund(?:ed)?|cashback)\b""")
    private val REVERSAL_PATTERN = Regex("""\b(?:reversed|reversal)\b""")
    private val BENEFICIARY_ACCOUNT_CREDIT_PATTERN =
        Regex("""(?i)\bcredited\s+to\s+(?:the\s+)?beneficiary(?:'s)?\s+account\b""")
    private val CREDIT_TO_CREDIT_CARD_PATTERN = Regex(
        """(?i)\b(?:credited|received)\b.{0,100}\b(?:to|on|into)\s+(?:your\s+|the\s+)?(?:[A-Za-z0-9&.'-]+\s+){0,4}credit\s*card\b|\bcredit\s*card\b.{0,80}\b(?:was\s+)?(?:credited|received)\b"""
    )
    private val CREDIT_CARD_PURCHASE_PATTERN = Regex(
        """(?i)\bcredit\s*card\b[\s\S]{0,80}\b(?:was\s+)?used\b|\bused\b[\s\S]{0,80}\bcredit\s*card\b|\b(?:transaction|txn)\s+(?:of|for)\b[\s\S]{0,120}\bon\b[\s\S]{0,40}\bcredit\s*card\b[\s\S]{0,120}\b(?:at\b|approved|successful|completed|processed)\b"""
    )
    private val NAMED_BENEFICIARY_CREDIT_PATTERN = Regex(
        """(?i)[;,:]\s*((?:(?:mr|mrs|ms|miss|dr)\.?\s+)?[A-Za-z][A-Za-z .'-]{1,40}?)\s+credited\b"""
    )

    // Regex for amount with currency symbol or INR/Rs.
    private val AMOUNT_REGEX = Regex(
        """(?i)(?:₹\s*|(?:INR|Rs\.?)\s*|(?:amount|amt|sum|(?:txn|transaction)\s+amount)\s*(?:of\s*)?(?:(?:INR|Rs\.?)\s*)?)(\d[\d,]*(?:\.\d{1,2})?)"""
    )

    private val TRANSACTION_ID_REGEX = Regex(
        """(?i)\b(?:transaction|txn)\s*(?:id|no\.?|number)\s*[:#-]?\s*([A-Za-z0-9-]{6,30})"""
    )
    private val UTR_REGEX = Regex(
        """(?i)\b(?:UTR|NEFT\s*(?:UTR|ref(?:erence)?))\s*(?:no\.?|number|id)?\s*[:#-]?\s*([A-Za-z0-9]{6,30})"""
    )
    private val UPI_REFERENCE_REGEX = Regex(
        """(?i)\b(?:UPI\s*(?:ref(?:erence)?|txn|transaction)\s*(?:no\.?|number|id)?|RRN|UPI)\s*[:#-]?\s*([A-Za-z0-9]{6,30})"""
    )
    private val REF_REGEX = Regex(
        """(?i)(?:ref(?:erence)?(?:\s*no|\s*num)?|rrn|txn(?:\s*id)?|upi\s*ref(?:\s*no)?)\s*[:#-]?\s*([A-Za-z0-9]{6,25})"""
    )

    private val VPA_REGEX = Regex(
        """(?i)\b([A-Za-z0-9._-]+@[A-Za-z0-9.-]+)\b"""
    )

    private val ACCOUNT_REGEX = Regex(
        """(?i)\b(?:a/c|account|ac)\s*(?:no\.?|number)?\s*[:#-]?\s*([Xx*0-9]{4,20})"""
    )
    private val BALANCE_REGEX = Regex(
        """(?i)\b(?:available\s+)?balance\s*(?:is|:)?\s*(?:INR|Rs\.?|₹)?\s*([\d,]+(?:\.\d{1,2})?)"""
    )
    private val PARTY_REGEX = Regex(
        """(?i)(?:trf\s+to|transfer\s+to|paid\s+to|sent\s+to|info\s*[:/]|at)\s+([A-Za-z0-9\s.'&-]{2,30}?)(?:\s+(?:on|ref|via|using|at|upi|vpa|txn|bal|ac|a/c|\.)|$)"""
    )
    private val UPI_PAYEE_REGEX = Regex(
        """(?i)\b(?:to|from)\s+([A-Za-z0-9._-]+@[A-Za-z0-9.-]+)\b"""
    )
    private val SENDER_PARTY_REGEX = Regex(
        """(?i)\b(?:received\s+from|from|credited\s+by|sent\s+by)\s+([A-Za-z][A-Za-z0-9\s.'&-]{1,28}?)(?:\s+(?:on|ref|via|using|at|upi|vpa|txn|bal|ac|a/c|\.)|[,.;]|$)"""
    )

    fun parse(smsBody: String, senderAddress: String, dateMillis: Long): ParsedSmsResult {
        val lower = smsBody.lowercase(Locale.ROOT)

        if (CreditCardStatementDetector.isStatement(smsBody)) {
            return ignored("Credit-card statement is not a debit or credit transaction")
        }
        if (FAILED_STATUS_PATTERN.containsMatchIn(lower)) {
            return ignored("Transaction failed, was declined, or was cancelled")
        }
        if (NON_FINAL_STATUS_PATTERNS.any { it.containsMatchIn(lower) }) {
            return ignored("Transaction is pending, conditional, or not confirmed")
        }
        if (BENEFICIARY_ACCOUNT_CREDIT_PATTERN.containsMatchIn(smsBody)) {
            return ignored("Transfer notice confirms credit to a beneficiary, not to the account holder")
        }
        if (CREDIT_TO_CREDIT_CARD_PATTERN.containsMatchIn(smsBody)) {
            return ignored("Credit was applied to a credit-card account, not received as ledger income")
        }
        if (COLLECT_REQUEST_PATTERN.containsMatchIn(lower) &&
            !Regex("""\b(?:paid|debited|credited|received|successful|successfully|completed)\b""")
                .containsMatchIn(lower)
        ) {
            return ignored(
                "UPI collect request is not a completed transaction",
                detectedKind = TransactionKind.UPI_COLLECT_REQUEST
            )
        }

        // 1. Check for IGNORE keywords
        val ignoreIndex = IGNORE_PATTERNS.indexOfFirst { it.containsMatchIn(lower) }
        val foundIgnore = IGNORE_KEYWORDS.getOrNull(ignoreIndex)
        if (foundIgnore != null) {
            // Check if it's strictly a balance check message without debit/credit
            val hasDebit = DEBIT_PATTERNS.any { it.containsMatchIn(lower) }
            val hasCredit = CREDIT_PATTERNS.any { it.containsMatchIn(lower) }
            if (!hasDebit && !hasCredit) {
                return ParsedSmsResult(
                    transaction = null,
                    isIgnored = true,
                    ignoreReason = "Ignored non-transactional message ($foundIgnore)",
                    confidence = ConfidenceScore.INVALID
                )
            }
            if (foundIgnore.contains("otp") || foundIgnore.contains("one time password") || foundIgnore.contains("loan offer")) {
                return ParsedSmsResult(
                    transaction = null,
                    isIgnored = true,
                    ignoreReason = "Ignored security/marketing message ($foundIgnore)",
                    confidence = ConfidenceScore.INVALID
                )
            }
        }

        // 2. Strict Credit / Debit Detection
        val isRefund = REFUND_PATTERN.containsMatchIn(lower)
        val isReversal = REVERSAL_PATTERN.containsMatchIn(lower)
        val beneficiaryName = NAMED_BENEFICIARY_CREDIT_PATTERN.find(smsBody)
            ?.groupValues?.get(1)?.let(::cleanParty).orEmpty()
        val creditsBeneficiary = beneficiaryName.isNotBlank()
        val refundConfirmed = isRefund && Regex(
            """\b(?:refunded|credited|received|returned|successful|successfully|completed|processed)\b"""
        ).containsMatchIn(lower)
        val reversalConfirmed = isReversal && Regex(
            """\breversed\b|\breversal\b.{0,30}\b(?:successful|successfully|completed|credited|received|processed)\b"""
        ).containsMatchIn(lower)
        val returnConfirmed = refundConfirmed || reversalConfirmed
        val creditIndicator = CREDIT_PATTERNS.any { it.containsMatchIn(lower) }
        val transferIndicator = Regex(
            """\b(?:money\s+transferred|(?:neft|imps|rtgs|bank|account|fund|wallet)\s+transfer(?:red)?|transfer(?:red)?\s+via\s+(?:neft|imps|rtgs|upi))\b"""
        ).containsMatchIn(lower)
        val successfulAutopay = (lower.contains("autopay") || lower.contains("auto-pay")) &&
            Regex("""\b(?:successful|successfully|completed|debited|paid)\b""").containsMatchIn(lower)
        val successfulPayment = Regex(
            """\b(?:payment|transfer)\b.{0,30}\b(?:successful|successfully|completed|complete)\b|\b(?:successful|successfully|completed|complete)\b.{0,30}\b(?:payment|transfer)\b"""
        ).containsMatchIn(lower) && !creditIndicator
        val explicitDebit = DEBIT_PATTERNS.any { it.containsMatchIn(lower) } ||
            CREDIT_CARD_PURCHASE_PATTERN.containsMatchIn(lower)
        val isDebit = !returnConfirmed &&
            (explicitDebit ||
                (transferIndicator && !creditIndicator) ||
                successfulAutopay ||
                successfulPayment)
        val isCredit = if (returnConfirmed) true else creditIndicator && !(explicitDebit && creditsBeneficiary)

        // Never assume a number is a transaction without strict indicators!
        if (isDebit == isCredit) {
            return ParsedSmsResult(
                transaction = null,
                isIgnored = true,
                ignoreReason = "Ambiguous transaction indicators (neither or both debit/credit)",
                confidence = ConfidenceScore.INVALID
            )
        }

        // 3. Extract Amount
        val amountMatch = AMOUNT_REGEX.find(smsBody)
        if (amountMatch == null) {
            return ParsedSmsResult(
                transaction = null,
                isIgnored = true,
                ignoreReason = "No monetary amount pattern found",
                confidence = ConfidenceScore.INVALID
            )
        }
        val cleanAmountStr = amountMatch.groupValues[1].replace(",", "")
        val amount = cleanAmountStr.toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            return ParsedSmsResult(
                transaction = null,
                isIgnored = true,
                ignoreReason = "Invalid amount value",
                confidence = ConfidenceScore.INVALID
            )
        }

        // 4. Extract Reference ID
        val transactionId = TRANSACTION_ID_REGEX.find(smsBody)?.groupValues?.get(1)?.trim().orEmpty()
        val utrNumber = UTR_REGEX.find(smsBody)?.groupValues?.get(1)?.trim().orEmpty()
        val upiReference = UPI_REFERENCE_REGEX.find(smsBody)?.groupValues?.get(1)?.trim().orEmpty()
        val refMatch = transactionId.ifBlank {
            upiReference.ifBlank { utrNumber.ifBlank { REF_REGEX.find(smsBody)?.groupValues?.get(1)?.trim().orEmpty() } }
        }
        val upiId = VPA_REGEX.find(smsBody)?.groupValues?.get(1)?.trim().orEmpty()

        val senderName = SENDER_PARTY_REGEX.find(smsBody)?.groupValues?.get(1)?.let(::cleanParty).orEmpty()
        val party = PARTY_REGEX.find(smsBody)?.groupValues?.get(1)?.let(::cleanParty)
            ?: UPI_PAYEE_REGEX.find(smsBody)?.groupValues?.get(1)?.let(::cleanParty)
            .orEmpty()
        val receiverName = if (isDebit) {
            beneficiaryName.ifBlank { party }.toCounterpartyName()
        } else {
            ""
        }
        val resolvedSenderName = if (isCredit) {
            senderName.ifBlank { party }.toCounterpartyName()
        } else {
            senderName
        }
        val counterpartyName = if (isDebit) receiverName else resolvedSenderName
        val merchant = extractMerchant(smsBody, senderAddress, counterpartyName, upiId)

        val bankName = detectBank(senderAddress, smsBody)
        val kind = classifyKind("$lower ${senderAddress.lowercase(Locale.ROOT)}", isCredit)
        val categoryClassification = IndianTransactionCategorizer.classify(
            description = smsBody,
            merchant = merchant,
            upiId = upiId,
            isIncome = isCredit,
            amount = amount,
            dateMillis = dateMillis
        )

        val accountNumber = ACCOUNT_REGEX.find(smsBody)?.groupValues?.get(1).orEmpty()
        val confidenceScore = calculateConfidence(
            hasAmount = true,
            hasStrictIndicator = true,
            hasMerchant = merchant.isNotBlank() && merchant != "Bank SMS",
            hasRef = refMatch.isNotBlank(),
            hasKnownBank = bankName.isNotBlank()
        )

        val type = if (isCredit) TransactionType.CREDIT else TransactionType.DEBIT

        val transaction = TransactionItem(
            amount = amount,
            type = type,
            category = categoryClassification.category,
            categoryConfidence = categoryClassification.confidence,
            categoryConfidenceScore = categoryClassification.confidenceScore,
            isRecurring = categoryClassification.isRecurring,
            merchant = merchant,
            description = smsBody.take(180),
            dateMillis = dateMillis,
            transactionRef = refMatch,
            source = TransactionSource.SMS,
            confidence = confidenceScore,
            isVerified = confidenceScore.isAutoImportable,
            transactionKind = kind,
            transactionId = transactionId,
            utrNumber = utrNumber,
            upiReferenceNumber = upiReference,
            senderName = resolvedSenderName,
            receiverName = receiverName,
            upiId = upiId,
            bankName = bankName,
            accountNumber = accountNumber,
            smsSenderId = senderAddress,
            originalSms = smsBody,
            balanceAfterTransaction = BALANCE_REGEX.find(smsBody)?.groupValues?.get(1)
                ?.replace(",", "")?.toDoubleOrNull(),
            notes = ""
        )

        return ParsedSmsResult(
            transaction = transaction,
            isIgnored = false,
            confidence = confidenceScore
        )
    }

    private fun extractMerchant(body: String, sender: String, party: String, upiId: String): String {
        if (party.length > 2 && !party.equals("your", ignoreCase = true)) {
            return party
        }

        val source = sender.trim().ifBlank { "Bank SMS" }
        val app = when {
            source.contains("PHONEPE", ignoreCase = true) -> "PhonePe"
            source.contains("GOOGLE", ignoreCase = true) || source.contains("GPAY", ignoreCase = true) -> "Google Pay"
            source.contains("PAYTM", ignoreCase = true) -> "Paytm"
            source.contains("BHIM", ignoreCase = true) -> "BHIM"
            source.contains("AMAZON", ignoreCase = true) -> "Amazon Pay"
            else -> ""
        }
        if (app.isNotBlank()) return app

        val bank = detectBank(sender, body)
        if (bank.isNotBlank()) return bank

        return if (upiId.isNotBlank()) "UPI Transfer" else source
    }

    private fun classifyKind(text: String, isCredit: Boolean): TransactionKind = when {
        text.contains("autopay") || text.contains("auto-pay") -> TransactionKind.UPI_AUTOPAY
        text.contains("mandate") -> TransactionKind.UPI_MANDATE
        REFUND_PATTERN.containsMatchIn(text) -> TransactionKind.UPI_REFUND
        REVERSAL_PATTERN.containsMatchIn(text) -> TransactionKind.UPI_REVERSAL
        Regex("""\b(?:upi|vpa|phonepe|gpay|google\s*pay|paytm|bhim|amazon\s*pay)\b""").containsMatchIn(text) ->
            if (isCredit) TransactionKind.UPI_RECEIVE else TransactionKind.UPI_PAYMENT
        Regex("""\bneft\b""").containsMatchIn(text) -> TransactionKind.NEFT
        Regex("""\bimps\b""").containsMatchIn(text) -> TransactionKind.IMPS
        Regex("""\brtgs\b""").containsMatchIn(text) -> TransactionKind.RTGS
        text.contains("wallet transfer") -> TransactionKind.WALLET_TRANSFER
        text.contains("fund transfer") -> TransactionKind.FUND_TRANSFER
        text.contains("account transfer") -> TransactionKind.ACCOUNT_TRANSFER
        text.contains("bank transfer") -> TransactionKind.BANK_TRANSFER
        else -> TransactionKind.OTHER
    }

    private fun detectBank(sender: String, body: String): String {
        val combined = "$sender ${VPA_REGEX.replace(body, " ")}".uppercase(Locale.ROOT)
        return when {
            combined.contains("HDFC") -> "HDFC Bank"
            combined.contains("SBI") || combined.contains("STATE BANK") -> "State Bank of India"
            combined.contains("ICICI") -> "ICICI Bank"
            combined.contains("AXIS") -> "Axis Bank"
            combined.contains("KOTAK") -> "Kotak Mahindra Bank"
            combined.contains("PAYTM") -> "Paytm Payments Bank"
            combined.contains("PNB") -> "Punjab National Bank"
            combined.contains("BOB") || combined.contains("BARODA") -> "Bank of Baroda"
            combined.contains("CANARA") -> "Canara Bank"
            combined.contains("UNION") -> "Union Bank"
            combined.contains("INDUSIND") -> "IndusInd Bank"
            combined.contains("IDFC") -> "IDFC FIRST Bank"
            else -> ""
        }
    }

    private fun calculateConfidence(
        hasAmount: Boolean,
        hasStrictIndicator: Boolean,
        hasMerchant: Boolean,
        hasRef: Boolean,
        hasKnownBank: Boolean
    ): ConfidenceScore {
        var points = 0
        if (hasAmount) points += 35
        if (hasStrictIndicator) points += 35
        if (hasMerchant) points += 10
        if (hasRef) points += 10
        if (hasKnownBank) points += 10

        return ConfidenceScore.fromScore(points)
    }

    private fun keywordPattern(keyword: String) =
        Regex("""\b${Regex.escape(keyword)}\b""", RegexOption.IGNORE_CASE)

    private fun ignored(reason: String, detectedKind: TransactionKind? = null) = ParsedSmsResult(
        transaction = null,
        isIgnored = true,
        ignoreReason = reason,
        confidence = ConfidenceScore.INVALID,
        detectedKind = detectedKind
    )

    fun deduceCategory(text: String, merchant: String, isIncome: Boolean): TransactionCategory {
        return IndianTransactionCategorizer.classify(
            description = text,
            merchant = merchant,
            upiId = "",
            isIncome = isIncome
        ).category
    }

    private fun cleanParty(raw: String): String {
        return raw.trim()
            .replace(Regex("""^[.\s,-]+|[.\s,-]+$"""), "")
            .replace(Regex("""\s+"""), " ")
    }

    private fun String.toCounterpartyName(): String =
        if (contains('@')) substringBefore('@').trim() else this

    private fun containsAny(text: String, vararg words: String): Boolean {
        return words.any { text.contains(it) }
    }
}
