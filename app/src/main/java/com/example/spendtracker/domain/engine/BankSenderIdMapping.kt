package com.example.spendtracker.domain.engine

import java.util.Locale

object BankSenderIdMapping {
    private val senderSuffixToBank = mapOf(
        "ICICIB" to "ICICI Bank",
        "ICICIBK" to "ICICI Bank",
        "ICICIT" to "ICICI Bank",
        "HDFCBK" to "HDFC Bank",
        "HDFCBANK" to "HDFC Bank",
        "SBIBNK" to "State Bank of India",
        "SBIINB" to "State Bank of India",
        "AXISBK" to "Axis Bank",
        "INOBNK" to "IndusInd Bank",
        "INDBNK" to "IndusInd Bank",
        "KOTAKB" to "Kotak Mahindra Bank",
        "PNBSMS" to "Punjab National Bank",
        "CANBNK" to "Canara Bank",
        "BOBSMS" to "Bank of Baroda",
        "IDFCFB" to "IDFC FIRST Bank",
        "YESBNK" to "Yes Bank",
        "FEDBNK" to "Federal Bank"
    )

    fun bankNameFor(senderId: String): String? {
        val normalized = senderId.uppercase(Locale.ROOT)
            .replace(Regex("""-[ST]$"""), "")
            .substringAfterLast('-')
            .filter(Char::isLetterOrDigit)
        senderSuffixToBank[normalized]?.let { return it }
        return BankNormalizationEngine.resolve(normalized)?.displayName
    }
}
