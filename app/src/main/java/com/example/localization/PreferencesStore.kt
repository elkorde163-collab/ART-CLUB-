package com.example.localization

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.artClubDataStore by preferencesDataStore(name = "art_club_prefs")

enum class AppThemeMode(val key: String) {
    DARK("DARK"),
    LIGHT("LIGHT"),
    SYSTEM("SYSTEM");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DARK
    }
}

data class LocalAppPreferences(
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val primaryAccentHex: String = "#D4AF37",
    val secondaryAccentHex: String = "#6D28D9",
    val sessionTimeoutMinutes: Int = 30,
    val inAppAlertsEnabled: Boolean = true,
    val pushAlertsEnabled: Boolean = false
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PRIMARY_ACCENT = stringPreferencesKey("primary_accent_hex")
        val SECONDARY_ACCENT = stringPreferencesKey("secondary_accent_hex")
        val SESSION_TIMEOUT_MIN = intPreferencesKey("session_timeout_minutes")
        val IN_APP_ALERTS = booleanPreferencesKey("in_app_alerts")
        val PUSH_ALERTS = booleanPreferencesKey("push_alerts")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.artClubDataStore.data.map { prefs ->
        LocalAppPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = AppThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            primaryAccentHex = prefs[Keys.PRIMARY_ACCENT] ?: "#D4AF37",
            secondaryAccentHex = prefs[Keys.SECONDARY_ACCENT] ?: "#6D28D9",
            sessionTimeoutMinutes = prefs[Keys.SESSION_TIMEOUT_MIN] ?: 30,
            inAppAlertsEnabled = prefs[Keys.IN_APP_ALERTS] ?: true,
            pushAlertsEnabled = prefs[Keys.PUSH_ALERTS] ?: false
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.artClubDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.artClubDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setThemeAccents(primaryHex: String, secondaryHex: String) {
        context.artClubDataStore.edit {
            it[Keys.PRIMARY_ACCENT] = primaryHex
            it[Keys.SECONDARY_ACCENT] = secondaryHex
        }
    }

    suspend fun setSessionTimeout(minutes: Int) {
        context.artClubDataStore.edit { it[Keys.SESSION_TIMEOUT_MIN] = minutes.coerceIn(1, 1440) }
    }

    suspend fun setNotificationToggles(inApp: Boolean, push: Boolean) {
        context.artClubDataStore.edit {
            it[Keys.IN_APP_ALERTS] = inApp
            it[Keys.PUSH_ALERTS] = push
        }
    }
}
