package de.trudelsleep.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrudelSleepDao {

    @Query("SELECT * FROM children ORDER BY createdAtEpochMs ASC, id ASC")
    fun observeChildren(): Flow<List<ChildEntity>>

    @Query("SELECT * FROM children ORDER BY createdAtEpochMs ASC, id ASC")
    suspend fun getAllChildren(): List<ChildEntity>

    @Query("SELECT * FROM children WHERE id = :childId LIMIT 1")
    suspend fun getChildById(childId: Long): ChildEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChild(child: ChildEntity): Long

    @Update
    suspend fun updateChild(child: ChildEntity)

    @Delete
    suspend fun deleteChild(child: ChildEntity)

    @Query("SELECT * FROM sleep_sessions WHERE childId = :childId ORDER BY startEpochMs DESC")
    fun observeSessionsForChild(childId: Long): Flow<List<SleepSessionEntity>>

    @Query("SELECT * FROM sleep_sessions WHERE childId = :childId ORDER BY startEpochMs DESC")
    suspend fun getSessionsForChild(childId: Long): List<SleepSessionEntity>

    @Query("SELECT * FROM sleep_sessions WHERE childId = :childId AND endEpochMs IS NULL ORDER BY startEpochMs DESC LIMIT 1")
    suspend fun getOngoingSession(childId: Long): SleepSessionEntity?

    @Query("SELECT * FROM sleep_sessions WHERE childId = :childId ORDER BY startEpochMs DESC LIMIT 1")
    suspend fun getLatestSession(childId: Long): SleepSessionEntity?

    @Query("SELECT * FROM sleep_sessions ORDER BY startEpochMs ASC")
    suspend fun getAllSessions(): List<SleepSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SleepSessionEntity): Long

    @Update
    suspend fun updateSession(session: SleepSessionEntity)

    @Delete
    suspend fun deleteSession(session: SleepSessionEntity)
}
