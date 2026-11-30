package com.example.edutrack.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.edutrack.data.Subject
import com.example.edutrack.ui.components.ColorDot
import com.example.edutrack.ui.components.EmptyState
import com.example.edutrack.ui.theme.SubjectPalette
import com.example.edutrack.ui.theme.parseColorTag
import com.example.edutrack.ui.theme.toHex
import com.example.edutrack.util.Validation
import com.example.edutrack.util.formatDuration
import com.example.edutrack.util.formatHours
import com.example.edutrack.viewmodel.SubjectEditorState
import com.example.edutrack.viewmodel.SubjectViewModel

@Composable
fun SubjectScreen(vm: SubjectViewModel = viewModel(factory = SubjectViewModel.Factory)) {
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val totals by vm.totals.collectAsStateWithLifecycle()
    val editor by vm.editor.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<Subject?>(null) }

    Box(Modifier.fillMaxSize()) {
        Column {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Subjects", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Colour tags and weekly goals for what you study",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (subjects.isEmpty()) {
                EmptyState(
                    title = "No subjects yet",
                    message = "Add subjects like “Mobile Development” or “Mathematics” and set a weekly goal.",
                    action = { Button(onClick = vm::openNew) { Text("Add subject") } },
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(subjects, key = { it.id }) { s ->
                        SubjectCard(
                            subject = s,
                            totalMinutes = totals[s.id] ?: 0,
                            onEdit = { vm.openEdit(s) },
                            onDelete = { toDelete = s },
                        )
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = vm::openNew,
            icon = { Icon(Icons.Filled.Add, null) },
            text = { Text("New subject") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    editor?.let { e ->
        SubjectEditorDialog(
            state = e,
            onName = vm::onName,
            onColor = vm::onColor,
            onGoal = vm::onGoal,
            onSave = vm::saveEditor,
            onDismiss = vm::closeEditor,
        )
    }

    toDelete?.let { s ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            icon = { Icon(Icons.Filled.Delete, null) },
            title = { Text("Delete “${s.name}”?") },
            text = { Text("All study sessions logged under this subject will be deleted too. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(s); toDelete = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SubjectCard(subject: Subject, totalMinutes: Int, onEdit: () -> Unit, onDelete: () -> Unit) {
    val tag = parseColorTag(subject.colorHex)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(tag.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { ColorDot(tag, 20.dp) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(subject.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Goal ${formatHours(subject.weeklyGoalHours)} h/week · ${formatDuration(totalMinutes)} logged",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Edit ${subject.name}") }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, "Delete ${subject.name}", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
internal fun SubjectEditorDialog(
    state: SubjectEditorState,
    onName: (String) -> Unit,
    onColor: (String) -> Unit,
    onGoal: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (state.isEdit) "Edit subject" else "New subject") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onName,
                    label = { Text("Subject name") },
                    singleLine = true,
                    isError = state.nameError != null,
                    supportingText = { state.nameError?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.goalText,
                    onValueChange = onGoal,
                    label = { Text("Weekly goal (hours)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = state.goalError != null,
                    supportingText = { Text(state.goalError ?: "Up to ${Validation.MAX_WEEKLY_GOAL_HOURS.toInt()} hours") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Colour tag", style = MaterialTheme.typography.labelLarge)
                // Two rows of four swatches.
                SubjectPalette.chunked(4).forEach { rowColors ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        rowColors.forEach { c ->
                            val hex = c.toHex()
                            val selected = hex.equals(state.colorHex, ignoreCase = true)
                            Box(
                                Modifier.size(44.dp).clip(CircleShape).background(c)
                                    .then(
                                        if (selected) Modifier.border(BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface), CircleShape)
                                        else Modifier
                                    )
                                    .clickable { onColor(hex) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) Icon(Icons.Filled.Check, "Selected", tint = Color.White)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text(if (state.isEdit) "Save" else "Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
