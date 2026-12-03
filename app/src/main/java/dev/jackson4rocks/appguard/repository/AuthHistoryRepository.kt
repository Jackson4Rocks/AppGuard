package dev.jackson4rocks.appguard.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.jackson4rocks.appguard.data.AuthHistoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.historyStore by preferencesDataStore(name = "applock_history")

private object HistoryKeys {
    val HISTORY_JSON = stringPreferencesKey("history_json")
}

private const val MAX_HISTORY_ENTRIES = 500

class AuthHistoryRepository(private val context: Context) {

    val history: Flow<List<AuthHistoryEntry>> = context.historyStore.data.map { prefs ->
        val json = prefs[HistoryKeys.HISTORY_JSON]
        if (json.isNullOrBlank()) emptyList<AuthHistoryEntry>()
        else json.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 4) return@mapNotNull null
            AuthHistoryEntry(parts[0], parts[1].toLongOrNull() ?: 0L, parts[2], parts[3].toBoolean())
        }.reversed().take(MAX_HISTORY_ENTRIES)
    }

    suspend fun record(entry: AuthHistoryEntry) {
        val current = history.first()
        val updated = (listOf(entry) + current).take(MAX_HISTORY_ENTRIES)
        val json = updated.map { e -> "${e.packageName}|${e.timestamp}|${e.method}|${e.success}" }.joinToString("\n")
        context.historyStore.edit { it[HistoryKeys.HISTORY_JSON] = json }
    }

    suspend fun clear() {
        context.historyStore.edit { it.remove(HistoryKeys.HISTORY_JSON) }
    }

    suspend fun failedCountFor(packageName: String, withinMs: Long, now: Long): Int {
        val cutoff = now - withinMs
        return history.first().count { e ->
            !e.success && e.packageName == packageName && e.timestamp >= cutoff
        }
    }
}
