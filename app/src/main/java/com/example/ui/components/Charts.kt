package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Amber600
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Navy900
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue500
import com.example.ui.theme.RoyalBlue700
import com.example.ui.theme.Sky600
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSurfaceVariant

@Composable
fun CategoryBreakdownChart(
    categoryCounts: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val sorted = remember(categoryCounts) {
        categoryCounts.entries.sortedByDescending { it.value }.take(6)
    }
    val total = remember(sorted) { sorted.sumOf { it.value }.coerceAtLeast(1) }
    val palette = listOf(RoyalBlue700, Sky600, Indigo600, Emerald600, Amber600, Navy900)

    var animateStart by remember { mutableStateOf(false) }
    LaunchedEffect(sorted) { animateStart = true }
    val sweepProgress by animateFloatAsState(
        targetValue = if (animateStart) 1f else 0f,
        animationSpec = tween(durationMillis = 650),
        label = "donut_sweep"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Complaints by Category",
                style = MaterialTheme.typography.titleMedium,
                color = Navy900
            )
            Text(
                text = "Distribution across campus departments",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (sorted.isEmpty() || sorted.all { it.value == 0 }) {
                Text(
                    text = "No category metrics available yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        modifier = Modifier.size(132.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(132.dp)) {
                            val strokeWidth = 22.dp.toPx()
                            val diameter = size.minDimension - strokeWidth
                            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                            var startAngle = -90f

                            sorted.forEachIndexed { idx, entry ->
                                val sliceAngle = (entry.value.toFloat() / total.toFloat()) * 360f * sweepProgress
                                drawArc(
                                    color = palette[idx % palette.size],
                                    startAngle = startAngle,
                                    sweepAngle = (sliceAngle - 3f).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = Size(diameter, diameter),
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                                startAngle += sliceAngle
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = sorted.sumOf { it.value }.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Navy900
                            )
                            Text(
                                text = "Total",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sorted.forEachIndexed { idx, entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(palette[idx % palette.size])
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = entry.key,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Navy900,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = "${entry.value}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Navy900
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusVolumeBarChart(
    submittedCount: Int,
    inProgressCount: Int,
    resolvedCount: Int,
    verifiedCount: Int,
    modifier: Modifier = Modifier
) {
    val stages = listOf(
        Triple("Submitted", submittedCount, RoyalBlue500),
        Triple("In Progress", inProgressCount, Amber600),
        Triple("Resolved", resolvedCount, RoyalBlue700),
        Triple("Verified", verifiedCount, Emerald600)
    )
    val maxVal = stages.maxOf { it.second }.coerceAtLeast(1)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Resolution Pipeline Velocity",
                style = MaterialTheme.typography.titleMedium,
                color = Navy900
            )
            Text(
                text = "Live workflow stage volume",
                style = MaterialTheme.typography.bodySmall,
                color = SlateMuted
            )
            Spacer(modifier = Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val barCount = stages.size
                val slotWidth = size.width / barCount
                val barWidth = (slotWidth * 0.45f).coerceAtMost(48.dp.toPx())
                val chartHeight = size.height - 12.dp.toPx()

                // Baseline
                drawLine(
                    color = SlateBorder,
                    start = Offset(0f, chartHeight),
                    end = Offset(size.width, chartHeight),
                    strokeWidth = 1.dp.toPx()
                )

                // Smooth trend line behind bars
                val trendPath = Path()
                stages.forEachIndexed { index, (_, count, _) ->
                    val cx = slotWidth * index + slotWidth / 2f
                    val h = (count.toFloat() / maxVal.toFloat()) * (chartHeight - 16.dp.toPx())
                    val cy = chartHeight - h
                    if (index == 0) trendPath.moveTo(cx, cy) else trendPath.lineTo(cx, cy)
                }
                drawPath(
                    path = trendPath,
                    color = RoyalBlue700.copy(alpha = 0.25f),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )

                stages.forEachIndexed { index, (_, count, color) ->
                    val cx = slotWidth * index + slotWidth / 2f
                    val h = ((count.toFloat() / maxVal.toFloat()) * (chartHeight - 16.dp.toPx()))
                        .coerceAtLeast(if (count > 0) 8.dp.toPx() else 3.dp.toPx())
                    val top = chartHeight - h
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(color, color.copy(alpha = 0.72f))
                        ),
                        topLeft = Offset(cx - barWidth / 2f, top),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                stages.forEach { (label, count, color) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }
                }
            }
        }
    }
}
