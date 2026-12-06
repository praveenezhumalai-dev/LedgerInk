package com.example.spendtracker.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spendtracker.core.theme.LocalLedgerMonoFontFamily
import com.example.spendtracker.core.theme.InkBorder
import com.example.spendtracker.core.theme.InkLightGray
import com.example.spendtracker.domain.model.AnalyticsChartPoint
import java.util.Locale

@Composable
fun EInkPeriodBarChart(
    data: List<AnalyticsChartPoint>,
    modifier: Modifier = Modifier,
    height: Int = 180,
    onPointSelected: ((AnalyticsChartPoint) -> Unit)? = null
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    val maxValue = (data.maxOfOrNull { it.value } ?: 100.0).coerceAtLeast(100.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height.dp)
                .pointerInput(data, onPointSelected) {
                    if (onPointSelected != null) {
                        detectTapGestures { position ->
                            if (data.isNotEmpty() && size.width > 0) {
                                val index = (position.x / size.width * data.size)
                                    .toInt()
                                    .coerceIn(data.indices)
                                onPointSelected(data[index])
                            }
                        }
                    }
                }
        ) {
            val width = size.width
            val canvasHeight = size.height
            val bottomPadding = 30f
            val topPadding = 20f
            val chartHeight = canvasHeight - bottomPadding - topPadding

            // 1. Baseline
            drawLine(
                color = onSurface,
                start = Offset(0f, topPadding + chartHeight),
                end = Offset(width, topPadding + chartHeight),
                strokeWidth = 2f
            )

            // 2. Dashed mid-line
            drawLine(
                color = outlineVariant,
                start = Offset(0f, topPadding + (chartHeight / 2f)),
                end = Offset(width, topPadding + (chartHeight / 2f)),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )

            if (data.isEmpty()) return@Canvas

            val barCount = data.size
            val slotWidth = width / barCount
            val barWidth = (slotWidth * 0.45f).coerceAtMost(36f)

            data.forEachIndexed { index, item ->
                val centerX = (index * slotWidth) + (slotWidth / 2f)
                val barLeft = centerX - (barWidth / 2f)
                val ratio = (item.value / maxValue).toFloat().coerceIn(0f, 1f)
                val barActualHeight = chartHeight * ratio
                val barTop = topPadding + chartHeight - barActualHeight

                // Draw Bar: Outline only or Solid Black for E-Ink feel
                if (item.isHighlighted) {
                    drawRect(
                        color = onSurface,
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, barActualHeight)
                    )
                } else {
                    // Outlined Bar with hatching or outline
                    drawRect(
                        color = onSurface,
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, barActualHeight),
                        style = Stroke(width = 2f)
                    )
                }
            }
        }

        // Labels under bars
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        ) {
            data.forEach { item ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = LocalLedgerMonoFontFamily.current,
                        fontSize = 10.sp,
                        color = if (item.isHighlighted) onSurface else onSurfaceVariant,
                        fontWeight = if (item.isHighlighted) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

data class CategoryShare(
    val categoryName: String,
    val amount: Double,
    val percentage: Float
)

@Composable
fun EInkCategoryHatchedList(
    shares: List<CategoryShare>,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        shares.forEach { share ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCategoryClick(share.categoryName) }
                    .padding(vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = share.categoryName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${com.example.spendtracker.core.format.MoneyFormatter.format(share.amount)} (${String.format(Locale.getDefault(), "%.1f%%", share.percentage)})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = LocalLedgerMonoFontFamily.current,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                EInkProgressBar(progress = share.percentage / 100f, height = 4.dp)
            }
        }
    }
}
