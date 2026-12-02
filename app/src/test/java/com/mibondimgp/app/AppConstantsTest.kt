package com.mibondimgp.app

import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.repository.DemoTransitData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Pruebas unitarias para verificar constantes, rutas demo y ausencia de valores vacíos
// ya que kotlin es muy lloron
class AppConstantsTest {

    @Test
    fun apiConstants_areValidAndNonEmpty() {
        assertTrue(AppConstants.Api.MUNI_WS_URL.startsWith("https://"))
        assertTrue(AppConstants.Api.MUNI_BASE_URL.startsWith("https://"))
        assertEquals("application/json, text/javascript, */*; q=0.01", AppConstants.Api.HEADER_ACCEPT_VALUE)
        assertEquals("RecuperarProximosArribosW", AppConstants.Api.ACTION_ARRIVALS)
        assertEquals("RecuperarRecorridoParaMapaAbrevYAmpliPorEntidadYLinea", AppConstants.Api.ACTION_ROUTE)
    }

    @Test
    fun defaultsAndDemoData_areConsistent() {
        assertTrue(DemoTransitData.busLines.any { it.code == AppConstants.Defaults.DEFAULT_LINE_CODE })
        val streets511 = DemoTransitData.demoStreets("511")
        val streets521 = DemoTransitData.demoStreets("521")
        assertTrue(streets511.isNotEmpty())
        assertTrue(streets511 != streets521)

        for (line in DemoTransitData.busLines) {
            val streets = DemoTransitData.demoStreets(line.code)
            assertTrue("Line ${line.code} streets", streets.isNotEmpty())
            val inter = DemoTransitData.demoIntersections(line.code, streets.first().code)
            assertTrue("Line ${line.code} intersections", inter.isNotEmpty())
            val stops = DemoTransitData.demoStops(line.code, streets.first().code, inter.first().code)
            assertTrue("Line ${line.code} stops", stops.isNotEmpty())

            val route = DemoTransitData.demoRoute(line.code, AppConstants.Defaults.SUBLINE_OUTBOUND)
            assertFalse("Line ${line.code} points", route.points.isEmpty())
            assertTrue("Line ${line.code} branches", route.branches.isNotEmpty())
            assertEquals(route.branches.size, route.branches.map { it.colorHex }.distinct().size)
            for (pt in route.branches.flatMap { it.points }) {
                assertTrue("Lat in MDP for ${line.code}: ${pt.lat}", pt.lat in -38.30..-37.85)
                assertTrue("Lon in MDP for ${line.code}: ${pt.lon}", pt.lon in -57.90..-57.45)
            }
        }
    }
}
