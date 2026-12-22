package com.nodoomscrolling.app.data

import kotlinx.coroutines.flow.Flow

/**
 * Repository wrapping [FocusSessionDao] for persisting focus sessions and pause logs.
 */
class FocusSessionRepository(
    private val dao: FocusSessionDao,
) {
    fun observeSessions(): Flow<List<FocusSessionEntity>> = dao.observeAll()

    fun observePauseLogsForSession(sessionId: Long): Flow<List<PauseLogEntity>> =
        dao.observePauseLogsForSession(sessionId)

    suspend fun saveSessionWithPauseLogs(
        session: FocusSessionEntity,
        pauseLogs: List<PauseLogEntity>,
    ): Long {
        val sessionId = dao.upsert(session)
        if (pauseLogs.isNotEmpty()) {
            dao.insertPauseLogs(
                pauseLogs.map { it.copy(sessionId = sessionId) },
            )
        }
        return sessionId
    }
}
