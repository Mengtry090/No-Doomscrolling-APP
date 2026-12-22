package com.nodoomscrolling.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Aggregated summary statistics computed from persisted [FocusSessionEntity] records.
 */
data class SessionHistorySummary(
    val totalCompletedSessions: Int = 0,
    val totalFocusedSeconds: Long = 0L,
    val totalPausedSeconds: Long = 0L,
    val totalPauseCount: Int = 0,
    val currentStreakDays: Int = 0,
)

/**
 * Pure, unit-testable helper for session history summaries, streaks, and formatting.
 */
object SessionHistoryStats {
    private val DATE_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.US)

    fun computeSummary(
        sessions: List<FocusSessionEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): SessionHistorySummary {
        if (sessions.isEmpty()) return SessionHistorySummary()

        var completedCount = 0
        var totalFocusedSec = 0L
        var totalPausedSec = 0L
        var totalPauses = 0
        val completedDates = HashSet<LocalDate>()

        for (session in sessions) {
            val focusedSec = session.focusedDurationSec.coerceAtLeast(0).toLong()
            totalFocusedSec += focusedSec
            totalPausedSec += estimatePausedSeconds(session)
            totalPauses += session.distractionCount.coerceAtLeast(0)

            if (session.finalState == "COMPLETED") {
                completedCount += 1
                val epochMs = session.endedAtEpochMs ?: session.startedAtEpochMs
                val date = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()
                completedDates.add(date)
            }
        }

        val streak = calculateStreakDays(completedDates, today)
        return SessionHistorySummary(
            totalCompletedSessions = completedCount,
            totalFocusedSeconds = totalFocusedSec,
            totalPausedSeconds = totalPausedSec,
            totalPauseCount = totalPauses,
            currentStreakDays = streak,
        )
    }

    /**
     * Estimates paused time from planned vs focused elapsed span when an end timestamp exists.
     */
    fun estimatePausedSeconds(session: FocusSessionEntity): Long {
        val endedAt = session.endedAtEpochMs ?: return 0L
        val elapsedSec = ((endedAt - session.startedAtEpochMs) / 1_000L).coerceAtLeast(0L)
        val focusedSec = session.focusedDurationSec.coerceAtLeast(0).toLong()
        return (elapsedSec - focusedSec).coerceAtLeast(0L)
    }

    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3_600L
        val minutes = (safe % 3_600L) / 60L
        val seconds = safe % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> if (seconds > 0L && minutes < 10L) "${minutes}m ${seconds}s" else "${minutes}m"
            else -> "${seconds}s"
        }
    }

    fun formatSessionDate(
        epochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = Instant.ofEpochMilli(epochMs).atZone(zoneId).format(DATE_FORMATTER)

    private fun calculateStreakDays(
        completedDates: Set<LocalDate>,
        today: LocalDate,
    ): Int {
        if (completedDates.isEmpty()) return 0

        // Allow an active streak to start from today or yesterday (before today's session finishes).
        var cursor = when {
            today in completedDates -> today
            today.minusDays(1) in completedDates -> today.minusDays(1)
            else -> return 0
        }

        var streak = 0
        while (cursor in completedDates) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}
