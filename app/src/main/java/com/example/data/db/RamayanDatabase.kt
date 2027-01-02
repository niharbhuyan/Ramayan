package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        IndianLanguageEntity::class,
        KandaEntity::class,
        EpisodeEntity::class,
        EpisodeLocalizationEntity::class,
        EpisodeSceneEntity::class,
        EpisodeProgressEntity::class,
        EpisodeMediaTrackEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class RamayanDatabase : RoomDatabase() {
    abstract fun ramayanDao(): RamayanDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `episode_media_tracks` (
                        `episodeId` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `trackType` TEXT NOT NULL,
                        `streamUrl` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`episodeId`, `languageCode`, `trackType`),
                        FOREIGN KEY(`episodeId`) REFERENCES `episodes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_episode_media_tracks_episodeId` ON `episode_media_tracks` (`episodeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_episode_media_tracks_languageCode` ON `episode_media_tracks` (`languageCode`)")
            }
        }

        @Volatile
        private var instance: RamayanDatabase? = null

        fun getInstance(context: Context): RamayanDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RamayanDatabase::class.java,
                    "ramayan_local.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
