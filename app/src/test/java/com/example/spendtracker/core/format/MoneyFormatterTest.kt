package com.example.spendtracker.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatterTest {
    @Test
    fun `formats Indian grouping with exactly two decimals`() {
        assertEquals("₹1,10,111.19", MoneyFormatter.format(110111.19))
        assertEquals("₹1,000.00", MoneyFormatter.format(1000))
    }

    @Test
    fun `places minus sign before currency symbol`() {
        assertEquals("-₹80,111.19", MoneyFormatter.format(-80111.19))
    }
}
