package com.example.spendtracker.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionItemDisplayNameTest {
    @Test
    fun receiverNameHasPriorityOverOtherCounterpartyFields() {
        val item = transaction(
            receiverName = "ACME STORE",
            senderName = "registered name",
            merchant = "merchant"
        )

        assertEquals("Acme Store", item.displayName)
    }

    @Test
    fun beneficiaryAndUpiRegisteredNamesAreUsedBeforeMerchant() {
        val beneficiaryItem = transaction(description = "Beneficiary: Jane Doe")
        val upiItem = transaction(
            transactionKind = TransactionKind.UPI_PAYMENT,
            senderName = "registered name",
            merchant = "merchant"
        )

        assertEquals("Jane Doe", beneficiaryItem.displayName)
        assertEquals("Registered Name", upiItem.displayName)
    }

    @Test
    fun merchantPrecedesUpiIdAndGenericLabelsAreOmitted() {
        val merchantItem = transaction(
            merchant = "Local Store",
            upiId = "shop@bank",
            senderName = "Account Holder"
        )
        val upiIdItem = transaction(upiId = "account@bank")
        val genericItem = transaction(merchant = "UPI Transfer")

        assertEquals("Local Store", merchantItem.displayName)
        assertEquals("Account", upiIdItem.displayName)
        assertEquals("", genericItem.displayName)
    }

    @Test
    fun emptyCounterpartyDoesNotShowGenericLabel() {
        assertEquals("", transaction().displayName)
    }

    private fun transaction(
        receiverName: String = "",
        senderName: String = "",
        merchant: String = "",
        description: String = "",
        transactionKind: TransactionKind = TransactionKind.OTHER,
        upiId: String = ""
    ) = TransactionItem(
        amount = 100.0,
        type = TransactionType.DEBIT,
        category = TransactionCategory.FOOD_DINING,
        merchant = merchant,
        description = description,
        dateMillis = 0L,
        receiverName = receiverName,
        senderName = senderName,
        transactionKind = transactionKind,
        upiId = upiId
    )
}
