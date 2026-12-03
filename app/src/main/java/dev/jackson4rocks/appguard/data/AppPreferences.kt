package dev.jackson4rocks.appguard.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "appguard")

class AppPreferences(private val context: Context) {

    private object Keys {
        val PROTECTED = stringPreferencesKey("protected_packages")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC = booleanPreferencesKey("biometric_enabled")
        val LOCK_TIMING = intPreferencesKey("lock_timing_minutes")
        val LOCK_ON_SCREEN_OFF = booleanPreferencesKey("lock_on_screen_off")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
    }

    val protectedPackages: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.PROTECTED]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    val lockTiming: Flow<LockTiming> = context.dataStore.data.map {
        LockTiming.fromStorageValue(it[Keys.LOCK_TIMING] ?: LockTiming.IMMEDIATE.storageValue)
    }

    val lockOnScreenOff: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.LOCK_ON_SCREEN_OFF] ?: true }

    val biometricEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[Keys.BIOMETRIC] ?: false }

    val accentColor: Flow<AccentColor> =
        context.dataStore.data.map { AccentColor.fromName(it[Keys.ACCENT_COLOR]) }

    val hasPin: Flow<Boolean> = context.dataStore.data.map { !it[Keys.PIN_HASH].isNullOrBlank() }

    suspend fun getProtectedPackages(): Set<String> = protectedPackages.first()
    suspend fun getLockTiming(): LockTiming = lockTiming.first()
    suspend fun getAccentColor(): AccentColor = accentColor.first()
    suspend fun getLockOnScreenOff(): Boolean = lockOnScreenOff.first()
    suspend fun getPinHash(): String? = context.dataStore.data.first()[Keys.PIN_HASH]
    suspend fun getPinSalt(): String? = context.dataStore.data.first()[Keys.PIN_SALT]

    suspend fun setProtectedPackages(packages: Set<String>) {
        context.dataStore.edit { it[Keys.PROTECTED] = packages.joinToString(",") }
    }

    suspend fun toggleProtected(pkg: String, protect: Boolean) {
        val current = getProtectedPackages().toMutableSet()
        if (protect) current.add(pkg) else current.remove(pkg)
        setProtectedPackages(current)
    }

    suspend fun setPin(hash: String, salt: String) {
        context.dataStore.edit {
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_SALT] = salt
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC] = enabled }
    }

    suspend fun setLockTiming(timing: LockTiming) {
        context.dataStore.edit { it[Keys.LOCK_TIMING] = timing.storageValue }
    }

    suspend fun setLockOnScreenOff(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_ON_SCREEN_OFF] = enabled }
    }

    suspend fun setAccentColor(color: AccentColor) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = color.name }
    }
}
