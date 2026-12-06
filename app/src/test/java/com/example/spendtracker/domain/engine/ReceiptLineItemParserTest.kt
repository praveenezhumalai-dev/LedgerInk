package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.ReceiptLineItem
import com.example.spendtracker.domain.model.ReceiptLineItemCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptLineItemParserTest {
    @Test
    fun extractsItemPricesAndSkipsReceiptTotalsAndTaxes() {
        val items = ReceiptLineItemParser.parse(
            listOf(
                "Cafe Latte 250.00",
                "Veg Sandwich Rs. 175.00",
                "Subtotal 425.00",
                "GST 21.25",
                "CGST 10.63",
                "SGST 10.62",
                "Grand Total 446.25",
                "Invoice 2026"
            )
        )

        assertEquals(
            listOf(
                ReceiptLineItem("Cafe Latte", 250.0),
                ReceiptLineItem("Veg Sandwich", 175.0)
            ),
            items
        )
    }

    @Test
    fun receiptItemsRoundTripThroughTransactionStorageEncoding() {
        val items = listOf(
            ReceiptLineItem("Tea | Masala", 20.5),
            ReceiptLineItem("Coffee\tLarge", 125.0)
        )

        assertEquals(items, ReceiptLineItemCodec.decode(ReceiptLineItemCodec.encode(items)))
    }
}
