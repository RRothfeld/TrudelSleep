package de.trudelsleep.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import de.trudelsleep.app.MainActivity
import de.trudelsleep.app.R
import de.trudelsleep.app.TrudelSleepApp
import de.trudelsleep.app.data.prefs.LocaleHelper

private val WIDGET_CARD_BG = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1B1E2C))
private val WIDGET_TEXT_PRIMARY = ColorProvider(day = Color(0xFF1A1D29), night = Color(0xFFEDF0FA))
private val SLEEP_BTN_BG = ColorProvider(day = Color(0xFF46509A), night = Color(0xFF46509A))
private val SLEEP_BTN_FG = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFFFFFFFF))
private val AWAKE_BTN_BG = ColorProvider(day = Color(0xFFE08A2E), night = Color(0xFFD98A36))
private val AWAKE_BTN_FG = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1B1206))

class TrudelSleepWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(TINY_1X1_SIZE, WIDE_SIZE, COMPACT_2X2_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as TrudelSleepApp
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)

        val initialSettings = app.settingsRepository.getSettings()
        val configuredChildId = app.settingsRepository.getWidgetChildId(appWidgetId)
        val initialChild = configuredChildId?.let { app.sleepRepository.getChildById(it) }
            ?: app.sleepRepository.ensureDefaultChildIfEmpty()
        val initialSessions = app.database.dao().getSessionsForChild(initialChild.id)

        provideContent {
            val prefs = currentState<Preferences>()
            val refreshTick = prefs[LAST_UPDATED_KEY] ?: 0L
            val settings by app.settingsRepository.settingsFlow.collectAsState(initial = initialSettings)
            val children by app.sleepRepository.childrenFlow.collectAsState(initial = listOf(initialChild))
            val targetChildId = remember(refreshTick) {
                app.settingsRepository.getWidgetChildId(appWidgetId)
            } ?: initialChild.id
            val child = children.find { it.id == targetChildId } ?: children.firstOrNull() ?: initialChild

            val sessionsFlow = remember(child.id) {
                app.sleepRepository.observeSessionsForChild(child.id)
            }
            val sessions by sessionsFlow.collectAsState(
                initial = if (child.id == initialChild.id) initialSessions else emptyList()
            )
            val isSleeping = sessions.any { it.endEpochMs == null }
            val localizedContext = remember(settings.appLanguage) {
                LocaleHelper.localizedContext(context, settings.appLanguage)
            }
            val stateLabel = localizedContext.getString(
                if (isSleeping) R.string.widget_state_sleeping else R.string.widget_state_awake
            )

            WidgetBody(
                context = context,
                childId = child.id,
                childName = child.name,
                isSleeping = isSleeping,
                stateLabel = stateLabel
            )
        }
    }

    @Composable
    private fun WidgetBody(
        context: Context,
        childId: Long,
        childName: String,
        isSleeping: Boolean,
        stateLabel: String
    ) {
        val size = LocalSize.current
        val isTiny1x1 = size.width < 110.dp && size.height < 110.dp
        val isWideLayout = size.width >= 110.dp && size.height < 110.dp

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_CHILD_ID, childId)
        }

        val toggleAction = actionRunCallback<ToggleSleepWidgetAction>(
            actionParametersOf(CHILD_ID_PARAM to childId)
        )

        val buttonBg = if (isSleeping) SLEEP_BTN_BG else AWAKE_BTN_BG
        val buttonFg = if (isSleeping) SLEEP_BTN_FG else AWAKE_BTN_FG
        val iconRes = if (isSleeping) R.drawable.ic_sleep_moon else R.drawable.ic_awake_sun

        if (isTiny1x1) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(buttonBg)
                    .cornerRadius(20.dp)
                    .clickable(toggleAction)
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = childName,
                    maxLines = 1,
                    style = TextStyle(
                        color = buttonFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(GlanceModifier.height(3.dp))
                Image(
                    provider = ImageProvider(iconRes),
                    contentDescription = stateLabel,
                    colorFilter = ColorFilter.tint(buttonFg),
                    modifier = GlanceModifier.size(20.dp)
                )
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = stateLabel,
                    maxLines = 1,
                    style = TextStyle(
                        color = buttonFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
            return
        }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(WIDGET_CARD_BG)
                .cornerRadius(22.dp)
                .padding(12.dp)
        ) {
            if (isWideLayout) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = childName,
                        maxLines = 1,
                        style = TextStyle(
                            color = WIDGET_TEXT_PRIMARY,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier
                            .defaultWeight()
                            .clickable(actionStartActivity(openAppIntent))
                    )
                    Spacer(GlanceModifier.width(10.dp))
                    Row(
                        modifier = GlanceModifier
                            .background(buttonBg)
                            .cornerRadius(16.dp)
                            .clickable(toggleAction)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            provider = ImageProvider(iconRes),
                            contentDescription = stateLabel,
                            colorFilter = ColorFilter.tint(buttonFg),
                            modifier = GlanceModifier.size(18.dp)
                        )
                        Spacer(GlanceModifier.width(6.dp))
                        Text(
                            text = stateLabel,
                            maxLines = 1,
                            style = TextStyle(
                                color = buttonFg,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            } else {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = childName,
                        maxLines = 1,
                        style = TextStyle(
                            color = WIDGET_TEXT_PRIMARY,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.clickable(actionStartActivity(openAppIntent))
                    )
                    Spacer(GlanceModifier.height(10.dp))
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                            .background(buttonBg)
                            .cornerRadius(16.dp)
                            .clickable(toggleAction)
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            provider = ImageProvider(iconRes),
                            contentDescription = stateLabel,
                            colorFilter = ColorFilter.tint(buttonFg),
                            modifier = GlanceModifier.size(24.dp)
                        )
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            text = stateLabel,
                            maxLines = 1,
                            style = TextStyle(
                                color = buttonFg,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }

    companion object {
        val CHILD_ID_PARAM = ActionParameters.Key<Long>("child_id")
        private val LAST_UPDATED_KEY = longPreferencesKey("last_updated_ms")
        private val TINY_1X1_SIZE = DpSize(50.dp, 50.dp)
        private val WIDE_SIZE = DpSize(180.dp, 50.dp)
        private val COMPACT_2X2_SIZE = DpSize(110.dp, 110.dp)

        suspend fun refreshAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(TrudelSleepWidget::class.java)
            val now = System.currentTimeMillis()
            val widget = TrudelSleepWidget()
            glanceIds.forEach { glanceId ->
                runCatching {
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[LAST_UPDATED_KEY] = now
                        }
                    }
                    widget.update(context, glanceId)
                }
            }
        }
    }
}

class ToggleSleepWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as TrudelSleepApp
        val paramChildId = parameters[TrudelSleepWidget.CHILD_ID_PARAM]
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val childId = paramChildId
            ?: app.settingsRepository.getWidgetChildId(appWidgetId)
            ?: app.sleepRepository.ensureDefaultChildIfEmpty().id

        app.sleepRepository.toggleSleep(childId)
    }
}

class TrudelSleepWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TrudelSleepWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val app = context.applicationContext as TrudelSleepApp
        appWidgetIds.forEach { appWidgetId ->
            app.settingsRepository.removeWidgetChildId(appWidgetId)
        }
    }
}
