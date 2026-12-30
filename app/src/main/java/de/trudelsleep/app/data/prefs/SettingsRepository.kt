package de.trudelsleep.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "trudelsleep_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_CHILD_ID = longPreferencesKey("active_child_id")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val BEDTIME_REMINDER_ENABLED = booleanPreferencesKey("bedtime_reminder_enabled")
        val REMINDER_LEAD_MINUTES = intPreferencesKey("reminder_lead_minutes")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    private val widgetPrefs = context.getSharedPreferences("trudelsleep_widgets", Context.MODE_PRIVATE)

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            activeChildId = prefs[Keys.ACTIVE_CHILD_ID],
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            bedtimeReminderEnabled = prefs[Keys.BEDTIME_REMINDER_ENABLED] ?: false,
            reminderLeadMinutes = prefs[Keys.REMINDER_LEAD_MINUTES] ?: 30,
            themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
                runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
            } ?: ThemeMode.SYSTEM,
            appLanguage = prefs[Keys.APP_LANGUAGE]?.let { raw ->
                runCatching { AppLanguage.valueOf(raw) }.getOrDefault(AppLanguage.SYSTEM)
            } ?: AppLanguage.SYSTEM
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun setActiveChildId(childId: Long?) {
        context.dataStore.edit { prefs ->
            if (childId == null) prefs.remove(Keys.ACTIVE_CHILD_ID)
            else prefs[Keys.ACTIVE_CHILD_ID] = childId
        }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setBedtimeReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BEDTIME_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setReminderLeadMinutes(minutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.REMINDER_LEAD_MINUTES] = minutes.coerceIn(5, 120)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.name
        }
    }

    fun getWidgetChildId(appWidgetId: Int): Long? {
        val id = widgetPrefs.getLong(widgetKey(appWidgetId), -1L)
        return if (id > 0L) id else null
    }

    fun setWidgetChildId(appWidgetId: Int, childId: Long) {
        widgetPrefs.edit().putLong(widgetKey(appWidgetId), childId).apply()
    }

    fun removeWidgetChildId(appWidgetId: Int) {
        widgetPrefs.edit().remove(widgetKey(appWidgetId)).apply()
    }

    private fun widgetKey(appWidgetId: Int) = "widget_child_$appWidgetId"
}
