package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.RuleApplyMode
import com.example.spendtracker.domain.model.RuleCondition
import com.example.spendtracker.domain.model.RuleMatchLogic
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionRule
import com.example.spendtracker.domain.model.TransactionRuleType
import com.example.spendtracker.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionRuleEngineTest {
    @Test
    fun normalizesCaseSpacesAndPunctuationForTextContains() {
        val rule = rule(TransactionRuleType.RECEIVER_CONTAINS, " s.w.i.g.g.y ")

        assertTrue(TransactionRuleEngine.matches(rule, transaction(receiverName = "SWIGGY   INSTAMART")))
        assertFalse(TransactionRuleEngine.matches(rule, transaction(receiverName = "Other Merchant")))
    }

    @Test
    fun supportsAllTextFieldsAndCategoryMatching() {
        assertTrue(
            TransactionRuleEngine.matches(
                rule(TransactionRuleType.SMS_CONTAINS_TEXT, "order #42"),
                transaction(originalSms = "Your Order   #42 is confirmed")
            )
        )
        assertTrue(
            TransactionRuleEngine.matches(
                rule(TransactionRuleType.UPI_ID_CONTAINS, "abc@upi"),
                transaction(upiId = "ABC@UPI")
            )
        )
        assertTrue(
            TransactionRuleEngine.matches(
                rule(TransactionRuleType.SENDER_CONTAINS, "alex"),
                transaction(senderName = "Alex Doe")
            )
        )
        assertTrue(
            TransactionRuleEngine.matches(
                rule(TransactionRuleType.BANK_NAME_CONTAINS, "acme bank"),
                transaction(bankName = "ACME-BANK")
            )
        )
        assertTrue(
            TransactionRuleEngine.matches(
                rule(TransactionRuleType.CATEGORY_EQUALS, "Food & Dining"),
                transaction(category = TransactionCategory.FOOD_DINING)
            )
        )
    }

    @Test
    fun amountRulesUseStrictComparisons() {
        val amount = transaction(amount = 500.0)

        assertTrue(TransactionRuleEngine.matches(rule(TransactionRuleType.AMOUNT_GREATER_THAN, "499"), amount))
        assertFalse(TransactionRuleEngine.matches(rule(TransactionRuleType.AMOUNT_GREATER_THAN, "500"), amount))
        assertTrue(TransactionRuleEngine.matches(rule(TransactionRuleType.AMOUNT_LESS_THAN, "501"), amount))
        assertFalse(TransactionRuleEngine.matches(rule(TransactionRuleType.AMOUNT_LESS_THAN, "invalid"), amount))
    }

    @Test
    fun supportsAllAnyNoneAndCustomConditionLogic() {
        val item = transaction(receiverName = "SWIGGY", upiId = "swiggy@upi")
        val conditions = listOf(
            RuleCondition(TransactionRuleType.RECEIVER_CONTAINS, "swiggy"),
            RuleCondition(TransactionRuleType.UPI_ID_CONTAINS, "missing@upi")
        )
        val base = rule(TransactionRuleType.SMS_CONTAINS_TEXT, "unused")

        assertTrue(
            TransactionRuleEngine.matches(
                base.copy(conditions = conditions, matchLogic = RuleMatchLogic.ANY),
                item
            )
        )
        assertFalse(
            TransactionRuleEngine.matches(
                base.copy(conditions = conditions, matchLogic = RuleMatchLogic.ALL),
                item
            )
        )
        assertFalse(
            TransactionRuleEngine.matches(
                base.copy(conditions = conditions, matchLogic = RuleMatchLogic.NONE),
                item
            )
        )
        assertTrue(
            TransactionRuleEngine.matches(
                base.copy(
                    conditions = conditions,
                    matchLogic = RuleMatchLogic.CUSTOM,
                    customLogic = "1 AND NOT 2"
                ),
                item
            )
        )
        assertFalse(TransactionRuleEngine.isValidCustomLogic("1 OR 3", conditions.size))
    }

    @Test
    fun supportsAmountBetweenAndDateRangeConditions() {
        val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
            .parse("2026-12-03")!!
        val item = transaction(amount = 500.0).copy(dateMillis = date.time + 12 * 60 * 60 * 1000)
        val base = rule(TransactionRuleType.SMS_CONTAINS_TEXT, "unused")

        assertTrue(
            TransactionRuleEngine.matches(
                base.copy(
                    conditions = listOf(
                        RuleCondition(TransactionRuleType.AMOUNT_BETWEEN, "400", "600"),
                        RuleCondition(TransactionRuleType.DATE_RANGE, "2026-12-01", "2026-12-31")
                    ),
                    matchLogic = RuleMatchLogic.ALL
                ),
                item
            )
        )
    }

    @Test
    fun receiverRulesWinAndNewestRuleBreaksEqualPriorityTies() {
        val item = transaction(receiverName = "SWIGGY", upiId = "swiggy@upi", originalSms = "SWIGGY")
        val receiverRule = rule(TransactionRuleType.RECEIVER_CONTAINS, "swiggy", id = 1)
        val upiRule = rule(TransactionRuleType.UPI_ID_CONTAINS, "swiggy", id = 2)
        val newerReceiverRule = receiverRule.copy(id = 3, createdAtMillis = 2)

        assertEquals(receiverRule.id, TransactionRuleEngine.winningRule(listOf(upiRule, receiverRule), item)?.id)
        assertEquals(
            newerReceiverRule.id,
            TransactionRuleEngine.winningRule(listOf(receiverRule, newerReceiverRule), item)?.id
        )
    }

    @Test
    fun disabledRulesDoNotWinAndManualCategoriesNeedExplicitOverride() {
        val item = transaction(receiverName = "SWIGGY", isManualCategory = true)
        val disabled = rule(TransactionRuleType.RECEIVER_CONTAINS, "swiggy", enabled = false)
        val active = rule(TransactionRuleType.RECEIVER_CONTAINS, "swiggy", id = 2)

        assertEquals(active.id, TransactionRuleEngine.winningRule(listOf(disabled, active), item)?.id)
        assertFalse(TransactionRuleEngine.canApply(active, listOf(active), item, allowManualOverride = false))
        assertTrue(TransactionRuleEngine.canApply(active, listOf(active), item, allowManualOverride = true))
        assertNull(TransactionRuleEngine.winningRule(listOf(disabled), item))
    }

    @Test
    fun eachSaveModeSetsTheExpectedTransactionScope() {
        assertFalse(RuleApplyMode.FUTURE_ONLY.applyToExisting)
        assertTrue(RuleApplyMode.FUTURE_ONLY.applyToFuture)
        assertTrue(RuleApplyMode.EXISTING_ONLY.applyToExisting)
        assertFalse(RuleApplyMode.EXISTING_ONLY.applyToFuture)
        assertTrue(RuleApplyMode.EXISTING_AND_FUTURE.applyToExisting)
        assertTrue(RuleApplyMode.EXISTING_AND_FUTURE.applyToFuture)
    }

    private fun rule(
        type: TransactionRuleType,
        value: String,
        id: Long = 1,
        createdAtMillis: Long = 1,
        enabled: Boolean = true
    ) = TransactionRule(
        id = id,
        name = "Test rule",
        type = type,
        matchValue = value,
        category = TransactionCategory.SHOPPING,
        enabled = enabled,
        createdAtMillis = createdAtMillis
    )

    private fun transaction(
        amount: Double = 200.0,
        category: TransactionCategory = TransactionCategory.SHOPPING,
        receiverName: String = "",
        senderName: String = "",
        upiId: String = "",
        bankName: String = "",
        originalSms: String = "",
        isManualCategory: Boolean = false
    ) = TransactionItem(
        amount = amount,
        type = TransactionType.DEBIT,
        category = category,
        merchant = receiverName,
        description = "",
        dateMillis = 1,
        receiverName = receiverName,
        senderName = senderName,
        upiId = upiId,
        bankName = bankName,
        originalSms = originalSms,
        isManualCategory = isManualCategory
    )
}
