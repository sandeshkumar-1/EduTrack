package com.example.edutrack.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.edutrack.EduTrackApp
import com.example.edutrack.Messenger
import com.example.edutrack.data.SessionWithSubject
import com.example.edutrack.data.StudyRepository
import com.example.edutrack.data.StudySession
import com.example.edutrack.data.Subject
import com.example.edutrack.ui.theme.SubjectPalette
import com.example.edutrack.ui.theme.toHex
import com.example.edutrack.util.Streaks
import com.example.edutrack.util.Validation
import com.example.edutrack.util.computeStreaks
import com.example.edutrack.util.weekStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Keeps StateFlows alive for 5 s across configuration changes (rotation) then stops collecting. */
private val WhileUi = SharingStarted.WhileSubscribed(5_000)

private fun CreationExtras.container() = (this[APPLICATION_KEY] as EduTrackApp).container

// =====================================================================================
// Dashboard
// =====================================================================================

data class SubjectProgress(
    val subject: Subject,
    val weekMinutes: Int,
    val lastStudiedDay: Long?,
) {
    val goalMinutes: Int get() = (subject.weeklyGoalHours * 60).toInt()
    val fraction: Float
        get() = if (goalMinutes == 0) 0f else (weekMinutes.toFloat() / goalMinutes).coerceIn(0f, 1f)
}

data class DashboardState(
    val todayMinutes: Int = 0,
    val weekMinutes: Int = 0,
    val weeklyGoalMinutes: Int = 0,
    val streaks: Streaks = Streaks(0, 0),
    val subjects: List<SubjectProgress> = emptyList(),
    val recent: List<SessionWithSubject> = emptyList(),
    val loaded: Boolean = false,
) {
    val goalFraction: Float
        get() = if (weeklyGoalMinutes == 0) 0f
        else (weekMinutes.toFloat() / weeklyGoalMinutes).coerceIn(0f, 1f)
}

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(private val repo: StudyRepository) : ViewModel() {

    private val today = MutableStateFlow(LocalDate.now())

    /** Called when the screen is shown so the dashboard rolls over at midnight. */
    fun refreshDate() = today.update { LocalDate.now() }

    private val totals = today.flatMapLatest { d ->
        val start = weekStart(d)
        combine(
            repo.minutesBetween(d.toEpochDay(), d.toEpochDay()),
            repo.minutesBetween(start.toEpochDay(), start.plusDays(6).toEpochDay()),
            repo.minutesPerSubject(start.toEpochDay(), start.plusDays(6).toEpochDay()),
        ) { todayMin, weekMin, perSubject -> Triple(todayMin, weekMin, perSubject) }
    }

    val state: StateFlow<DashboardState> = combine(
        totals, repo.subjects, repo.sessions, repo.studyDays, today
    ) { (todayMin, weekMin, perSubject), subjects, sessions, days, d ->
        val perMap = perSubject.associate { it.subjectId to it.totalMinutes }
        val lastDay = sessions.groupBy { it.session.subjectId }
            .mapValues { (_, v) -> v.maxOf { it.session.dateEpochDay } }
        DashboardState(
            todayMinutes = todayMin,
            weekMinutes = weekMin,
            weeklyGoalMinutes = subjects.sumOf { (it.weeklyGoalHours * 60).toInt() },
            streaks = computeStreaks(days, d),
            subjects = subjects.map { SubjectProgress(it, perMap[it.id] ?: 0, lastDay[it.id]) },
            recent = sessions.take(3),
            loaded = true,
        )
    }.stateIn(viewModelScope, WhileUi, DashboardState())

    companion object {
        val Factory = viewModelFactory {
            initializer { DashboardViewModel(container().repository) }
        }
    }
}

// =====================================================================================
// Session history (filter by subject and/or date range)
// =====================================================================================

data class HistoryFilter(
    val subjectId: Long? = null,
    val fromDay: Long? = null,
    val toDay: Long? = null,
) {
    val isActive get() = subjectId != null || fromDay != null
}

data class HistoryState(
    val items: List<SessionWithSubject> = emptyList(),
    val totalCount: Int = 0,
    val filteredMinutes: Int = 0,
    val loaded: Boolean = false,
)

class HistoryViewModel(repo: StudyRepository) : ViewModel() {

    private val _filter = MutableStateFlow(HistoryFilter())
    val filter: StateFlow<HistoryFilter> = _filter.asStateFlow()

    val subjects: StateFlow<List<Subject>> =
        repo.subjects.stateIn(viewModelScope, WhileUi, emptyList())

    val state: StateFlow<HistoryState> = combine(repo.sessions, _filter) { all, f ->
        val filtered = all.filter { s ->
            (f.subjectId == null || s.session.subjectId == f.subjectId) &&
                (f.fromDay == null || s.session.dateEpochDay >= f.fromDay) &&
                (f.toDay == null || s.session.dateEpochDay <= f.toDay)
        }
        HistoryState(filtered, all.size, filtered.sumOf { it.session.durationMinutes }, true)
    }.stateIn(viewModelScope, WhileUi, HistoryState())

    fun setSubject(id: Long?) = _filter.update { it.copy(subjectId = id) }
    fun setRange(from: Long?, to: Long?) = _filter.update { it.copy(fromDay = from, toDay = to) }
    fun clearDates() = _filter.update { it.copy(fromDay = null, toDay = null) }
    fun clearAll() { _filter.value = HistoryFilter() }

    companion object {
        val Factory = viewModelFactory {
            initializer { HistoryViewModel(container().repository) }
        }
    }
}

// =====================================================================================
// Add / Edit session form
// =====================================================================================

data class SessionFormState(
    val editingId: Long? = null,
    val subjectId: Long? = null,
    val durationText: String = "",
    val dateEpochDay: Long = LocalDate.now().toEpochDay(),
    val notes: String = "",
    val subjectError: String? = null,
    val durationError: String? = null,
    val dateError: String? = null,
    val notesError: String? = null,
    val saved: Boolean = false,
    val loading: Boolean = false,
) {
    val isEdit get() = editingId != null
}

class SessionFormViewModel(
    savedState: SavedStateHandle,
    private val repo: StudyRepository,
    private val messenger: Messenger,
) : ViewModel() {

    private val sessionId: Long = savedState.get<Long>("sessionId") ?: -1L

    private val _form = MutableStateFlow(SessionFormState(loading = sessionId != -1L))
    val form: StateFlow<SessionFormState> = _form.asStateFlow()

    val subjects: StateFlow<List<Subject>> =
        repo.subjects.stateIn(viewModelScope, WhileUi, emptyList())

    init {
        if (sessionId != -1L) {
            viewModelScope.launch {
                val s = repo.getSession(sessionId)
                _form.value = if (s == null) SessionFormState() else SessionFormState(
                    editingId = s.id,
                    subjectId = s.subjectId,
                    durationText = s.durationMinutes.toString(),
                    dateEpochDay = s.dateEpochDay,
                    notes = s.notes,
                )
            }
        }
    }

    // Each setter clears that field's error as soon as the user edits it.
    fun onSubject(id: Long) = _form.update { it.copy(subjectId = id, subjectError = null) }
    fun onDuration(text: String) {
        // Digits only: blocks letters/decimals at the keyboard level, too.
        val clean = text.filter { it.isDigit() }.take(4)
        _form.update { it.copy(durationText = clean, durationError = null) }
    }
    fun onDate(epochDay: Long) = _form.update { it.copy(dateEpochDay = epochDay, dateError = null) }
    fun onNotes(text: String) = _form.update { it.copy(notes = text.take(Validation.MAX_NOTES + 20), notesError = null) }

    fun save() {
        val f = _form.value
        val errors = f.copy(
            subjectError = Validation.subjectSelected(f.subjectId),
            durationError = Validation.duration(f.durationText),
            dateError = Validation.date(f.dateEpochDay),
            notesError = Validation.notes(f.notes),
        )
        _form.value = errors
        if (listOf(errors.subjectError, errors.durationError, errors.dateError, errors.notesError)
                .any { it != null }
        ) return

        viewModelScope.launch {
            val session = StudySession(
                id = f.editingId ?: 0,
                subjectId = f.subjectId!!,
                durationMinutes = f.durationText.trim().toInt(),
                dateEpochDay = f.dateEpochDay,
                notes = f.notes.trim(),
            )
            if (f.isEdit) repo.updateSession(session) else repo.addSession(session)
            messenger.show(if (f.isEdit) "Session updated" else "Session logged")
            _form.update { it.copy(saved = true) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                SessionFormViewModel(createSavedStateHandle(), c.repository, c.messenger)
            }
        }
    }
}

// =====================================================================================
// Session detail
// =====================================================================================

class SessionDetailViewModel(
    savedState: SavedStateHandle,
    private val repo: StudyRepository,
    private val messenger: Messenger,
) : ViewModel() {

    private val sessionId: Long = savedState.get<Long>("sessionId") ?: -1L

    /** null while deleted / not found. */
    val session: StateFlow<SessionWithSubject?> =
        repo.observeSession(sessionId).stateIn(viewModelScope, WhileUi, null)

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    fun delete() {
        val s = session.value?.session ?: return
        viewModelScope.launch {
            repo.deleteSession(s)
            messenger.show("Session deleted")
            _deleted.value = true
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                SessionDetailViewModel(createSavedStateHandle(), c.repository, c.messenger)
            }
        }
    }
}

// =====================================================================================
// Subject manager
// =====================================================================================

data class SubjectEditorState(
    val editingId: Long? = null,
    val name: String = "",
    val colorHex: String = SubjectPalette.first().toHex(),
    val goalText: String = "5",
    val nameError: String? = null,
    val goalError: String? = null,
) {
    val isEdit get() = editingId != null
}

class SubjectViewModel(
    private val repo: StudyRepository,
    private val messenger: Messenger,
) : ViewModel() {

    val subjects: StateFlow<List<Subject>> =
        repo.subjects.stateIn(viewModelScope, WhileUi, emptyList())

    /** Total minutes ever logged per subject, shown on each card. */
    val totals: StateFlow<Map<Long, Int>> = repo.sessions.map { list ->
        list.groupBy { it.session.subjectId }.mapValues { (_, v) -> v.sumOf { it.session.durationMinutes } }
    }.stateIn(viewModelScope, WhileUi, emptyMap())

    private val _editor = MutableStateFlow<SubjectEditorState?>(null)
    val editor: StateFlow<SubjectEditorState?> = _editor.asStateFlow()

    fun openNew() { _editor.value = SubjectEditorState() }

    fun openEdit(s: Subject) {
        _editor.value = SubjectEditorState(
            editingId = s.id, name = s.name, colorHex = s.colorHex,
            goalText = if (s.weeklyGoalHours % 1.0 == 0.0) s.weeklyGoalHours.toInt().toString()
            else s.weeklyGoalHours.toString(),
        )
    }

    fun closeEditor() { _editor.value = null }
    fun onName(v: String) = _editor.update { it?.copy(name = v, nameError = null) }
    fun onColor(hex: String) = _editor.update { it?.copy(colorHex = hex) }
    fun onGoal(v: String) = _editor.update {
        it?.copy(goalText = v.filter { c -> c.isDigit() || c == '.' }.take(5), goalError = null)
    }

    fun saveEditor() {
        val e = _editor.value ?: return
        viewModelScope.launch {
            var nameErr = Validation.subjectName(e.name)
            if (nameErr == null && repo.subjectNameTaken(e.name, e.editingId ?: 0)) {
                nameErr = "A subject with this name already exists"
            }
            val goalErr = Validation.weeklyGoal(e.goalText)
            if (nameErr != null || goalErr != null) {
                _editor.update { it?.copy(nameError = nameErr, goalError = goalErr) }
                return@launch
            }
            val subject = Subject(
                id = e.editingId ?: 0,
                name = e.name.trim(),
                colorHex = e.colorHex,
                weeklyGoalHours = e.goalText.trim().toDouble(),
            )
            if (e.isEdit) repo.updateSubject(subject) else repo.addSubject(subject)
            messenger.show(if (e.isEdit) "Subject updated" else "Subject added")
            _editor.value = null
        }
    }

    fun delete(s: Subject) {
        viewModelScope.launch {
            repo.deleteSubject(s)
            messenger.show("\"${s.name}\" and its sessions were deleted")
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = container()
                SubjectViewModel(c.repository, c.messenger)
            }
        }
    }
}

// =====================================================================================
// Progress / stats
// =====================================================================================

enum class StatsRange(val label: String) { WEEK("This week"), MONTH("30 days"), ALL("All time") }

data class SubjectBar(val subject: Subject, val minutes: Int)
data class DayBar(val date: LocalDate, val minutes: Int)

data class StatsState(
    val range: StatsRange = StatsRange.WEEK,
    val bars: List<SubjectBar> = emptyList(),
    val last7: List<DayBar> = emptyList(),
    val totalMinutes: Int = 0,
    val sessionCount: Int = 0,
    val streaks: Streaks = Streaks(0, 0),
    val avgPerActiveDay: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(private val repo: StudyRepository) : ViewModel() {

    private val range = MutableStateFlow(StatsRange.WEEK)
    fun setRange(r: StatsRange) { range.value = r }

    private val perSubject = range.flatMapLatest { r ->
        val today = LocalDate.now()
        val (from, to) = when (r) {
            StatsRange.WEEK -> weekStart(today).toEpochDay() to weekStart(today).plusDays(6).toEpochDay()
            StatsRange.MONTH -> today.minusDays(29).toEpochDay() to today.toEpochDay()
            StatsRange.ALL -> 0L to Long.MAX_VALUE
        }
        repo.minutesPerSubject(from, to)
    }

    val state: StateFlow<StatsState> = combine(
        range, perSubject, repo.subjects, repo.sessions, repo.studyDays
    ) { r, per, subjects, sessions, days ->
        val map = per.associate { it.subjectId to it.totalMinutes }
        val bars = subjects.map { SubjectBar(it, map[it.id] ?: 0) }.sortedByDescending { it.minutes }
        val today = LocalDate.now()
        val byDay = sessions.groupBy { it.session.dateEpochDay }
            .mapValues { (_, v) -> v.sumOf { it.session.durationMinutes } }
        val last7 = (6 downTo 0).map { off ->
            val d = today.minusDays(off.toLong())
            DayBar(d, byDay[d.toEpochDay()] ?: 0)
        }
        val total = bars.sumOf { it.minutes }
        val activeDays = byDay.size
        StatsState(
            range = r,
            bars = bars,
            last7 = last7,
            totalMinutes = total,
            sessionCount = sessions.size,
            streaks = computeStreaks(days, today),
            avgPerActiveDay = if (activeDays == 0) 0 else byDay.values.sum() / activeDays,
        )
    }.stateIn(viewModelScope, WhileUi, StatsState())

    companion object {
        val Factory = viewModelFactory {
            initializer { StatsViewModel(container().repository) }
        }
    }
}
