package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        IndianLanguageEntity::class,
        KandaEntity::class,
        EpisodeEntity::class,
        EpisodeLocalizationEntity::class,
        EpisodeSceneEntity::class,
        EpisodeProgressEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class RamayanDatabase : RoomDatabase() {
    abstract fun ramayanDao(): RamayanDao

    companion object {
        @Volatile
        private var instance: RamayanDatabase? = null

        fun getInstance(context: Context): RamayanDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RamayanDatabase::class.java,
                    "ramayan_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
