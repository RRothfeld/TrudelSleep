package de.trudelsleep.app.data.repository

import de.trudelsleep.app.data.db.ChildEntity
import de.trudelsleep.app.data.db.SleepSessionEntity
import de.trudelsleep.app.data.db.TrudelSleepDao
import de.trudelsleep.app.data.prefs.AppSettings
import de.trudelsleep.app.data.prefs.SettingsRepository
import de.trudelsleep.app.data.prefs.ThemeMode
import de.trudelsleep.app.domain.csv.CsvImportSummary
import de.trudelsleep.app.domain.csv.SleepCsvCodec
import de.trudelsleep.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.time.ZoneId

class SleepRepository(
    private val dao: TrudelSleepDao,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val onWidgetsNeedRefresh: suspend () -> Unit
) {

    val childrenFlow: Flow<List<ChildEntity>> = dao.observeChildren()
    val settingsFlow: Flow<AppSettings> = settingsRepository.settingsFlow

    fun observeSessionsForChild(childId: Long): Flow<List<SleepSessionEntity>> =
        dao.observeSessionsForChild(childId)

    suspend fun ensureDefaultChildIfEmpty(): ChildEntity {
        val existing = dao.getAllChildren()
        if (existing.isNotEmpty()) {
            val activeId = settingsRepository.getSettings().activeChildId
            val active = existing.find { it.id == activeId } ?: existing.first()
            if (activeId != active.id) {
                settingsRepository.setActiveChildId(active.id)
            }
            return active
        }
        val newId = dao.insertChild(ChildEntity(name = "Trudel"))
        settingsRepository.setActiveChildId(newId)
        onWidgetsNeedRefresh()
        return dao.getChildById(newId) ?: ChildEntity(id = newId, name = "Trudel")
    }

    suspend fun getAllChildren(): List<ChildEntity> = dao.getAllChildren()

    suspend fun getChildById(childId: Long): ChildEntity? = dao.getChildById(childId)

    suspend fun getOngoingSession(childId: Long): SleepSessionEntity? = dao.getOngoingSession(childId)

    suspend fun selectActiveChild(childId: Long) {
        settingsRepository.setActiveChildId(childId)
    }

    suspend fun addChild(name: String): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Name darf nicht leer sein" }
        val id = dao.insertChild(ChildEntity(name = trimmed))
        settingsRepository.setActiveChildId(id)
        onWidgetsNeedRefresh()
        return id
    }

    suspend fun renameChild(child: ChildEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        dao.updateChild(child.copy(name = trimmed))
        onWidgetsNeedRefresh()
        rescheduleRemindersForChild(child.id)
    }

    suspend fun deleteChild(child: ChildEntity) {
        reminderScheduler.cancelForChild(child.id)
        dao.deleteChild(child)
        val remaining = dao.getAllChildren()
        if (remaining.isEmpty()) {
            ensureDefaultChildIfEmpty()
        } else {
            val currentActive = settingsRepository.getSettings().activeChildId
            if (currentActive == child.id) {
                settingsRepository.setActiveChildId(remaining.first().id)
            }
        }
        onWidgetsNeedRefresh()
    }

    /**
     * Toggles sleep/awake state for the given child. Returns true if child is now sleeping.
     */
    suspend fun toggleSleep(childId: Long, nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        val ongoing = dao.getOngoingSession(childId)
        val nowSleeping = if (ongoing != null) {
            val endMs = maxOf(ongoing.startEpochMs, nowEpochMs)
            dao.updateSession(ongoing.copy(endEpochMs = endMs))
            false
        } else {
            dao.insertSession(SleepSessionEntity(childId = childId, startEpochMs = nowEpochMs, endEpochMs = null))
            true
        }
        rescheduleRemindersForChild(childId, nowEpochMs)
        onWidgetsNeedRefresh()
        return nowSleeping
    }

    /**
     * Adjusts the last recorded timestamp by [deltaMinutes]:
     * - While sleeping: shifts current sleep start time (clamped <= now).
     * - While awake: shifts last completed wake-up time (clamped between start + 1 min and now).
     */
    suspend fun adjustLastTimestamp(
        childId: Long,
        deltaMinutes: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Boolean {
        val deltaMs = deltaMinutes * 60_000L
        val ongoing = dao.getOngoingSession(childId)
        if (ongoing != null) {
            val newStart = (ongoing.startEpochMs + deltaMs).coerceAtMost(nowEpochMs)
            if (newStart == ongoing.startEpochMs) return false
            dao.updateSession(ongoing.copy(startEpochMs = newStart))
            rescheduleRemindersForChild(childId, nowEpochMs)
            onWidgetsNeedRefresh()
            return true
        }

        val latest = dao.getLatestSession(childId) ?: return false
        val endMs = latest.endEpochMs ?: return false
        val minEnd = latest.startEpochMs + 60_000L
        val clampedMax = maxOf(minEnd, nowEpochMs)
        val newEnd = (endMs + deltaMs).coerceIn(minEnd, clampedMax)
        if (newEnd == endMs) return false

        dao.updateSession(latest.copy(endEpochMs = newEnd))
        rescheduleRemindersForChild(childId, nowEpochMs)
        onWidgetsNeedRefresh()
        return true
    }

    suspend fun saveManualSession(
        childId: Long,
        startEpochMs: Long,
        endEpochMs: Long?,
        existingSessionId: Long? = null
    ) {
        if (endEpochMs != null && endEpochMs < startEpochMs) return
        if (existingSessionId != null && existingSessionId > 0L) {
            dao.updateSession(
                SleepSessionEntity(
                    id = existingSessionId,
                    childId = childId,
                    startEpochMs = startEpochMs,
                    endEpochMs = endEpochMs
                )
            )
        } else {
            dao.insertSession(
                SleepSessionEntity(
                    childId = childId,
                    startEpochMs = startEpochMs,
                    endEpochMs = endEpochMs
                )
            )
        }
        rescheduleRemindersForChild(childId)
        onWidgetsNeedRefresh()
    }

    suspend fun deleteSession(session: SleepSessionEntity) {
        dao.deleteSession(session)
        rescheduleRemindersForChild(session.childId)
        onWidgetsNeedRefresh()
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        settingsRepository.setReminderEnabled(enabled)
        rescheduleAllReminders()
    }

    suspend fun setBedtimeReminderEnabled(enabled: Boolean) {
        settingsRepository.setBedtimeReminderEnabled(enabled)
        rescheduleAllReminders()
    }

    suspend fun setReminderLeadMinutes(minutes: Int) {
        settingsRepository.setReminderLeadMinutes(minutes)
        rescheduleAllReminders()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        settingsRepository.setThemeMode(mode)
    }

    suspend fun setAppLanguage(language: de.trudelsleep.app.data.prefs.AppLanguage) {
        settingsRepository.setAppLanguage(language)
        onWidgetsNeedRefresh()
    }

    suspend fun exportCsv(zoneId: ZoneId = ZoneId.systemDefault()): String {
        val children = dao.getAllChildren()
        val sessions = dao.getAllSessions()
        return SleepCsvCodec.encode(children, sessions, zoneId)
    }

    suspend fun importCsvMerge(
        csvContent: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CsvImportSummary {
        val parsed = SleepCsvCodec.decode(csvContent, zoneId)
        val existingChildren = dao.getAllChildren().toMutableList()
        val sessionsByChild = mutableMapOf<Long, MutableList<SleepSessionEntity>>()

        var createdChildren = 0
        var importedSessions = 0
        var skippedDuplicates = 0

        for (row in parsed.rows) {
            val child = existingChildren.find { it.name.equals(row.childName, ignoreCase = true) }
                ?: run {
                    val newId = dao.insertChild(ChildEntity(name = row.childName))
                    val created = ChildEntity(id = newId, name = row.childName)
                    existingChildren += created
                    createdChildren++
                    created
                }

            val childSessions = sessionsByChild.getOrPut(child.id) {
                dao.getSessionsForChild(child.id).toMutableList()
            }

            val duplicate = childSessions.any {
                SleepCsvCodec.isDuplicate(it, row.startEpochMs, row.endEpochMs)
            }
            if (duplicate) {
                skippedDuplicates++
            } else {
                val entity = SleepSessionEntity(
                    childId = child.id,
                    startEpochMs = row.startEpochMs,
                    endEpochMs = row.endEpochMs
                )
                val insertedId = dao.insertSession(entity)
                childSessions += entity.copy(id = insertedId)
                importedSessions++
            }
        }

        ensureDefaultChildIfEmpty()
        rescheduleAllReminders()
        onWidgetsNeedRefresh()

        return CsvImportSummary(
            importedSessions = importedSessions,
            skippedDuplicates = skippedDuplicates,
            createdChildren = createdChildren,
            invalidRows = parsed.invalidRowCount
        )
    }

    suspend fun rescheduleRemindersForChild(
        childId: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val child = dao.getChildById(childId) ?: return
        val sessions = dao.getSessionsForChild(childId)
        val settings = settingsRepository.getSettings()
        reminderScheduler.rescheduleForChild(child, sessions, settings, nowEpochMs)
    }

    suspend fun rescheduleAllReminders(nowEpochMs: Long = System.currentTimeMillis()) {
        val settings = settingsRepository.getSettings()
        val children = dao.getAllChildren()
        for (child in children) {
            val sessions = dao.getSessionsForChild(child.id)
            reminderScheduler.rescheduleForChild(child, sessions, settings, nowEpochMs)
        }
    }
}
