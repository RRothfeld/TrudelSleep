package de.trudelsleep.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.trudelsleep.app.R
import de.trudelsleep.app.domain.model.SleepKind
import de.trudelsleep.app.domain.model.SleepPrediction
import de.trudelsleep.app.ui.MainUiState
import de.trudelsleep.app.ui.TimeFormatting
import de.trudelsleep.app.ui.theme.LocalTrudelColors

@Composable
fun TodayScreen(
    state: MainUiState,
    onSelectChild: (Long) -> Unit,
    onToggleSleep: () -> Unit,
    onAdjustTime: (Int) -> Unit,
    onOpenManualEntry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val trudelColors = LocalTrudelColors.current
    val activeChild = state.activeChild
    val ongoing = state.ongoingSession
    val latestCompleted = state.latestCompletedSession
    val isSleeping = ongoing != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (state.children.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(4.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    state.children.forEach { child ->
                        val selected = child.id == activeChild?.id
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) trudelColors.sleepPrimary
                                    else MaterialTheme.colorScheme.surface
                                )
                                .clickable { onSelectChild(child.id) }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = child.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) trudelColors.sleepOnPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSleeping) trudelColors.sleepSoft else trudelColors.awakeSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isSleeping) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isSleeping) trudelColors.sleepAccent else trudelColors.awakeAccent
                        )
                        Text(
                            text = when {
                                activeChild == null -> stringResource(R.string.ready)
                                isSleeping -> stringResource(R.string.status_sleeping, activeChild.name)
                                else -> stringResource(R.string.status_awake, activeChild.name)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSleeping) trudelColors.sleepAccent else trudelColors.awakeAccent
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val elapsedMs = when {
                        ongoing != null -> state.nowEpochMs - ongoing.startEpochMs
                        latestCompleted?.endEpochMs != null -> state.nowEpochMs - latestCompleted.endEpochMs
                        else -> null
                    }

                    Text(
                        text = elapsedMs?.let { TimeFormatting.formatTimerHHMM(it) } ?: "--:--",
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.height(4.dp))

                    val subtitle = when {
                        ongoing != null -> stringResource(
                            R.string.fell_asleep_at,
                            TimeFormatting.formatClock(ongoing.startEpochMs, context)
                        )
                        latestCompleted?.endEpochMs != null -> stringResource(
                            R.string.woke_up_at,
                            TimeFormatting.formatClock(latestCompleted.endEpochMs, context)
                        )
                        else -> stringResource(R.string.no_sleep_yet)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = onToggleSleep,
                    enabled = activeChild != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSleeping) trudelColors.awakePrimary else trudelColors.sleepPrimary,
                        contentColor = if (isSleeping) trudelColors.awakeOnPrimary else trudelColors.sleepOnPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isSleeping) Icons.Rounded.WbSunny else Icons.Rounded.Bedtime,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(
                            if (isSleeping) R.string.action_woke_up_now else R.string.action_fell_asleep_now
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val canAdjust = ongoing != null || latestCompleted?.endEpochMs != null
                if (canAdjust) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (isSleeping) R.string.adjust_sleep_start_hint
                                else R.string.adjust_wake_time_hint
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdjustChipButton(
                                label = stringResource(R.string.adjust_minus_15),
                                highlighted = false,
                                onClick = { onAdjustTime(-15) },
                                modifier = Modifier.weight(1f)
                            )
                            AdjustChipButton(
                                label = stringResource(R.string.adjust_minus_5),
                                highlighted = true,
                                onClick = { onAdjustTime(-5) },
                                modifier = Modifier.weight(1f)
                            )
                            AdjustChipButton(
                                label = stringResource(R.string.adjust_plus_5),
                                highlighted = false,
                                onClick = { onAdjustTime(5) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        PredictionCard(
            prediction = state.prediction,
            reminderEnabled = state.settings.reminderEnabled,
            bedtimeReminderEnabled = state.settings.bedtimeReminderEnabled,
            reminderLeadMinutes = state.settings.reminderLeadMinutes
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = activeChild != null, onClick = onOpenManualEntry),
            shape = RoundedCornerShape(16.dp),
            color = trudelColors.subtleSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.manual_entry_button),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AdjustChipButton(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trudelColors = LocalTrudelColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) trudelColors.sleepSoft else trudelColors.subtleSurface,
        border = if (highlighted) BorderStroke(1.dp, trudelColors.sleepAccent.copy(alpha = 0.35f)) else null
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                color = if (highlighted) trudelColors.sleepAccent else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PredictionCard(
    prediction: SleepPrediction,
    reminderEnabled: Boolean,
    bedtimeReminderEnabled: Boolean,
    reminderLeadMinutes: Int
) {
    val context = LocalContext.current
    val trudelColors = LocalTrudelColors.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = trudelColors.sleepAccent
                    )
                    Text(
                        text = stringResource(R.string.prediction_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val activeForKind = when {
                    !reminderEnabled -> false
                    prediction is SleepPrediction.Ready &&
                        prediction.kind == SleepKind.NIGHT &&
                        !bedtimeReminderEnabled -> false
                    else -> true
                }

                Surface(
                    shape = CircleShape,
                    color = if (activeForKind) trudelColors.sleepSoft else trudelColors.subtleSurface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (activeForKind) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = if (activeForKind) trudelColors.sleepAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (activeForKind) {
                                stringResource(R.string.prediction_lead_chip, reminderLeadMinutes)
                            } else {
                                stringResource(R.string.off)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeForKind) trudelColors.sleepAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (prediction) {
                is SleepPrediction.InsufficientData -> {
                    Text(
                        text = stringResource(R.string.prediction_insufficient_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(
                            R.string.prediction_insufficient_body,
                            prediction.completedSessionsCount,
                            prediction.coveredDaysCount
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is SleepPrediction.Ready -> {
                    val nextTimeStr = TimeFormatting.formatClock(prediction.nextSleepStartEpochMs, context)
                    val durStr = TimeFormatting.formatDurationCompact(prediction.estimatedDurationMinutes)

                    if (prediction.expectedWakeEpochMs != null) {
                        val wakeStr = TimeFormatting.formatClock(prediction.expectedWakeEpochMs, context)
                        Text(
                            text = stringResource(R.string.prediction_wake_expected, wakeStr),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(
                                if (prediction.kind == SleepKind.NIGHT) R.string.prediction_then_next_night
                                else R.string.prediction_then_next_nap,
                                nextTimeStr,
                                durStr
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val remindAtMs = prediction.nextSleepStartEpochMs - reminderLeadMinutes * 60_000L
                        val remindNote = when {
                            !reminderEnabled -> stringResource(R.string.reminder_status_off)
                            prediction.kind == SleepKind.NIGHT && !bedtimeReminderEnabled ->
                                stringResource(R.string.reminder_status_bedtime_off)
                            else -> stringResource(
                                R.string.reminder_status_at,
                                TimeFormatting.formatClock(remindAtMs, context)
                            )
                        }

                        Text(
                            text = stringResource(
                                if (prediction.kind == SleepKind.NIGHT) R.string.prediction_next_night
                                else R.string.prediction_next_nap,
                                nextTimeStr
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(
                                R.string.prediction_duration_and_reminder,
                                durStr,
                                remindNote
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
