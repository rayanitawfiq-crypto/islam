package com.example.domain.mosque

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class NearbyMosque(
    val id: String,
    val name: String,
    val streetName: String?,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Int,
    val isNearest: Boolean
)

enum class MosqueViewTab {
    LIST,
    MAP
}

object MosqueJsonParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun haversineDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return (2.0 * r * atan2(sqrt(a), sqrt(1.0 - a))).roundToInt()
    }

    fun parseOverpassResponse(
        rawJson: String,
        userLat: Double,
        userLon: Double,
        languageTag: String
    ): List<NearbyMosque> {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val elements = root["elements"]?.jsonArray ?: return emptyList()

        val rawList = mutableListOf<NearbyMosque>()
        for (item in elements) {
            val el = item as? JsonObject ?: continue
            val type = el["type"]?.jsonPrimitive?.contentOrNull ?: "node"
            val idNum = el["id"]?.jsonPrimitive?.longOrNull ?: 0L
            val centerObj = el["center"] as? JsonObject
            val lat = centerObj?.get("lat")?.jsonPrimitive?.doubleOrNull
                ?: el["lat"]?.jsonPrimitive?.doubleOrNull
                ?: Double.NaN
            val lon = centerObj?.get("lon")?.jsonPrimitive?.doubleOrNull
                ?: el["lon"]?.jsonPrimitive?.doubleOrNull
                ?: Double.NaN
            if (lat.isNaN() || lon.isNaN()) continue

            val tags = el["tags"] as? JsonObject
            val name = pickLocalizedName(tags, languageTag)
            val street = pickStreetTag(tags)
            val distance = haversineDistanceMeters(userLat, userLon, lat, lon)

            rawList.add(
                NearbyMosque(
                    id = "$type:$idNum",
                    name = name,
                    streetName = street,
                    latitude = lat,
                    longitude = lon,
                    distanceMeters = distance,
                    isNearest = false
                )
            )
        }

        // Deduplicate nodes that overlap mapped building ways within ~25 meters
        val deduped = mutableListOf<NearbyMosque>()
        for (candidate in rawList.sortedBy { it.distanceMeters }) {
            val duplicate = deduped.any { existing ->
                haversineDistanceMeters(
                    existing.latitude,
                    existing.longitude,
                    candidate.latitude,
                    candidate.longitude
                ) < 25 && (existing.name == candidate.name || candidate.name.isBlank() || existing.name.isBlank())
            }
            if (!duplicate) {
                deduped.add(candidate)
            }
        }

        return deduped
            .take(40)
            .mapIndexed { index, item ->
                item.copy(isNearest = index == 0)
            }
    }

    fun parseNominatimStreet(rawJson: String): String? {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val addr = root["address"] as? JsonObject ?: return null
        val road = listOf("road", "pedestrian", "residential", "footway", "path", "street")
            .firstNotNullOfOrNull { key ->
                addr[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            }
        val area = listOf("neighbourhood", "suburb", "quarter", "city_district", "town", "village")
            .firstNotNullOfOrNull { key ->
                addr[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            }

        return when {
            road != null && area != null && !road.equals(area, ignoreCase = true) -> "$road · $area"
            road != null -> road
            area != null -> area
            else -> null
        }
    }

    private fun pickLocalizedName(tags: JsonObject?, languageTag: String): String {
        if (tags == null) return ""
        val normalized = languageTag.lowercase()
        val langKeys = when {
            normalized.startsWith("kmr") || normalized.contains("kmr") ->
                listOf("name:kmr", "name:ku", "name:ckb", "name", "name:ar", "name:en")
            normalized.startsWith("ckb") ->
                listOf("name:ckb", "name:ku", "name", "name:ar", "name:en")
            normalized.startsWith("ar") ->
                listOf("name:ar", "name", "name:en")
            normalized.startsWith("tr") ->
                listOf("name:tr", "name", "name:en")
            normalized.startsWith("fa") ->
                listOf("name:fa", "name", "name:en")
            normalized.startsWith("ur") ->
                listOf("name:ur", "name", "name:en")
            normalized.startsWith("fr") ->
                listOf("name:fr", "name", "name:en")
            normalized.startsWith("id") || normalized.startsWith("in") ->
                listOf("name:id", "name", "name:en")
            else ->
                listOf("name:en", "name", "int_name")
        }

        for (key in langKeys) {
            val v = tags[key]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (v.isNotEmpty()) return v
        }
        return tags["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
    }

    private fun pickStreetTag(tags: JsonObject?): String? {
        if (tags == null) return null
        val street = listOf("addr:street", "addr:road", "addr:full", "addr:place")
            .firstNotNullOfOrNull { key ->
                tags[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            }
        val hood = listOf("addr:neighbourhood", "addr:suburb", "addr:district", "addr:quarter")
            .firstNotNullOfOrNull { key ->
                tags[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            }
        return when {
            street != null && hood != null && !street.equals(hood, ignoreCase = true) -> "$street · $hood"
            street != null -> street
            hood != null -> hood
            else -> null
        }
    }
}
