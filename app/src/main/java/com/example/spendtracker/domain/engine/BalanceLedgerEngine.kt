package com.example.spendtracker.domain.engine

import com.example.spendtracker.domain.model.BalanceAccount
import com.example.spendtracker.domain.model.BalanceAccountType
import com.example.spendtracker.domain.model.BalanceEvent
import com.example.spendtracker.domain.model.BalanceTotals

object BalanceLedgerEngine {
    const val STALE_BALANCE_MILLIS = 30L * 24L * 60L * 60L * 1000L

    fun currentEvent(events: List<BalanceEvent>): BalanceEvent? =
        events.asSequence()
            .filterNot(BalanceEvent::isSuppressed)
            .maxWithOrNull(compareBy<BalanceEvent> { it.effectiveAt }.thenBy { it.id })

    fun totals(accounts: List<BalanceAccount>, includeStale: Boolean): BalanceTotals {
        val eligible = accounts.filter { account ->
            !account.isDeleted &&
                !account.isIgnored &&
                account.accountType != BalanceAccountType.CREDIT_CARD &&
                account.currentEvent != null
        }
        val staleCount = eligible.count(BalanceAccount::isStale)
        val counted = if (includeStale) eligible else eligible.filterNot(BalanceAccount::isStale)
        return BalanceTotals(
            totalPaise = counted.fold(0L) { total, account ->
                Math.addExact(total, account.currentBalancePaise ?: 0L)
            },
            accountCount = counted.size,
            oldestUpdatedAt = counted.mapNotNull(BalanceAccount::updatedAt).minOrNull(),
            staleAccountCount = if (includeStale) 0 else staleCount
        )
    }
}
