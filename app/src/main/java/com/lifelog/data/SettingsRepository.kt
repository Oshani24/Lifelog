package com.lifelog.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemePreference {
    SYSTEM, LIGHT, DARK
}

data class AuthState(
    val isAccountCreated: Boolean,
    val username: String,
    val email: String,
    val password: String,
    val profilePicUri: String?
)

class SettingsRepository(private val context: Context) {

    companion object {
        private val THEME_KEY = stringPreferencesKey("theme_preference")
        private val REMINDER_TIME_KEY = stringPreferencesKey("reminder_time_preference")
        private val REMINDER_ENABLED_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("reminder_enabled_preference")
        private val USERNAME_KEY = stringPreferencesKey("username_preference")
        private val PROFILE_PIC_KEY = stringPreferencesKey("profile_pic_preference")
        private val IS_ACCOUNT_CREATED_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("is_account_created")
        private val USER_EMAIL_KEY = stringPreferencesKey("user_email")
        private val USER_PASSWORD_KEY = stringPreferencesKey("user_password")
    }

    val themePreferenceFlow: Flow<ThemePreference> = context.dataStore.data.map { preferences ->
        val themeName = preferences[THEME_KEY] ?: ThemePreference.SYSTEM.name
        ThemePreference.valueOf(themeName)
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { preferences ->
            preferences[THEME_KEY] = theme.name
        }
    }

    val reminderTimeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[REMINDER_TIME_KEY] ?: "20:00" // Default 8:00 PM
    }

    suspend fun setReminderTime(time: String) {
        context.dataStore.edit { preferences ->
            preferences[REMINDER_TIME_KEY] = time
        }
    }

    val reminderEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[REMINDER_ENABLED_KEY] ?: false
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[REMINDER_ENABLED_KEY] = enabled
        }
    }

    val usernameFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[USERNAME_KEY] ?: "LifeLog User"
    }

    suspend fun setUsername(name: String) {
        context.dataStore.edit { preferences ->
            preferences[USERNAME_KEY] = name
        }
    }

    val profilePicFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[PROFILE_PIC_KEY]
    }

    suspend fun setProfilePic(uri: String?) {
        context.dataStore.edit { preferences ->
            if (uri != null) {
                preferences[PROFILE_PIC_KEY] = uri
            } else {
                preferences.remove(PROFILE_PIC_KEY)
            }
        }
    }

    val authStateFlow: Flow<AuthState> = context.dataStore.data.map { preferences ->
        AuthState(
            isAccountCreated = preferences[IS_ACCOUNT_CREATED_KEY] ?: false,
            username = preferences[USERNAME_KEY] ?: "LifeLog User",
            email = preferences[USER_EMAIL_KEY] ?: "",
            password = preferences[USER_PASSWORD_KEY] ?: "",
            profilePicUri = preferences[PROFILE_PIC_KEY]
        )
    }

    suspend fun createAccount(name: String, email: String, password: String) {
        context.dataStore.edit { preferences ->
            preferences[IS_ACCOUNT_CREATED_KEY] = true
            preferences[USERNAME_KEY] = name
            preferences[USER_EMAIL_KEY] = email
            preferences[USER_PASSWORD_KEY] = password
        }
    }
}
