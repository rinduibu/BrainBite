package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.StudyLanguage
import com.example.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "brainbite_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    val preferredLanguage: Flow<StudyLanguage> = context.dataStore.data.map { prefs ->
        StudyLanguage.fromCode(prefs[Keys.PREFERRED_LANGUAGE])
    }

    val themePreference: Flow<ThemePreference> = context.dataStore.data.map { prefs ->
        ThemePreference.fromCode(prefs[Keys.THEME_PREFERENCE])
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setPreferredLanguage(language: StudyLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = language.code
        }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = theme.code
        }
    }
}
