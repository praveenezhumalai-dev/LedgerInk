package com.example.spendtracker

import android.graphics.Color
import java.util.Locale

object TransactionAnalyzer {

    val EXPENSE_CATEGORIES = listOf(
        "Tea & Coffee",
        "Lunch & Food",
        "Groceries",
        "Travel & Commute",
        "Shopping",
        "Bills & Recharge",
        "Entertainment",
        "Health & Medical",
        "UPI & Transfer",
        "Other Expense"
    )

    val INCOME_CATEGORIES = listOf(
        "Salary & Income",
        "Cashback & Refund",
        "Investment & Interest",
        "Other Income"
    )

    val PAYMENT_MODES = listOf("UPI", "Bank A/c", "Card", "Cash")

    fun getCategoryEmoji(category: String): String = when (category) {
        "Tea & Coffee" -> "☕"
        "Lunch & Food" -> "🍛"
        "Groceries" -> "🛒"
        "Travel & Commute" -> "🚕"
        "Shopping" -> "🛍️"
        "Bills & Recharge" -> "⚡"
        "Entertainment" -> "🎬"
        "Health & Medical" -> "💊"
        "UPI & Transfer" -> "👤"
        "Salary & Income" -> "💼"
        "Cashback & Refund" -> "💸"
        "Investment & Interest" -> "📈"
        "Other Income" -> "💰"
        else -> "🏷️"
    }

    fun getCategoryColor(category: String): Int = when (category) {
        "Tea & Coffee" -> Color.parseColor("#D97706")       // Amber
        "Lunch & Food" -> Color.parseColor("#EA580C")       // Orange
        "Groceries" -> Color.parseColor("#16A34A")          // Green
        "Travel & Commute" -> Color.parseColor("#0284C7")   // Sky Blue
        "Shopping" -> Color.parseColor("#9333EA")           // Purple
        "Bills & Recharge" -> Color.parseColor("#EAB308")   // Yellow
        "Entertainment" -> Color.parseColor("#EC4899")      // Pink
        "Health & Medical" -> Color.parseColor("#EF4444")   // Red
        "UPI & Transfer" -> Color.parseColor("#6366F1")     // Indigo
        "Salary & Income" -> Color.parseColor("#059669")    // Emerald
        "Cashback & Refund" -> Color.parseColor("#10B981")  // Teal
        "Investment & Interest" -> Color.parseColor("#0D9488")
        else -> Color.parseColor("#64748B")                 // Slate
    }

    fun getCategoryLightColor(category: String): Int = when (category) {
        "Tea & Coffee" -> Color.parseColor("#FEF3C7")
        "Lunch & Food" -> Color.parseColor("#FFEDD5")
        "Groceries" -> Color.parseColor("#DCFCE7")
        "Travel & Commute" -> Color.parseColor("#E0F2FE")
        "Shopping" -> Color.parseColor("#F3E8FF")
        "Bills & Recharge" -> Color.parseColor("#FEF9C3")
        "Entertainment" -> Color.parseColor("#FCE7F3")
        "Health & Medical" -> Color.parseColor("#FEE2E2")
        "UPI & Transfer" -> Color.parseColor("#EEF2FF")
        "Salary & Income" -> Color.parseColor("#D1FAE5")
        "Cashback & Refund" -> Color.parseColor("#CCFBF1")
        "Investment & Interest" -> Color.parseColor("#CCFBF1")
        else -> Color.parseColor("#F1F5F9")
    }

    fun analyzeCategory(text: String, isIncome: Boolean): String {
        val lower = text.lowercase(Locale.ROOT)
        if (isIncome) {
            return when {
                containsAny(lower, "salary", "stipend", "payroll") -> "Salary & Income"
                containsAny(lower, "cashback", "refund", "reversal") -> "Cashback & Refund"
                containsAny(lower, "interest", "dividend", "mutual fund", "zerodha", "groww", "deposit") -> "Investment & Interest"
                else -> "Salary & Income"
            }
        }

        return when {
            containsAny(
                lower,
                "tea", "chai", "coffee", "starbucks", "cafe", "ccd", "espresso",
                "chaayos", "tapri", "tea post", "cappuccino", "brew", "irani chai"
            ) -> "Tea & Coffee"

            containsAny(
                lower,
                "lunch", "dinner", "breakfast", "meal", "food", "swiggy", "zomato",
                "restaurant", "hotel", "biryani", "pizza", "burger", "mcdonald", "kfc",
                "domino", "subway", "mess", "canteen", "snack", "bakery", "sweets",
                "dhaba", "barbeque", "eats", "kitchen", "rolls", "thali", "dosa", "idli",
                "samosa", "chaat", "momos"
            ) -> "Lunch & Food"

            containsAny(
                lower,
                "grocery", "groceries", "supermarket", "dmart", "blinkit", "zepto",
                "instamart", "bigbasket", "milk", "dairy", "vegetable", "fruit",
                "provision", "mart", "store", "bazaar", "kirana", "nature's basket"
            ) -> "Groceries"

            containsAny(
                lower,
                "uber", "ola", "rapido", "metro", "irctc", "railway", "train", "bus",
                "redbus", "flight", "indigo", "air india", "petrol", "diesel", "fuel",
                "toll", "fastag", "auto", "cab", "parking", "hpcl", "bpcl", "iocl", "indian oil"
            ) -> "Travel & Commute"

            containsAny(
                lower,
                "amazon", "flipkart", "myntra", "ajio", "meesho", "clothing",
                "apparel", "zudio", "trends", "decathlon", "nykaa", "tatacliq",
                "retail", "fashion", "mall", "zara", "h&m"
            ) -> "Shopping"

            containsAny(
                lower,
                "recharge", "airtel", "jio", "vodafone", "vi ", "bsnl", "electricity",
                "broadband", "wifi", "gas", "water", "dth", "tata play", "bill",
                "utility", "bescom", "tneb"
            ) -> "Bills & Recharge"

            containsAny(
                lower,
                "netflix", "prime video", "hotstar", "spotify", "youtube", "movie",
                "cinema", "pvr", "inox", "bookmyshow", "theatre"
            ) -> "Entertainment"

            containsAny(
                lower,
                "pharmacy", "chemist", "apollo", "1mg", "pharmeasy", "medplus",
                "hospital", "clinic", "doctor", "lab", "diagnostic", "medicine"
            ) -> "Health & Medical"

            containsAny(lower, "upi", "vpa", "trf to", "transfer to", "paid to", "sent to") -> "UPI & Transfer"

            else -> "Other Expense"
        }
    }

    fun extractBank(sender: String, body: String): String {
        val combined = "$sender $body".uppercase(Locale.ROOT)
        return when {
            combined.contains("HDFC") -> "HDFC Bank"
            combined.contains("SBI") || combined.contains("STATE BANK") -> "SBI"
            combined.contains("ICICI") -> "ICICI Bank"
            combined.contains("AXIS") -> "Axis Bank"
            combined.contains("KOTAK") -> "Kotak Mahindra Bank"
            combined.contains("PAYTM") -> "Paytm Payments Bank"
            combined.contains("PNB") || combined.contains("PUNJAB") -> "PNB"
            combined.contains("BOB") || combined.contains("BARODA") -> "Bank of Baroda"
            combined.contains("CANARA") -> "Canara Bank"
            combined.contains("UNION") -> "Union Bank"
            combined.contains("INDUSIND") -> "IndusInd Bank"
            combined.contains("IDFC") -> "IDFC FIRST Bank"
            else -> sender.ifBlank { "Bank A/c" }
        }
    }

    fun extractParty(body: String, sender: String, bankName: String): String {
        val vpaRegex = Regex("""(?i)(?:to\s+vpa|vpa)\s+([A-Za-z0-9._-]+@[A-Za-z0-9]+)""")
        vpaRegex.find(body)?.groupValues?.get(1)?.let {
            return cleanParty(it)
        }

        val upiInfoRegex = Regex("""(?i)UPI/\d+/([^/]+)""")
        upiInfoRegex.find(body)?.groupValues?.get(1)?.let {
            val candidate = cleanParty(it)
            if (candidate.isNotBlank() && candidate.length > 2) return candidate
        }

        val transferRegex = Regex(
            """(?i)(?:trf\s+to|transfer\s+to|paid\s+to|sent\s+to)\s+([A-Za-z0-9\s.'&-]{2,30}?)(?:\s+(?:on|ref|via|using|at|upi|vpa|txn|bal|ac|a/c|\.)|$)"""
        )
        transferRegex.find(body)?.groupValues?.get(1)?.let {
            val candidate = cleanParty(it)
            if (candidate.isNotBlank() && candidate.length > 2) return candidate
        }

        val merchantRegex = Regex(
            """(?i)(?:at|for)\s+([A-Za-z0-9\s.'&-]{2,25}?)(?:\s+(?:on|ref|via|using|upi|txn|\.)|$)"""
        )
        merchantRegex.find(body)?.groupValues?.get(1)?.let {
            val candidate = cleanParty(it)
            if (candidate.isNotBlank() && candidate.length > 2) return candidate
        }

        return if (bankName.isNotBlank()) bankName else sender.ifBlank { "Unknown Party" }
    }

    fun detectPaymentMode(body: String): String {
        val lower = body.lowercase(Locale.ROOT)
        return when {
            lower.contains("upi") || lower.contains("vpa") || lower.contains("@") -> "UPI"
            lower.contains("card") || lower.contains("credit card") || lower.contains("debit card") || lower.contains("pos") -> "Card"
            lower.contains("a/c") || lower.contains("account") || lower.contains("neft") || lower.contains("imps") || lower.contains("rtgs") -> "Bank A/c"
            else -> "UPI"
        }
    }

    fun parseTransactionFromSms(body: String, address: String, dateMillis: Long, smsId: String): Transaction? {
        val lower = body.lowercase(Locale.ROOT)
        val debitWords = listOf("debited", "debit", "spent", "purchase", "paid", "withdrawn", "withdrawal")
        val creditWords = listOf("credited", "credit", "received", "deposit", "refund")
        val isDebit = debitWords.any(lower::contains)
        val isCredit = creditWords.any(lower::contains)
        if (isDebit == isCredit) return null

        val amountRegex = Regex(
            """(?i)(?:₹\s*|(?:INR|Rs\.?)\s*|(?:amount|amt)\s*(?:of\s*)?(?:(?:INR|Rs\.?)\s*)?)(\d[\d,]*(?:\.\d{1,2})?)"""
        )
        val amountText = amountRegex.find(body)?.groupValues?.get(1) ?: return null
        val amount = amountText.replace(",", "").toDoubleOrNull()?.takeIf { it > 0 } ?: return null

        val bank = extractBank(address, body)
        val party = extractParty(body, address, bank)
        val paymentMode = detectPaymentMode(body)
        val category = analyzeCategory("$body $party $bank", isCredit)

        return Transaction(
            id = "sms:$smsId",
            amount = amount,
            isIncome = isCredit,
            dateMillis = dateMillis,
            source = address.ifBlank { "Bank SMS" },
            party = party,
            category = category,
            paymentMode = paymentMode
        )
    }

    private fun cleanParty(raw: String): String {
        return raw.trim()
            .replace(Regex("""^[.\s,-]+|[.\s,-]+$"""), "")
            .replace(Regex("""\s+"""), " ")
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
