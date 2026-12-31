package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.wealthPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "wealthvault_ui_prefs")

/**
 * Lightweight DataStore mirroring UI preferences (theme mode, formatting) and a persistent device session ID.
 */
object AppPrefsStore {
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_DEVICE_SESSION_ID = stringPreferencesKey("device_session_id")

    fun observeThemeMode(context: Context): Flow<String> =
        context.applicationContext.wealthPrefsDataStore.data.map { prefs ->
            prefs[KEY_THEME_MODE] ?: "SYSTEM"
        }

    suspend fun setThemeMode(context: Context, mode: String) {
        val safe = if (mode in setOf("LIGHT", "DARK", "SYSTEM")) mode else "SYSTEM"
        context.applicationContext.wealthPrefsDataStore.edit { it[KEY_THEME_MODE] = safe }
    }

    suspend fun getOrCreateDeviceSessionId(context: Context): String {
        val ds = context.applicationContext.wealthPrefsDataStore
        val existing = ds.data.first()[KEY_DEVICE_SESSION_ID]
        if (!existing.isNullOrBlank()) return existing
        val generated = "dev_" + UUID.randomUUID().toString().replace("-", "").take(16)
        ds.edit { it[KEY_DEVICE_SESSION_ID] = generated }
        return generated
    }
}
