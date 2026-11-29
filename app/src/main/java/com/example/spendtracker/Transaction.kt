package com.example.spendtracker

import org.json.JSONObject

data class Transaction(
    val id: String,
    val amount: Double,
    val isIncome: Boolean,
    val dateMillis: Long,
    val source: String,             // e.g. "SMS", "Manual entry", or sender address
    val party: String = "",         // Person, Merchant, or Bank (e.g. "Ramesh", "Starbucks", "HDFC Bank")
    val category: String = "Other", // e.g. "Tea & Coffee", "Lunch & Food", etc.
    val paymentMode: String = "UPI",// "UPI", "Bank A/c", "Card", "Cash"
    val note: String = ""           // Optional note or remark
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("amount", amount)
        put("income", isIncome)
        put("date", dateMillis)
        put("source", source)
        put("party", party)
        put("category", category)
        put("paymentMode", paymentMode)
        put("note", note)
    }

    companion object {
        fun fromJson(json: JSONObject): Transaction {
            val isIncome = json.optBoolean("income", false)
            val rawCategory = json.optString("category", "")
            val finalCategory = if (rawCategory.isNotBlank()) {
                rawCategory
            } else if (isIncome) {
                "Salary & Income"
            } else {
                "Other Expense"
            }

            return Transaction(
                id = json.optString("id", "txn:${System.currentTimeMillis()}"),
                amount = json.optDouble("amount", 0.0),
                isIncome = isIncome,
                dateMillis = json.optLong("date", System.currentTimeMillis()),
                source = json.optString("source", "Entry"),
                party = json.optString("party", ""),
                category = finalCategory,
                paymentMode = json.optString("paymentMode", "UPI"),
                note = json.optString("note", "")
            )
        }
    }
}
