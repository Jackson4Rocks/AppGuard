package dev.jackson4rocks.appguard

import dev.jackson4rocks.appguard.data.AuthSession
import dev.jackson4rocks.appguard.data.Schedule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AuthSessionTest {

    @Test
    fun validSessionReturnsTrue() {
        val now = 1000L
        val session = AuthSession("com.example.app", now - 100, 60000L)
        assertTrue(session.isValid(now))
    }

    @Test
    fun expiredSessionReturnsFalse() {
        val now = 120_000L
        val session = AuthSession("com.example.app", 1000L, 60_000L, leftAppAt = 50_000L)
        assertFalse(session.isValid(now))
    }

    @Test
    fun neverSessionReturnsFalse() {
        val now = 1000L
        val session = AuthSession("com.example.app", 0L, 0L)
        assertFalse(session.isValid(now))
    }

    @Test
    fun immediatePolicyStaysUnlockedUntilLeavingApp() {
        val session = AuthSession("com.example.app", 1000L, 0L)

        assertTrue(session.isValid(5000L))
        assertFalse(session.copy(leftAppAt = 5000L).isValid(5000L))
    }

    @Test
    fun timeoutStartsWhenLeavingApp() {
        val session = AuthSession("com.example.app", 1000L, 30_000L, leftAppAt = 20_000L)

        assertTrue(session.isValid(49_999L))
        assertFalse(session.isValid(50_000L))
    }

    @Test
    fun screenOffRelocksTheSession() {
        val session = AuthSession("com.example.app", 1000L, Long.MAX_VALUE)

        assertFalse(session.isValid(5000L, screenOffAt = 4000L))
    }
}

class ScheduleTest {

    private fun weekday(weekday: Int) = Calendar.SUNDAY.plus(weekday - 1)

    @Test
    fun withinWindowReturnsTrue() {
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.JANUARY, 5, 12, 0, 0) // Monday 12:00
        cal.set(Calendar.MILLISECOND, 0)

        val schedule = Schedule(
            id = "s1", name = "Work",
            weekdays = setOf(Calendar.MONDAY),
            startHour = 9, startMinute = 0,
            endHour = 17, endMinute = 0,
            enabled = true
        )

        assertTrue(schedule.isActive(cal))
    }

    @Test
    fun outsideWeekdayReturnsFalse() {
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.JANUARY, 5, 12, 0, 0) // Monday
        cal.set(Calendar.MILLISECOND, 0)

        val schedule = Schedule(
            id = "s1", name = "Work",
            weekdays = setOf(Calendar.SATURDAY),
            startHour = 9, startMinute = 0,
            endHour = 17, endMinute = 0,
            enabled = true
        )

        assertFalse(schedule.isActive(cal))
    }

    @Test
    fun outsideTimeWindowReturnsFalse() {
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.JANUARY, 5, 8, 0, 0) // Monday 08:00 (before 09:00)
        cal.set(Calendar.MILLISECOND, 0)

        val schedule = Schedule(
            id = "s1", name = "Work",
            weekdays = setOf(Calendar.MONDAY),
            startHour = 9, startMinute = 0,
            endHour = 17, endMinute = 0,
            enabled = true
        )

        assertFalse(schedule.isActive(cal))
    }

    @Test
    fun overnightScheduleAfterStartReturnsTrue() {
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.JANUARY, 5, 23, 0, 0) // Monday 23:00
        cal.set(Calendar.MILLISECOND, 0)

        val schedule = Schedule(
            id = "s1", name = "Night",
            weekdays = setOf(Calendar.MONDAY),
            startHour = 22, startMinute = 0,
            endHour = 6, endMinute = 0,
            enabled = true
        )

        assertTrue(schedule.isActive(cal))
    }

    @Test
    fun overnightScheduleBeforeEndReturnsTrue() {
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.JANUARY, 6, 4, 0, 0) // Tuesday 04:00
        cal.set(Calendar.MILLISECOND, 0)

        val schedule = Schedule(
            id = "s1", name = "Night",
            weekdays = setOf(Calendar.MONDAY),
            startHour = 22, startMinute = 0,
            endHour = 6, endMinute = 0,
            enabled = true
        )

        assertTrue(schedule.isActive(cal))
    }

    @Test
    fun disabledScheduleReturnsFalse() {
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.JANUARY, 5, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)

        val schedule = Schedule(
            id = "s1", name = "Work",
            weekdays = setOf(Calendar.MONDAY),
            startHour = 9, startMinute = 0,
            endHour = 17, endMinute = 0,
            enabled = false
        )

        assertFalse(schedule.isActive(cal))
    }
}
