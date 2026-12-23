package com.hisabkhata.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.dataStore by preferencesDataStore(name = "hisabkhata_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val userName: String = "",
    val profileImageUri: String? = null,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val banglaDigits: Boolean = true,
    val weekStartSaturday: Boolean = true,
    val onboardingDone: Boolean = false,
    val pinHash: String? = null,
    val pinSalt: String? = null
) {
    val pinEnabled: Boolean get() = !pinHash.isNullOrBlank()
}

class SettingsStore(private val context: Context) {
    private object Keys {
        val userName = stringPreferencesKey("user_name")
        val themeMode = stringPreferencesKey("theme_mode")
        val profileImageUri = stringPreferencesKey("profile_image_uri")
        val banglaDigits = booleanPreferencesKey("bangla_digits")
        val weekStartSaturday = booleanPreferencesKey("week_start_saturday")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val pinHash = stringPreferencesKey("pin_hash")
        val pinSalt = stringPreferencesKey("pin_salt")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            userName = prefs[Keys.userName] ?: "",
            profileImageUri = prefs[Keys.profileImageUri],
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.themeMode] ?: "SYSTEM")
            }.getOrDefault(ThemeMode.LIGHT),
            banglaDigits = prefs[Keys.banglaDigits] ?: true,
            weekStartSaturday = prefs[Keys.weekStartSaturday] ?: true,
            onboardingDone = prefs[Keys.onboardingDone] ?: false,
            pinHash = prefs[Keys.pinHash],
            pinSalt = prefs[Keys.pinSalt]
        )
    }

    suspend fun setUserName(name: String) =
        context.dataStore.edit { it[Keys.userName] = name.trim() }

    suspend fun setProfileImageUri(uri: String?) = context.dataStore.edit {
        if (uri.isNullOrBlank()) it.remove(Keys.profileImageUri)
        else it[Keys.profileImageUri] = uri
    }

    suspend fun setThemeMode(mode: ThemeMode) =
        context.dataStore.edit { it[Keys.themeMode] = mode.name }

    suspend fun setBanglaDigits(value: Boolean) =
        context.dataStore.edit { it[Keys.banglaDigits] = value }

    suspend fun setWeekStartSaturday(value: Boolean) =
        context.dataStore.edit { it[Keys.weekStartSaturday] = value }

    suspend fun setOnboardingDone() =
        context.dataStore.edit { it[Keys.onboardingDone] = true }

    /**
     * PIN lock is a local convenience lock only: a salted SHA-256 hash is kept
     * in DataStore. It does NOT encrypt the database.
     */
    suspend fun setPin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = saltBytes.joinToString("") { "%02x".format(it) }
        context.dataStore.edit {
            it[Keys.pinSalt] = salt
            it[Keys.pinHash] = hashPin(pin, salt)
        }
    }

    suspend fun clearPin() = context.dataStore.edit {
        it.remove(Keys.pinHash)
        it.remove(Keys.pinSalt)
    }

    fun verifyPin(pin: String, settings: AppSettings): Boolean {
        val salt = settings.pinSalt ?: return false
        val expected = settings.pinHash ?: return false
        return MessageDigest.isEqual(
            hashPin(pin, salt).toByteArray(Charsets.UTF_8),
            expected.toByteArray(Charsets.UTF_8)
        )
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
