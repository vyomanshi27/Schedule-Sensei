package com.example.schedulesensei.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DEFAULT_DURATION_MIN = intPreferencesKey("default_duration_min")
        val CONFIDENCE_THRESHOLD = floatPreferencesKey("confidence_threshold")
        val SHOW_UNDO_SNACKBAR = booleanPreferencesKey("show_undo_snackbar")
        val TIMEZONE_WARNINGS = booleanPreferencesKey("timezone_warnings")
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_COMPLETED] ?: false }
    val defaultDurationMin: Flow<Int> = context.dataStore.data.map { it[Keys.DEFAULT_DURATION_MIN] ?: 60 }
    val confidenceThreshold: Flow<Float> = context.dataStore.data.map { it[Keys.CONFIDENCE_THRESHOLD] ?: 0.7f }
    val showUndoSnackbar: Flow<Boolean> = context.dataStore.data.map { it[Keys.SHOW_UNDO_SNACKBAR] ?: true }
    val timezoneWarnings: Flow<Boolean> = context.dataStore.data.map { it[Keys.TIMEZONE_WARNINGS] ?: true }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDefaultDuration(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_DURATION_MIN] = minutes }
    }

    suspend fun setConfidenceThreshold(threshold: Float) {
        context.dataStore.edit { it[Keys.CONFIDENCE_THRESHOLD] = threshold }
    }

    suspend fun setShowUndoSnackbar(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_UNDO_SNACKBAR] = show }
    }

    suspend fun setTimezoneWarnings(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TIMEZONE_WARNINGS] = enabled }
    }
}
