package com.example.spendtracker.data.repository

import androidx.room.withTransaction
import com.example.spendtracker.data.local.LedgerDatabase
import com.example.spendtracker.data.local.dao.BalanceDao
import com.example.spendtracker.data.local.dao.UserSettingsDao
import com.example.spendtracker.data.local.entity.AccountTombstoneEntity
import com.example.spendtracker.data.local.entity.BalanceAccountEntity
import com.example.spendtracker.data.local.entity.BalanceEventEntity
import com.example.spendtracker.domain.engine.BalanceAccountMatch
import com.example.spendtracker.domain.engine.BalanceAccountMatcher
import com.example.spendtracker.domain.engine.BalanceLedgerEngine
import com.example.spendtracker.domain.model.BalanceAccount
import com.example.spendtracker.domain.model.BalanceAccountType
import com.example.spendtracker.domain.model.BalanceEvent
import com.example.spendtracker.domain.model.BalanceTotals
import com.example.spendtracker.domain.model.ParsedBalanceEvent
import com.example.spendtracker.domain.repository.BalanceRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.math.BigInteger

class BalanceRepositoryImpl(
    private val dao: BalanceDao,
    private val settingsDao: UserSettingsDao,
    private val database: LedgerDatabase
) : BalanceRepository {
    private val clock = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000L)
        }
    }

    override fun observeAccounts(): Flow<List<BalanceAccount>> =
        combine(dao.observeAccounts(), dao.observeEvents(), clock) { accounts, events, now ->
            deriveAccounts(accounts, events, now).filterNot(BalanceAccount::isDeleted)
        }

    override fun observeTotals(): Flow<BalanceTotals> =
        combine(
            dao.observeAccounts(),
            dao.observeEvents(),
            settingsDao.getSettingsFlow(),
            clock
        ) { accounts, events, settings, now ->
            BalanceLedgerEngine.totals(
                deriveAccounts(accounts, events, now),
                includeStale = settings?.includeStaleBalancesInTotal != false
            )
        }

    override fun observeUnassignedEvents(): Flow<List<BalanceEvent>> =
        dao.observeUnassignedEvents().map { events -> events.map(BalanceEventEntity::toDomain) }

    override fun observeHistory(accountId: Long): Flow<List<BalanceEvent>> =
        dao.observeHistory(accountId).map { events -> events.map(BalanceEventEntity::toDomain) }

    override suspend fun ingest(events: List<ParsedBalanceEvent>, fullSync: Boolean): Int {
        return database.withTransaction {
            var unassignedCount = 0
            val existingAccounts = dao.getAllAccounts().toMutableList()
            val existingHashes = if (fullSync) dao.getUnsuppressedHashes().toSet() else emptySet()
            val receivedHashes = if (fullSync) events.mapTo(mutableSetOf()) { it.bodyHash } else emptySet()
            val tombstones = dao.getTombstoneKeys().toSet()
            val existingDomainAccounts = existingAccounts
                .mapTo(mutableListOf()) { it.toDomain() }

            events.sortedBy(ParsedBalanceEvent::smsTimestamp).forEach { incoming ->
                if (dao.eventCountForHash(incoming.bodyHash) > 0) return@forEach
                val bank = incoming.bankName
                val bankKey = bank?.let(BalanceAccountMatcher::canonicalBankKey)
                val accountDigits = incoming.accountNumberFull?.filter(Char::isDigit)
                val last4 = incoming.maskedLast4?.filter(Char::isDigit)?.takeLast(4)
                    ?.takeIf { it.length >= 3 }
                    ?: accountDigits?.takeLast(4)?.takeIf { it.length >= 3 }
                val keys = tombstoneKeys(
                    bankKey,
                    accountDigits,
                    last4
                )
                if (keys.any(tombstones::contains)) return@forEach

                val matching = BalanceAccountMatcher.match(
                    accounts = existingDomainAccounts,
                    bankName = bank,
                    fullAccountNumber = accountDigits,
                    maskedLast4 = incoming.maskedLast4
                )
                var account = when (matching) {
                    is BalanceAccountMatch.Existing ->
                        existingAccounts.firstOrNull { it.id == matching.accountId }
                    BalanceAccountMatch.CreateNew,
                    BalanceAccountMatch.Unassigned -> null
                }
                if (matching == BalanceAccountMatch.CreateNew && bank != null) {
                    val suffix = last4?.let { " · ending $it" }.orEmpty()
                    val newAccountId = dao.insertAccount(
                        BalanceAccountEntity(
                            bankName = bank,
                            accountType = BalanceAccountType.BANK.name,
                            accountNumberFull = accountDigits,
                            maskedLast4 = last4,
                            displayName = bank + suffix,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    account = dao.getAccount(newAccountId)
                    if (account != null) {
                        existingAccounts.add(account)
                        existingDomainAccounts.add(account.toDomain())
                    }
                }

                val currentEffectiveAt = account?.let { matched ->
                    dao.getHistory(matched.id)
                        .asSequence()
                        .filter { !it.isSuppressed }
                        .maxWithOrNull(compareBy<BalanceEventEntity> { it.effectiveAt }.thenBy { it.id })
                        ?.effectiveAt
                }
                if (currentEffectiveAt != null && incoming.smsTimestamp <= currentEffectiveAt) {
                    return@forEach
                }

                val previousEvent = account?.let { matched ->
                    dao.getHistory(matched.id)
                        .asSequence()
                        .filter { !it.isSuppressed && it.smsTimestamp < incoming.smsTimestamp }
                        .maxByOrNull(BalanceEventEntity::smsTimestamp)
                }
                val suspicious = previousEvent?.let {
                    differsByMoreThanTenTimes(it.balancePaise, incoming.balancePaise)
                } ?: false
                val insertedId = dao.insertEventIgnore(
                    BalanceEventEntity(
                        accountId = account?.id,
                        balancePaise = incoming.balancePaise,
                        smsTimestamp = incoming.smsTimestamp,
                        effectiveAt = incoming.smsTimestamp,
                        source = "SMS",
                        smsId = incoming.smsId,
                        senderId = incoming.senderId,
                        bodyHash = incoming.bodyHash,
                        rawSnippet = incoming.rawSnippet,
                        createdAt = System.currentTimeMillis(),
                        needsCheck = suspicious
                    )
                )
                if (insertedId > 0L && account == null) unassignedCount++
            }

            if (fullSync) {
                (existingHashes - receivedHashes).forEach { hash ->
                    dao.deleteUnsuppressedByHash(hash)
                }
            }
            unassignedCount
        }
    }

    override suspend fun setEventSuppressed(eventId: Long, suppressed: Boolean) {
        dao.setSuppressed(eventId, suppressed)
    }

    override suspend fun suppressAllUnassigned(): List<Long> {
        val eventIds = dao.getUnassignedIds()
        dao.suppressAllUnassigned()
        return eventIds
    }

    override suspend fun restoreSuppressed(eventIds: List<Long>) {
        if (eventIds.isNotEmpty()) dao.restoreSuppressed(eventIds)
    }

    override suspend fun assignEvent(eventId: Long, accountId: Long) {
        val account = dao.getAccount(accountId)
            ?: throw IllegalArgumentException("Account $accountId does not exist.")
        require(!account.isDeleted) { "Cannot assign a balance event to a deleted account." }
        dao.assignEvent(eventId, accountId)
    }

    override suspend fun setAccountIgnored(accountId: Long, ignored: Boolean) {
        val account = dao.getAccount(accountId)
            ?: throw IllegalArgumentException("Account $accountId does not exist.")
        dao.updateAccount(account.copy(isIgnored = ignored))
    }

    override suspend fun deleteAccount(accountId: Long) {
        database.withTransaction {
            val account = dao.getAccount(accountId)
                ?: throw IllegalArgumentException("Account $accountId does not exist.")
            val deletedAt = System.currentTimeMillis()
            accountTombstoneKeys(account).forEach { key ->
                dao.putTombstone(AccountTombstoneEntity(key, deletedAt))
            }
            dao.setAccountDeleted(accountId, true)
        }
    }

    override suspend fun restoreAccount(accountId: Long) {
        database.withTransaction {
            val account = dao.getAccount(accountId)
                ?: throw IllegalArgumentException("Account $accountId does not exist.")
            dao.setAccountDeleted(accountId, false)
            val keys = accountTombstoneKeys(account)
            val otherDeletedKeys = dao.getAllAccounts()
                .asSequence()
                .filter { it.id != accountId && it.isDeleted }
                .flatMap { accountTombstoneKeys(it).asSequence() }
                .toSet()
            dao.removeTombstones(keys.filterNot(otherDeletedKeys::contains))
        }
    }

    override suspend fun createAccount(
        bankName: String,
        accountType: BalanceAccountType,
        accountNumberFull: String?,
        maskedLast4: String?,
        displayName: String
    ): Long {
        require(bankName.isNotBlank()) { "Bank name is required." }
        return database.withTransaction {
            val last4 = maskedLast4?.filter(Char::isDigit)?.takeLast(4)
                ?: accountNumberFull?.filter(Char::isDigit)?.takeLast(4)
            val id = dao.insertAccount(
                BalanceAccountEntity(
                    bankName = bankName.trim(),
                    accountType = accountType.name,
                    accountNumberFull = accountNumberFull?.filter(Char::isDigit)?.takeIf(String::isNotBlank),
                    maskedLast4 = last4?.takeIf { it.length >= 3 },
                    displayName = displayName.ifBlank { bankName.trim() },
                    createdAt = System.currentTimeMillis()
                )
            )
            if (id < 0L) error("Could not create balance account.")
            id
        }
    }

    override suspend fun editBalance(
        accountId: Long,
        amountPaise: Long,
        displayName: String?
    ) {
        database.withTransaction {
            val account = dao.getAccount(accountId)
                ?: throw IllegalArgumentException("Account $accountId does not exist.")
            displayName?.takeIf(String::isNotBlank)?.let {
                dao.updateAccount(account.copy(displayName = it.trim()))
            }
            val now = System.currentTimeMillis()
            dao.insertEventIgnore(
                BalanceEventEntity(
                    accountId = accountId,
                    balancePaise = amountPaise,
                    smsTimestamp = now,
                    effectiveAt = now,
                    source = "MANUAL",
                    smsId = "",
                    senderId = "",
                    bodyHash = "manual-$accountId-$now-${amountPaise}",
                    rawSnippet = null,
                    createdAt = now
                )
            )
        }
    }

    private fun deriveAccounts(
        accounts: List<BalanceAccountEntity>,
        events: List<BalanceEventEntity>,
        now: Long
    ): List<BalanceAccount> = accounts.map { entity ->
        val history = BalanceLedgerEngine.currentEvent(
            events.asSequence()
                .filter { it.accountId == entity.id }
                .map(BalanceEventEntity::toDomain)
                .toList()
        )
        val age = history?.let { (now - it.effectiveAt).coerceAtLeast(0L) }
        entity.toDomain().copy(
            currentEvent = history,
            isStale = age != null && age > BalanceLedgerEngine.STALE_BALANCE_MILLIS,
            needsCheck = history?.needsCheck == true
        )
    }

    private fun accountMatchKeys(account: BalanceAccountEntity): List<String> {
        val bank = BalanceAccountMatcher.canonicalBankKey(account.bankName)
        val digits = account.accountNumberFull?.filter(Char::isDigit)
        val last4 = account.maskedLast4?.filter(Char::isDigit)?.takeLast(4)
            ?.takeIf { it.length >= 3 }
            ?: digits?.takeLast(4)?.takeIf { it.length >= 3 }
        return buildList {
            if (!digits.isNullOrBlank()) add(fullMatchKey(bank, digits))
            if (!last4.isNullOrBlank()) add(last4MatchKey(bank, last4))
        }
    }

    private fun tombstoneKeys(
        bankKey: String?,
        full: String?,
        last4: String?
    ): List<String> =
        buildList {
            if (bankKey != null && full != null) add(fullMatchKey(bankKey, full))
            if (bankKey != null && last4 != null) add(last4MatchKey(bankKey, last4))
            if (bankKey != null && full == null && last4 == null) add(bankMatchKey(bankKey))
        }

    private fun accountTombstoneKeys(account: BalanceAccountEntity): List<String> =
        accountMatchKeys(account).ifEmpty {
            listOf(bankMatchKey(BalanceAccountMatcher.canonicalBankKey(account.bankName)))
        }

    private fun fullMatchKey(bank: String, digits: String) = "FULL:$bank:$digits"
    private fun last4MatchKey(bank: String, last4: String) = "LAST4:$bank:$last4"
    private fun bankMatchKey(bank: String) = "BANK:$bank"

    private fun differsByMoreThanTenTimes(previous: Long, current: Long): Boolean {
        if (previous <= 0L || current <= 0L) return false
        val oldValue = BigInteger.valueOf(previous)
        val newValue = BigInteger.valueOf(current)
        val factor = BigInteger.TEN
        return newValue > oldValue * factor || oldValue > newValue * factor
    }
}
