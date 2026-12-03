package dev.jackson4rocks.appguard.repository

import android.content.Context
import android.os.SystemClock
import dev.jackson4rocks.appguard.data.AuthHistoryEntry
import dev.jackson4rocks.appguard.security.EncryptedStorage
import dev.jackson4rocks.appguard.data.AuthSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AuthSessionRepository {

    fun getSession(packageName: String): AuthSession? = sessions[packageName]

    fun record(packageName: String, graceMs: Long, now: Long) {
        sessions[packageName] = AuthSession(packageName, now, graceMs)
    }

    fun clear(packageName: String) {
        sessions.remove(packageName)
    }

    fun clearAll() {
        sessions.clear()
    }

    fun markLeft(packageName: String, now: Long) {
        sessions.computeIfPresent(packageName) { _, session ->
            if (session.leftAppAt > session.unlockedAt) session
            else session.copy(leftAppAt = now.coerceAtLeast(session.unlockedAt + 1L))
        }
    }

    fun markEntered(packageName: String, now: Long) {
        sessions.computeIfPresent(packageName) { _, session ->
            if (session.isValid(now)) session.copy(leftAppAt = 0L) else session
        }
    }

    fun isAuthenticated(packageName: String, now: Long, screenOffAt: Long = 0L): Boolean {
        return sessions[packageName]?.isValid(now, screenOffAt) == true
    }

    companion object {
        private val sessions = ConcurrentHashMap<String, AuthSession>()
    }
}

suspend fun recordSuccessfulUnlock(context: Context, packageName: String, method: String) {
    val appContext = context.applicationContext
    withContext(Dispatchers.IO) {
        val encryptedStorage = EncryptedStorage(appContext)
        val policyRepo = AppLockPolicyRepository(appContext, encryptedStorage)
        AuthSessionRepository().record(
            packageName,
            policyRepo.getGraceMs(packageName),
            SystemClock.elapsedRealtime()
        )
        AuthHistoryRepository(appContext).record(
            AuthHistoryEntry(packageName, System.currentTimeMillis(), method, true)
        )
    }
}
