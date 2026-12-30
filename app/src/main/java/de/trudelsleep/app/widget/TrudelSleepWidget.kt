package de.trudelsleep.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.glance.background
import androidx.glance.color.ColorProvider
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import de.trudelsleep.app.MainActivity
import de.trudelsleep.app.R
import de.trudelsleep.app.TrudelSleepApp

private val WIDGET_CARD_BG = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1B1E2C))
private val WIDGET_TEXT_PRIMARY = ColorProvider(day = Color(0xFF1A1D29), night = Color(0xFFEDF0FA))
private val SLEEP_BTN_BG = ColorProvider(day = Color(0xFF46509A), night = Color(0xFF46509A))
private val SLEEP_BTN_FG = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFFFFFFFF))
private val AWAKE_BTN_BG = ColorProvider(day = Color(0xFFE08A2E), night = Color(0xFFD98A36))
private val AWAKE_BTN_FG = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1B1206))

class TrudelSleepWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, WIDE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as TrudelSleepApp
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)

        val configuredChildId = app.settingsRepository.getWidgetChildId(appWidgetId)
        val child = configuredChildId?.let { app.sleepRepository.getChildById(it) }
            ?: app.sleepRepository.ensureDefaultChildIfEmpty()

        val isSleeping = app.sleepRepository.getOngoingSession(child.id) != null

        provideContent {
            WidgetBody(
                context = context,
                childId = child.id,
                childName = child.name,
                isSleeping = isSleeping
            )
        }
    }

    @Composable
    private fun WidgetBody(
        context: Context,
        childId: Long,
        childName: String,
        isSleeping: Boolean
    ) {
        val size = LocalSize.current
        val isWideLayout = size.width >= 190.dp && size.height < 110.dp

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
        val stateLabel = if (isSleeping) "Schläft" else "Wach"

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
                            .padding(horizontal = 16.dp, vertical = 10.dp),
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
        private val COMPACT_SIZE = DpSize(110.dp, 110.dp)
        private val WIDE_SIZE = DpSize(220.dp, 56.dp)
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
