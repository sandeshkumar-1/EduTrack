package com.example.edutrack.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.edutrack.ui.components.ColorDot
import com.example.edutrack.ui.components.EmptyState
import com.example.edutrack.ui.components.GradientProgressBar
import com.example.edutrack.ui.components.HeroCard
import com.example.edutrack.ui.components.SectionHeader
import com.example.edutrack.ui.theme.Aurora
import com.example.edutrack.ui.theme.parseColorTag
import com.example.edutrack.util.formatDuration
import com.example.edutrack.viewmodel.DayBar
import com.example.edutrack.viewmodel.StatsRange
import com.example.edutrack.viewmodel.StatsViewModel
import java.time.format.TextStyle as JTextStyle
import java.util.Locale

@Composable
fun StatsScreen(vm: StatsViewModel = viewModel(factory = StatsViewModel.Factory)) {
    val s by vm.state.collectAsStateWithLifecycle()

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.padding(horizontal = 4.dp)) {
            Text("Progress", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Your study habits at a glance",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (s.sessionCount == 0) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                EmptyState("Nothing to chart yet", "Log a few sessions and your stats will show up here.", icon = Icons.Filled.BarChart)
            }
            return@Column
        }

        // ---- Streak hero ----
        HeroCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("CURRENT STREAK", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(0.75f))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${s.streaks.current}", style = MaterialTheme.typography.displaySmall, color = Color.White)
                        Text(" days", Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.titleMedium, color = Color.White.copy(0.85f))
                    }
                    Text("Best streak: ${s.streaks.best} days", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(0.85f))
                }
                Icon(Icons.Filled.LocalFireDepartment, null, Modifier.size(64.dp), tint = Aurora.Amber)
            }
        }

        // ---- KPI tiles ----
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiTile("Sessions", "${s.sessionCount}", Modifier.weight(1f))
            KpiTile("Avg / active day", formatDuration(s.avgPerActiveDay), Modifier.weight(1f))
        }

        // ---- Last 7 days chart ----
        SectionHeader("Last 7 days")
        Card(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(1.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Total: ${formatDuration(s.last7.sumOf { it.minutes })}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                WeeklyBarChart(s.last7, Modifier.fillMaxWidth().height(180.dp))
            }
        }

        // ---- Hours per subject ----
        SectionHeader("Time per subject")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatsRange.entries.forEach { r ->
                FilterChip(selected = s.range == r, onClick = { vm.setRange(r) }, label = { Text(r.label) })
            }
        }
        Card(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(1.dp),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val max = (s.bars.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(1)
                s.bars.forEach { bar ->
                    val tag = parseColorTag(bar.subject.colorHex)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ColorDot(tag, 12.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(bar.subject.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Text(formatDuration(bar.minutes), style = MaterialTheme.typography.labelLarge)
                        }
                        GradientProgressBar(
                            bar.minutes.toFloat() / max,
                            fillBrush = Brush.horizontalGradient(listOf(tag.copy(alpha = 0.6f), tag)),
                            height = 12.dp,
                        )
                    }
                }
                Text(
                    "Total ${s.range.label.lowercase()}: ${formatDuration(s.totalMinutes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun KpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(0.8f))
        }
    }
}

/** Custom Canvas bar chart: one animated bar per day, today highlighted. */
@Composable
private fun WeeklyBarChart(days: List<DayBar>, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(days) { progress.snapTo(0f); progress.animateTo(1f, tween(800)) }

    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val track = MaterialTheme.colorScheme.surfaceVariant
    val labelStyle = TextStyle(fontSize = 11.sp, color = labelColor)
    val max = (days.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(30)

    Canvas(modifier) {
        val slot = size.width / days.size
        val barW = slot * 0.5f
        val labelH = 18.dp.toPx()
        val valueH = 16.dp.toPx()
        val chartH = size.height - labelH - valueH

        days.forEachIndexed { i, d ->
            val x = i * slot + (slot - barW) / 2
            // track
            drawRoundRect(track, Offset(x, valueH), Size(barW, chartH), CornerRadius(barW / 2))
            // value bar
            val h = chartH * (d.minutes.toFloat() / max) * progress.value
            if (d.minutes > 0) {
                val isToday = i == days.lastIndex
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(if (isToday) Aurora.Teal else Aurora.Violet, if (isToday) Aurora.Mint else Aurora.Violet.copy(alpha = 0.6f)),
                        startY = valueH + chartH - h, endY = valueH + chartH,
                    ),
                    topLeft = Offset(x, valueH + chartH - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2),
                )
                val txt = measurer.measure(formatDuration(d.minutes), labelStyle)
                drawText(txt, topLeft = Offset(i * slot + (slot - txt.size.width) / 2, (valueH + chartH - h - txt.size.height - 2.dp.toPx()).coerceAtLeast(0f)))
            }
            val day = measurer.measure(d.date.dayOfWeek.getDisplayName(JTextStyle.SHORT, Locale.getDefault()), labelStyle)
            drawText(day, topLeft = Offset(i * slot + (slot - day.size.width) / 2, size.height - labelH + 2.dp.toPx()))
        }
    }
}
