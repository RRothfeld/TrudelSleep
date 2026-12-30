package de.trudelsleep.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ChildEntity::class, SleepSessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TrudelSleepDatabase : RoomDatabase() {
    abstract fun dao(): TrudelSleepDao

    companion object {
        @Volatile
        private var INSTANCE: TrudelSleepDatabase? = null

        fun getInstance(context: Context): TrudelSleepDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrudelSleepDatabase::class.java,
                    "trudelsleep.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
