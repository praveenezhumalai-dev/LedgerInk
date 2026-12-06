package com.example.spendtracker.data.reminder

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.spendtracker.domain.model.DebtRecord
import com.example.spendtracker.domain.model.DebtReminderTiming
import java.util.Calendar
import java.util.concurrent.TimeUnit

object DebtReminderScheduler {
    fun schedule(context: Context, record: DebtRecord) {
        val workManager = WorkManager.getInstance(context)
        val workName = workName(record.id)
        val dueDate = record.dueDate
        if (!record.isReminderEnabled || dueDate == null || record.outstandingAmount <= 0.0) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val reminderDate = when (record.reminderTiming) {
            DebtReminderTiming.ONE_DAY_BEFORE -> addDays(dueDate, -1)
            DebtReminderTiming.THREE_DAYS_BEFORE -> addDays(dueDate, -3)
            DebtReminderTiming.SEVEN_DAYS_BEFORE -> addDays(dueDate, -7)
            DebtReminderTiming.ON_DUE_DATE -> dueDate
            DebtReminderTiming.CUSTOM_DATE -> record.customReminderDate ?: dueDate
        }
        val triggerAt = atNineAm(reminderDate)
        val delayMillis = (triggerAt - System.currentTimeMillis()).coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<DebtReminderWorker>()
            .setInputData(
                Data.Builder()
                    .putLong(DebtReminderWorker.RECORD_ID, record.id)
                    .putString(DebtReminderWorker.PERSON_NAME, record.personName)
                    .putDouble(DebtReminderWorker.AMOUNT, record.outstandingAmount)
                    .putString(DebtReminderWorker.DEBT_TYPE, record.type.name)
                    .putLong(DebtReminderWorker.DUE_DATE, dueDate)
                    .build()
            )
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context, recordId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(recordId))
    }

    private fun workName(recordId: Long) = "debt-reminder-$recordId"

    private fun addDays(timestamp: Long, days: Int): Long =
        Calendar.getInstance().apply {
            timeInMillis = timestamp
            add(Calendar.DAY_OF_YEAR, days)
        }.timeInMillis

    private fun atNineAm(timestamp: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
