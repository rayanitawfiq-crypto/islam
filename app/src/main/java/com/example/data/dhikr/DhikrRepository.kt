package com.example.data.dhikr

import android.content.Context
import com.example.R
import com.example.data.local.db.DhikrDao
import com.example.data.local.db.TasbihStateEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.time.LocalDate

enum class AdhkarCategory(val jsonKey: String, val labelRes: Int) {
    MORNING("morning", R.string.dhikr_cat_morning),
    EVENING("evening", R.string.dhikr_cat_evening),
    AFTER_PRAYER("after_prayer", R.string.dhikr_cat_after_prayer),
    SLEEP("sleep", R.string.dhikr_cat_sleep)
}

data class AdhkarItem(
    val id: String,
    val category: AdhkarCategory,
    val titleKu: String = "",
    val titleEn: String = "",
    val titleAr: String = "",
    val arabicText: String,
    val translation: String,
    val translationKu: String = "",
    val repeatTarget: Int,
    val authenticSource: String,
    val isQuranic: Boolean = false,
    val preface: String = "",
    val ayahTag: String = "",
    val ayahCodes: List<String> = emptyList(),
    val hisnOrder: Int = 0,
    val audioUrl: String = ""
) {
    fun displayTitle(languageTag: String): String {
        val tag = languageTag.lowercase()
        return when {
            tag.startsWith("kmr") || tag.startsWith("ckb") -> titleKu.ifBlank { titleEn }
            tag.startsWith("ar") -> titleAr.ifBlank { titleKu }
            else -> titleEn.ifBlank { titleKu }
        }
    }

    fun displayMeaning(languageTag: String): String {
        val tag = languageTag.lowercase()
        return when {
            tag.startsWith("kmr") || tag.startsWith("ckb") -> translationKu.ifBlank { translation }
            else -> translation.ifBlank { translationKu }
        }
    }
}

data class QuranDuaItem(
    val id: String,
    val surahArabic: String,
    val surahNumber: Int,
    val ayahNumbers: List<Int>,
    val arabicText: String,
    val meaningKu: String,
    val meaningEn: String,
    val isRabbana: Boolean
) {
    fun displayMeaning(languageTag: String): String {
        val tag = languageTag.lowercase()
        return when {
            tag.startsWith("kmr") || tag.startsWith("ckb") -> meaningKu.ifBlank { meaningEn }
            else -> meaningEn.ifBlank { meaningKu }
        }
    }
}

data class TasbihPhrase(
    val id: String,
    val arabic: String,
    val transliteration: String
)

data class TasbihUiData(
    val phraseId: String = "subhanallah",
    val currentCount: Int = 0,
    val todayCount: Int = 0,
    val totalCount: Long = 0L
)

class DhikrRepository(
    private val context: Context,
    private val dhikrDao: DhikrDao
) {
    val tasbihPhrases: List<TasbihPhrase> = listOf(
        TasbihPhrase("subhanallah", "سُبْحَانَ اللَّهِ", "SubhanAllah"),
        TasbihPhrase("alhamdulillah", "الْحَمْدُ لِلَّهِ", "Alhamdulillah"),
        TasbihPhrase("allahuakbar", "اللَّهُ أَكْبَرُ", "Allahu Akbar"),
        TasbihPhrase("istighfar", "أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah"),
        TasbihPhrase("tahlil", "لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah")
    )

    val tasbihStateFlow: Flow<TasbihUiData> = dhikrDao.observeTasbihState().map { entity ->
        val todayEpoch = LocalDate.now().toEpochDay()
        if (entity == null) {
            TasbihUiData()
        } else {
            TasbihUiData(
                phraseId = entity.phraseId,
                currentCount = entity.currentCount,
                todayCount = if (entity.lastDayEpoch == todayEpoch) entity.todayCount else 0,
                totalCount = entity.totalCount
            )
        }
    }

    suspend fun incrementTasbih(current: TasbihUiData) {
        val todayEpoch = LocalDate.now().toEpochDay()
        dhikrDao.upsertTasbihState(
            TasbihStateEntity(
                id = 1,
                phraseId = current.phraseId,
                currentCount = current.currentCount + 1,
                todayCount = current.todayCount + 1,
                totalCount = current.totalCount + 1L,
                lastDayEpoch = todayEpoch
            )
        )
    }

    suspend fun resetTasbihCurrent(current: TasbihUiData) {
        val todayEpoch = LocalDate.now().toEpochDay()
        dhikrDao.upsertTasbihState(
            TasbihStateEntity(
                id = 1,
                phraseId = current.phraseId,
                currentCount = 0,
                todayCount = current.todayCount,
                totalCount = current.totalCount,
                lastDayEpoch = todayEpoch
            )
        )
    }

    suspend fun selectTasbihPhrase(phraseId: String, current: TasbihUiData) {
        val todayEpoch = LocalDate.now().toEpochDay()
        dhikrDao.upsertTasbihState(
            TasbihStateEntity(
                id = 1,
                phraseId = phraseId,
                currentCount = 0,
                todayCount = current.todayCount,
                totalCount = current.totalCount,
                lastDayEpoch = todayEpoch
            )
        )
    }

    suspend fun loadVerifiedAdhkarPack(): List<AdhkarItem> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.assets.open("adhkar/adhkar_pack.json")
                .bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val catKey = o.getString("category")
                    val cat = AdhkarCategory.entries.firstOrNull { it.jsonKey == catKey } ?: continue
                    val arabic = o.getString("arabic")
                    val source = o.getString("source")
                    if (arabic.isBlank() || source.isBlank()) continue
                    val codesArr = o.optJSONArray("ayahCodes")
                    val codes = if (codesArr != null) {
                        List(codesArr.length()) { idx -> codesArr.optString(idx) }.filter { it.isNotBlank() }
                    } else emptyList()
                    add(
                        AdhkarItem(
                            id = o.optString("id", "dhikr_$i"),
                            category = cat,
                            titleKu = o.optString("title", ""),
                            titleEn = o.optString("titleEn", ""),
                            titleAr = o.optString("titleAr", ""),
                            arabicText = arabic,
                            translation = o.optString("translation", ""),
                            translationKu = o.optString("translationKu", ""),
                            repeatTarget = o.optInt("repeat", 1).coerceAtLeast(1),
                            authenticSource = source,
                            isQuranic = o.optBoolean("isQuranic", false),
                            preface = o.optString("preface", ""),
                            ayahTag = o.optString("ayahTag", ""),
                            ayahCodes = codes,
                            hisnOrder = o.optInt("hisnOrder", 0),
                            audioUrl = o.optString("audioUrl", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun loadQuranDuasPack(): List<QuranDuaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.assets.open("adhkar/quran_duas_pack.json")
                .bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val ayahArr = o.optJSONArray("ayahNumbers")
                    val ayahs = if (ayahArr != null) {
                        List(ayahArr.length()) { idx -> ayahArr.optInt(idx) }.filter { it > 0 }
                    } else emptyList()
                    add(
                        QuranDuaItem(
                            id = o.optString("id", "qd_$i"),
                            surahArabic = o.optString("surahArabic", ""),
                            surahNumber = o.optInt("surahNumber", 1),
                            ayahNumbers = ayahs,
                            arabicText = o.optString("arabic", ""),
                            meaningKu = o.optString("meaningKu", ""),
                            meaningEn = o.optString("meaningEn", ""),
                            isRabbana = o.optBoolean("isRabbana", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
