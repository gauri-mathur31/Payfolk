package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.PerDayRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "my_team_settings")

data class AppSettings(
    val businessName: String = "Sharma Enterprises",
    val perDayRule: PerDayRule = PerDayRule.FLAT_30_DAYS,
    val autoOpenWhatsAppReceipt: Boolean = true
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val PER_DAY_RULE = stringPreferencesKey("per_day_rule")
        val AUTO_WHATSAPP_RECEIPT = booleanPreferencesKey("auto_whatsapp_receipt")
        val SEEDED_SAMPLE_DATA = booleanPreferencesKey("seeded_sample_data")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            businessName = prefs[Keys.BUSINESS_NAME]?.takeIf { it.isNotBlank() } ?: "Sharma Enterprises",
            perDayRule = PerDayRule.fromKey(prefs[Keys.PER_DAY_RULE]),
            autoOpenWhatsAppReceipt = prefs[Keys.AUTO_WHATSAPP_RECEIPT] ?: true
        )
    }

    val isSeededFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SEEDED_SAMPLE_DATA] ?: false
    }

    suspend fun updateBusinessName(name: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BUSINESS_NAME] = name.trim().ifBlank { "My Business" }
        }
    }

    suspend fun updatePerDayRule(rule: PerDayRule) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PER_DAY_RULE] = rule.name
        }
    }

    suspend fun updateAutoWhatsAppReceipt(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_WHATSAPP_RECEIPT] = enabled
        }
    }

    suspend fun markSeeded() {
        context.dataStore.edit { prefs ->
            prefs[Keys.SEEDED_SAMPLE_DATA] = true
        }
    }
}
