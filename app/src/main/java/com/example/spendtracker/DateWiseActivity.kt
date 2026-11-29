package com.example.spendtracker

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.json.JSONArray

private const val PREFERENCES_NAME = "spend_tracker"
private const val TRANSACTIONS_KEY = "transactions"

class DateWiseActivity : Activity() {

    private val transactions = mutableListOf<Transaction>()
    private var selectedCategoryFilter: String = "All"

    private lateinit var contentLayout: LinearLayout
    private lateinit var filterContainer: LinearLayout
    private lateinit var analysisContainer: LinearLayout
    private lateinit var transactionsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadTransactions()
        buildUi()
        render()
    }

    private fun buildUi() {
        val rootScrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#F8FAFC"))
        }

        contentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }
        rootScrollView.addView(contentLayout)
        setContentView(rootScrollView)

        // Top Navigation Bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }

        val backButton = Button(this).apply {
            text = "← Back"
            textSize = 14f
            setTextColor(Color.parseColor("#2563EB"))
            background = cardBackground(Color.WHITE, Color.parseColor("#CBD5E1"), 8f)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener { finish() }
        }
        topBar.addView(backButton)

        val headerTextLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        headerTextLayout.addView(text("Date-wise Transactions", 22f, true, Color.parseColor("#0F172A")))
        headerTextLayout.addView(text("All entries with date, UPI/bank & category", 13f, false, Color.parseColor("#64748B")))
        topBar.addView(headerTextLayout)
        contentLayout.addView(topBar)

        // Category Analysis Section
        analysisContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(12))
        }
        contentLayout.addView(analysisContainer)

        // Filter Bar (Horizontal scroll of categories)
        contentLayout.addView(text("Filter by Category", 16f, true, Color.parseColor("#0F172A")).apply {
            setPadding(0, dp(6), 0, dp(8))
        })
        val filterScrollView = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, 0, 0, dp(12))
        }
        filterContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        filterScrollView.addView(filterContainer)
        contentLayout.addView(filterScrollView)

        // Transactions Container
        transactionsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        contentLayout.addView(transactionsContainer)
    }

    private fun render() {
        renderAnalysis()
        renderFilters()
        renderTransactions()
    }

    private fun renderAnalysis() {
        analysisContainer.removeAllViews()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground(Color.WHITE, Color.parseColor("#E2E8F0"), 12f)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
        }

        card.addView(text("📊 Category Spending Analysis", 17f, true, Color.parseColor("#0F172A")).apply {
            setPadding(0, 0, 0, dp(8))
        })

        val expenseList = transactions.filterNot { it.isIncome }
        val totalSpent = expenseList.sumOf { it.amount }

        if (expenseList.isEmpty()) {
            card.addView(text("No expenses recorded yet to analyze.", 13f, false, Color.parseColor("#64748B")))
            analysisContainer.addView(card)
            return
        }

        card.addView(text("Total Spent: ${money(totalSpent)} across ${expenseList.size} transactions", 14f, false, Color.parseColor("#475569")).apply {
            setPadding(0, 0, 0, dp(10))
        })

        // Group by category
        val categoryBreakdown = expenseList.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } to list.size }
            .toList()
            .sortedByDescending { it.second.first }

        categoryBreakdown.forEach { (cat, data) ->
            val (amount, count) = data
            val emoji = TransactionAnalyzer.getCategoryEmoji(cat)
            val percentage = if (totalSpent > 0) ((amount / totalSpent) * 100).toInt() else 0

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(4), 0, dp(4))
            }

            val label = TextView(this).apply {
                text = "$emoji $cat ($count)"
                textSize = 14f
                setTextColor(Color.parseColor("#1E293B"))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val amountView = TextView(this).apply {
                text = "${money(amount)}  ($percentage%)"
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor("#DC2626"))
            }

            row.addView(label)
            row.addView(amountView)
            card.addView(row)
        }

        analysisContainer.addView(card)
    }

    private fun renderFilters() {
        filterContainer.removeAllViews()

        val allCategories = mutableListOf("All")
        val activeCategories = transactions.map { it.category }.distinct().sorted()
        allCategories.addAll(activeCategories)

        allCategories.forEach { category ->
            val isSelected = category == selectedCategoryFilter
            val emoji = if (category == "All") "🔍" else TransactionAnalyzer.getCategoryEmoji(category)
            val chip = Button(this).apply {
                text = "$emoji $category"
                textSize = 13f
                isAllCaps = false
                if (isSelected) {
                    setTextColor(Color.WHITE)
                    background = cardBackground(Color.parseColor("#2563EB"), Color.parseColor("#1D4ED8"), 20f)
                } else {
                    setTextColor(Color.parseColor("#334155"))
                    background = cardBackground(Color.parseColor("#F1F5F9"), Color.parseColor("#CBD5E1"), 20f)
                }
                setPadding(dp(14), dp(4), dp(14), dp(4))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(36)
                ).apply {
                    rightMargin = dp(8)
                }
                setOnClickListener {
                    selectedCategoryFilter = category
                    renderFilters()
                    renderTransactions()
                }
            }
            filterContainer.addView(chip)
        }
    }

    private fun renderTransactions() {
        transactionsContainer.removeAllViews()

        val filtered = if (selectedCategoryFilter == "All") {
            transactions
        } else {
            transactions.filter { it.category == selectedCategoryFilter }
        }

        if (filtered.isEmpty()) {
            val emptyCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = cardBackground(Color.WHITE, Color.parseColor("#E2E8F0"), 12f)
                setPadding(dp(24), dp(32), dp(24), dp(32))
            }
            emptyCard.addView(text("No transactions found", 16f, true, Color.parseColor("#64748B")))
            emptyCard.addView(text("Try choosing another category or scan your SMS inbox.", 13f, false, Color.parseColor("#94A3B8")))
            transactionsContainer.addView(emptyCard)
            return
        }

        // Group transactions date-wise (by calendar day)
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())

        val grouped = filtered.sortedByDescending { it.dateMillis }.groupBy { entry ->
            formatDateHeader(entry.dateMillis)
        }

        grouped.forEach { (dateHeader, entriesForDate) ->
            // Date Header
            val daySpent = entriesForDate.filterNot { it.isIncome }.sumOf { it.amount }
            val dayIncome = entriesForDate.filter { it.isIncome }.sumOf { it.amount }

            val headerCard = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(14), dp(4), dp(6))
            }
            val titleView = text("📅 $dateHeader", 16f, true, Color.parseColor("#0F172A")).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val summaryText = buildString {
                if (daySpent > 0) append("Spent: ${money(daySpent)}")
                if (dayIncome > 0) {
                    if (isNotEmpty()) append("  |  ")
                    append("Income: +${money(dayIncome)}")
                }
            }
            val summaryView = text(summaryText, 12f, true, Color.parseColor("#475569"))
            headerCard.addView(titleView)
            headerCard.addView(summaryView)
            transactionsContainer.addView(headerCard)

            // Items for this date
            entriesForDate.forEach { entry ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = cardBackground(Color.WHITE, Color.parseColor("#E2E8F0"), 10f)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(8)
                    }
                }

                // Top row: Category Badge & Amount
                val topRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                val emoji = TransactionAnalyzer.getCategoryEmoji(entry.category)
                val categoryBadge = TextView(this).apply {
                    text = "$emoji ${entry.category}"
                    textSize = 13f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(Color.parseColor("#1E293B"))
                    background = cardBackground(Color.parseColor("#F1F5F9"), Color.parseColor("#CBD5E1"), 6f)
                    setPadding(dp(8), dp(3), dp(8), dp(3))
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }

                val sign = if (entry.isIncome) "+" else "−"
                val amountColor = if (entry.isIncome) Color.parseColor("#16A34A") else Color.parseColor("#DC2626")
                val amountText = TextView(this).apply {
                    text = "$sign${money(entry.amount)}"
                    textSize = 16f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(amountColor)
                }

                topRow.addView(categoryBadge)
                topRow.addView(amountText)
                card.addView(topRow)

                // Middle row: Person / Merchant / Bank
                val partyName = if (entry.party.isNotBlank()) entry.party else "Self / Unspecified"
                val partyRow = text("👤 $partyName", 14f, true, Color.parseColor("#334155")).apply {
                    setPadding(0, dp(6), 0, dp(2))
                }
                card.addView(partyRow)

                // Bottom row: Time, Payment Mode & Source + Delete action
                val bottomRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(2), 0, 0)
                }

                val timeStr = timeFormat.format(Date(entry.dateMillis))
                val modeStr = entry.paymentMode.ifBlank { "UPI" }
                val metaView = text("🕒 $timeStr  ·  💳 $modeStr  ·  ${entry.source}", 12f, false, Color.parseColor("#64748B")).apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }

                val deleteBtn = TextView(this).apply {
                    text = "✕ Delete"
                    textSize = 11f
                    setTextColor(Color.parseColor("#94A3B8"))
                    setPadding(dp(6), dp(2), dp(6), dp(2))
                    setOnClickListener {
                        confirmDeleteTransaction(entry)
                    }
                }

                bottomRow.addView(metaView)
                bottomRow.addView(deleteBtn)
                card.addView(bottomRow)

                transactionsContainer.addView(card)
            }
        }
    }

    private fun formatDateHeader(millis: Long): String {
        val entryCal = Calendar.getInstance().apply { timeInMillis = millis }
        val nowCal = Calendar.getInstance()

        val isSameDay = entryCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                entryCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
        if (isSameDay) return "Today"

        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val isYesterday = entryCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
                entryCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR)
        if (isYesterday) return "Yesterday"

        val fmt = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    private fun confirmDeleteTransaction(entry: Transaction) {
        AlertDialog.Builder(this)
            .setTitle("Delete transaction?")
            .setMessage("Remove this entry of ${money(entry.amount)} (${entry.category})?")
            .setPositiveButton("Delete") { _, _ ->
                transactions.removeAll { it.id == entry.id }
                saveTransactions()
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadTransactions() {
        transactions.clear()
        val stored = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .getString(TRANSACTIONS_KEY, "[]") ?: "[]"
        val records = JSONArray(stored)
        for (index in 0 until records.length()) {
            val record = records.optJSONObject(index) ?: continue
            transactions.add(Transaction.fromJson(record))
        }
    }

    private fun saveTransactions() {
        val records = JSONArray()
        transactions.forEach { records.put(it.toJson()) }
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .edit()
            .putString(TRANSACTIONS_KEY, records.toString())
            .apply()
    }

    private fun text(value: String, size: Float, bold: Boolean = false, color: Int = Color.BLACK) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun cardBackground(bgColor: Int, strokeColor: Int, cornerRadiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(bgColor)
            cornerRadius = dp(cornerRadiusDp.toInt()).toFloat()
            setStroke(dp(1), strokeColor)
        }
    }

    private fun money(amount: Double): String =
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(amount)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
