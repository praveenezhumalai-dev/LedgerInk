package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.BalanceAccount

sealed interface BalanceAccountMatch {
    data class Existing(val accountId: Long) : BalanceAccountMatch
    data object CreateNew : BalanceAccountMatch
    data object Unassigned : BalanceAccountMatch
}

object BalanceAccountMatcher {
    fun match(
        accounts: List<BalanceAccount>,
        bankName: String?,
        fullAccountNumber: String?,
        maskedLast4: String?
    ): BalanceAccountMatch {
        val fullDigits = fullAccountNumber?.filter(Char::isDigit)?.takeIf(String::isNotBlank)
        val last4 = maskedLast4?.filter(Char::isDigit)?.takeLast(4)
            ?.takeIf { it.length >= 3 }
            ?: fullDigits?.takeLast(4)?.takeIf { it.length >= 3 }
        val bankKey = bankName?.let(::canonicalBankKey)?.takeIf(String::isNotBlank)
        val active = accounts.filterNot(BalanceAccount::isDeleted)

        if (fullDigits != null) {
            val exact = active.filter {
                it.accountNumberFull?.filter(Char::isDigit) == fullDigits
            }
            if (exact.size == 1) return BalanceAccountMatch.Existing(exact.single().id)
            if (exact.size > 1) return BalanceAccountMatch.Unassigned
        }

        if (bankKey != null && last4 != null) {
            val suffixMatches = active.filter {
                canonicalBankKey(it.bankName) == bankKey &&
                    (it.maskedLast4?.filter(Char::isDigit)?.takeLast(4) == last4 ||
                        it.accountNumberFull?.filter(Char::isDigit)?.takeLast(4) == last4)
            }
            if (suffixMatches.size == 1) {
                return BalanceAccountMatch.Existing(suffixMatches.single().id)
            }
            if (suffixMatches.size > 1) return BalanceAccountMatch.Unassigned
            if (fullDigits != null || maskedLast4 != null) return BalanceAccountMatch.CreateNew
        }

        if (fullDigits != null && bankName != null) return BalanceAccountMatch.CreateNew

        if (fullDigits == null && maskedLast4 == null && bankKey != null) {
            val bankMatches = active.filter { canonicalBankKey(it.bankName) == bankKey }
            if (bankMatches.size == 1) return BalanceAccountMatch.Existing(bankMatches.single().id)
            return BalanceAccountMatch.Unassigned
        }
        return BalanceAccountMatch.Unassigned
    }

    fun canonicalBankKey(name: String): String =
        BankNormalizationEngine.canonicalId(name)
}
