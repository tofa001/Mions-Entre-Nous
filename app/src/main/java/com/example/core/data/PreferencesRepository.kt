package com.example.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mionsDataStore by preferencesDataStore(name = "mions_prefs")

data class LocalPreferences(
    val language: AppLanguage = AppLanguage.FR,
    val preferredCity: String = "Mions",
    val maxDistanceKm: Int = 5,
    val locationSharing: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val gdprConsent: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val PREFERRED_CITY = stringPreferencesKey("preferred_city")
        val MAX_DISTANCE_KM = intPreferencesKey("max_distance_km")
        val LOCATION_SHARING = booleanPreferencesKey("location_sharing")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val GDPR_CONSENT = booleanPreferencesKey("gdpr_consent")
    }

    val preferences: Flow<LocalPreferences> = context.mionsDataStore.data.map { prefs ->
        LocalPreferences(
            language = AppLanguage.FR,
            preferredCity = prefs[Keys.PREFERRED_CITY] ?: "Mions",
            maxDistanceKm = prefs[Keys.MAX_DISTANCE_KM] ?: 5,
            locationSharing = prefs[Keys.LOCATION_SHARING] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            gdprConsent = prefs[Keys.GDPR_CONSENT] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.mionsDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setPreferredCity(city: String) {
        context.mionsDataStore.edit { it[Keys.PREFERRED_CITY] = city }
    }

    suspend fun setMaxDistanceKm(km: Int) {
        context.mionsDataStore.edit { it[Keys.MAX_DISTANCE_KM] = km }
    }

    suspend fun setLocationSharing(enabled: Boolean) {
        context.mionsDataStore.edit { it[Keys.LOCATION_SHARING] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.mionsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setGdprConsent(enabled: Boolean) {
        context.mionsDataStore.edit { it[Keys.GDPR_CONSENT] = enabled }
    }

    suspend fun clearAll() {
        context.mionsDataStore.edit { it.clear() }
    }
}
