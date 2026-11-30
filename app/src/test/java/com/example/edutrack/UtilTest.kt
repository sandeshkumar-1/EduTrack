package com.example.edutrack

import com.example.edutrack.util.Validation
import com.example.edutrack.util.computeStreaks
import com.example.edutrack.util.formatDuration
import com.example.edutrack.util.formatHours
import com.example.edutrack.util.weekStart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import java.time.LocalDate
import org.junit.Test

class UtilTest {

    private val today = LocalDate.of(2026, 11, 29) // a Sunday

    @Test fun duration_rejectsEmpty() = assertNotNull(Validation.duration("  "))
    @Test fun duration_rejectsText() = assertNotNull(Validation.duration("abc"))
    @Test fun duration_rejectsDecimal() = assertNotNull(Validation.duration("1.5"))
    @Test fun duration_rejectsZeroAndNegative() {
        assertNotNull(Validation.duration("0"))
        assertNotNull(Validation.duration("-5"))
    }
    @Test fun duration_rejectsOver24h() = assertNotNull(Validation.duration("1441"))
    @Test fun duration_acceptsValid() {
        assertNull(Validation.duration("45"))
        assertNull(Validation.duration("1440"))
    }

    @Test fun date_rejectsFuture() =
        assertNotNull(Validation.date(today.plusDays(1).toEpochDay(), today))
    @Test fun date_acceptsToday() = assertNull(Validation.date(today.toEpochDay(), today))

    @Test fun goal_validation() {
        assertNotNull(Validation.weeklyGoal(""))
        assertNotNull(Validation.weeklyGoal("x"))
        assertNotNull(Validation.weeklyGoal("0"))
        assertNotNull(Validation.weeklyGoal("101"))
        assertNull(Validation.weeklyGoal("7.5"))
    }

    @Test fun subjectName_validation() {
        assertNotNull(Validation.subjectName("   "))
        assertNotNull(Validation.subjectName("x".repeat(31)))
        assertNull(Validation.subjectName("Kotlin"))
    }

    @Test fun formatting() {
        assertEquals("45m", formatDuration(45))
        assertEquals("2h", formatDuration(120))
        assertEquals("1h 30m", formatDuration(90))
        assertEquals("3", formatHours(3.0))
        assertEquals("2.5", formatHours(2.5))
    }

    @Test fun weekStart_isMonday() {
        assertEquals(LocalDate.of(2026, 11, 23), weekStart(today))
    }

    @Test fun streak_emptyIsZero() = assertEquals(0, computeStreaks(emptyList(), today).current)

    @Test fun streak_countsConsecutiveDaysEndingToday() {
        val t = today.toEpochDay()
        val (current, best) = computeStreaks(listOf(t, t - 1, t - 2, t - 5), today)
        assertEquals(3, current)
        assertEquals(3, best)
    }

    @Test fun streak_survivesUntilEndOfYesterday() {
        val t = today.toEpochDay()
        assertEquals(2, computeStreaks(listOf(t - 1, t - 2), today).current)
    }

    @Test fun streak_breaksAfterMissedDay() {
        val t = today.toEpochDay()
        val (current, best) = computeStreaks(listOf(t - 2, t - 3, t - 4, t - 5), today)
        assertEquals(0, current)
        assertEquals(4, best)
    }
}
