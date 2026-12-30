package de.trudelsleep.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.trudelsleep.app.data.db.SleepSessionEntity
import de.trudelsleep.app.ui.MainViewModel
import de.trudelsleep.app.ui.UiMessage
import de.trudelsleep.app.ui.components.SleepSessionDialog
import de.trudelsleep.app.ui.screens.OverviewScreen
import de.trudelsleep.app.ui.screens.SettingsScreen
import de.trudelsleep.app.ui.screens.TodayScreen
import de.trudelsleep.app.ui.theme.TrudelSleepTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private enum class AppTab(@StringRes val labelRes: Int) {
    TODAY(R.string.tab_today),
    OVERVIEW(R.string.tab_seven_days),
    SETTINGS(R.string.tab_settings)
}

class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as TrudelSleepApp).sleepRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLinkIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            TrudelSleepTheme(themeMode = state.settings.themeMode) {
                TrudelSleepRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val childId = intent?.getLongExtra(EXTRA_CHILD_ID, -1L) ?: -1L
        if (childId > 0L) {
            viewModel.selectChild(childId)
        }
    }

    companion object {
        const val EXTRA_CHILD_ID = "extra_child_id"
    }
}

@Composable
private fun TrudelSleepRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(AppTab.TODAY) }
    var showManualDialog by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<SleepSessionEntity?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setReminderEnabled(true)
        } else {
            viewModel.showMessage(R.string.msg_notification_denied)
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val csv = viewModel.generateCsvExport()
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.showMessage(
                    if (ok) R.string.msg_csv_exported else R.string.msg_csv_export_failed
                )
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }.getOrNull()
                }
                if (content != null) {
                    viewModel.importCsv(content)
                } else {
                    viewModel.showMessage(R.string.msg_csv_read_failed)
                }
            }
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(resolveUiMessage(context, msg))
            viewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                val todayLabel = stringResource(AppTab.TODAY.labelRes)
                val overviewLabel = stringResource(AppTab.OVERVIEW.labelRes)
                val settingsLabel = stringResource(AppTab.SETTINGS.labelRes)

                NavigationBarItem(
                    selected = currentTab == AppTab.TODAY,
                    onClick = { currentTab = AppTab.TODAY },
                    icon = { Icon(Icons.Rounded.Bedtime, contentDescription = todayLabel) },
                    label = { Text(todayLabel) }
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.OVERVIEW,
                    onClick = { currentTab = AppTab.OVERVIEW },
                    icon = { Icon(Icons.Rounded.BarChart, contentDescription = overviewLabel) },
                    label = { Text(overviewLabel) }
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.SETTINGS,
                    onClick = { currentTab = AppTab.SETTINGS },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = settingsLabel) },
                    label = { Text(settingsLabel) }
                )
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            AppTab.TODAY -> TodayScreen(
                state = state,
                onSelectChild = viewModel::selectChild,
                onToggleSleep = viewModel::toggleSleep,
                onAdjustTime = viewModel::adjustLastTimestamp,
                onOpenManualEntry = {
                    editingSession = null
                    showManualDialog = true
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.OVERVIEW -> OverviewScreen(
                state = state,
                onAddManualSession = {
                    editingSession = null
                    showManualDialog = true
                },
                onEditSession = { session ->
                    editingSession = session
                    showManualDialog = true
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.SETTINGS -> SettingsScreen(
                state = state,
                onAddChild = viewModel::addChild,
                onRenameChild = viewModel::renameChild,
                onDeleteChild = viewModel::deleteChild,
                onToggleReminder = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            viewModel.setReminderEnabled(true)
                        } else {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else {
                        viewModel.setReminderEnabled(enabled)
                    }
                },
                onToggleBedtimeReminder = viewModel::setBedtimeReminderEnabled,
                onSelectLeadMinutes = viewModel::setReminderLeadMinutes,
                onExportCsv = {
                    val fileName = "TrudelSleep_${LocalDate.now()}.csv"
                    exportCsvLauncher.launch(fileName)
                },
                onImportCsv = {
                    importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                },
                onSelectThemeMode = viewModel::setThemeMode,
                onSelectLanguage = viewModel::setAppLanguage,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (showManualDialog) {
        SleepSessionDialog(
            initialSession = editingSession,
            onDismiss = {
                showManualDialog = false
                editingSession = null
            },
            onSave = { startMs, endMs ->
                viewModel.saveManualSession(startMs, endMs, editingSession?.id)
                showManualDialog = false
                editingSession = null
            },
            onDelete = editingSession?.let { existing ->
                {
                    viewModel.deleteSession(existing)
                    showManualDialog = false
                    editingSession = null
                }
            }
        )
    }
}

private fun resolveUiMessage(context: Context, message: UiMessage): String = when (message) {
    is UiMessage.Resource -> if (message.arg != null) {
        context.getString(message.resId, message.arg)
    } else {
        context.getString(message.resId)
    }

    is UiMessage.CsvImported -> buildString {
        val s = message.summary
        append(context.getString(R.string.msg_csv_imported_base, s.importedSessions))
        if (s.skippedDuplicates > 0) {
            append(context.getString(R.string.msg_csv_skipped_duplicates, s.skippedDuplicates))
        }
        if (s.createdChildren > 0) {
            append(context.getString(R.string.msg_csv_created_children, s.createdChildren))
        }
        if (s.invalidRows > 0) {
            append(context.getString(R.string.msg_csv_invalid_rows, s.invalidRows))
        }
        append(".")
    }
}
