package com.example.edutrack.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.edutrack.ui.components.ColorDot
import com.example.edutrack.ui.components.EmptyState
import com.example.edutrack.ui.components.GradientProgressBar
import com.example.edutrack.ui.components.HeroCard
import com.example.edutrack.ui.components.ProgressRing
import com.example.edutrack.ui.components.SectionHeader
import com.example.edutrack.ui.components.SessionCard
import com.example.edutrack.ui.theme.Aurora
import com.example.edutrack.ui.theme.parseColorTag
import com.example.edutrack.util.formatDuration
import com.example.edutrack.util.relativeDay
import com.example.edutrack.viewmodel.DashboardState
import com.example.edutrack.viewmodel.DashboardViewModel
import com.example.edutrack.viewmodel.SubjectProgress
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Stateful entry point: owns the ViewModel and hands plain state to the stateless content. */
@Composable
fun DashboardScreen(
    onAddSession: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenHistory: () -> Unit,
    vm: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refreshDate() }
    DashboardContent(state, onAddSession, onOpenSession, onOpenSubjects, onOpenHistory)
}

@Composable
private fun DashboardContent(
    state: DashboardState,
    onAddSession: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Greeting() }
        item { SummaryHero(state) }

        item {
            SectionHeader("Subjects") {
                TextButton(onClick = onOpenSubjects) { Text("Manage") }
            }
        }
        if (state.subjects.isEmpty() && state.loaded) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    EmptyState(
                        title = "Add your first subject",
                        message = "Create subjects with a colour and weekly goal, then log study sessions against them.",
                        action = { Button(onClick = onOpenSubjects) { Text("Add subject") } },
                    )
                }
            }
        } else {
            items(state.subjects, key = { it.subject.id }) { SubjectProgressCard(it) }
        }

        item {
            SectionHeader("Recent sessions") {
                TextButton(onClick = onOpenHistory) { Text("See all") }
            }
        }
        if (state.recent.isEmpty() && state.loaded) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    EmptyState(
                        title = "No sessions yet",
                        message = "Tap “Log session” to record your first study block.",
                        icon = Icons.Filled.Timer,
                        action = {
                            Button(onClick = onAddSession) {
                                Icon(Icons.Filled.Add, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Log session")
                            }
                        },
                    )
                }
            }
        } else {
            items(state.recent, key = { it.session.id }) { item ->
                SessionCard(item, onClick = { onOpenSession(item.session.id) })
            }
        }
    }
}

@Composable
private fun Greeting() {
    val today = LocalDate.now()
    val hour = java.time.LocalTime.now().hour
    val hello = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    Column(Modifier.padding(horizontal = 4.dp)) {
        Text(
            today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())).uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text("$hello, learner", style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun SummaryHero(state: DashboardState) {
    HeroCard {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("STUDIED TODAY", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(0.75f))
                    Text(
                        formatDuration(state.todayMinutes),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (state.weeklyGoalMinutes == 0) "Add a subject to set a weekly goal"
                        else "${formatDuration(state.weekMinutes)} of ${formatDuration(state.weeklyGoalMinutes)} this week",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(0.85f),
                    )
                }
                ProgressRing(state.goalFraction) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${(state.goalFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text("weekly goal", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = Color.White.copy(0.75f))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatPill(Icons.Filled.LocalFireDepartment, "${state.streaks.current}-day streak", Aurora.Amber)
                StatPill(Icons.Filled.Timer, "Best ${state.streaks.best}d", Aurora.Mint)
            }
        }
    }
}

@Composable
private fun StatPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = tint)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun SubjectProgressCard(p: SubjectProgress) {
    val tag = parseColorTag(p.subject.colorHex)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(tag, 14.dp)
                Spacer(Modifier.width(10.dp))
                Text(p.subject.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    "${formatDuration(p.weekMinutes)} / ${formatDuration(p.goalMinutes)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            GradientProgressBar(
                p.fraction,
                fillBrush = androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(tag.copy(alpha = 0.65f), tag)),
            )
            Text(
                when {
                    p.fraction >= 1f -> "Weekly goal reached 🎉"
                    p.lastStudiedDay == null -> "No activity yet"
                    else -> "Last studied: ${relativeDay(p.lastStudiedDay)}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
