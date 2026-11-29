package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.ConfidenceScore
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionType
import java.util.Locale

data class ParsedSmsResult(
    val transaction: TransactionItem?,
    val isIgnored: Boolean,
    val ignoreReason: String = "",
    val confidence: ConfidenceScore = ConfidenceScore.INVALID
)

object StrictSmsClassifier {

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
        "cr txn"
    )

    private val IGNORE_PATTERNS = IGNORE_KEYWORDS.map(::keywordPattern)
    private val DEBIT_PATTERNS = DEBIT_KEYWORDS.map(::keywordPattern)
    private val CREDIT_PATTERNS = CREDIT_KEYWORDS.map(::keywordPattern)

    private val NON_FINAL_STATUS_PATTERNS = listOf(
        Regex("""\b(?:pending|processing|initiated|in\s+progress|under\s+(?:process|review)|awaiting)\b"""),
        Regex(
            """\b(?:will|may|might|could|would|can)\s+(?:(?:be\s+)?(?:credited|refunded|returned|reversed|debited|withdrawn|processed|issued|reflected|paid|settled|transferred|deducted)|(?:get|receive)\s+(?:a\s+)?(?:refund|cashback|credit|reversal)|refund(?:\s+you)?|(?:automatically\s+)?debit)\b"""
        ),
        Regex("""\b(?:if|in\s+case|incase)\b.{0,120}\b(?:fail\w*|unsuccessful|declin\w*)\b"""),
        Regex(
            """\b(?:not|never|did\s+not|does\s+not|has\s+not|have\s+not|was\s+not|hasn't|haven't|wasn't|isn't)\b.{0,40}\b(?:credited|received|deposited|debited|refunded|paid)\b"""
        )
    )

    // Regex for amount with currency symbol or INR/Rs.
    private val AMOUNT_REGEX = Regex(
        """(?i)(?:₹\s*|(?:INR|Rs\.?)\s*|(?:amount|amt|sum|(?:txn|transaction)\s+amount)\s*(?:of\s*)?(?:(?:INR|Rs\.?)\s*)?)(\d[\d,]*(?:\.\d{1,2})?)"""
    )

    // Regex for reference / txn id
    private val REF_REGEX = Regex(
        """(?i)(?:ref(?:erence)?(?:\s*no|\s*num)?|rrn|txn(?:\s*id)?|upi\s*ref(?:\s*no)?)\s*[:#-]?\s*([A-Za-z0-9]{6,25})"""
    )

    // Regex for VPA / UPI ID
    private val VPA_REGEX = Regex(
        """(?i)(?:to\s+vpa|vpa|to)\s+([A-Za-z0-9._-]+@[A-Za-z0-9]+)"""
    )

    // Regex for transfer to party
    private val PARTY_REGEX = Regex(
        """(?i)(?:trf\s+to|transfer\s+to|paid\s+to|sent\s+to|info\s*[:/]|at)\s+([A-Za-z0-9\s.'&-]{2,30}?)(?:\s+(?:on|ref|via|using|at|upi|vpa|txn|bal|ac|a/c|\.)|$)"""
    )

    fun parse(smsBody: String, senderAddress: String, dateMillis: Long): ParsedSmsResult {
        val lower = smsBody.lowercase(Locale.ROOT)

        if (NON_FINAL_STATUS_PATTERNS.any { it.containsMatchIn(lower) }) {
            return ignored("Transaction is pending, conditional, or not confirmed")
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
        val isDebit = DEBIT_PATTERNS.any { it.containsMatchIn(lower) }
        val isCredit = CREDIT_PATTERNS.any { it.containsMatchIn(lower) }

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
        val refMatch = REF_REGEX.find(smsBody)?.groupValues?.get(1)?.trim() ?: ""

        // 5. Extract Merchant / Party / Bank
        val merchant = extractMerchant(smsBody, senderAddress)

        // 6. Categorize based on context
        val category = deduceCategory(smsBody, merchant, isCredit)

        // 7. Calculate Confidence Score
        val confidenceScore = calculateConfidence(
            hasAmount = true,
            hasStrictIndicator = true,
            hasMerchant = merchant.isNotBlank() && merchant != "Bank SMS",
            hasRef = refMatch.isNotBlank(),
            hasKnownBank = isRecognizedBank(senderAddress, smsBody)
        )

        val type = if (isCredit) TransactionType.CREDIT else TransactionType.DEBIT

        val transaction = TransactionItem(
            amount = amount,
            type = type,
            category = category,
            merchant = merchant,
            description = smsBody.take(180),
            dateMillis = dateMillis,
            transactionRef = refMatch,
            source = TransactionSource.SMS,
            confidence = confidenceScore,
            isVerified = confidenceScore.isAutoImportable
        )

        return ParsedSmsResult(
            transaction = transaction,
            isIgnored = false,
            confidence = confidenceScore
        )
    }

    private fun extractMerchant(body: String, sender: String): String {
        // Try VPA match
        VPA_REGEX.find(body)?.groupValues?.get(1)?.let {
            return cleanParty(it)
        }

        // Try transfer party
        PARTY_REGEX.find(body)?.groupValues?.get(1)?.let {
            val candidate = cleanParty(it)
            if (candidate.length > 2 && !candidate.equals("your", ignoreCase = true)) {
                return candidate
            }
        }

        // Bank detection
        val bank = detectBank(sender, body)
        if (bank.isNotBlank()) return bank

        return sender.trim().ifBlank { "Bank SMS" }
    }

    private fun detectBank(sender: String, body: String): String {
        val combined = "$sender $body".uppercase(Locale.ROOT)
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

    private fun isRecognizedBank(sender: String, body: String): Boolean {
        return detectBank(sender, body).isNotBlank()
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

    private fun ignored(reason: String) = ParsedSmsResult(
        transaction = null,
        isIgnored = true,
        ignoreReason = reason,
        confidence = ConfidenceScore.INVALID
    )

    fun deduceCategory(text: String, merchant: String, isIncome: Boolean): TransactionCategory {
        val lower = "$text $merchant".lowercase(Locale.ROOT)

        if (isIncome) {
            return when {
                containsAny(lower, "salary", "stipend", "payroll", "wages") -> TransactionCategory.SALARY
                containsAny(lower, "cashback", "refund", "reversal") -> TransactionCategory.CASHBACK_REFUND
                containsAny(lower, "interest", "dividend", "mutual fund", "zerodha", "groww") -> TransactionCategory.INVESTMENT_RETURN
                containsAny(lower, "gift", "bonus") -> TransactionCategory.GIFT_RECEIVED
                else -> TransactionCategory.OTHER_INCOME
            }
        }

        return when {
            containsAny(lower, "tea", "chai", "coffee", "starbucks", "cafe", "ccd", "chaayos", "tapri") ->
                TransactionCategory.TEA_COFFEE

            containsAny(lower, "food", "dining", "swiggy", "zomato", "restaurant", "lunch", "dinner", "breakfast", "biryani", "pizza", "burger", "mcdonald", "kfc", "domino", "subway", "dhaba", "canteen") ->
                TransactionCategory.FOOD_DINING

            containsAny(lower, "grocery", "groceries", "supermarket", "dmart", "blinkit", "zepto", "instamart", "bigbasket", "milk", "vegetable", "fruit", "kirana") ->
                TransactionCategory.GROCERIES

            containsAny(lower, "uber", "ola", "rapido", "metro", "fuel", "petrol", "diesel", "fastag", "irctc", "railway", "flight", "indigo", "toll", "bus") ->
                TransactionCategory.TRAVEL_COMMUTE

            containsAny(lower, "amazon", "flipkart", "myntra", "ajio", "meesho", "zudio", "trends", "shopping", "mall", "clothing", "apparel", "zara", "h&m") ->
                TransactionCategory.SHOPPING

            containsAny(lower, "airtel", "jio", "vi", "bsnl", "electricity", "broadband", "wifi", "gas", "water", "dth", "bill", "recharge", "bescom") ->
                TransactionCategory.BILLS_UTILITIES

            containsAny(lower, "pharmacy", "apollo", "1mg", "pharmeasy", "medplus", "hospital", "clinic", "doctor", "lab", "medicine") ->
                TransactionCategory.HEALTH_MEDICAL

            containsAny(lower, "netflix", "prime", "hotstar", "spotify", "youtube", "movie", "cinema", "pvr", "inox", "bookmyshow") ->
                TransactionCategory.ENTERTAINMENT

            containsAny(lower, "rent", "housing", "society", "maintenance") ->
                TransactionCategory.HOUSING_RENT

            containsAny(lower, "school", "college", "tuition", "course", "udemy", "coursera", "fees") ->
                TransactionCategory.EDUCATION

            containsAny(lower, "upi", "vpa", "transfer to", "paid to", "sent to") ->
                TransactionCategory.UPI_TRANSFER

            else -> TransactionCategory.OTHER_EXPENSE
        }
    }

    private fun cleanParty(raw: String): String {
        return raw.trim()
            .replace(Regex("""^[.\s,-]+|[.\s,-]+$"""), "")
            .replace(Regex("""\s+"""), " ")
    }

    private fun containsAny(text: String, vararg words: String): Boolean {
        return words.any { text.contains(it) }
    }
}
