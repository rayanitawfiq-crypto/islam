package com.example.data.mosque

import android.content.Context
import android.location.Geocoder
import com.example.domain.mosque.MosqueJsonParser
import com.example.domain.mosque.NearbyMosque
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class MosqueRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val streetCache = ConcurrentHashMap<String, String>()

    private val overpassEndpoints = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
    )

    suspend fun fetchNearbyMosquesRaw(
        latitude: Double,
        longitude: Double,
        languageTag: String
    ): Result<List<NearbyMosque>> = withContext(Dispatchers.IO) {
        runCatching {
            val radius5k = queryOverpass(latitude, longitude, 5000, languageTag)
            val radius15k = if (radius5k.size < 5) {
                queryOverpass(latitude, longitude, 15000, languageTag)
            } else {
                radius5k
            }
            if (radius15k.isEmpty()) {
                queryOverpass(latitude, longitude, 35000, languageTag)
            } else {
                radius15k
            }
        }
    }

    suspend fun enrichStreetNames(
        mosques: List<NearbyMosque>,
        languageTag: String
    ): List<NearbyMosque> = withContext(Dispatchers.IO) {
        val locale = Locale.forLanguageTag(languageTag.ifBlank { "en" })
        val acceptLang = when {
            languageTag.startsWith("kmr") -> "ku,ckb,ar,en"
            else -> "${locale.language},en"
        }
        var nominatimLookups = 0

        mosques.mapIndexed { idx, mosque ->
            if (!mosque.streetName.isNullOrBlank() || idx >= 15) {
                mosque
            } else {
                val key = "${"%.4f".format(Locale.US, mosque.latitude)}_${"%.4f".format(Locale.US, mosque.longitude)}_$languageTag"
                val cached = streetCache[key]
                val resolvedStreet = cached ?: run {
                    val geoStreet = lookupViaAndroidGeocoder(mosque.latitude, mosque.longitude, locale)
                    val finalStreet = geoStreet ?: if (nominatimLookups < 5) {
                        nominatimLookups++
                        lookupViaNominatim(mosque.latitude, mosque.longitude, acceptLang)
                    } else {
                        null
                    }
                    if (!finalStreet.isNullOrBlank()) {
                        streetCache[key] = finalStreet
                    }
                    finalStreet
                }
                if (!resolvedStreet.isNullOrBlank()) {
                    mosque.copy(streetName = resolvedStreet)
                } else {
                    mosque
                }
            }
        }
    }

    private fun queryOverpass(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        languageTag: String
    ): List<NearbyMosque> {
        val query = """
            [out:json][timeout:20];
            (
              nwr["amenity"="place_of_worship"]["religion"="muslim"](around:$radiusMeters,$latitude,$longitude);
              nwr["building"="mosque"](around:$radiusMeters,$latitude,$longitude);
            );
            out center tags;
        """.trimIndent()

        var lastError: Throwable? = null
        for (endpoint in overpassEndpoints) {
            val result = runCatching {
                val body = FormBody.Builder()
                    .add("data", query)
                    .build()
                val req = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", "IslamAndroidApp/1.0 (Islamic Prayer & Mosque Finder)")
                    .post(body)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("Overpass HTTP ${resp.code}")
                    val json = resp.body?.string() ?: throw IOException("Empty response")
                    MosqueJsonParser.parseOverpassResponse(json, latitude, longitude, languageTag)
                }
            }
            if (result.isSuccess) {
                return result.getOrThrow()
            } else {
                lastError = result.exceptionOrNull()
            }
        }
        throw lastError ?: IOException("Unable to reach OpenStreetMap Overpass")
    }

    private fun lookupViaAndroidGeocoder(lat: Double, lon: Double, locale: Locale): String? {
        if (!Geocoder.isPresent()) return null
        return runCatching {
            val geocoder = Geocoder(context, locale)
            @Suppress("DEPRECATION")
            val results = geocoder.getFromLocation(lat, lon, 1)
            val addr = results?.firstOrNull() ?: return@runCatching null
            val road = addr.thoroughfare?.takeIf { it.isNotBlank() && !it.equals("Unnamed Road", true) }
            val area = (addr.subLocality ?: addr.locality)?.takeIf { it.isNotBlank() }
            when {
                road != null && area != null && !road.equals(area, true) -> "$road · $area"
                road != null -> road
                area != null -> area
                else -> null
            }
        }.getOrNull()
    }

    private fun lookupViaNominatim(lat: Double, lon: Double, acceptLanguage: String): String? {
        val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&zoom=17&addressdetails=1"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "IslamAndroidApp/1.0 (Islamic Prayer & Mosque Finder)")
            .header("Accept-Language", acceptLanguage)
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val json = resp.body?.string() ?: return@runCatching null
                MosqueJsonParser.parseNominatimStreet(json)
            }
        }.getOrNull()
    }
}
