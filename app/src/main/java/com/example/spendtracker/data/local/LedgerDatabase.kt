package com.example.spendtracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.spendtracker.data.local.dao.ReviewQueueDao
import com.example.spendtracker.data.local.dao.TransactionDao
import com.example.spendtracker.data.local.dao.UserSettingsDao
import com.example.spendtracker.data.local.entity.ReviewQueueEntity
import com.example.spendtracker.data.local.entity.TransactionEntity
import com.example.spendtracker.data.local.entity.UserSettingsEntity

@Database(
    entities = [
        TransactionEntity::class,
        ReviewQueueEntity::class,
        UserSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LedgerDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun reviewQueueDao(): ReviewQueueDao
    abstract fun userSettingsDao(): UserSettingsDao

    companion object {
        const val DATABASE_NAME = "ledger_ink.db"
    }
}
