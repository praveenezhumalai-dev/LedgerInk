package com.example.spendtracker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

data class CategorySlice(
    val category: String,
    val amount: Double,
    val percentage: Float, // 0..100
    val color: Int
)

class CategoryDistributionBarView(context: Context) : View(context) {

    private val slices = mutableListOf<CategorySlice>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val clipPath = Path()
    private val boundsRect = RectF()

    fun setSlices(newSlices: List<CategorySlice>) {
        slices.clear()
        slices.addAll(newSlices)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val desiredHeight = dp(14f).toInt()
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val cornerRadius = h / 2f
        boundsRect.set(0f, 0f, w, h)
        clipPath.reset()
        clipPath.addRoundRect(boundsRect, cornerRadius, cornerRadius, Path.Direction.CW)

        canvas.save()
        canvas.clipPath(clipPath)

        // Draw background
        paint.color = Color.parseColor("#E2E8F0")
        canvas.drawRect(boundsRect, paint)

        if (slices.isEmpty()) {
            canvas.restore()
            return
        }

        var currentX = 0f
        for (slice in slices) {
            val sliceWidth = w * (slice.percentage / 100f)
            paint.color = slice.color
            canvas.drawRect(currentX, 0f, currentX + sliceWidth, h, paint)
            currentX += sliceWidth
        }

        canvas.restore()
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
