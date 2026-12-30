package de.trudelsleep.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.trudelsleep.app.R
import de.trudelsleep.app.data.db.SleepSessionEntity
import de.trudelsleep.app.data.prefs.LocaleHelper
import de.trudelsleep.app.domain.model.DayTimelineRow
import de.trudelsleep.app.domain.model.SleepKind
import de.trudelsleep.app.domain.prediction.SleepPredictor
import de.trudelsleep.app.ui.MainUiState
import de.trudelsleep.app.ui.TimeFormatting
import de.trudelsleep.app.ui.theme.LocalTrudelColors
import java.util.Locale

@Composable
fun OverviewScreen(
    state: MainUiState,
    onAddManualSession: () -> Unit,
    onEditSession: (SleepSessionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val trudelColors = LocalTrudelColors.current
    val summary = state.sevenDaySummary
    val locale = LocaleHelper.resolveLocale(state.settings.appLanguage)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.overview_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                state.activeChild?.let { child ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = child.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    label = stringResource(R.string.metric_avg_sleep_day),
                    value = TimeFormatting.formatDurationCompact(summary.averageDailySleepMinutes),
                    modifier = Modifier.weight(1f)
                )
                val napsFormatted = String.format(locale, "%.1f", summary.averageNapsPerDay)
                val napValue = if (summary.averageNapDurationMinutes > 0) {
                    stringResource(
                        R.string.metric_naps_each,
                        napsFormatted,
                        TimeFormatting.formatDurationCompact(summary.averageNapDurationMinutes)
                    )
                } else {
                    napsFormatted
                }
                MetricCard(
                    label = stringResource(R.string.metric_avg_naps),
                    value = napValue,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.timeline_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(color = trudelColors.nightBar, label = stringResource(R.string.legend_night))
                            LegendDot(color = trudelColors.napBar, label = stringResource(R.string.legend_day))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.width(44.dp))
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("0h", "6h", "12h", "18h", "24h").forEach { tick ->
                                Text(
                                    text = tick,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.timeline_sum),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(44.dp)
                        )
                    }

                    summary.rows.forEach { row ->
                        TimelineBarRow(row = row, locale = locale)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.entries_last_7_days),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onAddManualSession)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = trudelColors.sleepAccent
                    )
                    Text(
                        text = stringResource(R.string.new_item),
                        style = MaterialTheme.typography.labelLarge,
                        color = trudelColors.sleepAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (state.lastSevenDaysSessions.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = stringResource(R.string.entries_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        state.lastSevenDaysSessions.forEachIndexed { index, session ->
                            SessionListItem(
                                session = session,
                                nowEpochMs = state.nowEpochMs,
                                locale = locale,
                                onClick = { onEditSession(session) }
                            )
                            if (index < state.lastSevenDaysSessions.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TimelineBarRow(row: DayTimelineRow, locale: Locale) {
    val trudelColors = LocalTrudelColors.current
    val trackColor = trudelColors.subtleSurface

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = row.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(44.dp)
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(18.dp)
                .clip(RoundedCornerShape(6.dp))
        ) {
            drawRoundRect(
                color = trackColor,
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            row.segments.forEach { seg ->
                val left = seg.startFraction * size.width
                val width = ((seg.endFraction - seg.startFraction) * size.width).coerceAtLeast(4.dp.toPx())
                val color = if (seg.kind == SleepKind.NIGHT) trudelColors.nightBar else trudelColors.napBar
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, 2.dp.toPx()),
                    size = Size(width.coerceAtMost(size.width - left), size.height - 4.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }

        Text(
            text = TimeFormatting.formatDecimalHours(row.totalMinutes, locale),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(44.dp)
        )
    }
}

@Composable
private fun SessionListItem(
    session: SleepSessionEntity,
    nowEpochMs: Long,
    locale: Locale,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val trudelColors = LocalTrudelColors.current
    val startClock = TimeFormatting.formatClock(session.startEpochMs, context, locale = locale)
    val endClock = session.endEpochMs?.let {
        TimeFormatting.formatClock(it, context, locale = locale)
    } ?: stringResource(R.string.session_ongoing)
    val kind = SleepPredictor.classifySession(session.startEpochMs, session.endEpochMs)
    val kindText = stringResource(
        if (kind == SleepKind.NIGHT) R.string.sleep_kind_night else R.string.sleep_kind_nap
    )

    val dayText = if (session.endEpochMs != null && !TimeFormatting.isSameDate(session.startEpochMs, session.endEpochMs)) {
        val startDay = TimeFormatting.formatRelativeDay(session.startEpochMs, context, nowEpochMs, locale = locale)
        val endDay = TimeFormatting.formatRelativeDay(session.endEpochMs, context, nowEpochMs, locale = locale)
        "$startDay → $endDay"
    } else {
        TimeFormatting.formatRelativeDay(session.startEpochMs, context, nowEpochMs, locale = locale)
    }

    val durationMinutes = session.durationMinutes(nowEpochMs).toInt()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "$startClock – $endClock",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "$dayText · $kindText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = TimeFormatting.formatDurationCompact(durationMinutes),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (session.isOngoing) trudelColors.sleepAccent else MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.edit),
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
