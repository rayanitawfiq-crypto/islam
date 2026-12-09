package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cities")
data class CityEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

@Entity(tableName = "quran_ayahs")
data class QuranAyahEntity(
    @PrimaryKey val ayahKey: String, // e.g. "1:1"
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val juzNumber: Int,
    val arabicUthmani: String,
    val translationText: String,
    val tafsirText: String,
    val sourceAttribution: String,
    val sha256Checksum: String
)

@Entity(tableName = "quran_bookmarks")
data class QuranBookmarkEntity(
    @PrimaryKey val pageNumber: Int,
    val label: String,
    val createdAtMillis: Long
)

@Entity(tableName = "tasbih_state")
data class TasbihStateEntity(
    @PrimaryKey val id: Int = 1,
    val phraseId: String,
    val currentCount: Int,
    val todayCount: Int,
    val totalCount: Long,
    val lastDayEpoch: Long
)

@Entity(tableName = "learn_progress")
data class LearnProgressEntity(
    @PrimaryKey val lessonId: String,
    val completed: Boolean,
    val bestQuizPercent: Int = 0
)

@Dao
interface CityDao {
    @Query("SELECT COUNT(*) FROM cities")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cities: List<CityEntity>)

    @Query(
        """
        SELECT * FROM cities
        WHERE name LIKE '%' || :query || '%'
           OR country LIKE '%' || :query || '%'
        ORDER BY name ASC
        """
    )
    fun searchCities(query: String): Flow<List<CityEntity>>

    @Query("SELECT * FROM cities")
    suspend fun getAllCitiesOnce(): List<CityEntity>
}

@Dao
interface QuranDao {
    @Query("SELECT * FROM quran_ayahs WHERE pageNumber = :page ORDER BY surahNumber ASC, ayahNumber ASC")
    fun observePageAyahs(page: Int): Flow<List<QuranAyahEntity>>

    @Query("SELECT * FROM quran_ayahs WHERE pageNumber = :page ORDER BY surahNumber ASC, ayahNumber ASC")
    suspend fun getPageAyahsOnce(page: Int): List<QuranAyahEntity>

    @Query("SELECT COUNT(DISTINCT pageNumber) FROM quran_ayahs")
    fun observeCachedPageCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<QuranAyahEntity>)

    @Query("DELETE FROM quran_ayahs")
    suspend fun clearAllAyahs()

    @Query(
        """
        SELECT * FROM quran_ayahs
        WHERE arabicUthmani LIKE '%' || :query || '%'
           OR translationText LIKE '%' || :query || '%'
        ORDER BY surahNumber ASC, ayahNumber ASC
        LIMIT 60
        """
    )
    fun searchAyahs(query: String): Flow<List<QuranAyahEntity>>

    @Query("SELECT * FROM quran_bookmarks ORDER BY createdAtMillis DESC")
    fun observeBookmarks(): Flow<List<QuranBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: QuranBookmarkEntity)

    @Query("DELETE FROM quran_bookmarks WHERE pageNumber = :page")
    suspend fun deleteBookmark(page: Int)
}

@Dao
interface DhikrDao {
    @Query("SELECT * FROM tasbih_state WHERE id = 1")
    fun observeTasbihState(): Flow<TasbihStateEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasbihState(state: TasbihStateEntity)
}

@Dao
interface LearnDao {
    @Query("SELECT * FROM learn_progress")
    fun observeProgress(): Flow<List<LearnProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: LearnProgressEntity)
}
