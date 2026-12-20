package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "olaichuvadi_prefs")

data class AudioPlaybackPreferences(
    val playbackSpeed: Float = 1.0f
)

data class LocalInstallMetadata(
    val installId: String,
    val firstOpenDateUtc: String,
    val isFirstOpenLogged: Boolean
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val AUDIO_PLAYBACK_SPEED = floatPreferencesKey("audio_playback_speed")
        val ACTIVE_COLLECTION_ID = stringPreferencesKey("active_collection_id")
        val INSTALL_ID = stringPreferencesKey("analytics_install_id")
        val FIRST_OPEN_DATE_UTC = stringPreferencesKey("analytics_first_open_date_utc")
        val FIRST_OPEN_LOGGED = booleanPreferencesKey("analytics_first_open_logged")
        fun dailyDateKey(collectionId: String) = stringPreferencesKey("daily_date_$collectionId")
        fun dailyNumberKey(collectionId: String) = intPreferencesKey("daily_kural_number_$collectionId")
    }

    val audioPlaybackPreferences: Flow<AudioPlaybackPreferences> = context.dataStore.data.map { prefs ->
        AudioPlaybackPreferences(
            playbackSpeed = (prefs[Keys.AUDIO_PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.85f, 1.15f)
        )
    }

    val activeCollectionId: Flow<String> = context.dataStore.data.map { prefs ->
        KuralCollection.fromId(prefs[Keys.ACTIVE_COLLECTION_ID] ?: KuralCollection.ORIGINAL_KAADHAL.id).id
    }

    suspend fun setActiveCollectionId(collectionId: String) {
        val resolved = KuralCollection.fromId(collectionId).id
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_COLLECTION_ID] = resolved
        }
    }

    suspend fun setAudioPlaybackSpeed(speed: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUDIO_PLAYBACK_SPEED] = speed.coerceIn(0.85f, 1.15f)
        }
    }

    suspend fun getOrAssignDailyKuralNumber(
        collectionId: String,
        todayKey: String,
        availableNumbers: List<Int>
    ): Int {
        if (availableNumbers.isEmpty()) return 1
        val dateKey = Keys.dailyDateKey(collectionId)
        val numKey = Keys.dailyNumberKey(collectionId)
        val prefs = context.dataStore.data.first()
        val storedDate = prefs[dateKey]
        val storedNumber = prefs[numKey]
        if (storedDate == todayKey && storedNumber != null && storedNumber in availableNumbers) {
            return storedNumber
        }
        val index = kotlin.math.abs((todayKey + collectionId).hashCode()) % availableNumbers.size
        val chosen = availableNumbers[index]
        context.dataStore.edit { mutablePrefs ->
            mutablePrefs[dateKey] = todayKey
            mutablePrefs[numKey] = chosen
        }
        return chosen
    }

    suspend fun getOrCreateLocalInstallMetadata(todayUtcDate: String): LocalInstallMetadata {
        var resolvedId = ""
        var resolvedDate = ""
        var alreadyLogged = false
        context.dataStore.edit { prefs ->
            resolvedId = prefs[Keys.INSTALL_ID]?.takeIf { it.isNotBlank() }
                ?: UUID.randomUUID().toString().also { prefs[Keys.INSTALL_ID] = it }
            resolvedDate = prefs[Keys.FIRST_OPEN_DATE_UTC]?.takeIf { it.length == 10 }
                ?: todayUtcDate.also { prefs[Keys.FIRST_OPEN_DATE_UTC] = it }
            alreadyLogged = prefs[Keys.FIRST_OPEN_LOGGED] ?: false
        }
        return LocalInstallMetadata(
            installId = resolvedId,
            firstOpenDateUtc = resolvedDate,
            isFirstOpenLogged = alreadyLogged
        )
    }

    suspend fun markFirstOpenLogged() {
        context.dataStore.edit { prefs ->
            prefs[Keys.FIRST_OPEN_LOGGED] = true
        }
    }
}
