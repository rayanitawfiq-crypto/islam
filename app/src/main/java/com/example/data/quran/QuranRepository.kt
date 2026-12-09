package com.example.data.quran

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.db.QuranAyahEntity
import com.example.data.local.db.QuranBookmarkEntity
import com.example.data.local.db.QuranDao
import com.example.domain.quran.QuranReciter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

sealed interface QuranDownloadResult {
    data class Success(val count: Int) : QuranDownloadResult
    data object NoInternet : QuranDownloadResult
    data class Error(val message: String) : QuranDownloadResult
}

data class QuranCacheStats(
    val cachedPages: Int,
    val audioFileCount: Int,
    val audioBytes: Long
)

class QuranRepository(
    private val context: Context,
    private val quranDao: QuranDao
) {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "IslamApp/1.0 (Android)")
                    .build()
            )
        }
        .build()

    fun observePageAyahs(page: Int): Flow<List<QuranAyahEntity>> = quranDao.observePageAyahs(page)
    fun observeCachedPageCount(): Flow<Int> = quranDao.observeCachedPageCount()
    fun observeBookmarks(): Flow<List<QuranBookmarkEntity>> = quranDao.observeBookmarks()
    fun searchAyahs(query: String): Flow<List<QuranAyahEntity>> = quranDao.searchAyahs(query)

    suspend fun getPageAyahsOnce(page: Int): List<QuranAyahEntity> = withContext(Dispatchers.IO) {
        quranDao.getPageAyahsOnce(page.coerceIn(1, 604))
    }

    suspend fun getOrFetchPageAyahs(page: Int): List<QuranAyahEntity> = withContext(Dispatchers.IO) {
        val clamped = page.coerceIn(1, 604)
        val cached = quranDao.getPageAyahsOnce(clamped)
        if (cached.isNotEmpty()) return@withContext cached
        if (downloadPage(clamped) is QuranDownloadResult.Success) {
            quranDao.getPageAyahsOnce(clamped)
        } else {
            emptyList()
        }
    }

    suspend fun toggleBookmark(page: Int, label: String, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            quranDao.deleteBookmark(page)
        } else {
            quranDao.upsertBookmark(
                QuranBookmarkEntity(
                    pageNumber = page,
                    label = label,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun tryLoadBundledMushafAssetIfPresent(): Boolean = withContext(Dispatchers.IO) {
        if (quranDao.getPageAyahsOnce(1).isNotEmpty()) return@withContext true
        runCatching {
            val stream = context.assets.open("quran/mushaf_madani.json")
            val raw = stream.bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            val list = buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val arabic = o.getString("arabicUthmani")
                    val surah = o.getInt("surahNumber")
                    val ayah = o.getInt("ayahNumber")
                    val page = o.getInt("pageNumber")
                    val juz = o.getInt("juzNumber")
                    require(surah in 1..114 && ayah >= 1 && page in 1..604 && arabic.isNotBlank())
                    add(
                        QuranAyahEntity(
                            ayahKey = "$surah:$ayah",
                            surahNumber = surah,
                            ayahNumber = ayah,
                            pageNumber = page,
                            juzNumber = juz,
                            arabicUthmani = arabic,
                            translationText = o.optString("translationText", ""),
                            tafsirText = o.optString("tafsirText", ""),
                            sourceAttribution = o.optString("source", "Bundled Verified Mushaf"),
                            sha256Checksum = sha256("$surah:$ayah|$arabic")
                        )
                    )
                }
            }
            if (list.isNotEmpty()) quranDao.insertAyahs(list)
            list.isNotEmpty()
        }.getOrDefault(false)
    }

    suspend fun downloadPage(page: Int): QuranDownloadResult = withContext(Dispatchers.IO) {
        if (!isOnline()) return@withContext QuranDownloadResult.NoInternet
        val clampedPage = page.coerceIn(1, 604)

        return@withContext runCatching {
            val arabicJson = fetchJson("https://api.alquran.cloud/v1/page/$clampedPage/quran-uthmani")
            val transJson = runCatching {
                fetchJson("https://api.alquran.cloud/v1/page/$clampedPage/en.sahih")
            }.getOrNull()
            val tafsirJson = runCatching {
                fetchJson("https://api.alquran.cloud/v1/page/$clampedPage/ar.muyassar")
            }.getOrNull()

            val arabicAyahs = arabicJson.getJSONObject("data").getJSONArray("ayahs")
            val transMap = extractTextMap(transJson)
            val tafsirMap = extractTextMap(tafsirJson)

            val entities = buildList(arabicAyahs.length()) {
                for (i in 0 until arabicAyahs.length()) {
                    val a = arabicAyahs.getJSONObject(i)
                    val surahObj = a.getJSONObject("surah")
                    val surahNum = surahObj.getInt("number")
                    val ayahNum = a.getInt("numberInSurah")
                    val pageNum = a.getInt("page")
                    val juzNum = a.getInt("juz")
                    val text = a.getString("text")
                    require(surahNum in 1..114 && ayahNum >= 1 && pageNum == clampedPage && text.isNotBlank()) {
                        "Integrity check failed for $surahNum:$ayahNum on page $clampedPage"
                    }
                    val key = "$surahNum:$ayahNum"
                    add(
                        QuranAyahEntity(
                            ayahKey = key,
                            surahNumber = surahNum,
                            ayahNumber = ayahNum,
                            pageNumber = pageNum,
                            juzNumber = juzNum,
                            arabicUthmani = text,
                            translationText = transMap[key].orEmpty(),
                            tafsirText = tafsirMap[key].orEmpty(),
                            sourceAttribution = "AlQuran Cloud (quran-uthmani, en.sahih, ar.muyassar)",
                            sha256Checksum = sha256("$key|$text")
                        )
                    )
                }
            }
            quranDao.insertAyahs(entities)
            QuranDownloadResult.Success(entities.size)
        }.getOrElse { err ->
            QuranDownloadResult.Error(err.localizedMessage ?: "Download failed")
        }
    }

    suspend fun downloadPagesRange(
        startPage: Int,
        endPage: Int,
        onProgress: (Int, Int) -> Unit
    ): QuranDownloadResult {
        if (!isOnline()) return QuranDownloadResult.NoInternet
        var totalAyahs = 0
        val total = (endPage - startPage + 1).coerceAtLeast(1)
        for ((index, p) in (startPage..endPage).withIndex()) {
            val existing = withContext(Dispatchers.IO) { quranDao.getPageAyahsOnce(p) }
            if (existing.isEmpty()) {
                when (val res = downloadPage(p)) {
                    is QuranDownloadResult.Success -> totalAyahs += res.count
                    is QuranDownloadResult.NoInternet -> return res
                    is QuranDownloadResult.Error -> return res
                }
            } else {
                totalAyahs += existing.size
            }
            onProgress(index + 1, total)
        }
        return QuranDownloadResult.Success(totalAyahs)
    }

    suspend fun downloadAudioForAyahs(
        reciter: QuranReciter,
        ayahs: List<QuranAyahEntity>
    ): QuranDownloadResult = withContext(Dispatchers.IO) {
        if (ayahs.isEmpty()) return@withContext QuranDownloadResult.Success(0)
        if (!isOnline()) return@withContext QuranDownloadResult.NoInternet

        var downloaded = 0
        for (ayah in ayahs) {
            val file = localAudioFile(reciter.id, ayah.surahNumber, ayah.ayahNumber)
            if (file.exists() && file.length() > 1024L) {
                downloaded++
                continue
            }
            file.parentFile?.mkdirs()
            val url = remoteAudioUrl(reciter, ayah.surahNumber, ayah.ayahNumber)
            val ok = runCatching {
                val req = Request.Builder().url(url).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use false
                    val bytes = resp.body?.bytes() ?: return@use false
                    if (bytes.size < 512) return@use false
                    file.writeBytes(bytes)
                    true
                }
            }.getOrDefault(false)
            if (!ok) {
                return@withContext QuranDownloadResult.Error("Failed downloading ${ayah.ayahKey}")
            }
            downloaded++
        }
        QuranDownloadResult.Success(downloaded)
    }

    fun localAudioFile(reciterId: String, surah: Int, ayah: Int): File {
        val code = "%03d%03d".format(surah, ayah)
        return File(context.filesDir, "quran_audio/$reciterId/$code.mp3")
    }

    fun remoteAudioUrl(reciter: QuranReciter, surah: Int, ayah: Int): String {
        val code = "%03d%03d".format(surah, ayah)
        return "https://everyayah.com/data/${reciter.everyAyahFolder}/$code.mp3"
    }

    suspend fun getCacheStats(): QuranCacheStats = withContext(Dispatchers.IO) {
        val pages = quranDao.getPageAyahsOnce(1) // quick check unused
        val audioRoot = File(context.filesDir, "quran_audio")
        val files = audioRoot.walkTopDown().filter { it.isFile }.toList()
        QuranCacheStats(
            cachedPages = 0, // observed reactively via observeCachedPageCount()
            audioFileCount = files.size,
            audioBytes = files.sumOf { it.length() }
        )
    }

    suspend fun clearAudioCache() = withContext(Dispatchers.IO) {
        File(context.filesDir, "quran_audio").deleteRecursively()
        Unit
    }

    suspend fun clearQuranPagesCache() = withContext(Dispatchers.IO) {
        quranDao.clearAllAyahs()
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun fetchJson(url: String): JSONObject {
        val req = Request.Builder().url(url).build()
        httpClient.newCall(req).execute().use { resp ->
            check(resp.isSuccessful) { "HTTP ${resp.code}" }
            val body = resp.body?.string() ?: error("Empty response")
            return JSONObject(body)
        }
    }

    private fun extractTextMap(json: JSONObject?): Map<String, String> {
        if (json == null) return emptyMap()
        return runCatching {
            val arr = json.getJSONObject("data").getJSONArray("ayahs")
            buildMap {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val s = o.getJSONObject("surah").getInt("number")
                    val a = o.getInt("numberInSurah")
                    put("$s:$a", o.getString("text"))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
