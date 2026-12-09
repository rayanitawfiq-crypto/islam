package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CityEntity::class,
        QuranAyahEntity::class,
        QuranBookmarkEntity::class,
        TasbihStateEntity::class,
        LearnProgressEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class IslamDatabase : RoomDatabase() {
    abstract fun cityDao(): CityDao
    abstract fun quranDao(): QuranDao
    abstract fun dhikrDao(): DhikrDao
    abstract fun learnDao(): LearnDao

    companion object {
        @Volatile
        private var INSTANCE: IslamDatabase? = null

        fun getInstance(context: Context): IslamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IslamDatabase::class.java,
                    "islam_app.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
