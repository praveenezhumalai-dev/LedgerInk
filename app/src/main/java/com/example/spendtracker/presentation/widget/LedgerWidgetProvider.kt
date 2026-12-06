package com.example.spendtracker.presentation.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.spendtracker.MainActivity
import com.example.spendtracker.R
import com.example.spendtracker.core.di.LedgerWidgetEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LedgerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val repository = EntryPointAccessors.fromApplication(
            context.applicationContext,
            LedgerWidgetEntryPoint::class.java
        ).repository()

        CoroutineScope(Dispatchers.IO).launch {
            val transactions = repository.getAllTransactions()
            val totalIncome = transactions.filter { it.type.isCredit && it.isVerified }.sumOf { it.amount }
            val totalExpense = transactions.filter { it.type.isDebit && it.isVerified }.sumOf { it.amount }
            val net = totalIncome - totalExpense

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_ledger_eink)
                views.setTextViewText(
                    R.id.widget_net_balance,
                    com.example.spendtracker.core.format.MoneyFormatter.format(net)
                )
                views.setTextViewText(
                    R.id.widget_income,
                    "Income: +${com.example.spendtracker.core.format.MoneyFormatter.format(totalIncome)}"
                )
                views.setTextViewText(
                    R.id.widget_expense,
                    "Spent: -${com.example.spendtracker.core.format.MoneyFormatter.format(totalExpense)}"
                )

                // Open App on Add
                val addIntent = Intent(context, MainActivity::class.java).apply {
                    putExtra("NAV_TARGET", "add_entry")
                }
                val addPendingIntent = PendingIntent.getActivity(
                    context, 0, addIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_btn_add, addPendingIntent)

                // Open App on Voice
                val voiceIntent = Intent(context, MainActivity::class.java).apply {
                    putExtra("START_VOICE", true)
                }
                val voicePendingIntent = PendingIntent.getActivity(
                    context, 1, voiceIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_btn_voice, voicePendingIntent)

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
