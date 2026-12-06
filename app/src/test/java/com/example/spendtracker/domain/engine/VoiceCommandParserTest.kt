package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {
    @Test
    fun parsesIndianEnglishCommandAndTamilExpenseCommand() {
        val english = VoiceCommandParser.parse("Spent 200 rupees for coffee")
        val tamilText = "காபிக்கு ௨௦௦ ரூபாய் செலவு செய்தேன்"
        val tamil = VoiceCommandParser.parse(tamilText)

        assertTrue(english.isRecognized)
        assertEquals(200.0, english.transaction?.amount ?: 0.0, 0.001)
        assertEquals(TransactionType.DEBIT, english.transaction?.type)

        assertTrue(tamil.isRecognized)
        assertEquals(200.0, tamil.transaction?.amount ?: 0.0, 0.001)
        assertEquals(TransactionType.DEBIT, tamil.transaction?.type)
        assertEquals(TransactionCategory.TEA_COFFEE, tamil.transaction?.category)
        assertEquals("Coffee", tamil.transaction?.merchant)
        assertEquals(tamilText, tamil.transaction?.description)
        assertTrue(tamil.feedback.contains("Interpreted as:"))
    }

    @Test
    fun parsesTamilSalaryAsIncomeAndSupportsNumberWords() {
        val result = VoiceCommandParser.parse("சம்பளம் இருநூறு ரூபாய் வந்தது")

        assertTrue(result.isRecognized)
        assertEquals(200.0, result.transaction?.amount ?: 0.0, 0.001)
        assertEquals(TransactionType.CREDIT, result.transaction?.type)
        assertEquals(TransactionCategory.SALARY, result.transaction?.category)
    }

    @Test
    fun doesNotGuessDebitForTamilTextWithoutRecognizedTransactionAction() {
        val result = VoiceCommandParser.parse("காபி 200 ரூபாய்")

        assertFalse(result.isRecognized)
        assertEquals(null, result.transaction)
    }
}
