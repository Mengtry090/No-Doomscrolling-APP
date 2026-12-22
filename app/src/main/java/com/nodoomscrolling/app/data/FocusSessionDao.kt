package com.nodoomscrolling.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: FocusSessionEntity): Long

    @Query("SELECT * FROM focus_sessions ORDER BY startedAtEpochMs DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPauseLog(log: PauseLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPauseLogs(logs: List<PauseLogEntity>)

    @Query("SELECT * FROM pause_logs WHERE sessionId = :sessionId ORDER BY pausedAtEpochMs ASC")
    fun observePauseLogsForSession(sessionId: Long): Flow<List<PauseLogEntity>>

    @Query("SELECT * FROM pause_logs ORDER BY pausedAtEpochMs DESC")
    fun observeAllPauseLogs(): Flow<List<PauseLogEntity>>
}
