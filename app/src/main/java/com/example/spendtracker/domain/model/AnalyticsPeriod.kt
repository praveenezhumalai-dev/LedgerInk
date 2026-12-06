package com.example.spendtracker.domain.model

enum class AnalyticsPeriod(
    val label: String,
    val chartDescription: String
) {
    WEEK("WEEK", "THIS WEEK · SPENDING BY DAY"),
    MONTH("MONTH", "THIS MONTH · SPENDING BY WEEK"),
    YEAR("YEAR", "THIS YEAR · SPENDING BY MONTH")
}

data class AnalyticsChartPoint(
    val label: String,
    val value: Double,
    val isHighlighted: Boolean = false
)
