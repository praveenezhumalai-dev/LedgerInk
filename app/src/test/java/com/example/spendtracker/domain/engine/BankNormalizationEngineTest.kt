package com.example.spendtracker.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BankNormalizationEngineTest {
    @Test
    fun normalizesSupportedBankNamesAndSenderAliases() {
        val bankAliases = mapOf(
            "SBI" to "STATE_BANK_OF_INDIA",
            "State Bank of India" to "STATE_BANK_OF_INDIA",
            "HDFC" to "HDFC_BANK",
            "HDFC Bank" to "HDFC_BANK",
            "ICICI Bank" to "ICICI_BANK",
            "Axis" to "AXIS_BANK",
            "Kotak Mahindra Bank" to "KOTAK_MAHINDRA_BANK",
            "Bank of Baroda" to "BANK_OF_BARODA",
            "Punjab National Bank" to "PUNJAB_NATIONAL_BANK",
            "Canara Bank" to "CANARA_BANK",
            "Union Bank of India" to "UNION_BANK_OF_INDIA",
            "Indian Bank" to "INDIAN_BANK",
            "Bank of India" to "BANK_OF_INDIA",
            "IndusInd Bank" to "INDUSIND_BANK",
            "IDFC FIRST Bank" to "IDFC_FIRST_BANK",
            "Yes Bank" to "YES_BANK",
            "Federal Bank" to "FEDERAL_BANK",
            "AU Small Finance Bank" to "AU_SMALL_FINANCE_BANK",
            "UCO Bank" to "UCO_BANK",
            "Central Bank of India" to "CENTRAL_BANK_OF_INDIA",
            "Karnataka Bank" to "KARNATAKA_BANK",
            "South Indian Bank" to "SOUTH_INDIAN_BANK",
            "RBL Bank" to "RBL_BANK",
            "HSBC India" to "HSBC_INDIA",
            "Standard Chartered India" to "STANDARD_CHARTERED_INDIA",
            "HDFCBK" to "HDFC_BANK",
            "ICICIT" to "ICICI_BANK"
        )

        bankAliases.forEach { (alias, expectedId) ->
            assertEquals(expectedId, BankNormalizationEngine.resolve(alias)?.id)
        }
        assertNull(BankNormalizationEngine.resolve("unrecognized bank"))
    }
}
