package com.mibondimgp.app

import com.mibondimgp.app.data.remote.MuniJsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Pruebas unitarias para el parser tolerante de respuestas
class MuniJsonParserTest {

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
        assertEquals(7, arrivals[1].etaMinutes)
        assertEquals("19", arrivals[1].unitId)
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
              {"bandera": "563", "latitud": -38.0285, "longitud": -57.5338},
              {"bandera": "563", "latitud": -38.0315, "longitud": -57.5350}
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
}
