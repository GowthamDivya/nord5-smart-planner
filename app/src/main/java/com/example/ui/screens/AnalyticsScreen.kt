package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CategoryBreakdown
import com.example.domain.DayStatPoint
import com.example.ui.MyDayUiState
import com.example.ui.components.AmoledCard
import com.example.ui.components.CategoryBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.categoryColor
import com.example.util.DateTimeUtils

@Composable
fun AnalyticsScreen(
    state: MyDayUiState,
    modifier: Modifier = Modifier
) {
    val analytics = state.analytics

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "INSIGHTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Productivity Analytics",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // KPI Grid (2x2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "TODAY",
                            value = "${(analytics.dailyCompletionRate * 100).toInt()}%",
                            subtitle = "${analytics.completedToday} done • ${analytics.missedToday} missed",
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "WEEKLY RATE",
                            value = "${(analytics.weeklyProductivityRate * 100).toInt()}%",
                            subtitle = "Last 7 days",
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            label = "30-DAY CONSISTENCY",
                            value = "${(analytics.monthlyConsistencyRate * 100).toInt()}%",
                            subtitle = "${analytics.completedLast30} completed",
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "HABIT STREAK",
                            value = "${analytics.overallStreak}d",
                            subtitle = "Best: ${analytics.bestStreak}d",
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Completed vs Missed Ratio Card
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Completed vs missed (30 days)",
                            subtitle = if (analytics.completedLast30 + analytics.missedLast30 == 0) {
                                "Complete activities on your Dashboard to populate trends."
                            } else {
                                "${analytics.completedLast30} completed • ${analytics.missedLast30} missed • ${analytics.skippedLast30} skipped"
                            }
                        )
                        val total = (analytics.completedLast30 + analytics.missedLast30).coerceAtLeast(1)
                        val doneFraction = analytics.completedLast30.toFloat() / total.toFloat()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            if (doneFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(doneFraction.coerceAtLeast(0.02f))
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                            if (1f - doneFraction > 0f && analytics.missedLast30 > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight((1f - doneFraction).coerceAtLeast(0.02f))
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.error)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            LegendDot("Completed", MaterialTheme.colorScheme.primary)
                            LegendDot("Missed", MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // 7-Day Productivity Bar Chart
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Weekly productivity",
                            subtitle = "Completed activities per day (Mon–Sun)",
                            trailing = {
                                Icon(
                                    Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        )
                        WeeklyBarChart(points = analytics.weeklySeries)
                    }
                }
            }

            // 30-Day Consistency Heatmap
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Monthly consistency heatmap",
                            subtitle = "Intensity reflects daily completion percentage"
                        )
                        MonthlyHeatmap(points = analytics.monthlyHeatmap)
                    }
                }
            }

            // Time Spent per Category (Donut + Horizontal Bars)
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionHeader(
                            title = "Daily time by category",
                            subtitle = "Average scheduled allocation per day"
                        )
                        if (analytics.categoryBreakdown.isEmpty()) {
                            Text(
                                text = "Add activities to see your time allocation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                CategoryDonutChart(
                                    breakdown = analytics.categoryBreakdown,
                                    modifier = Modifier.size(116.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    analytics.categoryBreakdown.take(5).forEach { item ->
                                        val tint = categoryColor(item.category)
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = item.category.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${DateTimeUtils.formatHoursDecimal(item.minutesPerDay)} (${(item.share * 100).toInt()}%)",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                                    color = tint
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { item.share },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(50)),
                                                color = tint,
                                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Habit Streaks
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Habit streaks",
                            subtitle = "Consistency across recurring blocks"
                        )
                        analytics.topHabitStreaks.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.activity.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    CategoryBadge(item.activity.categoryEnum)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = if (item.currentStreak > 0) MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${item.currentStreak}d",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    AmoledCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WeeklyBarChart(points: List<DayStatPoint>) {
    val primary = MaterialTheme.colorScheme.primary
    val error = MaterialTheme.colorScheme.error
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val maxVal = (points.maxOfOrNull { maxOf(it.scheduled, it.completed + it.missed) } ?: 1).coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val count = points.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = slotW * 0.42f
            points.forEachIndexed { idx, p ->
                val cx = slotW * idx + slotW / 2f
                // Background slot track
                drawRoundRect(
                    color = track,
                    topLeft = Offset(cx - barW / 2f, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                val compH = (p.completed.toFloat() / maxVal) * size.height
                if (compH > 2f) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(cx - barW / 2f, size.height - compH),
                        size = Size(barW, compH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
                val missH = (p.missed.toFloat() / maxVal) * size.height
                if (missH > 2f) {
                    drawRoundRect(
                        color = error.copy(alpha = 0.7f),
                        topLeft = Offset(cx - barW / 2f, (size.height - compH - missH).coerceAtLeast(0f)),
                        size = Size(barW, missH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            points.forEach { p ->
                Text(
                    text = p.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MonthlyHeatmap(points: List<DayStatPoint>) {
    val primary = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest
    val rows = points.chunked(6)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { rowPoints ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowPoints.forEach { p ->
                    val bg = when {
                        p.rate >= 0.85f -> primary
                        p.rate >= 0.55f -> primary.copy(alpha = 0.68f)
                        p.rate >= 0.25f -> primary.copy(alpha = 0.38f)
                        p.completed > 0 -> primary.copy(alpha = 0.2f)
                        else -> empty
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.4f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = DateTimeUtils.formatDayOfMonth(p.epochDay),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = if (p.rate >= 0.6f) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChart(
    breakdown: List<CategoryBreakdown>,
    modifier: Modifier = Modifier
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Butt)
        drawArc(track, 0f, 360f, false, style = stroke)
        var start = -90f
        breakdown.forEach { item ->
            val sweep = (item.share * 360f).coerceAtLeast(2f)
            drawArc(
                color = categoryColor(item.category),
                startAngle = start,
                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                useCenter = false,
                style = stroke
            )
            start += sweep
        }
    }
}
