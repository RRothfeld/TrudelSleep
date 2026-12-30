package de.trudelsleep.app

import android.app.Application
import androidx.glance.appwidget.updateAll
import de.trudelsleep.app.data.db.TrudelSleepDatabase
import de.trudelsleep.app.data.prefs.SettingsRepository
import de.trudelsleep.app.data.repository.SleepRepository
import de.trudelsleep.app.notifications.ReminderScheduler
import de.trudelsleep.app.notifications.SleepReminderNotification
import de.trudelsleep.app.widget.TrudelSleepWidget

class TrudelSleepApp : Application() {

    lateinit var database: TrudelSleepDatabase
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var reminderScheduler: ReminderScheduler
        private set

    lateinit var sleepRepository: SleepRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = TrudelSleepDatabase.getInstance(this)
        settingsRepository = SettingsRepository(this)
        reminderScheduler = ReminderScheduler(this)
        SleepReminderNotification.ensureChannel(this)

        sleepRepository = SleepRepository(
            dao = database.dao(),
            settingsRepository = settingsRepository,
            reminderScheduler = reminderScheduler,
            onWidgetsNeedRefresh = {
                runCatching { TrudelSleepWidget().updateAll(this@TrudelSleepApp) }
            }
        )
    }
}
