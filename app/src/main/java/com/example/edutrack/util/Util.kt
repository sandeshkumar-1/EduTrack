package com.example.edutrack.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

// ---------------------------------------------------------------------------------
// Date helpers
// ---------------------------------------------------------------------------------

private val longDate = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())
private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

fun formatDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(longDate)
fun formatShortDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(shortDate)

/** Monday of the week containing [date] (weeks run Monday-Sunday). */
fun weekStart(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** "2h 15m", "45m", "3h". */
fun formatDuration(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return when {
        h == 0 -> "${m}m"
        m == 0 -> "${h}h"
        else -> "${h}h ${m}m"
    }
}

/** Hours with at most one decimal, e.g. 2.5 -> "2.5", 3.0 -> "3". */
fun formatHours(hours: Double): String =
    if (hours % 1.0 == 0.0) hours.toInt().toString() else String.format(Locale.US, "%.1f", hours)

/** "Today", "Yesterday", "3 days ago" or a date. */
fun relativeDay(epochDay: Long, today: LocalDate = LocalDate.now()): String {
    val diff = today.toEpochDay() - epochDay
    return when {
        diff == 0L -> "Today"
        diff == 1L -> "Yesterday"
        diff in 2..6 -> "$diff days ago"
        else -> formatShortDate(epochDay)
    }
}

// ---------------------------------------------------------------------------------
// Validation (pure functions -> easy to unit test)
// ---------------------------------------------------------------------------------

object Validation {
    const val MAX_DURATION_MINUTES = 24 * 60
    const val MAX_NOTES = 300
    const val MAX_SUBJECT_NAME = 30
    const val MAX_WEEKLY_GOAL_HOURS = 100.0

    /** Returns an error message, or null when [text] is a valid duration in minutes. */
    fun duration(text: String): String? {
        val t = text.trim()
        if (t.isEmpty()) return "Duration is required"
        val value = t.toIntOrNull() ?: return "Enter whole minutes (numbers only)"
        if (value <= 0) return "Duration must be at least 1 minute"
        if (value > MAX_DURATION_MINUTES) return "Duration cannot exceed 24 hours (1440 min)"
        return null
    }

    fun subjectSelected(subjectId: Long?): String? =
        if (subjectId == null) "Please choose a subject" else null

    fun date(epochDay: Long?, today: LocalDate = LocalDate.now()): String? = when {
        epochDay == null -> "Please pick a date"
        epochDay > today.toEpochDay() -> "Date cannot be in the future"
        else -> null
    }

    fun notes(text: String): String? =
        if (text.length > MAX_NOTES) "Notes are limited to $MAX_NOTES characters" else null

    fun subjectName(text: String): String? {
        val t = text.trim()
        return when {
            t.isEmpty() -> "Subject name is required"
            t.length > MAX_SUBJECT_NAME -> "Max $MAX_SUBJECT_NAME characters"
            else -> null
        }
    }

    fun weeklyGoal(text: String): String? {
        val t = text.trim()
        if (t.isEmpty()) return "Weekly goal is required"
        val v = t.toDoubleOrNull() ?: return "Enter a number, e.g. 5 or 7.5"
        if (v <= 0.0) return "Goal must be greater than 0"
        if (v > MAX_WEEKLY_GOAL_HOURS) return "Goal cannot exceed ${MAX_WEEKLY_GOAL_HOURS.toInt()} hours"
        return null
    }
}

// ---------------------------------------------------------------------------------
// Streak calculation
// ---------------------------------------------------------------------------------

data class Streaks(val current: Int, val best: Int)

/**
 * [studyDays] = distinct epoch days that have >= 1 session (any order).
 * Current streak counts consecutive days ending today - or yesterday, so a streak is not
 * "broken" until a full day has been missed.
 */
fun computeStreaks(studyDays: List<Long>, today: LocalDate = LocalDate.now()): Streaks {
    if (studyDays.isEmpty()) return Streaks(0, 0)
    val days = studyDays.toSortedSet()

    var best = 0
    var run = 0
    var prev: Long? = null
    for (d in days) {
        run = if (prev != null && d == prev + 1) run + 1 else 1
        if (run > best) best = run
        prev = d
    }

    val todayDay = today.toEpochDay()
    var cursor = if (days.contains(todayDay)) todayDay else todayDay - 1
    var current = 0
    while (days.contains(cursor)) {
        current++
        cursor--
    }
    return Streaks(current, best)
}
