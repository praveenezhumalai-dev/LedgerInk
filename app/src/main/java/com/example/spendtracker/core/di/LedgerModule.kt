package com.example.spendtracker.core.di

import android.content.Context
import androidx.room.Room
import com.example.spendtracker.data.local.LedgerDatabase
import com.example.spendtracker.data.repository.LedgerRepositoryImpl
import com.example.spendtracker.data.repository.BalanceRepositoryImpl
import com.example.spendtracker.data.repository.DebtRepositoryImpl
import com.example.spendtracker.domain.repository.LedgerRepository
import com.example.spendtracker.domain.repository.BalanceRepository
import com.example.spendtracker.domain.repository.DebtRepository
import com.example.spendtracker.domain.usecase.AddTransactionUseCase
import com.example.spendtracker.domain.usecase.ProcessSmsUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.EntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LedgerModule {

    @Provides
    @Singleton
    fun provideLedgerDatabase(@ApplicationContext context: Context): LedgerDatabase =
        Room.databaseBuilder(context, LedgerDatabase::class.java, LedgerDatabase.DATABASE_NAME)
            .addMigrations(
                LedgerDatabase.MIGRATION_1_2,
                LedgerDatabase.MIGRATION_2_3,
                LedgerDatabase.MIGRATION_3_4,
                LedgerDatabase.MIGRATION_4_5,
                LedgerDatabase.MIGRATION_5_6,
                LedgerDatabase.MIGRATION_6_7,
                LedgerDatabase.MIGRATION_7_8,
                LedgerDatabase.MIGRATION_8_9,
                LedgerDatabase.MIGRATION_9_10,
                LedgerDatabase.MIGRATION_10_11,
                LedgerDatabase.MIGRATION_11_12,
                LedgerDatabase.MIGRATION_12_13,
                LedgerDatabase.MIGRATION_13_14,
                LedgerDatabase.MIGRATION_14_15,
                LedgerDatabase.MIGRATION_15_16,
                LedgerDatabase.MIGRATION_16_17,
                LedgerDatabase.MIGRATION_17_18,
                LedgerDatabase.MIGRATION_18_19,
                LedgerDatabase.MIGRATION_19_20,
                LedgerDatabase.MIGRATION_20_21,
                LedgerDatabase.MIGRATION_21_22,
                LedgerDatabase.MIGRATION_22_23
            )
            .build()

    @Provides
    fun provideLedgerRepository(database: LedgerDatabase): LedgerRepository =
        LedgerRepositoryImpl(
            transactionDao = database.transactionDao(),
            reviewQueueDao = database.reviewQueueDao(),
            dismissedSmsDao = database.dismissedSmsDao(),
            userSettingsDao = database.userSettingsDao(),
            merchantCategoryMappingDao = database.merchantCategoryMappingDao(),
            transactionRuleDao = database.transactionRuleDao(),
            ruleApplicationUndoDao = database.ruleApplicationUndoDao(),
            database = database
        )

    @Provides
    @Singleton
    fun provideBalanceRepository(database: LedgerDatabase): BalanceRepository =
        BalanceRepositoryImpl(
            dao = database.balanceDao(),
            settingsDao = database.userSettingsDao(),
            database = database
        )

    @Provides
    fun provideDebtRepository(database: LedgerDatabase): DebtRepository =
        DebtRepositoryImpl(
            debtRecordDao = database.debtRecordDao(),
            debtPaymentDao = database.debtPaymentDao(),
            database = database
        )

    @Provides
    fun provideAddTransactionUseCase(repository: LedgerRepository) =
        AddTransactionUseCase(repository)

    @Provides
    fun provideProcessSmsUseCase(repository: LedgerRepository) =
        ProcessSmsUseCase(repository)
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LedgerWidgetEntryPoint {
    fun repository(): LedgerRepository
}
