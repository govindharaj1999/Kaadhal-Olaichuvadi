package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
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

data class ActiveActivitySessionLocal(
    val sessionId: String,
    val userId: String,
    val loginAtMs: Long,
    val lastSeenAtMs: Long,
    val loginDateUtc: String
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val AUDIO_PLAYBACK_SPEED = floatPreferencesKey("audio_playback_speed")
        val ACTIVE_COLLECTION_ID = stringPreferencesKey("active_collection_id")
        val INSTALL_ID = stringPreferencesKey("analytics_install_id")
        val FIRST_OPEN_DATE_UTC = stringPreferencesKey("analytics_first_open_date_utc")
        val FIRST_OPEN_LOGGED = booleanPreferencesKey("analytics_first_open_logged")
        val FIRST_OPEN_TIMESTAMP_MS = longPreferencesKey("first_open_timestamp_ms")
        val APP_LANGUAGE_CODE = stringPreferencesKey("app_language_code")
        val APP_FONT_SCALE_ID = stringPreferencesKey("app_font_scale_id")
        val APP_THEME_MODE_ID = stringPreferencesKey("app_theme_mode_id")
        val ACTIVE_ACTIVITY_SESSION_ID = stringPreferencesKey("active_activity_session_id")
        val ACTIVE_ACTIVITY_SESSION_UID = stringPreferencesKey("active_activity_session_uid")
        val ACTIVE_ACTIVITY_LOGIN_MS = longPreferencesKey("active_activity_login_ms")
        val ACTIVE_ACTIVITY_LAST_SEEN_MS = longPreferencesKey("active_activity_last_seen_ms")
        val ACTIVE_ACTIVITY_LOGIN_DATE_UTC = stringPreferencesKey("active_activity_login_date_utc")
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

    val appSettings: Flow<AppSettingsPreferences> = context.dataStore.data.map { prefs ->
        AppSettingsPreferences(
            languageCode = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE_CODE]).code,
            fontScaleId = AppFontScale.fromId(prefs[Keys.APP_FONT_SCALE_ID]).id,
            themeModeId = AppThemeMode.fromId(prefs[Keys.APP_THEME_MODE_ID]).id
        )
    }

    suspend fun setAppLanguage(languageCode: String) {
        val resolved = AppLanguage.fromCode(languageCode).code
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE_CODE] = resolved
        }
    }

    suspend fun setFontScale(fontScaleId: String) {
        val resolved = AppFontScale.fromId(fontScaleId).id
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_FONT_SCALE_ID] = resolved
        }
    }

    suspend fun setThemeMode(themeModeId: String) {
        val resolved = AppThemeMode.fromId(themeModeId).id
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_THEME_MODE_ID] = resolved
        }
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

    val firstOpenTimestampMs: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.FIRST_OPEN_TIMESTAMP_MS]?.takeIf { it > 0L }
    }

    internal fun resolveFirstOpenTimestampMs(
        existingMs: Long?,
        hasLegacyInstallState: Boolean,
        nowMs: Long
    ): Long? {
        val validExisting = existingMs?.takeIf { it > 0L }
        if (validExisting != null) return validExisting
        if (hasLegacyInstallState || nowMs <= 0L) return null
        return nowMs
    }

    /**
     * Records [nowMs] strictly once on a genuinely new install (no prior install metadata).
     * Never overwrites an existing timestamp, and never fabricates one for upgraded installs
     * that already recorded `analytics_first_open_date_utc` or `analytics_first_open_logged`.
     */
    suspend fun recordOrGetFirstOpenTimestampMs(nowMs: Long = System.currentTimeMillis()): Long? {
        var resolved: Long? = null
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.FIRST_OPEN_TIMESTAMP_MS]?.takeIf { it > 0L }
            val hasLegacyInstallState =
                !prefs[Keys.FIRST_OPEN_DATE_UTC].isNullOrBlank() ||
                    (prefs[Keys.FIRST_OPEN_LOGGED] == true)
            val chosen = resolveFirstOpenTimestampMs(
                existingMs = existing,
                hasLegacyInstallState = hasLegacyInstallState,
                nowMs = nowMs
            )
            if (existing == null && chosen != null) {
                prefs[Keys.FIRST_OPEN_TIMESTAMP_MS] = chosen
            }
            resolved = chosen
        }
        return resolved
    }

    /**
     * Persists a verified server-side first-open timestamp only when no local timestamp exists.
     * Never overwrites an already persisted first-open timestamp.
     */
    suspend fun saveServerFirstOpenTimestampIfMissing(serverEpochMs: Long): Long? {
        if (serverEpochMs <= 0L) return null
        var resolved: Long? = null
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.FIRST_OPEN_TIMESTAMP_MS]?.takeIf { it > 0L }
            if (existing != null) {
                resolved = existing
                return@edit
            }
            prefs[Keys.FIRST_OPEN_TIMESTAMP_MS] = serverEpochMs
            resolved = serverEpochMs
        }
        return resolved
    }

    suspend fun saveActiveActivitySession(session: ActiveActivitySessionLocal) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_ACTIVITY_SESSION_ID] = session.sessionId
            prefs[Keys.ACTIVE_ACTIVITY_SESSION_UID] = session.userId
            prefs[Keys.ACTIVE_ACTIVITY_LOGIN_MS] = session.loginAtMs
            prefs[Keys.ACTIVE_ACTIVITY_LAST_SEEN_MS] = session.lastSeenAtMs
            prefs[Keys.ACTIVE_ACTIVITY_LOGIN_DATE_UTC] = session.loginDateUtc
        }
    }

    suspend fun updateActiveActivitySessionLastSeen(sessionId: String, lastSeenAtMs: Long) {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.ACTIVE_ACTIVITY_SESSION_ID] == sessionId) {
                prefs[Keys.ACTIVE_ACTIVITY_LAST_SEEN_MS] = lastSeenAtMs
            }
        }
    }

    suspend fun getActiveActivitySession(): ActiveActivitySessionLocal? {
        val prefs = context.dataStore.data.first()
        val id = prefs[Keys.ACTIVE_ACTIVITY_SESSION_ID]?.takeIf { it.isNotBlank() } ?: return null
        val uid = prefs[Keys.ACTIVE_ACTIVITY_SESSION_UID]?.takeIf { it.isNotBlank() } ?: return null
        val loginMs = prefs[Keys.ACTIVE_ACTIVITY_LOGIN_MS] ?: return null
        val lastSeenMs = prefs[Keys.ACTIVE_ACTIVITY_LAST_SEEN_MS] ?: loginMs
        val loginDate = prefs[Keys.ACTIVE_ACTIVITY_LOGIN_DATE_UTC].orEmpty()
        return ActiveActivitySessionLocal(
            sessionId = id,
            userId = uid,
            loginAtMs = loginMs,
            lastSeenAtMs = lastSeenMs,
            loginDateUtc = loginDate
        )
    }

    /**
     * Clears ONLY local activity session tracking keys on logout.
     * Never clears favourites, language, theme, font scale, or install metadata.
     */
    suspend fun clearActiveActivitySession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_ACTIVITY_SESSION_ID)
            prefs.remove(Keys.ACTIVE_ACTIVITY_SESSION_UID)
            prefs.remove(Keys.ACTIVE_ACTIVITY_LOGIN_MS)
            prefs.remove(Keys.ACTIVE_ACTIVITY_LAST_SEEN_MS)
            prefs.remove(Keys.ACTIVE_ACTIVITY_LOGIN_DATE_UTC)
        }
    }
}
