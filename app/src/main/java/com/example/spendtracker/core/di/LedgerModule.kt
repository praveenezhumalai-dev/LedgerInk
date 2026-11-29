package com.example.spendtracker.core.di

import android.content.Context
import androidx.room.Room
import com.example.spendtracker.data.local.LedgerDatabase
import com.example.spendtracker.data.repository.LedgerRepositoryImpl
import com.example.spendtracker.domain.repository.LedgerRepository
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
            .build()

    @Provides
    fun provideLedgerRepository(database: LedgerDatabase): LedgerRepository =
        LedgerRepositoryImpl(
            transactionDao = database.transactionDao(),
            reviewQueueDao = database.reviewQueueDao(),
            userSettingsDao = database.userSettingsDao()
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
