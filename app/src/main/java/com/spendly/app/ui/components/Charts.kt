package com.spendly.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.ui.theme.heatColor
import java.time.LocalDate
import java.time.YearMonth

enum class LineStyle { SOLID, DOTTED, DASHED }

data class ChartSeries(val points: List<Long?>, val color: Color, val style: LineStyle = LineStyle.SOLID, val fill: Boolean = false)

private fun LineStyle.effect(): PathEffect? = when (this) {
    LineStyle.SOLID -> null
    LineStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(4f, 10f))
    LineStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
}

/** Multi-series line chart with optional axis labels and a "today" marker. */
@Composable
fun LineChart(
    series: List<ChartSeries>,
    modifier: Modifier = Modifier,
    xCount: Int = series.maxOfOrNull { it.points.size } ?: 0,
    yFormatter: ((Long) -> String)? = null,
    xLabels: List<Pair<Int, String>> = emptyList(),
    markerIndex: Int? = null,
    smooth: Boolean = true,
) {
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val grid = MaterialTheme.colorScheme.outlineVariant
    val anim = remember { Animatable(0f) }
    LaunchedEffect(series) { anim.snapTo(0f); anim.animateTo(1f, tween(700)) }
    val labelStyle = TextStyle(fontSize = 10.sp, color = labelColor)

    Canvas(modifier) {
        val all = series.flatMap { it.points.filterNotNull() }
        if (all.isEmpty() || xCount < 2) return@Canvas
        var min = minOf(all.min(), 0L)
        var max = maxOf(all.max(), 0L)
        // Flat / empty data: use a ±₹1,000 range so the axis reads sensibly (not "₹0.6, ₹1.2").
        if (min == max) { max += 1_000_00; min -= 1_000_00 }
        val pad = (max - min) * 0.1
        val lo = min - pad
        val hi = max + pad

        val left = if (yFormatter != null) 44.dp.toPx() else 0f
        val bottom = if (xLabels.isNotEmpty()) 18.dp.toPx() else 0f
        val w = size.width - left
        val h = size.height - bottom
        fun x(i: Int) = left + w * i / (xCount - 1).toFloat()
        fun y(v: Long) = (h - ((v - lo) / (hi - lo)) * h).toFloat()

        if (yFormatter != null) {
            val steps = 4
            for (s in 0..steps) {
                val v = (lo + (hi - lo) * s / steps).toLong()
                val yy = y(v)
                drawLine(grid, Offset(left, yy), Offset(size.width, yy), 1f)
                val t = measurer.measure(yFormatter(v), labelStyle)
                drawText(t, topLeft = Offset(0f, yy - t.size.height / 2f))
            }
        }
        xLabels.forEach { (i, label) ->
            val t = measurer.measure(label, labelStyle)
            drawText(t, topLeft = Offset(x(i) - t.size.width / 2f, h + 4.dp.toPx()))
        }
        markerIndex?.let {
            drawLine(labelColor.copy(alpha = 0.5f), Offset(x(it), 0f), Offset(x(it), h), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        }

        series.forEach { s ->
            val pts = s.points.mapIndexedNotNull { i, v -> v?.let { Offset(x(i), y(it)) } }
            if (pts.size < 2) return@forEach
            val visible = (pts.size * anim.value).toInt().coerceAtLeast(2)
            val p = Path()
            pts.take(visible).forEachIndexed { i, o ->
                if (i == 0) p.moveTo(o.x, o.y)
                else if (smooth) {
                    val prev = pts[i - 1]
                    val cx = (prev.x + o.x) / 2
                    p.cubicTo(cx, prev.y, cx, o.y, o.x, o.y)
                } else p.lineTo(o.x, o.y)
            }
            if (s.fill) {
                val f = Path().apply {
                    addPath(p)
                    lineTo(pts[visible - 1].x, h); lineTo(pts[0].x, h); close()
                }
                drawPath(f, Brush.verticalGradient(listOf(s.color.copy(alpha = 0.35f), Color.Transparent), endY = h))
            }
            drawPath(
                p, s.color,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = s.style.effect()),
            )
            if (s.style == LineStyle.SOLID) {
                val last = pts[visible - 1]
                drawCircle(s.color, 4.dp.toPx(), last)
                drawCircle(Color.Black.copy(alpha = 0.25f), 2.dp.toPx(), last)
            }
        }
    }
}

@Composable
fun Sparkline(points: List<Long>, color: Color, modifier: Modifier = Modifier, fill: Boolean = true) {
    LineChart(listOf(ChartSeries(points, color, fill = fill)), modifier)
}

/** Month grid coloured by daily spend, like a GitHub contribution graph. */
@Composable
fun CalendarHeatmap(
    month: YearMonth,
    values: Map<Int, Long>,
    modifier: Modifier = Modifier,
    selected: Int? = null,
    onDay: ((Int) -> Unit)? = null,
    cell: Dp? = null,
) {
    val max = (values.values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val today = LocalDate.now()
    val offset = month.atDay(1).dayOfWeek.value - 1 // Monday first
    val days = month.lengthOfMonth()
    val rows = (offset + days + 6) / 7
    val cs = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in 0 until 7) {
                    val day = r * 7 + c - offset + 1
                    // Each day is ONE circle with its number centred inside. Spend sets the fill colour,
                    // today gets a ring around that same circle, selection a soft halo. Everything shares one centre.
                    Box(Modifier.weight(1f).let { if (cell != null) it.height(cell) else it.aspectRatio(1f) }, contentAlignment = Alignment.Center) {
                        if (day in 1..days) {
                            val v = values[day] ?: 0L
                            val level = if (v == 0L) 0f else (v.toFloat() / max)
                            val date = month.atDay(day)
                            val future = date.isAfter(today)
                            val isToday = date == today
                            val isSelected = selected == day
                            val fill = when {
                                future -> Color.Transparent
                                v == 0L -> cs.surfaceContainerHighest.copy(alpha = 0.6f)
                                else -> heatColor(level)
                            }
                            val ring = cs.primary
                            val halo = cs.onSurface.copy(alpha = 0.12f)
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .then(if (onDay != null) Modifier.clickable { onDay(day) } else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(Modifier.matchParentSize()) {
                                    val r = size.minDimension / 2
                                    if (isSelected) drawCircle(halo, radius = r)
                                    drawCircle(fill, radius = r * 0.78f)
                                    if (isToday) drawCircle(ring, radius = r * 0.92f, style = Stroke(width = 2.dp.toPx()))
                                }
                                Text(
                                    "$day",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium),
                                    color = when {
                                        future -> cs.onSurfaceVariant.copy(alpha = 0.45f)
                                        level > 0.55f -> Color(0xFF0B1115) // dark text on bright lime/teal
                                        isToday -> cs.primary
                                        else -> cs.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text("Less ", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { l ->
                val c = if (l == 0f) cs.surfaceContainerHighest else heatColor(l)
                Canvas(Modifier.size(16.dp).padding(1.dp)) { drawCircle(c) }
            }
            Text(" More", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}

data class Slice(val value: Long, val color: Color)

@Composable
fun DonutChart(slices: List<Slice>, modifier: Modifier = Modifier, thickness: Dp = 22.dp, center: @Composable () -> Unit = {}) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(slices) { anim.snapTo(0f); anim.animateTo(1f, tween(800)) }
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = thickness.toPx()
            val d = size.minDimension - stroke
            val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(stroke))
            val total = slices.sumOf { it.value }.toFloat()
            if (total <= 0) return@Canvas
            var start = -90f
            val gap = if (slices.size > 1) 3f else 0f
            slices.forEach { s ->
                val sweep = 360f * s.value / total * anim.value
                drawArc(s.color, start + gap / 2, (sweep - gap).coerceAtLeast(0.5f), false, tl, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Butt))
                start += sweep
            }
        }
        center()
    }
}

@Composable
fun ScoreRing(score: Int, color: Color, modifier: Modifier = Modifier.size(64.dp)) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(score) { anim.animateTo(score / 100f, tween(900)) }
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val s = 7.dp.toPx()
            val d = size.minDimension - s
            val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
            drawArc(track, 135f, 270f, false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
            drawArc(color, 135f, 270f * anim.value, false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
        }
        Text("$score", style = MaterialTheme.typography.titleLarge, color = color)
    }
}

@Composable
fun BarChart(values: List<Long>, labels: List<String>, color: Color, modifier: Modifier = Modifier, highlight: Int? = null) {
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dim = MaterialTheme.colorScheme.surfaceContainerHighest
    val anim = remember { Animatable(0f) }
    LaunchedEffect(values) { anim.snapTo(0f); anim.animateTo(1f, tween(700)) }
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val max = (values.maxOrNull() ?: 1L).coerceAtLeast(1L)
        val bottom = 16.dp.toPx()
        val slot = size.width / values.size
        val bw = (slot * 0.6f).coerceAtMost(28.dp.toPx())
        values.forEachIndexed { i, v ->
            val raw = (size.height - bottom - 4.dp.toPx()) * (v.toFloat() / max) * anim.value
            // Tiny values still show as a dot, but grow upward from the baseline, never below it.
            val h = if (v > 0) raw.coerceAtLeast(bw * anim.value) else 0f
            val x = slot * i + (slot - bw) / 2
            drawRoundRect(dim, Offset(x, 0f), Size(bw, size.height - bottom), CornerRadius(bw / 2))
            drawRoundRect(
                if (highlight == null || highlight == i) color else color.copy(alpha = 0.45f),
                Offset(x, size.height - bottom - h), Size(bw, h), CornerRadius(bw / 2),
            )
            labels.getOrNull(i)?.let {
                val t = measurer.measure(it, TextStyle(fontSize = 10.sp, color = labelColor))
                drawText(t, topLeft = Offset(slot * i + (slot - t.size.width) / 2, size.height - t.size.height))
            }
        }
    }
}

@Composable
fun Legend(items: List<Pair<String, Color>>, styles: List<LineStyle>? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { i, (label, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(18.dp, 4.dp)) {
                    drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2.dp.toPx(), StrokeCap.Round, styles?.getOrNull(i)?.effect())
                }
                Text(" $label", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun StackedBar(slices: List<Slice>, modifier: Modifier = Modifier.fillMaxWidth().height(14.dp)) {
    val total = slices.sumOf { it.value }.coerceAtLeast(1)
    Row(modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainerHighest), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        slices.filter { it.value > 0 }.forEach { s ->
            Box(Modifier.weight(s.value.toFloat() / total).height(14.dp).background(s.color))
        }
    }
}

@Composable
fun MiniWeekBars(values: List<Long>, color: Color, modifier: Modifier = Modifier) {
    BarChart(values, listOf("M", "T", "W", "T", "F", "S", "S"), color, modifier.padding(top = 4.dp), highlight = LocalDate.now().dayOfWeek.value - 1)
}
