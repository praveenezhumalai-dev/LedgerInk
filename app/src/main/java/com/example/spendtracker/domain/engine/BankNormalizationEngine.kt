package com.example.spendtracker.domain.engine

import java.util.Locale

data class NormalizedBank(
    val id: String,
    val displayName: String
)

object BankNormalizationEngine {
    private data class BankDefinition(
        val id: String,
        val displayName: String,
        val aliases: List<String>
    )

    private val banks = listOf(
        BankDefinition("STATE_BANK_OF_INDIA", "State Bank of India", listOf("STATE BANK OF INDIA", "SBIN", "SBI")),
        BankDefinition("HDFC_BANK", "HDFC Bank", listOf("HDFC BANK", "HDFC", "HDFCBK")),
        BankDefinition("ICICI_BANK", "ICICI Bank", listOf("ICICI BANK", "ICICI")),
        BankDefinition("AXIS_BANK", "Axis Bank", listOf("AXIS BANK", "AXIS")),
        BankDefinition("KOTAK_MAHINDRA_BANK", "Kotak Mahindra Bank", listOf("KOTAK MAHINDRA BANK", "KOTAK", "KKBK")),
        BankDefinition("BANK_OF_BARODA", "Bank of Baroda", listOf("BANK OF BARODA", "BARODA", "BARB", "BOB")),
        BankDefinition("PUNJAB_NATIONAL_BANK", "Punjab National Bank", listOf("PUNJAB NATIONAL BANK", "PUNB", "PNB")),
        BankDefinition("CANARA_BANK", "Canara Bank", listOf("CANARA BANK", "CANARA", "CNRB")),
        BankDefinition("UNION_BANK_OF_INDIA", "Union Bank of India", listOf("UNION BANK OF INDIA", "UNION BANK", "UBIN")),
        BankDefinition("INDIAN_BANK", "Indian Bank", listOf("INDIAN BANK", "IDIB")),
        BankDefinition("BANK_OF_INDIA", "Bank of India", listOf("BANK OF INDIA", "BKID", "BOIIND")),
        BankDefinition("INDUSIND_BANK", "IndusInd Bank", listOf("INDUSIND BANK", "INDUSIND", "INDB")),
        BankDefinition("IDFC_FIRST_BANK", "IDFC FIRST Bank", listOf("IDFC FIRST BANK", "IDFC")),
        BankDefinition("YES_BANK", "Yes Bank", listOf("YES BANK", "YESB")),
        BankDefinition("FEDERAL_BANK", "Federal Bank", listOf("FEDERAL BANK", "FEDERAL", "FDRL")),
        BankDefinition("AU_SMALL_FINANCE_BANK", "AU Small Finance Bank", listOf("AU SMALL FINANCE BANK", "AUBANK", "AUBL")),
        BankDefinition("UCO_BANK", "UCO Bank", listOf("UCO BANK", "UCO")),
        BankDefinition("CENTRAL_BANK_OF_INDIA", "Central Bank of India", listOf("CENTRAL BANK OF INDIA", "CBIN")),
        BankDefinition("KARNATAKA_BANK", "Karnataka Bank", listOf("KARNATAKA BANK", "KARB")),
        BankDefinition("SOUTH_INDIAN_BANK", "South Indian Bank", listOf("SOUTH INDIAN BANK", "SIBL")),
        BankDefinition("RBL_BANK", "RBL Bank", listOf("RBL BANK", "RATN")),
        BankDefinition("HSBC_INDIA", "HSBC India", listOf("HSBC INDIA", "HSBC")),
        BankDefinition("STANDARD_CHARTERED_INDIA", "Standard Chartered India", listOf("STANDARD CHARTERED INDIA", "STANDARD CHARTERED", "STANCHART", "SCBL"))
    )

    private val aliases = banks
        .flatMap { bank -> bank.aliases.map { normalizeText(it) to bank } }
        .sortedByDescending { (alias, _) -> alias.length }

    fun resolve(value: String): NormalizedBank? {
        val normalized = normalizeText(value)
        if (normalized.isBlank()) return null
        val match = aliases.firstOrNull { (alias, _) ->
            normalized == alias || normalized.contains(alias)
        }?.second ?: return null
        return NormalizedBank(match.id, match.displayName)
    }

    fun canonicalId(value: String): String =
        resolve(value)?.id ?: normalizeText(value)

    fun canonicalAccountKey(accountNumber: String): String =
        accountNumber.filter(Char::isDigit).takeLast(4)

    private fun normalizeText(value: String): String =
        value.uppercase(Locale.ROOT).filter(Char::isLetterOrDigit)
}
