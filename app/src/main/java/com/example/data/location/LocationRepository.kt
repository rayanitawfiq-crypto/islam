package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.local.db.CityDao
import com.example.data.local.db.CityEntity
import com.example.data.preferences.LocationSourceMode
import com.example.data.preferences.SelectedLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Locale
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class CityCatalogItem(
    val name: String,
    val ku: String,
    val ar: String,
    val country: String,
    val countryKu: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val featured: Boolean = false,
    val aliases: String = ""
) {
    fun displayName(languageTag: String): String {
        val tag = languageTag.lowercase()
        return when {
            tag.startsWith("kmr") || tag.startsWith("ckb") -> ku.ifBlank { name }
            tag.startsWith("ar") -> ar.ifBlank { name }
            else -> name
        }
    }

    fun displayCountry(languageTag: String): String {
        val tag = languageTag.lowercase()
        return when {
            tag.startsWith("kmr") || tag.startsWith("ckb") -> countryKu.ifBlank { country }
            else -> country
        }
    }

    fun matchesLocation(selected: SelectedLocation): Boolean {
        val nearCoords = kotlin.math.abs(selected.latitude - latitude) < 0.05 &&
            kotlin.math.abs(selected.longitude - longitude) < 0.05
        if (nearCoords) return true
        val normSel = CitySearchNormalizer.normalize(selected.cityName)
        return normSel.isNotEmpty() && normSel in setOf(
            CitySearchNormalizer.normalize(name),
            CitySearchNormalizer.normalize(ku),
            CitySearchNormalizer.normalize(ar)
        )
    }

    fun toSelectedLocation(languageTag: String): SelectedLocation {
        return SelectedLocation(
            mode = LocationSourceMode.MANUAL,
            cityName = displayName(languageTag),
            countryName = country,
            latitude = latitude,
            longitude = longitude,
            timeZoneId = timeZoneId
        )
    }
}

object CitySearchNormalizer {
    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input.trim().lowercase(Locale.ROOT)) {
            when (ch) {
                '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650', '\u0651', '\u0652', '\u0670', '\u0640' -> Unit
                'ك', 'ک' -> sb.append('ک')
                'ي', 'ى', 'ێ', 'ئ', 'ی' -> sb.append('ی')
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ە', 'ة', 'ه' -> sb.append('ه')
                'ۆ', 'ؤ', 'و' -> sb.append('و')
                'ڕ', 'ر' -> sb.append('ر')
                'ڵ', 'ل' -> sb.append('ل')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun filterAndRank(items: List<CityCatalogItem>, rawQuery: String): List<CityCatalogItem> {
        val q = normalize(rawQuery)
        if (q.isEmpty()) return items

        return items.mapNotNull { item ->
            val names = listOf(normalize(item.name), normalize(item.ku), normalize(item.ar))
            val secondary = listOf(
                normalize(item.country),
                normalize(item.countryKu),
                normalize(item.aliases),
                normalize(item.timeZoneId)
            )
            val rank = when {
                names.any { it == q } -> 0
                names.any { it.startsWith(q) } -> 1
                names.any { it.contains(q) } -> 2
                secondary.any { it.contains(q) } -> 3
                else -> -1
            }
            if (rank >= 0) rank to item else null
        }.sortedBy { it.first }.map { it.second }
    }
}

class LocationRepository(
    private val context: Context,
    private val cityDao: CityDao
) {
    private val seedMutex = Mutex()
    @Volatile
    private var cachedCatalog: List<CityCatalogItem>? = null

    suspend fun loadCatalog(): List<CityCatalogItem> = withContext(Dispatchers.IO) {
        cachedCatalog?.let { return@withContext it }
        seedMutex.withLock {
            cachedCatalog?.let { return@withLock it }
            val jsonText = context.assets.open("cities.json").bufferedReader().use { it.readText() }
            val array = JSONArray(jsonText)
            val catalog = buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        CityCatalogItem(
                            name = obj.getString("name"),
                            ku = obj.optString("ku", ""),
                            ar = obj.optString("ar", ""),
                            country = obj.getString("country"),
                            countryKu = obj.optString("countryKu", ""),
                            latitude = obj.getDouble("lat"),
                            longitude = obj.getDouble("lon"),
                            timeZoneId = obj.getString("tz"),
                            featured = obj.optBoolean("featured", false),
                            aliases = obj.optString("aliases", "")
                        )
                    )
                }
            }
            cachedCatalog = catalog
            if (cityDao.count() < catalog.size) {
                cityDao.insertAll(
                    catalog.map {
                        CityEntity(
                            name = it.name,
                            country = it.country,
                            latitude = it.latitude,
                            longitude = it.longitude,
                            timeZoneId = it.timeZoneId
                        )
                    }
                )
            }
            catalog
        }
    }

    suspend fun ensureCitiesSeeded() {
        loadCatalog()
    }

    fun searchCities(query: String): Flow<List<CityEntity>> = cityDao.searchCities(query.trim())

    fun searchCatalog(query: String): Flow<List<CityCatalogItem>> = flow {
        val catalog = loadCatalog()
        emit(CitySearchNormalizer.filterAndRank(catalog, query))
    }

    fun observeFeaturedCities(): Flow<List<CityCatalogItem>> = flow {
        val catalog = loadCatalog()
        emit(catalog.filter { it.featured })
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun observeLiveLocation(): Flow<Pair<Double, Double>> = callbackFlow {
        if (!hasLocationPermission()) {
            close()
            return@callbackFlow
        }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            close()
            return@callbackFlow
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                trySend(location.latitude to location.longitude)
            }

            @Deprecated("Deprecated in Android API")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }

        val providers = lm.getProviders(true)
        var bestLast: Location? = null
        providers.forEach { provider ->
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null && (bestLast == null || loc.accuracy < bestLast!!.accuracy)) {
                bestLast = loc
            }
            runCatching {
                lm.requestLocationUpdates(
                    provider,
                    1500L,
                    2f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }
        bestLast?.let { trySend(it.latitude to it.longitude) }

        awaitClose {
            runCatching { lm.removeUpdates(listener) }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun resolveCurrentGpsLocation(languageTag: String = Locale.getDefault().toLanguageTag()): SelectedLocation? =
        withContext(Dispatchers.IO) {
            if (!hasLocationPermission()) return@withContext null
            val catalog = loadCatalog()

            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return@withContext null

            val providers = lm.getProviders(true)
            var best: Location? = null
            for (provider in providers) {
                val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
                if (best == null || loc.accuracy < best.accuracy) {
                    best = loc
                }
            }

            if (best == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val provider = when {
                    lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
                    lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    else -> null
                }
                if (provider != null) {
                    best = suspendCancellableCoroutine { cont ->
                        runCatching {
                            lm.getCurrentLocation(
                                provider,
                                null,
                                context.mainExecutor
                            ) { location ->
                                if (cont.isActive) cont.resumeWith(Result.success(location))
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resumeWith(Result.success(null))
                        }
                    }
                }
            }

            val resolved = best ?: return@withContext null
            val nearest = catalog.minByOrNull {
                haversineKm(resolved.latitude, resolved.longitude, it.latitude, it.longitude)
            }
            val geocoded = reverseGeocodeCityName(resolved.latitude, resolved.longitude)

            SelectedLocation(
                mode = LocationSourceMode.GPS,
                cityName = geocoded?.first
                    ?: nearest?.displayName(languageTag)
                    ?: "%.2f, %.2f".format(resolved.latitude, resolved.longitude),
                countryName = geocoded?.second ?: nearest?.country ?: "",
                latitude = resolved.latitude,
                longitude = resolved.longitude,
                timeZoneId = TimeZone.getDefault().id
            )
        }

    private fun reverseGeocodeCityName(lat: Double, lon: Double): Pair<String, String>? {
        if (!Geocoder.isPresent()) return null
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            @Suppress("DEPRECATION")
            val results = geocoder.getFromLocation(lat, lon, 1)
            val addr = results?.firstOrNull() ?: return@runCatching null
            val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: return@runCatching null
            val country = addr.countryName ?: ""
            city to country
        }.getOrNull()
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}
