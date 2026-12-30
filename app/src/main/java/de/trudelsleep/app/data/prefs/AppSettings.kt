package de.trudelsleep.app.data.prefs

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

data class AppSettings(
    val activeChildId: Long? = null,
    val reminderEnabled: Boolean = false,
    val bedtimeReminderEnabled: Boolean = false,
    val reminderLeadMinutes: Int = 30,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)
