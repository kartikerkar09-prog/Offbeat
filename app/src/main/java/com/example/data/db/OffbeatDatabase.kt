package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        ListenEventEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class OffbeatDatabase : RoomDatabase() {
    abstract fun offbeatDao(): OffbeatDao

    companion object {
        @Volatile
        private var instance: OffbeatDatabase? = null

        fun getInstance(context: Context): OffbeatDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OffbeatDatabase::class.java,
                    "offbeat_local.db",
                ).build().also { instance = it }
            }
        }
    }
}
