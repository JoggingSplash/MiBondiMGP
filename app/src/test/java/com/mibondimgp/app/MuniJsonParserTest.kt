package com.mibondimgp.app

import com.mibondimgp.app.data.model.RouteTrack
import com.mibondimgp.app.data.repository.DemoRouteFixtureParser
import com.mibondimgp.app.data.remote.MuniJsonParser
import com.mibondimgp.app.core.AppConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Pruebas unitarias para el parser tolerante de respuestas
class MuniJsonParserTest {

    @Test
    fun parseLines_keepsPublicLineNameSeparateFromApiIdentifier() {
        val raw = readFixture("lines.json")

        val line554 = MuniJsonParser.parseLines(raw).first { it.name == "554" }

        assertEquals("116", line554.code)
        assertEquals("554", line554.name)
    }

    @Test
    fun parseStreets_handlesStandardArray() {
        val raw = """
            [
              {"codCalle": "5503", "descripcion": "AV. LURO"},
              {"codigo": "5504", "nombre": "AV. COLON"}
            ]
        """.trimIndent()

        val streets = MuniJsonParser.parseStreets(raw)
        assertEquals(2, streets.size)
        assertEquals("5503", streets[0].code)
        assertEquals("AV. LURO", streets[0].name)
        assertEquals("5504", streets[1].code)
        assertEquals("AV. COLON", streets[1].name)
    }

    @Test
    fun parseStops_handlesMunicipalGroupedParadasPayload() {
        val raw = """
            {
              "CodigoEstado": 0,
              "MensajeEstado": "ok",
              "paradas": {
                "P11190": [
                  {"Codigo":"15519","Identificador":"P11190","Descripcion":"P11190","AbreviaturaBandera":"A STA ROSA C","AbreviaturaAmpliadaBandera":"A STA ROSA C","LatitudParada":"-38.104322","LongitudParada":"-57.576428"},
                  {"Codigo":"15519","Identificador":"P11190","Descripcion":"P11190","AbreviaturaBandera":"A STA ROSA","AbreviaturaAmpliadaBandera":"A STA ROSA","LatitudParada":"-38.104322","LongitudParada":"-57.576428"}
                ]
              }
            }
        """.trimIndent()

        val stops = MuniJsonParser.parseStops(raw)

        assertEquals(2, stops.size)
        assertEquals("P11190", stops[0].id)
        assertEquals("A STA ROSA C", stops[0].flag)
        assertEquals("A STA ROSA C por A STA ROSA C", stops[0].branchKey)
        assertEquals("A STA ROSA", stops[1].flag)
        assertEquals("A STA ROSA por A STA ROSA", stops[1].branchKey)
        assertEquals(-38.104322, stops[0].lat!!, 0.000001)
        assertEquals(-57.576428, stops[0].lon!!, 0.000001)
    }

    @Test
    fun parseStopsBuildsMunicipalCompositeBranchKey() {
        val raw = """
            [{"Identificador":"P1","AbreviaturaBandera":"A","AbreviaturaAmpliadaBandera":"PUERTO"}]
        """.trimIndent()

        val stop = MuniJsonParser.parseStops(raw).single()

        assertEquals("PUERTO", stop.flag)
        assertEquals("PUERTO por A", stop.branchKey)
    }

    @Test
    fun parseStopsDoesNotAppendAnOriginStartingWithHyphen() {
        val raw = """
            [{"Identificador":"P1","AbreviaturaBandera":"- CENTRO","AbreviaturaAmpliadaBandera":"PUERTO"}]
        """.trimIndent()

        val stop = MuniJsonParser.parseStops(raw).single()

        assertEquals("PUERTO", stop.branchKey)
    }

    @Test
    fun parseStops_keepsEveryStopVariantFromFullLineCapture() {
        val stops = MuniJsonParser.parseStops(readFixture("stops_511_ida.json"))

        assertEquals(1198, stops.size)
        assertTrue(stops.all { it.lat != null && it.lon != null })
        assertTrue(stops.any { it.flag.isNotBlank() })
        assertTrue(stops.map { it.id }.distinct().size < stops.size)
    }

    @Test
    fun parseArrivals_handlesWrappedPayloadAndEtaMinutes() {
        val raw = """
            {
              "d": "[{\"codigoLinea\":\"120\",\"arribo\":\"Llegando\",\"bandera\":\"Puerto\",\"interno\":\"48\"},{\"codigoLinea\":\"120\",\"arribo\":\"7 min\",\"bandera\":\"Centro\",\"interno\":\"19\"}]"
            }
        """.trimIndent()

        val arrivals = MuniJsonParser.parseArrivals(raw, fallbackLineCode = "120")
        assertEquals(2, arrivals.size)
        assertEquals(0, arrivals[0].etaMinutes)
        assertEquals("Puerto", arrivals[0].destination)
        assertEquals("Puerto", arrivals[0].branchName)
        assertEquals(7, arrivals[1].etaMinutes)
        assertEquals("19", arrivals[1].unitId)
    }

    @Test
    fun parseArrivals_keepsBranchNameFromPayload() {
        val raw = """
            [
              {"codigoLinea":"120","arribo":"7 min","DescripcionBandera":"Ramal B · Puerto","ramal":"Ramal B","interno":"19"}
            ]
        """.trimIndent()

        val arrivals = MuniJsonParser.parseArrivals(raw, fallbackLineCode = "120")

        assertEquals(1, arrivals.size)
        assertEquals("Ramal B", arrivals[0].branchName)
        assertEquals("Ramal B · Puerto", arrivals[0].destination)
    }

    @Test
    fun parseArrivals_doesNotAssignUnknownBusToSelectedBranch() {
        val raw = """[{"codigoLinea":"120","arribo":"7 min"}]"""

        val arrivals = MuniJsonParser.parseArrivals(raw, fallbackLineCode = "120")

        assertEquals(1, arrivals.size)
        assertEquals("Ramal 120", arrivals[0].destination)
        assertEquals(null, arrivals[0].branchName)
    }

    @Test
    fun parseRoute_handlesCoordinateObjects() {
        val raw = """
            [
              {"latitud": -38.0005, "longitud": -57.5502, "descripcion": "Luro e Independencia", "esParada": "1"},
              {"latitud": -38.0067, "longitud": -57.5426, "descripcion": "Plaza Colon"}
            ]
        """.trimIndent()

        val track = MuniJsonParser.parseRoute(raw, lineCode = "511", subline = "0")
        assertEquals(2, track.points.size)
        assertTrue(track.stops.isNotEmpty())
        assertEquals(-38.0005, track.points[0].lat, 0.0001)
    }

    @Test
    fun parseRoute_splitsBranchesAndReversesInbound() {
        val raw = """
            [
              {"ramal": "Ramal A", "latitud": -38.0005, "longitud": -57.5502},
              {"ramal": "Ramal A", "latitud": -38.0067, "longitud": -57.5426},
              {"ramal": "Ramal B", "latitud": -38.0207, "longitud": -57.5305},
              {"ramal": "Ramal B", "latitud": -38.0285, "longitud": -57.5338}
            ]
        """.trimIndent()

        val outbound = MuniJsonParser.parseRoute(raw, lineCode = "563", subline = "0")
        assertEquals(2, outbound.branches.size)
        assertEquals("Ramal A", outbound.branches[0].name)
        assertEquals("Ramal B", outbound.branches[1].name)
        assertEquals(-38.0005, outbound.branches[0].points.first().lat, 0.0001)

        val inbound = MuniJsonParser.parseRoute(raw, lineCode = "563", subline = "1")
        assertEquals(-38.0005, inbound.branches[0].points.first().lat, 0.0001)
    }

    @Test
    fun parseRoute_splitsConcatenatedBranchesEvenWithSharedLabel() {
        val raw = """
            [
              {"bandera": "563", "latitud": -38.0005, "longitud": -57.5502},
              {"bandera": "563", "latitud": -38.0044, "longitud": -57.5471},
              {"bandera": "563", "latitud": -38.0485, "longitud": -57.5338},
              {"bandera": "563", "latitud": -38.0515, "longitud": -57.5350}
            ]
        """.trimIndent()

        val track = MuniJsonParser.parseRoute(raw, lineCode = "563", subline = "0")
        assertEquals(2, track.branches.size)
        assertEquals(2, track.branches[0].points.size)
        assertEquals(2, track.branches[1].points.size)
    }

    @Test
    fun parseRoute_filtersOutOppositeDirectionWhenSentidoIsPresent() {
        val raw = """
            [
              {"DescripcionBandera": "511 A", "sentido": "Ida", "latitud": -38.0005, "longitud": -57.5502},
              {"DescripcionBandera": "511 A", "sentido": "Ida", "latitud": -38.0067, "longitud": -57.5426},
              {"DescripcionBandera": "511 A", "sentido": "Vuelta", "latitud": -38.0067, "longitud": -57.5426},
              {"DescripcionBandera": "511 A", "sentido": "Vuelta", "latitud": -38.0005, "longitud": -57.5502}
            ]
        """.trimIndent()

        val ida = MuniJsonParser.parseRoute(raw, lineCode = "511", subline = "0")
        assertEquals(1, ida.branches.size)
        assertEquals(2, ida.branches[0].points.size)
        assertEquals(-38.0005, ida.branches[0].points.first().lat, 0.0001)

        val vuelta = MuniJsonParser.parseRoute(raw, lineCode = "511", subline = "1")
        assertEquals(1, vuelta.branches.size)
        assertEquals(2, vuelta.branches[0].points.size)
        assertEquals(-38.0067, vuelta.branches[0].points.first().lat, 0.0001)
    }

    @Test
    fun parseRoute_keepsStopsForTheSelectedDirection() {
        val raw = """
            [
              {"sentido":"Ida","AbreviaturaBanderaSMP":"PUERTO","Latitud":-38.0005,"Longitud":-57.5502,"IsPuntoPaso":true},
              {"sentido":"Ida","AbreviaturaBanderaSMP":"PUERTO","Latitud":-38.0067,"Longitud":-57.5426,"IsPuntoPaso":true},
              {"sentido":"Vuelta","AbreviaturaBanderaSMP":"PUERTO","Latitud":-38.0100,"Longitud":-57.5400,"IsPuntoPaso":true},
              {"sentido":"Vuelta","AbreviaturaBanderaSMP":"PUERTO","Latitud":-38.0150,"Longitud":-57.5350,"IsPuntoPaso":true}
            ]
        """.trimIndent()

        val outbound = MuniJsonParser.parseRoute(raw, lineCode = "120", subline = "0")
        val inbound = MuniJsonParser.parseRoute(raw, lineCode = "120", subline = "1")

        assertEquals(2, outbound.branches.single().stops.size)
        assertEquals(-38.0005, outbound.branches.single().stops.first().lat, 0.0001)
        assertEquals(2, inbound.branches.single().stops.size)
        assertEquals(-38.0100, inbound.branches.single().stops.first().lat, 0.0001)
    }

    @Test
    fun parseRoute_separatesBranchesWhenIdRecorridoChanges() {
        val raw = """
            [
              {"DescripcionBandera": "555", "IdRecorrido": "101", "latitud": -38.0005, "longitud": -57.5502},
              {"DescripcionBandera": "555", "IdRecorrido": "101", "latitud": -38.0044, "longitud": -57.5471},
              {"DescripcionBandera": "555", "IdRecorrido": "102", "latitud": -38.0045, "longitud": -57.5472},
              {"DescripcionBandera": "555", "IdRecorrido": "102", "latitud": -38.0090, "longitud": -57.5410}
            ]
        """.trimIndent()

        val track = MuniJsonParser.parseRoute(raw, lineCode = "555", subline = "0")
        assertEquals(2, track.branches.size)
        assertEquals(2, track.branches[0].points.size)
        assertEquals(2, track.branches[1].points.size)
    }

    @Test
    fun parseRoute_keepsSingleBranchOnLongHighwayStretchWithIncreasingOrder() {
        val raw = """
            [
              {"DescripcionBandera": "717", "orden": 1, "latitud": -38.0005, "longitud": -57.5502},
              {"DescripcionBandera": "717", "orden": 2, "latitud": -37.9810, "longitud": -57.6020},
              {"DescripcionBandera": "717", "orden": 3, "latitud": -37.9585, "longitud": -57.6450}
            ]
        """.trimIndent()

        val track = MuniJsonParser.parseRoute(raw, lineCode = "717", subline = "0")
        assertEquals(1, track.branches.size)
        assertEquals(3, track.branches[0].points.size)
    }

    @Test
    fun parseRoute_splitsLargeJumpEvenWhenRouteIdIsPresentAndRejectsOutOfBoundsPoints() {
        val raw = """
            [
              {"DescripcionBandera": "A STA ROSA", "IdRecorrido": "96", "latitud": -37.9700, "longitud": -57.5500},
              {"DescripcionBandera": "A STA ROSA", "IdRecorrido": "96", "latitud": -37.9690, "longitud": -57.5500},
              {"DescripcionBandera": "A STA ROSA", "IdRecorrido": "96", "latitud": -38.0200, "longitud": -57.5500},
              {"DescripcionBandera": "A STA ROSA", "IdRecorrido": "96", "latitud": -39.5000, "longitud": -57.5500},
              {"DescripcionBandera": "A STA ROSA", "IdRecorrido": "96", "latitud": -38.0210, "longitud": -57.5500}
            ]
        """.trimIndent()

        val track = MuniJsonParser.parseRoute(raw, lineCode = "501", subline = "0")

        assertEquals(2, track.branches.size)
        assertEquals(2, track.branches[0].points.size)
        assertEquals(2, track.branches[1].points.size)
        assertTrue(track.branches.all { branch ->
            branch.points.all { point ->
                point.lat in AppConstants.Defaults.MAP_MIN_LAT..AppConstants.Defaults.MAP_MAX_LAT &&
                    point.lon in AppConstants.Defaults.MAP_MIN_LON..AppConstants.Defaults.MAP_MAX_LON
            }
        })
    }

    @Test
    fun parseRoute_line501RealFixtureSeparatesBranchesAndStops() {
        val raw = javaClass.classLoader!!
            .getResourceAsStream("route_501_ida.json")!!
            .bufferedReader()
            .use { it.readText() }

        val track = MuniJsonParser.parseRoute(raw, lineCode = "93", subline = "0")
        assertEquals(3, track.branches.size)
        assertTrue(track.branches.any { it.name.contains("A STA ROSA", ignoreCase = true) })
        assertTrue(track.branches.any { it.name.contains("AL REGIONAL", ignoreCase = true) || it.name.contains("A REGIONAL", ignoreCase = true) })
        assertTrue(track.branches.all { it.stops.isNotEmpty() && it.stops.all { s -> s.isStop } })
        assertValidMgpTrack(track)

        val stopsRaw = readFixture("stops_501.json")
        val stops = MuniJsonParser.parseStops(stopsRaw)
        assertTrue(stops.isNotEmpty())
        assertTrue(stops.any { s -> track.branches.any { b -> b.branchKey.equals(s.branchKey, ignoreCase = true) } })
    }

    @Test
    fun parseRoute_realFixturesFor511_521_717_batan_areSeparatedAndValid() {
        val cases = listOf(
            Triple("route_511_ida.json", "98", 2),
            Triple("route_521_ida.json", "100", 2),
            Triple("route_717_ida.json", "127", 2),
            Triple("route_batan_ida.json", "344", 26)
        )
        for ((fixture, code, minBranches) in cases) {
            val track = MuniJsonParser.parseRoute(readFixture(fixture), lineCode = code, subline = "0")
            assertTrue("$fixture should have at least $minBranches branches", track.branches.size >= minBranches)
            assertValidMgpTrack(track)
        }
    }

    @Test
    fun demoRouteFixture563_parsesCapturedMunicipalPayload() {
        val track = DemoRouteFixtureParser.parse(
            readFixture("route_563_ida.json"),
            lineCode = "563",
            subline = "0"
        )

        assertTrue(track.branches.size >= 2)
        assertTrue(track.branches.sumOf { it.points.size } >= 200)
        assertValidMgpTrack(track)
    }

    private fun readFixture(name: String): String {
        return javaClass.classLoader!!
            .getResourceAsStream(name)!!
            .bufferedReader()
            .use { it.readText() }
    }

    private fun assertValidMgpTrack(track: RouteTrack) {
        for (branch in track.branches) {
            assertTrue("Branch ${branch.name} should have points", branch.points.isNotEmpty())
            assertTrue("Branch ${branch.name} should only contain marked stops", branch.stops.all { it.isStop })

            for (pt in branch.points) {
                assertTrue(
                    "Lat ${pt.lat} out of Mar del Plata bounds in ${branch.name}",
                    pt.lat in AppConstants.Defaults.MAP_MIN_LAT..AppConstants.Defaults.MAP_MAX_LAT
                )
                assertTrue(
                    "Lon ${pt.lon} out of Mar del Plata bounds in ${branch.name}",
                    pt.lon in AppConstants.Defaults.MAP_MIN_LON..AppConstants.Defaults.MAP_MAX_LON
                )
            }

            for (i in 1 until branch.points.size) {
                val prev = branch.points[i - 1]
                val curr = branch.points[i]
                assertFalse(
                    "Consecutive duplicate point in ${branch.name} at index $i",
                    prev.lat == curr.lat && prev.lon == curr.lon
                )
                val distMeters = haversineMeters(prev.lat, prev.lon, curr.lat, curr.lon)
                assertTrue(
                    "Jump of ${distMeters}m exceeds ${MAX_CONSECUTIVE_JUMP_METERS}m in ${branch.name}",
                    distMeters <= MAX_CONSECUTIVE_JUMP_METERS
                )
            }

            for (stop in branch.stops) {
                val minDist = branch.points.minOf { pt ->
                    haversineMeters(stop.lat, stop.lon, pt.lat, pt.lon)
                }
                assertTrue(
                    "Stop in ${branch.name} is ${minDist}m away from route polyline",
                    minDist <= MAX_STOP_TO_ROUTE_METERS
                )
            }
        }
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    companion object {
        private const val EARTH_RADIUS_METERS = 6_371_000.0
        private const val MAX_CONSECUTIVE_JUMP_METERS = 6_500.0
        private const val MAX_STOP_TO_ROUTE_METERS = 25.0
    }
}
