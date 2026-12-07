package com.blankpages.trackify.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blankpages.trackify.domain.DailyLog
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun HomeInsightsSection(
    activeToday: DailyLog,
    last7Days: List<Triple<String, String, Int>>,
    targetPct: Int,
    savedLocationsCount: Int,
    nearestName: String?,
) {
    val scheme = MaterialTheme.colorScheme
    val delivered = activeToday.safeDelivered
    val carried = activeToday.safeCarried
    val remaining = activeToday.remainingPackages
    val completion = if (carried > 0) ((delivered.toFloat() / carried) * 100).roundToInt().coerceIn(0, 100) else 0
    val maxVal = (last7Days.maxOfOrNull { it.third } ?: 1).coerceAtLeast(1)
    val total7 = last7Days.sumOf { it.third }
    val avg7 = if (last7Days.isNotEmpty()) total7.toFloat() / last7Days.size else 0f
    val bestDay = last7Days.maxByOrNull { it.third }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Insights",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onBackground,
            )
            Text(
                text = "Ringkasan performa dari data hari ini dan 7 hari terakhir.",
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            InsightKpi(label = "Terkirim", value = delivered.toString(), modifier = Modifier.weight(1f))
            InsightKpi(label = "Sisa", value = remaining.toString(), modifier = Modifier.weight(1f))
            InsightKpi(label = "Selesai", value = "$completion%", modifier = Modifier.weight(1f))
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Performa", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DonutChart(
                        progress = (targetPct / 100f).coerceIn(0f, 1f),
                        label = "$targetPct%",
                        modifier = Modifier.size(92.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LegendDot(colorAlpha = 1f, label = "Target periode", value = "$targetPct%")
                        LegendDot(colorAlpha = 0.45f, label = "Total 7 hari", value = "$total7 pkt")
                        LegendDot(
                            colorAlpha = 0.25f,
                            label = "Rata-rata 7 hari",
                            value = String.format(Locale.getDefault(), "%.1f", avg7),
                        )
                    }
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                    val pts = last7Days.map { it.third.toFloat() }
                    if (pts.size < 2) return@Canvas
                    val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
                    val maxY = (pts.maxOrNull() ?: 1f).coerceAtLeast(1f)
                    fun y(v: Float) = size.height - (v / maxY) * (size.height * 0.72f) - size.height * 0.16f
                    for (i in 0 until pts.lastIndex) {
                        drawLine(
                            color = scheme.onSurface,
                            start = Offset(i * stepX, y(pts[i])),
                            end = Offset((i + 1) * stepX, y(pts[i + 1])),
                            strokeWidth = 3.5f,
                            cap = StrokeCap.Round,
                        )
                    }
                    pts.forEachIndexed { i, v ->
                        drawCircle(color = scheme.surface, radius = 6f, center = Offset(i * stepX, y(v)))
                        drawCircle(color = scheme.onSurface, radius = 4f, center = Offset(i * stepX, y(v)))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    last7Days.forEach { (_, lbl, _) ->
                        Text(
                            lbl,
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Riwayat 7 hari", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                last7Days.forEach { (date, lbl, value) ->
                    val isBest = bestDay?.first == date && value > 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier.size(7.dp).clip(CircleShape).background(
                                if (value >
                                    0
                                ) {
                                    scheme.onSurface
                                } else {
                                    scheme.outlineVariant
                                },
                            ),
                        )
                        Text(lbl, fontSize = 12.sp, color = scheme.onSurface, modifier = Modifier.width(36.dp))
                        Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(scheme.surfaceVariant)) {
                            Box(
                                Modifier
                                    .fillMaxWidth((value.toFloat() / maxVal).coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(if (isBest) scheme.primary else scheme.onSurface),
                            )
                        }
                        Text(
                            value.toString(),
                            fontSize = 12.sp,
                            fontWeight = if (isBest) FontWeight.SemiBold else FontWeight.Normal,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.width(28.dp),
                            textAlign = TextAlign.End,
                        )
                    }
                }
                val summary = when {
                    carried > 0 -> "Bawa $carried · Antar $delivered · Sisa $remaining"
                    else -> "Belum ada data paket hari ini."
                }
                val locationLine = when {
                    nearestName != null -> "Lokasi terdekat: $nearestName · $savedLocationsCount tersimpan"
                    savedLocationsCount > 0 -> "$savedLocationsCount lokasi tersimpan"
                    else -> "Belum ada lokasi tersimpan"
                }
                Text(summary, fontSize = 12.sp, color = scheme.onSurfaceVariant)
                Text(locationLine, fontSize = 12.sp, color = scheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun InsightKpi(label: String, value: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
            Text(
                label,
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DonutChart(progress: Float, label: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 11.dp.toPx()
            drawArc(
                color = scheme.surfaceVariant,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = scheme.onSurface,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
    }
}

@Composable
private fun LegendDot(colorAlpha: Float, label: String, value: String) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(scheme.onSurface.copy(alpha = colorAlpha)))
        Text(label, fontSize = 12.sp, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = scheme.onSurface)
    }
}
