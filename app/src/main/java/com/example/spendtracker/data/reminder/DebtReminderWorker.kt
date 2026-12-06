package com.example.spendtracker.data.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.Manifest
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.spendtracker.R
import java.text.NumberFormat
import java.util.Locale

class DebtReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        val personName = inputData.getString(PERSON_NAME) ?: return Result.failure()
        val amount = inputData.getDouble(AMOUNT, -1.0)
        val debtType = inputData.getString(DEBT_TYPE) ?: return Result.failure()
        val dueDate = inputData.getLong(DUE_DATE, -1L)
        if (amount <= 0.0 || dueDate < 0L) return Result.failure()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.failure()
        }

        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Debt reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val amountText = com.example.spendtracker.core.format.MoneyFormatter.format(amount)
        val message = if (debtType == "LENT") {
            "$personName owes you $amountText."
        } else {
            "You owe $personName $amountText."
        }
        val notificationText = "$message ${dueLabel(dueDate)}"
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Reminder")
            .setContentText(notificationText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notificationText))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext)
            .notify(inputData.getLong(RECORD_ID, 0L).toInt(), notification)
        return Result.success()
    }

    private fun dueLabel(dueDate: Long): String {
        val today = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val due = java.util.Calendar.getInstance().apply {
            timeInMillis = dueDate
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val daysUntilDue = (due.timeInMillis - today.timeInMillis) / (24L * 60 * 60 * 1000)
        return when {
            daysUntilDue < 0 -> "Past due."
            daysUntilDue == 0L -> "Due today."
            daysUntilDue == 1L -> "Due tomorrow."
            else -> "Due in $daysUntilDue days."
        }
    }

    companion object {
        const val RECORD_ID = "debt_record_id"
        const val PERSON_NAME = "person_name"
        const val AMOUNT = "amount"
        const val DEBT_TYPE = "debt_type"
        const val DUE_DATE = "due_date"
        private const val CHANNEL_ID = "debt_reminders"
    }
}
