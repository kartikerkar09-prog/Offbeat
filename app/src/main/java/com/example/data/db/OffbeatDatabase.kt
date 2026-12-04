package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        ListenEventEntity::class,
        FollowedArtistEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class OffbeatDatabase : RoomDatabase() {
    abstract fun offbeatDao(): OffbeatDao

    companion object {
        @Volatile
        private var instance: OffbeatDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tracks ADD COLUMN release_year INTEGER")
                db.execSQL("ALTER TABLE tracks ADD COLUMN source_type TEXT NOT NULL DEFAULT 'LOCAL'")
                db.execSQL("ALTER TABLE tracks ADD COLUMN stream_url TEXT")
                db.execSQL("ALTER TABLE playlists ADD COLUMN custom_cover_path TEXT")
                db.execSQL("ALTER TABLE playlists ADD COLUMN cover_gradient_id TEXT")
                db.execSQL("ALTER TABLE playlists ADD COLUMN cover_badge TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS followed_artists (
                        artist_name TEXT NOT NULL PRIMARY KEY,
                        image_url TEXT,
                        followed_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): OffbeatDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OffbeatDatabase::class.java,
                    "offbeat_local.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
