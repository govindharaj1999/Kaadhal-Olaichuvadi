package com.aistudio.kaadhalolai.tvmkqz.features.qrcode

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qrCodeDataStore: DataStore<Preferences> by preferencesDataStore(name = "qr_code_prefs")

/**
 * Persists the user-configured official HTTPS URL for Kaadhal Thirukkural QR sharing.
 * Uses a dedicated DataStore so existing Room database schema and app preferences stay untouched.
 */
open class QrCodeRepository(private val context: Context) {

    private object Keys {
        val OFFICIAL_PUBLIC_URL = stringPreferencesKey("official_public_https_url")
    }

    open val savedUrlFlow: Flow<String> = context.qrCodeDataStore.data.map { prefs ->
        prefs[Keys.OFFICIAL_PUBLIC_URL].orEmpty()
    }

    open suspend fun saveOfficialUrl(normalizedHttpsUrl: String) {
        context.qrCodeDataStore.edit { prefs ->
            prefs[Keys.OFFICIAL_PUBLIC_URL] = normalizedHttpsUrl.trim()
        }
    }

    open suspend fun clearOfficialUrl() {
        context.qrCodeDataStore.edit { prefs ->
            prefs.remove(Keys.OFFICIAL_PUBLIC_URL)
        }
    }
}
