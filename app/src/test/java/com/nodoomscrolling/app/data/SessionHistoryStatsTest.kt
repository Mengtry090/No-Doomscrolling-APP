package com.nodoomscrolling.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class SessionHistoryStatsTest {

    private val zone = ZoneOffset.UTC

    private fun epochFor(date: LocalDate, hour: Int = 10): Long =
        date.atTime(hour, 0).toInstant(zone).toEpochMilli()

    @Test
    fun `empty session list returns zeroed summary`() {
        val summary = SessionHistoryStats.computeSummary(
            sessions = emptyList(),
            today = LocalDate.of(2026, 12, 22),
            zoneId = zone,
        )

        assertEquals(SessionHistorySummary(), summary)
    }

    @Test
    fun `computes consecutive day streak across multiple sessions per day`() {
        val today = LocalDate.of(2026, 12, 22)
        val sessions = listOf(
            FocusSessionEntity(
                id = 1,
                startedAtEpochMs = epochFor(today, 9),
                endedAtEpochMs = epochFor(today, 9) + 1_500_000L,
                plannedDurationSec = 1_500,
                focusedDurationSec = 1_500,
                distractionCount = 0,
                finalState = "COMPLETED",
            ),
            FocusSessionEntity(
                id = 2,
                startedAtEpochMs = epochFor(today, 14),
                endedAtEpochMs = epochFor(today, 14) + 1_800_000L,
                plannedDurationSec = 1_500,
                focusedDurationSec = 1_500,
                distractionCount = 2,
                finalState = "COMPLETED",
            ),
            FocusSessionEntity(
                id = 3,
                startedAtEpochMs = epochFor(today.minusDays(1), 11),
                endedAtEpochMs = epochFor(today.minusDays(1), 11) + 900_000L,
                plannedDurationSec = 900,
                focusedDurationSec = 900,
                distractionCount = 1,
                finalState = "COMPLETED",
            ),
            FocusSessionEntity(
                id = 4,
                startedAtEpochMs = epochFor(today.minusDays(2), 18),
                endedAtEpochMs = epochFor(today.minusDays(2), 18) + 600_000L,
                plannedDurationSec = 600,
                focusedDurationSec = 600,
                distractionCount = 0,
                finalState = "COMPLETED",
            ),
            // Gap on minusDays(3), so minusDays(4) must not extend streak.
            FocusSessionEntity(
                id = 5,
                startedAtEpochMs = epochFor(today.minusDays(4), 10),
                endedAtEpochMs = epochFor(today.minusDays(4), 10) + 600_000L,
                plannedDurationSec = 600,
                focusedDurationSec = 600,
                distractionCount = 0,
                finalState = "COMPLETED",
            ),
        )

        val summary = SessionHistoryStats.computeSummary(sessions, today = today, zoneId = zone)

        assertEquals(3, summary.currentStreakDays)
        assertEquals(5, summary.totalCompletedSessions)
        assertEquals(5_100L, summary.totalFocusedSeconds)
        assertEquals(300L, summary.totalPausedSeconds)
        assertEquals(3, summary.totalPauseCount)
    }

    @Test
    fun `exited session does not count toward streak or completed total`() {
        val today = LocalDate.of(2026, 12, 22)
        val sessions = listOf(
            FocusSessionEntity(
                id = 1,
                startedAtEpochMs = epochFor(today, 9),
                endedAtEpochMs = epochFor(today, 9) + 300_000L,
                plannedDurationSec = 1_500,
                focusedDurationSec = 240,
                distractionCount = 1,
                finalState = "EMERGENCY_EXIT",
            ),
            FocusSessionEntity(
                id = 2,
                startedAtEpochMs = epochFor(today.minusDays(1), 11),
                endedAtEpochMs = epochFor(today.minusDays(1), 11) + 900_000L,
                plannedDurationSec = 900,
                focusedDurationSec = 900,
                distractionCount = 0,
                finalState = "COMPLETED",
            ),
        )

        val summary = SessionHistoryStats.computeSummary(sessions, today = today, zoneId = zone)

        assertEquals(1, summary.currentStreakDays)
        assertEquals(1, summary.totalCompletedSessions)
        assertEquals(1_140L, summary.totalFocusedSeconds)
        assertEquals(60L, summary.totalPausedSeconds)
    }

    @Test
    fun `formatDuration formats seconds minutes and hours cleanly`() {
        assertEquals("45s", SessionHistoryStats.formatDuration(45))
        assertEquals("2m 5s", SessionHistoryStats.formatDuration(125))
        assertEquals("25m", SessionHistoryStats.formatDuration(1_500))
        assertEquals("1h 15m", SessionHistoryStats.formatDuration(4_500))
    }
}
