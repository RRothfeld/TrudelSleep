package de.trudelsleep.app.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.trudelsleep.app.R
import de.trudelsleep.app.data.db.SleepSessionEntity
import de.trudelsleep.app.ui.TimeFormatting
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun SleepSessionDialog(
    initialSession: SleepSessionEntity? = null,
    onDismiss: () -> Unit,
    onSave: (startEpochMs: Long, endEpochMs: Long?) -> Unit,
    onDelete: ((SleepSessionEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val zoneId = remember { ZoneId.systemDefault() }
    val nowMs = remember { System.currentTimeMillis() }

    var startMs by remember {
        mutableLongStateOf(initialSession?.startEpochMs ?: (nowMs - 45L * 60_000L))
    }
    var isOngoing by remember {
        mutableStateOf(initialSession?.isOngoing ?: false)
    }
    var endMs by remember {
        mutableLongStateOf(initialSession?.endEpochMs ?: nowMs)
    }

    val isValid = isOngoing || endMs >= startMs
    val durationMinutes = if (isOngoing) {
        ((nowMs - startMs) / 60_000L).coerceAtLeast(0L).toInt()
    } else {
        ((endMs - startMs) / 60_000L).coerceAtLeast(0L).toInt()
    }

    fun openDatePicker(currentMs: Long, onPicked: (Long) -> Unit) {
        val zdt = Instant.ofEpochMilli(currentMs).atZone(zoneId)
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val updated = LocalDate.of(year, month + 1, dayOfMonth)
                    .atTime(zdt.toLocalTime())
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
                onPicked(updated)
            },
            zdt.year,
            zdt.monthValue - 1,
            zdt.dayOfMonth
        ).show()
    }

    fun openTimePicker(currentMs: Long, onPicked: (Long) -> Unit) {
        val zdt = Instant.ofEpochMilli(currentMs).atZone(zoneId)
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val updated = zdt.toLocalDate()
                    .atTime(LocalTime.of(hourOfDay, minute))
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
                onPicked(updated)
            },
            zdt.hour,
            zdt.minute,
            DateFormat.is24HourFormat(context)
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initialSession == null) R.string.dialog_add_sleep_title
                    else R.string.dialog_edit_sleep_title
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DateTimePickerSection(
                    label = stringResource(R.string.label_fell_asleep),
                    epochMs = startMs,
                    onPickDate = { openDatePicker(startMs) { startMs = it } },
                    onPickTime = { openTimePicker(startMs) { startMs = it } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.label_still_sleeping),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = isOngoing,
                        onCheckedChange = { checked ->
                            isOngoing = checked
                            if (!checked && endMs < startMs) {
                                endMs = maxOf(System.currentTimeMillis(), startMs)
                            }
                        }
                    )
                }

                if (!isOngoing) {
                    DateTimePickerSection(
                        label = stringResource(R.string.label_woke_up),
                        epochMs = endMs,
                        onPickDate = { openDatePicker(endMs) { endMs = it } },
                        onPickTime = { openTimePicker(endMs) { endMs = it } }
                    )
                }

                if (!isValid) {
                    Text(
                        text = stringResource(R.string.error_end_before_start),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = stringResource(
                            R.string.calculated_duration,
                            TimeFormatting.formatDurationLong(durationMinutes, context)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (initialSession != null && onDelete != null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = { onDelete(initialSession) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.delete_entry),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = isValid,
                onClick = { onSave(startMs, if (isOngoing) null else endMs) }
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun DateTimePickerSection(
    label: String,
    epochMs: Long,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1.25f)
                    .clickable(onClick = onPickDate)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = TimeFormatting.formatDate(epochMs),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onPickTime)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = TimeFormatting.formatClock(epochMs, context),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
