package dev.jackson4rocks.appguard.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.jackson4rocks.appguard.data.AppPreferences
import dev.jackson4rocks.appguard.data.AppLockPolicy
import dev.jackson4rocks.appguard.data.LockTiming
import dev.jackson4rocks.appguard.data.PinStore
import dev.jackson4rocks.appguard.security.EncryptedStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.policyStore by preferencesDataStore(name = "applock_policies")

private object PolicyKeys {
    val PROTECTED_PACKAGES = stringPreferencesKey("protected_packages")
    val APP_LOCK_ENABLED = stringPreferencesKey("app_lock_enabled")
    val LOCK_ON_NEW_INSTALL = stringPreferencesKey("lock_on_new_install")
    val MASTER_KILL_SWITCH = stringPreferencesKey("master_kill_switch")
    val PIN_HASH = stringPreferencesKey("pin_hash")
    val PIN_SALT = stringPreferencesKey("pin_salt")
}

class AppLockPolicyRepository(private val context: Context,
                              private val encryptedStorage: EncryptedStorage) {

    private val encryptedPrefs by lazy { encryptedStorage }

    val appLockEnabled: Flow<Boolean> = context.policyStore.data.map {
        it[PolicyKeys.APP_LOCK_ENABLED] != "false"
    }

    val lockOnNewInstall: Flow<Boolean> = context.policyStore.data.map {
        it[PolicyKeys.LOCK_ON_NEW_INSTALL] == "true"
    }

    val masterKillSwitch: Flow<Boolean> = context.policyStore.data.map {
        it[PolicyKeys.MASTER_KILL_SWITCH] == "true"
    }

    val protectedPackages: Flow<Set<String>> =
        context.policyStore.data.combine(AppPreferences(context).protectedPackages) { prefs, legacy ->
            val stored = prefs[PolicyKeys.PROTECTED_PACKAGES]
                ?.split(",")?.filter { it.isNotBlank() }?.toSet().orEmpty()
            stored + legacy
        }

    val hasPin: Flow<Boolean> = context.policyStore.data.map {
        !it[PolicyKeys.PIN_HASH].isNullOrBlank()
    }

    suspend fun getAllPolicies(appLabels: Map<String, String>): List<AppLockPolicy> {
        val protected = protectedPackages.first()
        return protected.map { pkg ->
            AppLockPolicy(
                packageName = pkg,
                appLabel = appLabels[pkg] ?: pkg,
                isProtected = true,
                lockTiming = getLockTiming(pkg),
                biometricEnabled = getBiometricEnabled(pkg),
                lockOnScreenOff = getLockOnScreenOff(pkg)
            )
        }.sortedBy { it.appLabel.lowercase() }
    }

    suspend fun isProtected(packageName: String): Boolean =
        packageName in protectedPackages.first()

    suspend fun toggleProtected(packageName: String, protect: Boolean) {
        val current = protectedPackages.first().toMutableSet()
        if (protect) current.add(packageName) else current.remove(packageName)
        val updated = current.toSet()
        context.policyStore.edit { it[PolicyKeys.PROTECTED_PACKAGES] = updated.joinToString(",") }
        AppPreferences(context).setProtectedPackages(updated)
    }

    suspend fun setLockTiming(packageName: String, timing: LockTiming) {
        encryptedPrefs.putString("timing_$packageName", timing.storageValue.toString())
    }

    suspend fun getLockTiming(packageName: String): LockTiming {
        val raw = encryptedPrefs.getString("timing_$packageName")
        val global = AppPreferences(context).getLockTiming()
        return LockTiming.fromStorageValue(raw?.toIntOrNull() ?: global.storageValue)
    }

    suspend fun setBiometricEnabled(packageName: String, enabled: Boolean) {
        encryptedPrefs.putString("biometric_$packageName", enabled.toString())
    }

    suspend fun getBiometricEnabled(packageName: String): Boolean {
        return encryptedPrefs.getString("biometric_$packageName")?.toBoolean() ?: true
    }

    suspend fun setLockOnScreenOff(packageName: String, enabled: Boolean) {
        encryptedPrefs.putString("screenoff_$packageName", enabled.toString())
    }

    suspend fun getLockOnScreenOff(packageName: String): Boolean {
        return encryptedPrefs.getString("screenoff_$packageName")?.toBoolean() ?: true
    }

    suspend fun getLockOnScreenOffPolicy(): Boolean {
        return AppPreferences(context).getLockOnScreenOff()
    }

    suspend fun setLockOnScreenOffPolicy(enabled: Boolean) {
        AppPreferences(context).setLockOnScreenOff(enabled)
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.policyStore.edit { it[PolicyKeys.APP_LOCK_ENABLED] = enabled.toString() }
    }

    suspend fun setLockOnNewInstall(enabled: Boolean) {
        context.policyStore.edit { it[PolicyKeys.LOCK_ON_NEW_INSTALL] = enabled.toString() }
    }

    suspend fun setMasterKillSwitch(enabled: Boolean) {
        context.policyStore.edit { it[PolicyKeys.MASTER_KILL_SWITCH] = enabled.toString() }
    }

    suspend fun isMasterKillSwitchEnabled(): Boolean =
        context.policyStore.data.first()[PolicyKeys.MASTER_KILL_SWITCH] == "true"

    suspend fun setPin(hash: String, salt: String) {
        context.policyStore.edit {
            it[PolicyKeys.PIN_HASH] = hash
            it[PolicyKeys.PIN_SALT] = salt
        }
    }

    suspend fun getPinHash(): String? = context.policyStore.data.first()[PolicyKeys.PIN_HASH]
    suspend fun getPinSalt(): String? = context.policyStore.data.first()[PolicyKeys.PIN_SALT]

    suspend fun verifyPin(pin: String): Boolean {
        val hash = getPinHash()
        val salt = getPinSalt()
        return if (hash != null && salt != null) PinStore.verify(pin, hash, salt) else false
    }

    suspend fun getGraceMs(packageName: String): Long {
        return getLockTiming(packageName).graceMs
    }
}
