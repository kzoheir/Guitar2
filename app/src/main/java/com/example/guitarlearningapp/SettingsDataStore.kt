package com.example.guitarlearningapp

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Create a DataStore instance, tied to the application context
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {

    companion object {
        val BPM_KEY = floatPreferencesKey("metronome_bpm")
        const val DEFAULT_BPM = 120f
    }

    // Read BPM from DataStore
    val getBpm: Flow<Float> = context.dataStore.data
        .map { preferences ->
            preferences[BPM_KEY] ?: DEFAULT_BPM
        }

    // Save BPM to DataStore
    suspend fun saveBpm(bpm: Float) {
        context.dataStore.edit { settings ->
            settings[BPM_KEY] = bpm
        }
    }
}
