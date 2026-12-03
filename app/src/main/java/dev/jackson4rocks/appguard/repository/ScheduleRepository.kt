package dev.jackson4rocks.appguard.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.jackson4rocks.appguard.data.Schedule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.scheduleStore by preferencesDataStore(name = "applock_schedules")

private object ScheduleKeys {
    val SCHEDULES_JSON = stringPreferencesKey("schedules_json")
}

class ScheduleRepository(private val context: Context) {

    private val _schedules = MutableStateFlow<List<Schedule>>(emptyList())
    val schedules: StateFlow<List<Schedule>> = _schedules.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            _schedules.value = loadSchedules()
        }
    }

    fun getSchedules(): List<Schedule> = _schedules.value

    fun getEnabledSchedules(): List<Schedule> = _schedules.value.filter { it.enabled }

    fun getSchedule(id: String): Schedule? = _schedules.value.find { it.id == id }

    suspend fun saveSchedule(schedule: Schedule) {
        val current = _schedules.value
        val updated = (current.filter { it.id != schedule.id } + schedule)
            .sortedBy { it.name.lowercase() }
        _schedules.value = updated
        persist(updated)
    }

    suspend fun deleteSchedule(id: String) {
        val updated = _schedules.value.filter { it.id != id }
        _schedules.value = updated
        persist(updated)
    }

    suspend fun setScheduleEnabled(id: String, enabled: Boolean) {
        val updated = _schedules.value.map {
            if (it.id == id) it.copy(enabled = enabled) else it
        }
        _schedules.value = updated
        persist(updated)
    }

    private suspend fun persist(schedules: List<Schedule>) {
        val json = schedules.map { s ->
            "${s.id}|${s.name}|${s.packageNames.joinToString(";")}|${s.weekdays.joinToString(";")}|${s.startHour}|${s.startMinute}|${s.endHour}|${s.endMinute}|${s.enabled}"
        }.joinToString("\n")
        context.scheduleStore.edit { it[ScheduleKeys.SCHEDULES_JSON] = json }
    }

    private suspend fun loadSchedules(): List<Schedule> {
        val json = context.scheduleStore.data.first()[ScheduleKeys.SCHEDULES_JSON]
        if (json.isNullOrBlank()) return emptyList()
        return json.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 9) return@mapNotNull null
            Schedule(
                id = parts[0],
                name = parts[1],
                packageNames = parts[2].split(";").filter { it.isNotBlank() }.toSet(),
                weekdays = parts[3].split(";").filter { it.isNotBlank() }.map { it.toIntOrNull() }.filterNotNull().toSet(),
                startHour = parts[4].toIntOrNull() ?: 9,
                startMinute = parts[5].toIntOrNull() ?: 0,
                endHour = parts[6].toIntOrNull() ?: 17,
                endMinute = parts[7].toIntOrNull() ?: 0,
                enabled = parts[8].toBoolean()
            )
        }
    }
}
