package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.CategoryConfidence
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

data class CategoryClassification(
    val category: TransactionCategory,
    val confidenceScore: Int,
    val isRecurring: Boolean = false
) {
    val confidence: CategoryConfidence
        get() = CategoryConfidence.fromScore(confidenceScore)
}

object IndianTransactionCategorizer {
    private val merchantRules = listOf(
        TransactionCategory.SUBSCRIPTION to listOf(
            "netflix", "prime video", "amazon prime", "disney+ hotstar", "hotstar",
            "sonyliv", "zee5", "spotify", "jiocinema", "youtube premium", "google one",
            "microsoft 365", "chatgpt", "apple services", "apple subscription"
        ),
        TransactionCategory.FOOD_DELIVERY to listOf("swiggy", "zomato", "eatsure"),
        TransactionCategory.FOOD_DINING to listOf(
            "dominos", "domino's", "pizza hut", "kfc", "mcdonald", "starbucks",
            "barbeque nation", "a2b", "saravana bhavan", "sangeetha",
            "adyar ananda bhavan", "restaurant", "food court", "eatery"
        ),
        TransactionCategory.TRAVEL_TRANSPORT to listOf(
            "uber", "ola", "rapido", "irctc", "redbus", "metro", "makemytrip",
            "goibibo", "yatra", "indigo", "air india", "airline", "railway"
        ),
        TransactionCategory.FUEL to listOf(
            "indian oil", "iocl", "bpcl", "hpcl", "shell", "nayara",
            "petrol pump", "fuel station"
        ),
        TransactionCategory.GROCERIES to listOf(
            "dmart", "d mart", "reliance smart", "reliance fresh", "more",
            "spencer", "bigbasket", "blinkit", "zepto", "instamart", "nilgiris",
            "grocery", "kirana"
        ),
        TransactionCategory.SHOPPING to listOf(
            "amazon", "flipkart", "myntra", "ajio", "nykaa", "meesho", "tata cliq",
            "croma", "reliance digital", "vijay sales", "e-commerce", "ecommerce"
        ),
        TransactionCategory.MEDICAL to listOf(
            "apollo pharmacy", "apollo hospital", "apollo", "medplus", "netmeds",
            "practo", "pharmacy", "hospital", "clinic", "pharmeasy", "1mg"
        ),
        TransactionCategory.INVESTMENTS to listOf(
            "zerodha", "groww", "upstox", "angel one", "et money", "coin",
            "mutual fund", "stock broker"
        ),
        TransactionCategory.EDUCATION to listOf(
            "byju", "unacademy", "vedantu", "udemy", "coursera", "simplilearn",
            "school", "college", "tuition"
        ),
        TransactionCategory.BILLS_UTILITIES to listOf(
            "electricity", "water bill", "broadband", "mobile recharge", "dth",
            "gas bill", "utility bill", "bescom", "airtel", "jio recharge"
        )
    )

    private val upiHandleRules = mapOf(
        "amazonprime" to TransactionCategory.SUBSCRIPTION,
        "netflix" to TransactionCategory.SUBSCRIPTION,
        "spotify" to TransactionCategory.SUBSCRIPTION,
        "youtube" to TransactionCategory.SUBSCRIPTION,
        "swiggy" to TransactionCategory.FOOD_DELIVERY,
        "zomato" to TransactionCategory.FOOD_DELIVERY,
        "eatsure" to TransactionCategory.FOOD_DELIVERY,
        "amazon" to TransactionCategory.SHOPPING,
        "uber" to TransactionCategory.TRAVEL_TRANSPORT,
        "irctc" to TransactionCategory.TRAVEL_TRANSPORT,
        "zepto" to TransactionCategory.GROCERIES,
        "blinkit" to TransactionCategory.GROCERIES,
        "bigbasket" to TransactionCategory.GROCERIES,
        "dominos" to TransactionCategory.FOOD_DINING,
        "groww" to TransactionCategory.INVESTMENTS,
        "zerodha" to TransactionCategory.INVESTMENTS
    )

    private val paymentAppNames = setOf("phonepe", "googlepay", "gpay", "paytm", "bhim", "amazonpay")

    fun classify(
        description: String,
        merchant: String,
        upiId: String,
        isIncome: Boolean,
        amount: Double = 0.0,
        dateMillis: Long = 0L,
        learnedCategory: TransactionCategory? = null,
        historicalTransactions: List<TransactionItem> = emptyList()
    ): CategoryClassification {
        val text = "$description $merchant $upiId".lowercase(Locale.ROOT)
        val recurringHistory = findMonthlyPattern(
            merchant = merchant,
            amount = amount,
            dateMillis = dateMillis,
            historicalTransactions = historicalTransactions
        )
        val recurringByDescription = text.hasAny("monthly subscription", "recurring payment", "monthly autopay")

        fun result(category: TransactionCategory, baseScore: Int): CategoryClassification {
            val amountBoost = if (amountMatches(category, amount)) 3 else 0
            val dateBoost = if (dateMatches(category, dateMillis)) 2 else 0
            val recurrenceBoost = if (recurringHistory != null || recurringByDescription) 2 else 0
            val score = (baseScore + amountBoost + dateBoost + recurrenceBoost).coerceIn(0, 100)
            val recurring = recurringHistory != null ||
                recurringByDescription ||
                category == TransactionCategory.SUBSCRIPTION
            return CategoryClassification(category, score, recurring)
        }

        // A saved correction is treated as a known merchant preference.
        learnedCategory?.let { return result(it, 98) }

        matchMerchant(merchant)?.let { return result(it, 86) }

        matchUpiHandle(upiId)?.let { return result(it, 84) }

        classifyDescription(text, isIncome)?.let { return result(it, 68) }

        amountPrediction(text, amount, isIncome)?.let { (category, score) ->
            return CategoryClassification(category, score, recurringHistory != null)
        }

        datePrediction(amount, dateMillis, isIncome)?.let { (category, score) ->
            return CategoryClassification(category, score, recurringHistory != null)
        }

        recurringHistory?.let { recurring ->
            val previousCategory = recurring.category
                ?: recurringTransactions(merchant, amount, dateMillis, historicalTransactions)
                    .groupingBy { it.category }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key
            return CategoryClassification(
                category = previousCategory ?: recurringCategory(text),
                confidenceScore = 56,
                isRecurring = true
            )
        }

        val historicalCategory = historicalCorrectionCategory(
            merchant = merchant,
            isIncome = isIncome,
            historicalTransactions = historicalTransactions
        )
        if (historicalCategory != null) {
            return CategoryClassification(historicalCategory, confidenceScore = 55)
        }

        return CategoryClassification(TransactionCategory.OTHERS, confidenceScore = 25)
    }

    fun mappingKeys(merchant: String, upiId: String = ""): List<String> =
        listOf(merchant, upiId.substringBefore('@'))
            .map(::normalizeMerchantKey)
            .filter { it.length >= 2 }
            .distinct()

    fun normalizeMerchantKey(value: String): String =
        value.lowercase(Locale.ROOT).filter(Char::isLetterOrDigit)

    private fun matchMerchant(merchant: String): TransactionCategory? {
        val normalized = merchant.lowercase(Locale.ROOT)
        if (normalizeMerchantKey(merchant) in paymentAppNames) return null
        return merchantRules.firstNotNullOfOrNull { (category, names) ->
            category.takeIf { names.any { name -> normalized.contains(name) } }
        }
    }

    private fun matchUpiHandle(upiId: String): TransactionCategory? {
        val localPart = normalizeMerchantKey(upiId.substringBefore('@'))
        return upiHandleRules.entries.firstOrNull { (handle, _) ->
            localPart.contains(handle)
        }?.value
    }

    private fun classifyDescription(text: String, isIncome: Boolean): TransactionCategory? = when {
        text.hasAny("salary", "payroll", "monthly salary", "salary account", "wages") ->
            TransactionCategory.SALARY
        text.hasAny("refund", "reversed", "reversal", "chargeback") ->
            TransactionCategory.REFUNDS
        text.hasAny("cashback", "cash back", "reward points", "rewards credited") ->
            TransactionCategory.REWARDS_CASHBACK
        text.hasAny("upi verification", "verify upi", "test transaction", "verification payment") ->
            TransactionCategory.UPI_VERIFICATION
        text.hasAny("donation", "charity", "temple donation") ->
            TransactionCategory.DONATIONS
        text.hasAny("digital service", "app store", "in-app purchase") ->
            TransactionCategory.DIGITAL_SERVICES
        text.hasAny("subscription", "netflix", "prime video", "amazon prime", "hotstar", "sonyliv",
            "zee5", "spotify", "jiocinema", "youtube premium", "google one", "microsoft 365",
            "chatgpt", "apple services") ->
            TransactionCategory.SUBSCRIPTION
        text.hasAny("sip", "systematic investment") ->
            TransactionCategory.SIP
        text.hasAny("insurance premium", "insurance policy", "life insurance") ->
            TransactionCategory.INSURANCE_PREMIUM
        text.hasAny("insurance") ->
            TransactionCategory.INSURANCE
        text.hasAny("loan repayment", "loan payment") ->
            TransactionCategory.LOAN_PAYMENTS
        text.hasAny("emi", "equated monthly") ->
            TransactionCategory.EMI
        text.hasAny("income tax", "gst payment", "tax payment", "challan") ->
            TransactionCategory.TAXES
        text.hasAny("rent", "landlord", "house rent") ->
            TransactionCategory.RENT
        text.hasAny("dividend", "interest credited", "mutual fund redemption", "investment return") ->
            TransactionCategory.INVESTMENTS
        text.hasAny("indian oil", "iocl", "bpcl", "hpcl", "shell", "nayara", "petrol", "diesel", "fuel") ->
            TransactionCategory.FUEL
        text.hasAny("atm withdrawal", "cash withdrawn at atm") ->
            TransactionCategory.ATM_WITHDRAWAL
        text.hasAny("cash withdrawal", "cash withdrawn") ->
            TransactionCategory.CASH_WITHDRAWAL
        text.hasAny("cash deposit", "cash deposited") ->
            TransactionCategory.CASH_DEPOSIT
        text.hasAny("bank charge", "service charge", "sms charge", "annual fee") ->
            TransactionCategory.BANK_CHARGES
        text.hasAny("neft", "imps", "rtgs", "bank transfer", "account transfer", "fund transfer",
            "upi transfer", "credit card payment") ->
            TransactionCategory.TRANSFERS
        text.hasAny("grocery", "groceries", "supermarket", "vegetable", "kirana") ->
            TransactionCategory.GROCERIES
        text.hasAny("coffee", "tea", "chai") ->
            TransactionCategory.TEA_COFFEE
        text.hasAny("snack", "chips", "bakery") ->
            TransactionCategory.SNACKS
        text.hasAny("auto fare", "auto rickshaw", "rickshaw fare") ->
            TransactionCategory.AUTO_FARE
        text.hasAny("local travel", "local transport") ->
            TransactionCategory.LOCAL_TRAVEL
        text.hasAny("food delivery", "food order", "restaurant delivery") ->
            TransactionCategory.FOOD_DELIVERY
        text.hasAny("restaurant", "dining", "food court", "lunch", "dinner", "breakfast", "cafe") ->
            TransactionCategory.RESTAURANTS
        text.hasAny("food", "biryani", "pizza", "burger", "mcdonald", "kfc", "domino") ->
            TransactionCategory.FOOD_DINING
        text.hasAny("uber", "ola", "rapido", "metro", "irctc", "railway", "flight", "bus", "cab", "taxi") ->
            TransactionCategory.TRAVEL_TRANSPORT
        text.hasAny("amazon", "flipkart", "myntra", "shopping", "e-commerce", "ecommerce", "large purchase") ->
            if (text.hasAny("large purchase")) TransactionCategory.LARGE_PURCHASES
            else TransactionCategory.SHOPPING
        text.hasAny("pharmacy", "medicine", "hospital", "clinic", "doctor", "medical") ->
            TransactionCategory.MEDICAL
        text.hasAny("electricity", "broadband", "mobile recharge", "dth", "water bill", "gas bill") ->
            TransactionCategory.BILLS_UTILITIES
        text.hasAny("school fee", "college fee", "tuition", "course fee", "education") ->
            TransactionCategory.SCHOOL_FEES
        text.hasAny("household", "home supplies") ->
            TransactionCategory.HOUSEHOLD_EXPENSES
        text.hasAny("business expense", "business payment", "vendor payment") ->
            TransactionCategory.BUSINESS_EXPENSES
        text.hasAny("test", "verification") && amountInMicroRange(text) ->
            TransactionCategory.TEST_TRANSACTIONS
        isIncome && text.hasAny("credited", "received", "deposit") -> TransactionCategory.OTHERS
        else -> null
    }

    private fun amountPrediction(
        text: String,
        amount: Double,
        isIncome: Boolean
    ): Pair<TransactionCategory, Int>? {
        if (!amount.isFinite() || amount <= 0.0) return null
        if (amount <= 50.0 && !isIncome && text.contains("upi")) {
            return TransactionCategory.UPI_VERIFICATION to 48
        }
        return null
    }

    private fun datePrediction(
        amount: Double,
        dateMillis: Long,
        isIncome: Boolean
    ): Pair<TransactionCategory, Int>? {
        if (dateMillis <= 0L) return null
        val dayOfMonth = Calendar.getInstance().apply { timeInMillis = dateMillis }
            .get(Calendar.DAY_OF_MONTH)
        return when {
            isIncome && dayOfMonth in 1..7 -> TransactionCategory.SALARY to 52
            !isIncome && dayOfMonth in 1..7 && amount >= 10_000.0 -> TransactionCategory.RENT to 48
            !isIncome && dayOfMonth in 10..20 && amount in 1_000.0..10_000.0 ->
                TransactionCategory.BILLS_UTILITIES to 45
            !isIncome && dayOfMonth >= 25 && amount in 50.0..3_000.0 ->
                TransactionCategory.GROCERIES to 44
            !isIncome && dayOfMonth >= 25 && amount > 3_000.0 ->
                TransactionCategory.HOUSEHOLD_EXPENSES to 42
            else -> null
        }
    }

    private fun amountMatches(category: TransactionCategory, amount: Double): Boolean {
        if (!amount.isFinite() || amount <= 0.0) return false
        val range = when (category) {
            TransactionCategory.UPI_VERIFICATION,
            TransactionCategory.TEST_TRANSACTIONS,
            TransactionCategory.DONATIONS,
            TransactionCategory.DIGITAL_SERVICES -> 1.0..50.0
            TransactionCategory.TEA_COFFEE,
            TransactionCategory.SNACKS,
            TransactionCategory.AUTO_FARE,
            TransactionCategory.LOCAL_TRAVEL,
            TransactionCategory.GROCERIES,
            TransactionCategory.FOOD_DINING,
            TransactionCategory.FOOD_DELIVERY,
            TransactionCategory.RESTAURANTS -> 50.0..1_000.0
            TransactionCategory.FUEL,
            TransactionCategory.SHOPPING,
            TransactionCategory.MEDICAL,
            TransactionCategory.BILLS_UTILITIES,
            TransactionCategory.INSURANCE,
            TransactionCategory.INSURANCE_PREMIUM,
            TransactionCategory.SCHOOL_FEES,
            TransactionCategory.TRAVEL_TRANSPORT,
            TransactionCategory.SUBSCRIPTION -> 300.0..10_000.0
            TransactionCategory.RENT,
            TransactionCategory.INVESTMENTS,
            TransactionCategory.SIP,
            TransactionCategory.LOAN_PAYMENTS,
            TransactionCategory.EMI,
            TransactionCategory.LARGE_PURCHASES,
            TransactionCategory.BUSINESS_EXPENSES,
            TransactionCategory.SALARY -> 10_000.0..Double.MAX_VALUE
            else -> return false
        }
        return amount in range
    }

    private fun dateMatches(category: TransactionCategory, dateMillis: Long): Boolean {
        if (dateMillis <= 0L) return false
        val day = Calendar.getInstance().apply { timeInMillis = dateMillis }
            .get(Calendar.DAY_OF_MONTH)
        return when (category) {
            TransactionCategory.SALARY,
            TransactionCategory.RENT,
            TransactionCategory.SIP,
            TransactionCategory.EMI,
            TransactionCategory.INSURANCE,
            TransactionCategory.INSURANCE_PREMIUM -> day in 1..7
            TransactionCategory.BILLS_UTILITIES,
            TransactionCategory.SCHOOL_FEES -> day in 10..20
            TransactionCategory.GROCERIES,
            TransactionCategory.SHOPPING,
            TransactionCategory.HOUSEHOLD_EXPENSES -> day >= 25
            else -> false
        }
    }

    private data class RecurrenceMatch(val category: TransactionCategory?)

    private fun findMonthlyPattern(
        merchant: String,
        amount: Double,
        dateMillis: Long,
        historicalTransactions: List<TransactionItem>
    ): RecurrenceMatch? {
        val matches = recurringTransactions(merchant, amount, dateMillis, historicalTransactions)
        val distinctMonths = matches.map { monthKey(it.dateMillis) }.distinct()
        if (distinctMonths.size < 2) return null
        val dominantCategory = matches.groupingBy { it.category }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
        return RecurrenceMatch(dominantCategory)
    }

    private fun recurringTransactions(
        merchant: String,
        amount: Double,
        dateMillis: Long,
        historicalTransactions: List<TransactionItem>
    ): List<TransactionItem> {
        if (amount <= 0.0 || dateMillis <= 0L) return emptyList()
        val merchantKey = normalizeMerchantKey(merchant)
        if (merchantKey.length < 3) return emptyList()
        val currentDay = Calendar.getInstance().apply { timeInMillis = dateMillis }
            .get(Calendar.DAY_OF_MONTH)
        return historicalTransactions.filter { previous ->
            val previousDay = Calendar.getInstance().apply { timeInMillis = previous.dateMillis }
                .get(Calendar.DAY_OF_MONTH)
            val tolerance = maxOf(5.0, amount * 0.05)
            previous.dateMillis < dateMillis &&
                normalizeMerchantKey(previous.merchant) == merchantKey &&
                abs(previous.amount - amount) <= tolerance &&
                abs(previousDay - currentDay) <= 3
        }
    }

    private fun historicalCorrectionCategory(
        merchant: String,
        isIncome: Boolean,
        historicalTransactions: List<TransactionItem>
    ): TransactionCategory? {
        val merchantKey = normalizeMerchantKey(merchant)
        if (merchantKey.length < 3) return null
        return historicalTransactions
            .asSequence()
            .filter {
                normalizeMerchantKey(it.merchant) == merchantKey &&
                    it.type.isCredit == isIncome &&
                    it.categoryConfidenceScore >= 95
            }
            .maxByOrNull { it.dateMillis }
            ?.category
    }

    private fun recurringCategory(text: String): TransactionCategory = when {
        text.hasAny("sip", "systematic investment") -> TransactionCategory.SIP
        text.hasAny("emi", "loan") -> TransactionCategory.EMI
        text.hasAny("insurance") -> TransactionCategory.INSURANCE_PREMIUM
        text.hasAny("rent") -> TransactionCategory.RENT
        else -> TransactionCategory.SUBSCRIPTION
    }

    private fun monthKey(dateMillis: Long): Pair<Int, Int> =
        Calendar.getInstance().apply { timeInMillis = dateMillis }.let {
            it.get(Calendar.YEAR) to it.get(Calendar.MONTH)
        }

    private fun amountInMicroRange(text: String): Boolean =
        MICRO_AMOUNT_REGEX.containsMatchIn(text)

    private fun String.hasAny(vararg phrases: String): Boolean =
        phrases.any { contains(it) }

    private val MICRO_AMOUNT_REGEX = Regex("""(?:₹|rs\.?|inr)\s*(?:[1-9]|[1-4]\d|50)\b""", RegexOption.IGNORE_CASE)
}
