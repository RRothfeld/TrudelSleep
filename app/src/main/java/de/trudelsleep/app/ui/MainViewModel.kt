package de.trudelsleep.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import de.trudelsleep.app.data.db.ChildEntity
import de.trudelsleep.app.data.db.SleepSessionEntity
import de.trudelsleep.app.data.prefs.AppSettings
import de.trudelsleep.app.data.prefs.ThemeMode
import de.trudelsleep.app.data.repository.SleepRepository
import de.trudelsleep.app.domain.model.SevenDaySummary
import de.trudelsleep.app.domain.model.SleepPrediction
import de.trudelsleep.app.domain.prediction.SleepPredictor
import de.trudelsleep.app.domain.timeline.SevenDayTimelineBuilder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val isLoading: Boolean = true,
    val children: List<ChildEntity> = emptyList(),
    val activeChild: ChildEntity? = null,
    val allSessionsForChild: List<SleepSessionEntity> = emptyList(),
    val lastSevenDaysSessions: List<SleepSessionEntity> = emptyList(),
    val ongoingSession: SleepSessionEntity? = null,
    val latestCompletedSession: SleepSessionEntity? = null,
    val prediction: SleepPrediction = SleepPrediction.InsufficientData(0, 0),
    val sevenDaySummary: SevenDaySummary = SevenDaySummary(emptyList(), 0, 0.0, 0),
    val settings: AppSettings = AppSettings(),
    val nowEpochMs: Long = System.currentTimeMillis(),
    val statusMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: SleepRepository
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(15_000L)
        }
    }

    private val activeChildFlow = combine(
        repository.childrenFlow,
        repository.settingsFlow
    ) { children, settings ->
        val active = children.find { it.id == settings.activeChildId } ?: children.firstOrNull()
        Triple(children, settings, active)
    }

    private val sessionsFlow = activeChildFlow.flatMapLatest { (_, _, activeChild) ->
        if (activeChild == null) flowOf(emptyList())
        else repository.observeSessionsForChild(activeChild.id)
    }

    val uiState: StateFlow<MainUiState> = combine(
        activeChildFlow,
        sessionsFlow,
        tickerFlow,
        statusMessage
    ) { (children, settings, activeChild), sessions, nowMs, message ->
        val ongoing = sessions.firstOrNull { it.endEpochMs == null }
        val latestCompleted = sessions.firstOrNull { it.endEpochMs != null }
        val sevenDaysAgoMs = nowMs - 7L * 24L * 60L * 60L * 1000L
        val recentSessions = sessions.filter { s ->
            (s.endEpochMs ?: nowMs) >= sevenDaysAgoMs
        }

        MainUiState(
            isLoading = false,
            children = children,
            activeChild = activeChild,
            allSessionsForChild = sessions,
            lastSevenDaysSessions = recentSessions,
            ongoingSession = ongoing,
            latestCompletedSession = latestCompleted,
            prediction = SleepPredictor.predict(sessions, nowMs),
            sevenDaySummary = SevenDayTimelineBuilder.build(sessions, nowMs),
            settings = settings,
            nowEpochMs = nowMs,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultChildIfEmpty()
            repository.rescheduleAllReminders()
        }
    }

    fun selectChild(childId: Long) {
        viewModelScope.launch {
            repository.selectActiveChild(childId)
        }
    }

    fun toggleSleep() {
        val child = uiState.value.activeChild ?: return
        viewModelScope.launch {
            repository.toggleSleep(child.id)
        }
    }

    fun adjustLastTimestamp(deltaMinutes: Int) {
        val child = uiState.value.activeChild ?: return
        viewModelScope.launch {
            val changed = repository.adjustLastTimestamp(child.id, deltaMinutes)
            if (!changed) {
                statusMessage.value = "Zeitpunkt konnte nicht weiter verschoben werden."
            }
        }
    }

    fun saveManualSession(startEpochMs: Long, endEpochMs: Long?, existingSessionId: Long? = null) {
        val child = uiState.value.activeChild ?: return
        viewModelScope.launch {
            repository.saveManualSession(child.id, startEpochMs, endEpochMs, existingSessionId)
            statusMessage.value = if (existingSessionId != null) {
                "Schlafeintrag aktualisiert."
            } else {
                "Schlafeintrag gespeichert."
            }
        }
    }

    fun deleteSession(session: SleepSessionEntity) {
        viewModelScope.launch {
            repository.deleteSession(session)
            statusMessage.value = "Schlafeintrag gelöscht."
        }
    }

    fun addChild(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.addChild(trimmed)
            statusMessage.value = "$trimmed hinzugefügt."
        }
    }

    fun renameChild(child: ChildEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.renameChild(child, trimmed)
            statusMessage.value = "Name aktualisiert."
        }
    }

    fun deleteChild(child: ChildEntity) {
        viewModelScope.launch {
            repository.deleteChild(child)
            statusMessage.value = "${child.name} entfernt."
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setReminderEnabled(enabled)
        }
    }

    fun setBedtimeReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBedtimeReminderEnabled(enabled)
        }
    }

    fun setReminderLeadMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setReminderLeadMinutes(minutes)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    suspend fun generateCsvExport(): String = repository.exportCsv()

    fun importCsv(csvContent: String) {
        viewModelScope.launch {
            val summary = repository.importCsvMerge(csvContent)
            statusMessage.value = buildString {
                append("${summary.importedSessions} Einträge importiert")
                if (summary.skippedDuplicates > 0) {
                    append(", ${summary.skippedDuplicates} Duplikate übersprungen")
                }
                if (summary.createdChildren > 0) {
                    append(", ${summary.createdChildren} Kinder angelegt")
                }
                if (summary.invalidRows > 0) {
                    append(", ${summary.invalidRows} ungültige Zeilen ignoriert")
                }
                append(".")
            }
        }
    }

    fun showMessage(msg: String) {
        statusMessage.value = msg
    }

    fun clearMessage() {
        statusMessage.value = null
    }

    class Factory(private val repository: SleepRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
