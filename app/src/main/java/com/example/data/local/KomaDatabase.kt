package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [SeriesEntity::class, ChapterEntity::class, ReadingProgressEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(KomaTypeConverters::class)
abstract class KomaDatabase : RoomDatabase() {
    abstract fun komaDao(): KomaDao

    companion object {
        @Volatile
        private var INSTANCE: KomaDatabase? = null

        fun getInstance(context: Context): KomaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KomaDatabase::class.java,
                    "komavault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
