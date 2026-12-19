package com.developer.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.developer.common.PATH_EXP
import com.developer.common.Utils
import com.developer.designsystem.components.AppCard
import com.developer.designsystem.components.FlagImage
import com.developer.designsystem.components.SegmentedControl
import com.developer.designsystem.theme.LocalBrandGradient
import com.developer.designsystem.theme.LocalIsDarkTheme
import com.developer.designsystem.theme.NegativeColor
import com.developer.designsystem.theme.NegativeColorDark
import com.developer.designsystem.theme.PositiveColor
import com.developer.designsystem.theme.PositiveColorDark
import com.developer.domain.model.Currency
import java.util.Locale

private data class ChartPoint(
    val label: String,
    val value: Float,
)

private data class ChartStats(
    val min: Float,
    val max: Float,
    val change: Float,
    val changePercent: Float,
)

@Composable
fun ChartScreen(
    valId: Int,
    charCode: String,
    onBack: () -> Unit,
    viewModel: ChartViewModel = hiltViewModel(),
) {
    val currency by viewModel.getLocalCurrencyById.collectAsStateWithLifecycle()
    var limit by rememberSaveable { mutableIntStateOf(7) }
    val historyFlow = remember(valId, limit) { viewModel.getLocalHistories(valId, limit) }
    val histories by historyFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(valId, charCode) {
        viewModel.getLocalValuteById(valId)
        viewModel.getRemoteHistories(Utils.getYearAge(), Utils.getDate(), valId, charCode, PATH_EXP)
    }

    val ordered = remember(histories) { histories.asReversed() }
    val points = remember(ordered) {
        ordered.mapNotNull { history ->
            history.value.replace(',', '.').toDoubleOrNull()?.let { value ->
                ChartPoint(label = formatDateLabel(history.dates), value = value.toFloat())
            }
        }
    }
    val stats = remember(points) { computeStats(points) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        ChartTopBar(
            charCode = charCode,
            currency = currency,
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            SegmentedControl(
                options = listOf(7, 30, 365),
                selected = limit,
                onSelect = { limit = it },
                label = { days ->
                    stringResource(
                        when (days) {
                            7 -> R.string.week
                            30 -> R.string.month
                            else -> R.string.year
                        },
                    )
                },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
            )
            AppCard(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (points.isNotEmpty() && stats != null) {
                        StatsRow(stats = stats)
                        Spacer(Modifier.height(20.dp))
                        RateChart(points = points, modifier = Modifier.fillMaxWidth())
                    } else if (histories.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.chart_no_data),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartTopBar(
    charCode: String,
    currency: Currency?,
    onBack: () -> Unit,
) {
    val gradient = LocalBrandGradient.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(gradient))
            .statusBarsPadding()
            .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(com.developer.designsystem.R.drawable.ic_arrow_back),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        FlagImage(charCode = charCode, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = charCode,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!currency?.name.isNullOrBlank()) {
                Text(
                    text = currency.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (currency != null) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${currency.value} TJS",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                )
                val nominal = currency.nominal
                val date = currency.dates
                val caption = buildString {
                    append("$nominal $charCode")
                    if (date.isNotBlank()) append(" • $date")
                }
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StatsRow(stats: ChartStats) {
    val isDark = LocalIsDarkTheme.current
    val changeColor = when {
        stats.change > 0f -> if (isDark) PositiveColorDark else PositiveColor
        stats.change < 0f -> if (isDark) NegativeColorDark else NegativeColor
        else -> MaterialTheme.colorScheme.onSurface
    }
    val changeText = buildString {
        if (stats.change > 0f) append("+")
        append(formatNumber(stats.change))
        append(" (")
        if (stats.changePercent > 0f) append("+")
        append(String.format(Locale.US, "%.2f%%", stats.changePercent))
        append(")")
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatItem(
            label = stringResource(R.string.chart_min),
            value = formatNumber(stats.min),
            modifier = Modifier.weight(1f),
        )
        StatItem(
            label = stringResource(R.string.chart_max),
            value = formatNumber(stats.max),
            modifier = Modifier.weight(1f),
        )
        StatItem(
            label = stringResource(R.string.chart_change),
            value = changeText,
            valueColor = changeColor,
            modifier = Modifier.weight(1.3f),
        )
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun RateChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = labelColor)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp),
    ) {
        if (points.isEmpty()) return@Canvas
        val labelWidth = 46.dp.toPx()
        val chartLeft = labelWidth + 10.dp.toPx()
        val chartRight = size.width - 6.dp.toPx()
        val chartTop = 8.dp.toPx()
        val chartBottom = size.height - 24.dp.toPx()
        if (chartRight <= chartLeft || chartBottom <= chartTop) return@Canvas

        val minValue = points.minOf { it.value }
        val maxValue = points.maxOf { it.value }
        val rawSpan = maxValue - minValue
        val span = if (rawSpan < 0.0001f) 0.1f else rawSpan
        val paddedMin = minValue - span * 0.15f
        val paddedMax = maxValue + span * 0.15f
        val paddedSpan = paddedMax - paddedMin

        fun x(index: Int): Float =
            if (points.size == 1) {
                (chartLeft + chartRight) / 2f
            } else {
                chartLeft + (chartRight - chartLeft) * index / (points.size - 1)
            }

        fun y(value: Float): Float = chartBottom - (value - paddedMin) / paddedSpan * (chartBottom - chartTop)

        for (i in 0..3) {
            val gridY = chartTop + (chartBottom - chartTop) * i / 3f
            drawLine(
                color = gridColor,
                start = Offset(chartLeft, gridY),
                end = Offset(chartRight, gridY),
                strokeWidth = 1.dp.toPx(),
            )
            val gridValue = paddedMax - paddedSpan * i / 3f
            val label = textMeasurer.measure(text = formatNumber(gridValue), style = labelStyle)
            drawText(
                textLayoutResult = label,
                topLeft = Offset(
                    x = (labelWidth - label.size.width).coerceAtLeast(0f),
                    y = gridY - label.size.height / 2f,
                ),
            )
        }

        val labelIndices = buildList {
            add(0)
            if (points.lastIndex > 1) add(points.lastIndex / 2)
            if (points.lastIndex > 0) add(points.lastIndex)
        }.distinct()
        labelIndices.forEach { index ->
            val measured = textMeasurer.measure(text = points[index].label, style = labelStyle)
            val centerX = x(index)
            val left = (centerX - measured.size.width / 2f)
                .coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f))
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(left, chartBottom + 6.dp.toPx()),
            )
        }

        val offsets = points.mapIndexed { index, point -> Offset(x(index), y(point.value)) }
        val linePath = Path()
        if (offsets.size > 1) {
            linePath.moveTo(offsets.first().x, offsets.first().y)
            for (i in 0 until offsets.size - 1) {
                val current = offsets[i]
                val next = offsets[i + 1]
                val midX = (current.x + next.x) / 2f
                linePath.cubicTo(midX, current.y, midX, next.y, next.x, next.y)
            }
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(offsets.last().x, chartBottom)
                lineTo(offsets.first().x, chartBottom)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.0f)),
                    startY = chartTop,
                    endY = chartBottom,
                ),
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
        val last = offsets.last()
        drawCircle(color = lineColor.copy(alpha = 0.18f), radius = 10.dp.toPx(), center = last)
        drawCircle(color = lineColor, radius = 5.dp.toPx(), center = last)
        drawCircle(color = Color.White, radius = 2.dp.toPx(), center = last)
    }
}

private fun computeStats(points: List<ChartPoint>): ChartStats? {
    if (points.isEmpty()) return null
    val min = points.minOf { it.value }
    val max = points.maxOf { it.value }
    val first = points.first().value
    val last = points.last().value
    val change = last - first
    val percent = if (first != 0f) change / first * 100f else 0f
    return ChartStats(min = min, max = max, change = change, changePercent = percent)
}

private fun formatDateLabel(date: String): String =
    if (date.length >= 10 && date[2] == '.') date.take(5) else date

private fun formatNumber(value: Float): String {
    val formatted = String.format(Locale.US, "%.4f", value)
    return if (formatted.contains('.')) {
        formatted.trimEnd('0').trimEnd('.')
    } else {
        formatted
    }
}
