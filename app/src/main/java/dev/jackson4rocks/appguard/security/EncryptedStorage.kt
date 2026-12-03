package dev.jackson4rocks.appguard.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

class EncryptedStorage(private val context: Context) {

    private companion object {
        const val PREFS_NAME = "appguard_encrypted_prefs"
        const val MASTER_KEY_ALIAS = "appguard_master_key"
    }

    private val prefs by lazy {
        try {
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
            EncryptedSharedPreferences.create(
                PREFS_NAME,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            null
        }
    }

    fun putString(key: String, value: String) {
        prefs?.edit()?.putString(key, value)?.apply()
    }

    fun getString(key: String, default: String? = null): String? =
        prefs?.getString(key, default)

    fun putBoolean(key: String, value: Boolean) {
        prefs?.edit()?.putBoolean(key, value)?.apply()
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean =
        prefs?.getBoolean(key, default) ?: default

    fun putInt(key: String, value: Int) {
        prefs?.edit()?.putInt(key, value)?.apply()
    }

    fun getInt(key: String, default: Int = 0): Int =
        prefs?.getInt(key, default) ?: default

    fun putStringSet(key: String, value: Set<String>) {
        prefs?.edit()?.putStringSet(key, value)?.apply()
    }

    fun getStringSet(key: String, default: Set<String>? = null): Set<String>? =
        prefs?.getStringSet(key, default)

    fun remove(key: String) {
        prefs?.edit()?.remove(key)?.apply()
    }

    fun clear() {
        prefs?.edit()?.clear()?.apply()
    }
}
