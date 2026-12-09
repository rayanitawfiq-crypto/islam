package com.example

import com.example.domain.mosque.MosqueJsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MosqueJsonParserTest {

    @Test
    fun haversineDistance_duhokSample_isAccurate() {
        val meters = MosqueJsonParser.haversineDistanceMeters(
            lat1 = 36.8669,
            lon1 = 42.9503,
            lat2 = 36.8713,
            lon2 = 42.9503
        )
        assertTrue("Expected ~489m, got $meters", meters in 470..510)
    }

    @Test
    fun parseOverpassResponse_parsesNodesAndWays_deduplicatesAndMarksNearest() {
        val sampleJson = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 101,
                  "lat": 36.8750,
                  "lon": 42.9550,
                  "tags": {
                    "amenity": "place_of_worship",
                    "religion": "muslim",
                    "name": "Grand Mosque",
                    "name:kmr": "مزگەفتا مەزن",
                    "addr:street": "Barzani Street"
                  }
                },
                {
                  "type": "way",
                  "id": 202,
                  "center": { "lat": 36.8710, "lon": 42.9505 },
                  "tags": {
                    "amenity": "place_of_worship",
                    "religion": "muslim",
                    "name": "Shahid Mula Amin Mosque",
                    "addr:street": "Parshad Street",
                    "addr:neighbourhood": "Nزارکی"
                  }
                },
                {
                  "type": "node",
                  "id": 203,
                  "lat": 36.87105,
                  "lon": 42.95052,
                  "tags": {
                    "amenity": "place_of_worship",
                    "religion": "muslim",
                    "name": "Shahid Mula Amin Mosque"
                  }
                }
              ]
            }
        """.trimIndent()

        val result = MosqueJsonParser.parseOverpassResponse(
            rawJson = sampleJson,
            userLat = 36.8669,
            userLon = 42.9503,
            languageTag = "kmr-Arab"
        )

        assertEquals(2, result.size)
        assertEquals("way:202", result[0].id)
        assertTrue(result[0].isNearest)
        assertEquals("Parshad Street · Nزارکی", result[0].streetName)

        assertEquals("node:101", result[1].id)
        assertEquals("مزگەفتا مەزن", result[1].name)
        assertEquals("Barzani Street", result[1].streetName)
        assertTrue(!result[1].isNearest)
    }

    @Test
    fun parseNominatimStreet_formatsRoadAndNeighbourhood() {
        val json = """
            {
              "address": {
                "road": "Zakho Road",
                "neighbourhood": "Masike"
              }
            }
        """.trimIndent()
        assertEquals("Zakho Road · Masike", MosqueJsonParser.parseNominatimStreet(json))
        assertNull(MosqueJsonParser.parseNominatimStreet("{}"))
    }
}
