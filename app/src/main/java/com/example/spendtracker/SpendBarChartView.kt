package com.example.spendtracker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import java.util.Locale

data class DaySpend(
    val dayLabel: String,       // e.g. "Mon", "Tue"
    val dateLabel: String,      // e.g. "14 Nov"
    val spent: Double,
    val income: Double = 0.0,
    val isToday: Boolean = false
)

class SpendBarChartView(context: Context) : View(context) {

    private val dataPoints = mutableListOf<DaySpend>()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1f)
        color = Color.parseColor("#E2E8F0")
    }

    private val avgLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.5f)
        color = Color.parseColor("#F59E0B") // Amber
        pathEffect = DashPathEffect(floatArrayOf(dp(4f), dp(4f)), 0f)
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textSize = dp(11f)
        textAlign = Paint.Align.CENTER
    }

    private val smallTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textSize = dp(9.5f)
        textAlign = Paint.Align.CENTER
    }

    private val barRect = RectF()

    fun setData(points: List<DaySpend>) {
        dataPoints.clear()
        dataPoints.addAll(points)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val desiredHeight = dp(190f).toInt()
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val paddingLeft = dp(12f)
        val paddingRight = dp(12f)
        val paddingTop = dp(24f)
        val paddingBottom = dp(28f)

        val chartWidth = w - paddingLeft - paddingRight
        val chartHeight = h - paddingTop - paddingBottom
        if (chartWidth <= 0 || chartHeight <= 0) return

        if (dataPoints.isEmpty() || dataPoints.all { it.spent == 0.0 && it.income == 0.0 }) {
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("No spending activity in this period", w / 2f, h / 2f, textPaint)
            return
        }

        val maxSpent = dataPoints.maxOfOrNull { it.spent }?.coerceAtLeast(100.0) ?: 100.0
        val avgSpent = dataPoints.map { it.spent }.average()

        // Draw baseline
        val baselineY = paddingTop + chartHeight
        canvas.drawLine(paddingLeft, baselineY, paddingLeft + chartWidth, baselineY, gridPaint)

        // Draw 50% gridline
        val midY = paddingTop + (chartHeight / 2f)
        canvas.drawLine(paddingLeft, midY, paddingLeft + chartWidth, midY, gridPaint)

        // Draw average line
        if (avgSpent > 0) {
            val avgRatio = (avgSpent / maxSpent).toFloat().coerceIn(0f, 1f)
            val avgY = baselineY - (chartHeight * avgRatio)
            canvas.drawLine(paddingLeft, avgY, paddingLeft + chartWidth, avgY, avgLinePaint)

            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.color = Color.parseColor("#D97706")
            canvas.drawText("Avg: ${formatCompactMoney(avgSpent)}", paddingLeft + chartWidth - dp(4f), avgY - dp(3f), textPaint)
        }

        // Draw Bars
        val count = dataPoints.size
        val slotWidth = chartWidth / count
        val barWidth = (slotWidth * 0.55f).coerceAtMost(dp(36f))

        for (i in 0 until count) {
            val item = dataPoints[i]
            val slotCenterX = paddingLeft + (i * slotWidth) + (slotWidth / 2f)

            val left = slotCenterX - (barWidth / 2f)
            val right = slotCenterX + (barWidth / 2f)

            val ratio = if (maxSpent > 0) (item.spent / maxSpent).toFloat().coerceIn(0f, 1f) else 0f
            val barHeight = chartHeight * ratio

            val top = if (item.spent > 0) (baselineY - barHeight).coerceAtMost(baselineY - dp(4f)) else baselineY
            val bottom = baselineY

            // Color bar: Highlight today or highest spend day
            val isPeak = item.spent == maxSpent && item.spent > 0
            if (item.isToday) {
                barPaint.color = Color.parseColor("#2563EB") // Vivid Primary Blue
            } else if (isPeak) {
                barPaint.color = Color.parseColor("#4F46E5") // Indigo Peak
            } else if (item.spent > 0) {
                barPaint.color = Color.parseColor("#93C5FD") // Soft Sky Blue
            } else {
                barPaint.color = Color.parseColor("#E2E8F0") // Empty / Zero
            }

            barRect.set(left, top, right, bottom)
            val cornerRadius = dp(5f)
            canvas.drawRoundRect(barRect, cornerRadius, cornerRadius, barPaint)

            // Value label above bar
            if (item.spent > 0) {
                smallTextPaint.color = if (item.isToday || isPeak) Color.parseColor("#1E293B") else Color.parseColor("#64748B")
                canvas.drawText(formatCompactMoney(item.spent), slotCenterX, top - dp(4f), smallTextPaint)
            }

            // Day label below bar
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.color = if (item.isToday) Color.parseColor("#2563EB") else Color.parseColor("#475569")
            canvas.drawText(item.dayLabel, slotCenterX, baselineY + dp(14f), textPaint)

            // Date label below day label
            canvas.drawText(item.dateLabel, slotCenterX, baselineY + dp(24f), smallTextPaint)
        }
    }

    private fun formatCompactMoney(amount: Double): String {
        return if (amount >= 1000) {
            val k = amount / 1000.0
            String.format(Locale.getDefault(), "₹%.1fk", k)
        } else {
            "₹${amount.toInt()}"
        }
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
