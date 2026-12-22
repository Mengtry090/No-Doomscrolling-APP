package com.nodoomscrolling.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long? = null,
    val plannedDurationSec: Int,
    val focusedDurationSec: Int = 0,
    val distractionCount: Int = 0,
    val finalState: String,
)
