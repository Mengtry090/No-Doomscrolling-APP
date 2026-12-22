package com.nodoomscrolling.app.blocker

import kotlinx.coroutines.flow.Flow

/**
 * Contract for the app/screen blocker subsystem.
 * Implementations belong strictly inside the blocker/ package.
 */
interface BlockerController {
    val activeBlocks: Flow<Set<String>>

    suspend fun enableBlocking(blockedPackages: Set<String>)
    suspend fun disableBlocking()
    fun hasRequiredPermissions(): Boolean
}
