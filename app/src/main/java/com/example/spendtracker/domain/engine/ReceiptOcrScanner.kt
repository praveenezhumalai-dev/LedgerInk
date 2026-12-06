package com.example.spendtracker.domain.engine

import android.content.Context
import android.net.Uri
import com.example.spendtracker.domain.model.ConfidenceScore
import com.example.spendtracker.domain.model.TransactionCategory
import com.example.spendtracker.domain.model.TransactionItem
import com.example.spendtracker.domain.model.TransactionSource
import com.example.spendtracker.domain.model.TransactionType
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

data class OcrScanResult(
    val transaction: TransactionItem?,
    val fullText: String,
    val isSuccess: Boolean,
    val feedback: String
)

object ReceiptOcrScanner {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val AMOUNT_PATTERN = Regex("""(?i)(?:total|grand\s*total|amount|amt|net\s*payable|balance|rs\.?|inr|₹)\s*[:#-]?\s*(?:rs\.?|inr|₹)?\s*(\d[\d,]*(?:\.\d{1,2})?)""")
    private val STANDALONE_NUMBER = Regex("""(?i)(?:rs\.?|inr|₹)?\s*(\d+\.\d{2})""")

    suspend fun processReceiptUri(context: Context, uri: Uri): OcrScanResult {
        val image = try {
            withContext(Dispatchers.IO) { InputImage.fromFilePath(context, uri) }
        } catch (error: IOException) {
            return failure("Could not open the selected image: ${error.localizedMessage ?: "file unavailable"}")
        } catch (error: SecurityException) {
            return failure("Permission to read the selected image was denied.")
        }
        return recognize(image)
    }

    private suspend fun recognize(image: InputImage): OcrScanResult =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val rawText = visionText.text
                    val candidate = parseReceiptText(rawText)
                    if (candidate != null) {
                        if (continuation.isActive) continuation.resume(
                            OcrScanResult(
                                transaction = candidate,
                                fullText = rawText,
                                isSuccess = true,
                                feedback = "Extracted: ${com.example.spendtracker.core.format.MoneyFormatter.format(candidate.amount)} from ${candidate.merchant}"
                            )
                        )
                    } else {
                        if (continuation.isActive) continuation.resume(
                            OcrScanResult(
                                transaction = null,
                                fullText = rawText,
                                isSuccess = false,
                                feedback = "Could not find a valid total amount in the receipt."
                            )
                        )
                    }
                }
                .addOnFailureListener { error ->
                    if (continuation.isActive) continuation.resume(
                        OcrScanResult(
                            transaction = null,
                            fullText = "",
                            isSuccess = false,
                            feedback = "OCR scan failed: ${error.localizedMessage ?: "Unknown error"}"
                        )
                    )
                }
        }

    private fun failure(message: String) = OcrScanResult(
        transaction = null,
        fullText = "",
        isSuccess = false,
        feedback = message
    )

    fun parseReceiptText(text: String): TransactionItem? {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return null

        // 1. Merchant Candidate (Usually one of the first 3 lines of a receipt)
        val merchant = lines.take(3).firstOrNull { line ->
            line.length in 3..40 && !line.matches(Regex("""\d+""")) && !line.contains("tax", true)
        } ?: "Store / Merchant"

        // 2. Extract Amount (Search for 'Total' pattern first, then largest currency number)
        var matchedAmount: Double? = null

        // Search lines in reverse (totals are usually at the bottom)
        for (line in lines.reversed()) {
            val totalMatch = AMOUNT_PATTERN.find(line)
            if (totalMatch != null) {
                val numStr = totalMatch.groupValues[1].replace(",", "")
                val amt = numStr.toDoubleOrNull()
                if (amt != null && amt > 0.0) {
                    matchedAmount = amt
                    break
                }
            }
        }

        if (matchedAmount == null) {
            // Fallback: look for standard decimal numbers
            val candidates = lines.mapNotNull { line ->
                STANDALONE_NUMBER.find(line)?.groupValues?.get(1)?.toDoubleOrNull()
            }
            matchedAmount = candidates.maxOrNull()
        }

        if (matchedAmount == null || matchedAmount <= 0.0) return null

        // 3. Deduce Category from receipt text
        val category = StrictSmsClassifier.deduceCategory(text, merchant, isIncome = false)

        return TransactionItem(
            amount = matchedAmount,
            type = TransactionType.DEBIT,
            category = category,
            merchant = merchant,
            description = "Receipt scan: ${text.take(150)}",
            dateMillis = System.currentTimeMillis(),
            source = TransactionSource.OCR_RECEIPT,
            confidence = ConfidenceScore.LIKELY_VALID,
            isVerified = false,
            receiptLineItems = ReceiptLineItemParser.parse(lines)
        )
    }
}
