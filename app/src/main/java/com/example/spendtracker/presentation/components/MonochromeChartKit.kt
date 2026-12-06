package com.example.spendtracker.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spendtracker.core.theme.LocalLedgerMonoFontFamily
import com.example.spendtracker.core.format.MoneyFormatter
import com.example.spendtracker.core.theme.LocalIsGenZTheme
import com.example.spendtracker.domain.model.CategoryAllocationEngine
import com.example.spendtracker.domain.model.CategoryAllocationSegment
import com.example.spendtracker.domain.model.CategoryPatternId

private data class ChartPalette(
    val ink: Color,
    val darkGray: Color,
    val gray: Color,
    val lightGray: Color,
    val paper: Color
)

@Composable
private fun chartPalette(): ChartPalette {
    val scheme = MaterialTheme.colorScheme
    if (LocalIsGenZTheme.current) {
        return ChartPalette(
            ink = scheme.primary,
            darkGray = scheme.secondary,
            gray = scheme.tertiary,
            lightGray = scheme.outlineVariant,
            paper = scheme.surface
        )
    }
    return ChartPalette(
        ink = com.example.spendtracker.core.theme.InkBlack,
        darkGray = com.example.spendtracker.core.theme.InkDarkGray,
        gray = com.example.spendtracker.core.theme.InkMediumGray,
        lightGray = com.example.spendtracker.core.theme.InkLightGray,
        paper = com.example.spendtracker.core.theme.InkWhite
    )
}

@Composable
fun StackedBar(
    segments: List<CategoryAllocationSegment>,
    modifier: Modifier = Modifier,
    onSegmentTap: (CategoryAllocationSegment) -> Unit = {},
    onSegmentLongPress: (CategoryAllocationSegment) -> Unit = {}
) {
    val palette = chartPalette()
    val minimumSegmentWidth = with(LocalDensity.current) { 6.dp.toPx().toDouble() }
    val description = segments.joinToString { "${it.label} ${it.percentage.toInt()}%" }
        .ifBlank { "Empty category allocation" }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 40.dp)
            .semantics {
                contentDescription = "Category allocation: $description"
                role = Role.Button
                onClick(label = "Open category allocation") {
                    segments.firstOrNull()?.let(onSegmentTap)
                    true
                }
            }
            .pointerInput(segments) {
                detectTapGestures(
                    onTap = { position ->
                        segmentAt(
                            segments,
                            size.width.toDouble(),
                            position.x.toDouble(),
                            minimumSegmentWidth
                        )
                            ?.let(onSegmentTap)
                    },
                    onLongPress = { position ->
                        segmentAt(
                            segments,
                            size.width.toDouble(),
                            position.x.toDouble(),
                            minimumSegmentWidth
                        )
                            ?.let(onSegmentLongPress)
                    }
                )
            }
    ) {
        if (segments.isEmpty()) {
            val height = 28.dp.toPx()
            drawRect(
                palette.ink,
                topLeft = Offset(0f, (size.height - height) / 2f),
                size = Size(size.width, height),
                style = Stroke(width = 1.dp.toPx())
            )
            return@Canvas
        }
        val widths = CategoryAllocationEngine.allocateWidths(
            totalWidth = size.width.toDouble(),
            values = segments.map { it.amount },
            minimumWidth = 6.dp.toPx().toDouble()
        )
        var left = 0f
        segments.forEachIndexed { index, segment ->
            val width = widths[index].toFloat()
            if (width > 0f) {
                drawPattern(
                    pattern = segment.pattern,
                    left = left,
                    top = (size.height - 28.dp.toPx()) / 2f,
                    width = width,
                    height = 28.dp.toPx(),
                    palette = palette
                )
                drawRect(
                    color = palette.ink,
                    topLeft = Offset(left, (size.height - 28.dp.toPx()) / 2f),
                    size = Size(width, 28.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            left += width
        }
    }
}

@Composable
fun CategoryPatternSwatch(
    pattern: CategoryPatternId,
    modifier: Modifier = Modifier
) {
    val palette = chartPalette()
    Canvas(modifier = modifier.size(12.dp)) {
        drawPattern(pattern, 0f, 0f, size.width, size.height, palette)
        drawRect(palette.ink, style = Stroke(width = 1.dp.toPx()))
    }
}

@Composable
fun HorizontalBarRow(
    label: String,
    amount: Double,
    percentage: Double,
    pattern: CategoryPatternId,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {}
) {
    val palette = chartPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 40.dp)
            .pointerInput(label, amount) {
                detectTapGestures(onTap = { onTap() }, onLongPress = { onLongPress() })
            }
            .semantics {
                contentDescription = "$label, ${MoneyFormatter.format(amount)}, ${percentage.toInt()} percent"
                role = Role.Button
                onClick {
                    onTap()
                    true
                }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, modifier = Modifier.weight(0.9f), maxLines = 1)
        Canvas(
            modifier = Modifier
                .weight(1.4f)
                .height(16.dp)
        ) {
            val barWidth = size.width * percentage.toFloat().coerceIn(0f, 1f)
            drawPattern(pattern, 0f, 2.dp.toPx(), barWidth, size.height - 4.dp.toPx(), palette)
            drawRect(
                palette.ink,
                topLeft = Offset(0f, 2.dp.toPx()),
                size = Size(barWidth, size.height - 4.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Text(
            MoneyFormatter.format(amount),
            fontFamily = LocalLedgerMonoFontFamily.current,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
fun GroupedBarPair(
    previous: Double?,
    current: Double,
    maximum: Double,
    modifier: Modifier = Modifier,
    contentDescription: String,
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {}
) {
    val palette = chartPalette()
    Canvas(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .pointerInput(previous, current, maximum) {
                detectTapGestures(onTap = { onTap() }, onLongPress = { onLongPress() })
            }
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
                onClick {
                    onTap()
                    true
                }
            }
    ) {
        val available = size.width
        val barHeight = 10.dp.toPx()
        val gap = 3.dp.toPx()
        val scale = maximum.coerceAtLeast(0.01)
        val previousWidth = (available * ((previous ?: 0.0) / scale)).toFloat().coerceIn(0f, available)
        val currentWidth = (available * (current / scale)).toFloat().coerceIn(0f, available)
        if (previous != null) {
            drawRect(
                palette.paper,
                topLeft = Offset(0f, (size.height - barHeight * 2f - gap) / 2f),
                size = Size(previousWidth, barHeight)
            )
            drawRect(
                palette.ink,
                topLeft = Offset(0f, (size.height - barHeight * 2f - gap) / 2f),
                size = Size(previousWidth, barHeight),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        drawRect(
            palette.ink,
            topLeft = Offset(0f, (size.height + gap) / 2f),
            size = Size(currentWidth, barHeight)
        )
    }
}

@Composable
fun ProgressBarWithOverflow(
    value: Double,
    limit: Double,
    modifier: Modifier = Modifier,
    contentDescription: String = "Budget progress",
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {}
) {
    val palette = chartPalette()
    Canvas(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .pointerInput(value, limit) {
                detectTapGestures(onTap = { onTap() }, onLongPress = { onLongPress() })
            }
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
                onClick {
                    onTap()
                    true
                }
            }
    ) {
        val barHeight = 12.dp.toPx()
        val top = (size.height - barHeight) / 2f
        val ratio = if (limit > 0.0) value.coerceAtLeast(0.0) / limit else 0.0
        val scale = maxOf(1.0, ratio)
        val limitWidth = (size.width / scale).toFloat().coerceIn(0f, size.width)
        drawRect(
            color = palette.paper,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
            style = Stroke(width = 1.dp.toPx())
        )
        if (ratio <= 1.0) {
            drawRect(palette.ink, topLeft = Offset(0f, top), size = Size(size.width * ratio.toFloat(), barHeight))
        } else {
            drawRect(palette.ink, topLeft = Offset(0f, top), size = Size(limitWidth, barHeight))
            drawPattern(
                pattern = CategoryPatternId.DIAGONAL_HATCH,
                left = limitWidth,
                top = top,
                width = size.width - limitWidth,
                height = barHeight,
                palette = palette
            )
            drawRect(
                palette.ink,
                topLeft = Offset(limitWidth, top),
                size = Size(size.width - limitWidth, barHeight),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
fun MiniRing(
    percent: Double,
    modifier: Modifier = Modifier,
    contentDescription: String = "Percentage",
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {}
) {
    val palette = chartPalette()
    Box(
        modifier = modifier
            .size(48.dp)
            .pointerInput(percent) {
                detectTapGestures(onTap = { onTap() }, onLongPress = { onLongPress() })
            }
            .semantics {
                this.contentDescription = "$contentDescription: ${percent.toInt()} percent"
                role = Role.Button
                onClick {
                    onTap()
                    true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(48.dp)) {
            val strokeWidth = 4.dp.toPx()
            val inset = strokeWidth / 2f
            drawArc(
                color = palette.lightGray,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                style = Stroke(strokeWidth)
            )
            drawArc(
                color = palette.ink,
                startAngle = -90f,
                sweepAngle = (percent.coerceIn(0.0, 100.0) * 3.6).toFloat(),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                style = Stroke(strokeWidth)
            )
        }
        Text(
            "${percent.toInt()}%",
            fontFamily = LocalLedgerMonoFontFamily.current,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ChartTooltip(
    title: String,
    amount: Double,
    count: Int,
    modifier: Modifier = Modifier
) {
    val palette = chartPalette()
    val shape = if (LocalIsGenZTheme.current) {
        MaterialTheme.shapes.small
    } else {
        RoundedCornerShape(4.dp)
    }
    Column(
        modifier = modifier
            .background(palette.paper, shape)
            .border(1.dp, palette.ink, shape)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, color = palette.ink)
        Text(
            "${MoneyFormatter.format(amount)} · $count transactions",
            fontFamily = LocalLedgerMonoFontFamily.current,
            fontSize = 11.sp,
            color = palette.ink
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPattern(
    pattern: CategoryPatternId,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    palette: ChartPalette
) {
    val fillColor = when (pattern) {
        CategoryPatternId.SOLID_BLACK -> palette.ink
        CategoryPatternId.SOLID_DARK_GRAY -> palette.darkGray
        CategoryPatternId.DIAGONAL_HATCH -> palette.paper
        CategoryPatternId.SOLID_GRAY -> palette.gray
        CategoryPatternId.DOTS -> palette.paper
        CategoryPatternId.REST -> palette.lightGray
    }
    drawRect(fillColor, topLeft = Offset(left, top), size = Size(width, height))
    if (pattern == CategoryPatternId.DIAGONAL_HATCH) {
        val spacing = 6.dp.toPx()
        val clip = Path().apply {
            addRect(androidx.compose.ui.geometry.Rect(left, top, left + width, top + height))
        }
        drawContext.canvas.save()
        drawContext.canvas.clipPath(clip)
        var start = left - height
        while (start < left + width) {
            drawLine(
                palette.ink,
                Offset(start, top + height),
                Offset(start + height, top),
                strokeWidth = 1.dp.toPx()
            )
            start += spacing
        }
        drawContext.canvas.restore()
    } else if (pattern == CategoryPatternId.DOTS) {
        val spacing = 6.dp.toPx()
        var y = top + spacing / 2f
        while (y < top + height) {
            var x = left + spacing / 2f
            while (x < left + width) {
                drawCircle(palette.ink, radius = 1.dp.toPx(), center = Offset(x, y))
                x += spacing
            }
            y += spacing
        }
    }
}

private fun segmentAt(
    segments: List<CategoryAllocationSegment>,
    totalWidth: Double,
    x: Double,
    minimumWidth: Double
): CategoryAllocationSegment? {
    val widths = CategoryAllocationEngine.allocateWidths(
        totalWidth = totalWidth,
        values = segments.map { it.amount },
        minimumWidth = minimumWidth
    )
    var end = 0.0
    segments.forEachIndexed { index, segment ->
        end += widths[index]
        if (x <= end) return segment
    }
    return segments.lastOrNull()
}
