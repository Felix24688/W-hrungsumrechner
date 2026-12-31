package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cashPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cash_international_prefs"
)

data class UserSettings(
    val fromCurrency: String = "EUR",
    val toCurrency: String = "USD",
    val manualOfflineMode: Boolean = false,
    val autoUpdateEnabled: Boolean = true,
    val lastSyncMillis: Long = 0L,
    val lastSyncSource: String = ""
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val FROM_CURRENCY = stringPreferencesKey("from_currency")
        val TO_CURRENCY = stringPreferencesKey("to_currency")
        val MANUAL_OFFLINE = booleanPreferencesKey("manual_offline_mode")
        val AUTO_UPDATE = booleanPreferencesKey("auto_update_enabled")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val LAST_SYNC_SOURCE = stringPreferencesKey("last_sync_source")
    }

    val settingsFlow: Flow<UserSettings> = context.cashPrefsDataStore.data.map { prefs ->
        UserSettings(
            fromCurrency = prefs[Keys.FROM_CURRENCY] ?: "EUR",
            toCurrency = prefs[Keys.TO_CURRENCY] ?: "USD",
            manualOfflineMode = prefs[Keys.MANUAL_OFFLINE] ?: false,
            autoUpdateEnabled = prefs[Keys.AUTO_UPDATE] ?: true,
            lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
            lastSyncSource = prefs[Keys.LAST_SYNC_SOURCE] ?: ""
        )
    }

    suspend fun setSelectedCurrencies(from: String, to: String) {
        context.cashPrefsDataStore.edit { prefs ->
            prefs[Keys.FROM_CURRENCY] = from
            prefs[Keys.TO_CURRENCY] = to
        }
    }

    suspend fun setManualOfflineMode(enabled: Boolean) {
        context.cashPrefsDataStore.edit { prefs ->
            prefs[Keys.MANUAL_OFFLINE] = enabled
        }
    }

    suspend fun setAutoUpdateEnabled(enabled: Boolean) {
        context.cashPrefsDataStore.edit { prefs ->
            prefs[Keys.AUTO_UPDATE] = enabled
        }
    }

    suspend fun recordSync(timestampMillis: Long, source: String) {
        context.cashPrefsDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_MILLIS] = timestampMillis
            prefs[Keys.LAST_SYNC_SOURCE] = source
        }
    }
}
