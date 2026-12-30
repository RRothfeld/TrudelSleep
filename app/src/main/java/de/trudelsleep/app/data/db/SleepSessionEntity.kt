package de.trudelsleep.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sleep_sessions",
    foreignKeys = [
        ForeignKey(
            entity = ChildEntity::class,
            parentColumns = ["id"],
            childColumns = ["childId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["childId", "startEpochMs"]),
        Index(value = ["childId", "endEpochMs"])
    ]
)
data class SleepSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val childId: Long,
    val startEpochMs: Long,
    val endEpochMs: Long? = null
) {
    val isOngoing: Boolean get() = endEpochMs == null

    fun durationMinutes(nowEpochMs: Long = System.currentTimeMillis()): Long {
        val effectiveEnd = endEpochMs ?: nowEpochMs
        return ((effectiveEnd - startEpochMs) / 60_000L).coerceAtLeast(0L)
    }
}
