package com.example.spendtracker.data.local.entity

import com.example.spendtracker.domain.model.RuleCondition
import com.example.spendtracker.domain.model.RuleMatchLogic
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionRule
import com.example.spendtracker.domain.model.TransactionRuleType
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionRuleEntityTest {
    @Test
    fun persistsMultipleConditionsAndCustomLogicWithoutLosingDelimiters() {
        val rule = TransactionRule(
            name = "Food payments",
            type = TransactionRuleType.SMS_CONTAINS_TEXT,
            matchValue = "SWIGGY;UPI | transfer",
            category = TransactionCategory.FOOD_DINING,
            conditions = listOf(
                RuleCondition(
                    TransactionRuleType.SMS_CONTAINS_TEXT,
                    "SWIGGY;UPI | transfer"
                ),
                RuleCondition(TransactionRuleType.AMOUNT_BETWEEN, "100", "500")
            ),
            matchLogic = RuleMatchLogic.CUSTOM,
            customLogic = "1 AND NOT 2"
        )

        assertEquals(rule, TransactionRuleEntity.fromDomain(rule).toDomain())
    }
}
