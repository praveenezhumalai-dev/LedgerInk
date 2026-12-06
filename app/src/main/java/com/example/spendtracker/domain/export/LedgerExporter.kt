package com.example.spendtracker.domain.export

import android.content.Context
import com.example.spendtracker.domain.engine.TransactionValidationEngine
import com.example.spendtracker.domain.engine.isCreditCardStatement
import com.example.spendtracker.domain.model.TransactionItem
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LedgerExporter {

    private val DATE_FORMAT = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    private val MONTH_FORMAT = SimpleDateFormat("MMM yyyy", Locale.getDefault())

    fun exportToCsv(context: Context, transactions: List<TransactionItem>): File {
        val validList = transactions.filter {
            it.isVerified &&
                !it.isCreditCardStatement() &&
                TransactionValidationEngine.isValid(it)
        }
        val fileName = "LedgerInk_Export_${System.currentTimeMillis()}.csv"
        val file = File(context.cacheDir, fileName)

        file.bufferedWriter().use { writer ->
            // Header
            writer.write("Date,Amount,Credit/Debit,Category,Merchant,Description,Verification Status,Source,Reference\n")
            for (item in validList) {
                val dateStr = DATE_FORMAT.format(Date(item.dateMillis))
                val typeStr = item.type.name
                val catStr = escapeCsv(item.category.displayName)
                val merchantStr = escapeCsv(item.merchant)
                val descStr = escapeCsv(item.description)
                val statusStr = if (item.isVerified) "Verified" else "Unverified"
                val sourceStr = item.source.name
                val refStr = escapeCsv(item.transactionRef)

                writer.write("$dateStr,${item.amount},$typeStr,$catStr,$merchantStr,$descStr,$statusStr,$sourceStr,$refStr\n")
            }
        }
        return file
    }

    fun exportToExcel(context: Context, transactions: List<TransactionItem>): File {
        val validList = transactions.filter {
            it.isVerified &&
                !it.isCreditCardStatement() &&
                TransactionValidationEngine.isValid(it)
        }
        val workbook = XSSFWorkbook()

        // Cell style helpers
        val headerFont = workbook.createFont().apply {
            bold = true
            color = IndexedColors.BLACK.index
        }
        val headerStyle = workbook.createCellStyle().apply {
            setFont(headerFont)
            fillForegroundColor = IndexedColors.GREY_25_PERCENT.index
            fillPattern = FillPatternType.SOLID_FOREGROUND
        }

        // ================= SHEET 1: TRANSACTIONS =================
        val sheet1 = workbook.createSheet("Transactions")
        val headers1 = listOf("Date", "Amount (₹)", "Credit/Debit", "Category", "Merchant", "Description", "Verification Status", "Source", "Reference ID")
        val headerRow1 = sheet1.createRow(0)
        headers1.forEachIndexed { i, title ->
            val cell = headerRow1.createCell(i)
            cell.setCellValue(title)
            cell.cellStyle = headerStyle
        }

        validList.forEachIndexed { index, item ->
            val row = sheet1.createRow(index + 1)
            row.createCell(0).setCellValue(DATE_FORMAT.format(Date(item.dateMillis)))
            row.createCell(1).setCellValue(item.amount)
            row.createCell(2).setCellValue(item.type.name)
            row.createCell(3).setCellValue(item.category.displayName)
            row.createCell(4).setCellValue(item.merchant)
            row.createCell(5).setCellValue(item.description)
            row.createCell(6).setCellValue(if (item.isVerified) "Verified" else "Unverified")
            row.createCell(7).setCellValue(item.source.name)
            row.createCell(8).setCellValue(item.transactionRef)
        }

        // ================= SHEET 2: MONTHLY SUMMARY =================
        val sheet2 = workbook.createSheet("Monthly Summary")
        val headers2 = listOf("Month", "Total Income (₹)", "Total Expenses (₹)", "Net Balance (₹)", "Total Entries")
        val headerRow2 = sheet2.createRow(0)
        headers2.forEachIndexed { i, title ->
            val cell = headerRow2.createCell(i)
            cell.setCellValue(title)
            cell.cellStyle = headerStyle
        }

        val monthlyGroup = validList.groupBy { MONTH_FORMAT.format(Date(it.dateMillis)) }
        var rowIdx2 = 1
        for ((month, list) in monthlyGroup) {
            val income = list.filter { it.type.isCredit }.sumOf { it.amount }
            val expense = list.filter { it.type.isDebit }.sumOf { it.amount }
            val net = income - expense

            val row = sheet2.createRow(rowIdx2++)
            row.createCell(0).setCellValue(month)
            row.createCell(1).setCellValue(income)
            row.createCell(2).setCellValue(expense)
            row.createCell(3).setCellValue(net)
            row.createCell(4).setCellValue(list.size.toDouble())
        }

        // ================= SHEET 3: CATEGORY SUMMARY =================
        val sheet3 = workbook.createSheet("Category Summary")
        val headers3 = listOf("Category", "Type", "Total Amount (₹)", "Transaction Count")
        val headerRow3 = sheet3.createRow(0)
        headers3.forEachIndexed { i, title ->
            val cell = headerRow3.createCell(i)
            cell.setCellValue(title)
            cell.cellStyle = headerStyle
        }

        val categoryGroup = validList.groupBy { it.category }
        var rowIdx3 = 1
        for ((cat, list) in categoryGroup) {
            val total = list.sumOf { it.amount }
            val isIncome = list.firstOrNull()?.type?.isCredit == true

            val row = sheet3.createRow(rowIdx3++)
            row.createCell(0).setCellValue(cat.displayName)
            row.createCell(1).setCellValue(if (isIncome) "Income" else "Expense")
            row.createCell(2).setCellValue(total)
            row.createCell(3).setCellValue(list.size.toDouble())
        }

        // Auto-size columns
        for (i in headers1.indices) sheet1.autoSizeColumn(i)
        for (i in headers2.indices) sheet2.autoSizeColumn(i)
        for (i in headers3.indices) sheet3.autoSizeColumn(i)

        val outputFile = File(context.cacheDir, "LedgerInk_Workbook_${System.currentTimeMillis()}.xlsx")
        FileOutputStream(outputFile).use { fos ->
            workbook.write(fos)
        }
        workbook.close()
        return outputFile
    }

    private fun escapeCsv(text: String): String {
        return if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            "\"" + text.replace("\"", "\"\"") + "\""
        } else {
            text
        }
    }
}
