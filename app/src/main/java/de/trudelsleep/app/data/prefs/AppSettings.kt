package de.trudelsleep.app.data.prefs

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    EN("en"),
    DE("de"),
    FR("fr");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            val normalized = tag?.lowercase()?.substringBefore('-')?.substringBefore('_')
            return when (normalized) {
                "en" -> EN
                "de" -> DE
                "fr" -> FR
                else -> SYSTEM
            }
        }
    }
}

data class AppSettings(
    val activeChildId: Long? = null,
    val reminderEnabled: Boolean = false,
    val bedtimeReminderEnabled: Boolean = false,
    val reminderLeadMinutes: Int = 30,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM
)
