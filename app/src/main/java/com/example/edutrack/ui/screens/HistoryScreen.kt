package com.example.edutrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.edutrack.data.Subject
import com.example.edutrack.ui.components.ColorDot
import com.example.edutrack.ui.components.EmptyState
import com.example.edutrack.ui.components.SessionCard
import com.example.edutrack.ui.theme.parseColorTag
import com.example.edutrack.util.formatDate
import com.example.edutrack.util.formatDuration
import com.example.edutrack.util.formatShortDate
import com.example.edutrack.viewmodel.HistoryFilter
import com.example.edutrack.viewmodel.HistoryViewModel
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

@Composable
fun HistoryScreen(
    onOpenSession: (Long) -> Unit,
    onAddSession: () -> Unit,
    vm: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text("History", style = MaterialTheme.typography.headlineMedium)
            Text(
                "${state.items.size} of ${state.totalCount} sessions · ${formatDuration(state.filteredMinutes)} total",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FilterBar(
            filter = filter,
            subjects = subjects,
            onSubject = vm::setSubject,
            onRange = vm::setRange,
            onClearDates = vm::clearDates,
            onClearAll = vm::clearAll,
        )

        if (state.items.isEmpty() && state.loaded) {
            if (state.totalCount == 0) {
                EmptyState(
                    title = "No sessions logged",
                    message = "Your study history will appear here.",
                    icon = Icons.Filled.History,
                    action = { Button(onClick = onAddSession) { Text("Log a session") } },
                )
            } else {
                EmptyState(
                    title = "No matching sessions",
                    message = "Try a different subject or date range.",
                    icon = Icons.Filled.History,
                    action = { TextButton(onClick = vm::clearAll) { Text("Clear filters") } },
                )
            }
        } else {
            val grouped = state.items.groupBy { it.session.dateEpochDay }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                grouped.forEach { (day, list) ->
                    item(key = "h$day") {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                formatDate(day),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                formatDuration(list.sumOf { it.session.durationMinutes }),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 4.dp),
                            )
                        }
                    }
                    items(list, key = { it.session.id }) { item ->
                        SessionCard(item, onClick = { onOpenSession(item.session.id) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterBar(
    filter: HistoryFilter,
    subjects: List<Subject>,
    onSubject: (Long?) -> Unit,
    onRange: (Long?, Long?) -> Unit,
    onClearDates: () -> Unit,
    onClearAll: () -> Unit,
) {
    var subjectMenu by remember { mutableStateOf(false) }
    var showRange by remember { mutableStateOf(false) }
    val selected = subjects.firstOrNull { it.id == filter.subjectId }

    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            FilterChip(
                selected = selected != null,
                onClick = { subjectMenu = true },
                label = { Text(selected?.name ?: "All subjects") },
                leadingIcon = selected?.let { { ColorDot(parseColorTag(it.colorHex), 10.dp) } },
                trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null, Modifier.size(18.dp)) },
            )
            DropdownMenu(expanded = subjectMenu, onDismissRequest = { subjectMenu = false }) {
                DropdownMenuItem(
                    text = { Text("All subjects") },
                    onClick = { onSubject(null); subjectMenu = false },
                )
                subjects.forEach { s ->
                    DropdownMenuItem(
                        text = { Text(s.name) },
                        leadingIcon = { ColorDot(parseColorTag(s.colorHex), 12.dp) },
                        onClick = { onSubject(s.id); subjectMenu = false },
                    )
                }
            }
        }

        FilterChip(
            selected = filter.fromDay != null,
            onClick = { showRange = true },
            label = {
                Text(
                    if (filter.fromDay == null) "Any date"
                    else "${formatShortDate(filter.fromDay)} – ${formatShortDate(filter.toDay ?: filter.fromDay)}"
                )
            },
            leadingIcon = { Icon(Icons.Filled.DateRange, null, Modifier.size(18.dp)) },
            trailingIcon = if (filter.fromDay != null) {
                { Icon(Icons.Filled.Close, "Clear dates", Modifier.size(18.dp).also { }, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else null,
        )

        if (filter.fromDay != null) {
            AssistChip(onClick = onClearDates, label = { Text("Clear dates") })
        }
        if (filter.isActive) {
            TextButton(onClick = onClearAll) { Text("Reset") }
        }
    }

    if (showRange) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = filter.fromDay?.times(MILLIS_PER_DAY),
            initialSelectedEndDateMillis = filter.toDay?.times(MILLIS_PER_DAY),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    utcTimeMillis / MILLIS_PER_DAY <= LocalDate.now().toEpochDay()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showRange = false },
            confirmButton = {
                TextButton(
                    enabled = state.selectedStartDateMillis != null,
                    onClick = {
                        val from = state.selectedStartDateMillis?.div(MILLIS_PER_DAY)
                        val to = state.selectedEndDateMillis?.div(MILLIS_PER_DAY) ?: from
                        onRange(from, to)
                        showRange = false
                    },
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showRange = false }) { Text("Cancel") } },
        ) {
            DateRangePicker(
                state = state,
                modifier = Modifier.height(500.dp),
                title = { Text("Select date range", Modifier.padding(start = 24.dp, top = 16.dp)) },
            )
        }
    }
}
