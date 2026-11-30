package com.example.edutrack.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.edutrack.data.Subject
import com.example.edutrack.ui.components.ColorDot
import com.example.edutrack.ui.components.EduTopBar
import com.example.edutrack.ui.components.EmptyState
import com.example.edutrack.ui.theme.parseColorTag
import com.example.edutrack.util.Validation
import com.example.edutrack.util.formatDate
import com.example.edutrack.viewmodel.SessionFormState
import com.example.edutrack.viewmodel.SessionFormViewModel
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

@Composable
fun SessionFormScreen(
    onBack: () -> Unit,
    onGoToSubjects: () -> Unit,
    vm: SessionFormViewModel = viewModel(factory = SessionFormViewModel.Factory),
) {
    val form by vm.form.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()

    // Navigate back once the ViewModel reports a successful save.
    LaunchedEffect(form.saved) { if (form.saved) onBack() }

    Column(Modifier.fillMaxSize().imePadding()) {
        EduTopBar(if (form.isEdit) "Edit session" else "Log study session", onBack)
        if (subjects.isEmpty()) {
            EmptyState(
                title = "Create a subject first",
                message = "A study session belongs to a subject. Add one to get started.",
                action = { Button(onClick = onGoToSubjects) { Text("Go to subjects") } },
            )
        } else {
            SessionFormContent(
                form = form,
                subjects = subjects,
                onSubject = vm::onSubject,
                onDuration = vm::onDuration,
                onDate = vm::onDate,
                onNotes = vm::onNotes,
                onSave = vm::save,
            )
        }
    }
}

/** Stateless form: all state is hoisted to the caller (state hoisting, Unit 2). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionFormContent(
    form: SessionFormState,
    subjects: List<Subject>,
    onSubject: (Long) -> Unit,
    onDuration: (String) -> Unit,
    onDate: (Long) -> Unit,
    onNotes: (String) -> Unit,
    onSave: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    val selected = subjects.firstOrNull { it.id == form.subjectId }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // ---- Subject dropdown ----
        ExposedDropdownMenuBox(expanded = menuOpen, onExpandedChange = { menuOpen = it }) {
            OutlinedTextField(
                value = selected?.name ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text("Subject") },
                placeholder = { Text("Choose a subject") },
                leadingIcon = selected?.let { { ColorDot(parseColorTag(it.colorHex), 14.dp) } },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen) },
                isError = form.subjectError != null,
                supportingText = { form.subjectError?.let { Text(it) } },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            )
            ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                subjects.forEach { s ->
                    DropdownMenuItem(
                        text = { Text(s.name) },
                        leadingIcon = { ColorDot(parseColorTag(s.colorHex), 14.dp) },
                        onClick = { onSubject(s.id); menuOpen = false },
                    )
                }
            }
        }

        // ---- Duration (numeric) + quick chips ----
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = form.durationText,
                onValueChange = onDuration,
                label = { Text("Duration (minutes)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = form.durationError != null,
                supportingText = { Text(form.durationError ?: "1 – ${Validation.MAX_DURATION_MINUTES} minutes") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60, 90).forEach { m ->
                    FilterChip(
                        selected = form.durationText == m.toString(),
                        onClick = { onDuration(m.toString()) },
                        label = { Text("$m") },
                    )
                }
            }
        }

        // ---- Date (picker dialog) ----
        Box {
            OutlinedTextField(
                value = formatDate(form.dateEpochDay),
                onValueChange = {},
                readOnly = true,
                label = { Text("Date") },
                trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = "Pick date") },
                isError = form.dateError != null,
                supportingText = { form.dateError?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            )
            // Transparent overlay captures taps because read-only text fields swallow clicks.
            Box(Modifier.matchParentSize().padding(bottom = 22.dp).clickable { showPicker = true })
        }

        // ---- Notes ----
        OutlinedTextField(
            value = form.notes,
            onValueChange = onNotes,
            label = { Text("Notes (optional)") },
            minLines = 3,
            maxLines = 5,
            isError = form.notesError != null,
            supportingText = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(form.notesError ?: "What did you cover?")
                    Text("${form.notes.length}/${Validation.MAX_NOTES}")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
        )

        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = MaterialTheme.shapes.large,
        ) {
            Icon(Icons.Filled.Check, null)
            Spacer8()
            Text(if (form.isEdit) "Save changes" else "Save session", style = MaterialTheme.typography.titleMedium)
        }
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = form.dateEpochDay * MILLIS_PER_DAY,
            // Future dates are not selectable (matches the validation rule).
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    utcTimeMillis / MILLIS_PER_DAY <= LocalDate.now().toEpochDay()
            },
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onDate(it / MILLIS_PER_DAY) }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun Spacer8() = androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
