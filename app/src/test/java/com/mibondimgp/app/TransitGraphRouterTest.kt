package com.mibondimgp.app

import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.data.model.RouteBranch
import com.mibondimgp.app.data.model.RoutePoint
import com.mibondimgp.app.data.model.RouteTrack
import com.mibondimgp.app.data.remote.MuniJsonParser
import com.mibondimgp.app.domain.routing.TransitGraphRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Pruebas unitarias para el grafo ponderado, Kruskal (AGM/conectividad) y Dijkstra multi-origen/destino.
class TransitGraphRouterTest {

    private val sampleLines = listOf(
        BusLine("511", "511", "Peralta Ramos", 0xFFFFB703),
        BusLine("543", "543", "25 de Mayo", 0xFF00B4D8),
        BusLine("717", "717", "Sierra", 0xFF06D6A0)
    )

    private fun sampleTracks(): Map<String, RouteTrack> {
        val branch511 = RouteBranch(
            id = "511_0",
            name = "Costa",
            colorHex = 0xFFFFB703,
            points = listOf(
                RoutePoint(-38.0000, -57.5500, "Inicio 511", isStop = true),
                RoutePoint(-38.0050, -57.5480, "Transbordo Plaza", isStop = true),
                RoutePoint(-38.0100, -57.5450, "Playa Chica", isStop = true)
            ),
            stops = listOf(
                RoutePoint(-38.0000, -57.5500, "Inicio 511", isStop = true),
                RoutePoint(-38.0050, -57.5480, "Transbordo Plaza", isStop = true),
                RoutePoint(-38.0100, -57.5450, "Playa Chica", isStop = true)
            )
        )
        val branch543 = RouteBranch(
            id = "543_0",
            name = "Centro",
            colorHex = 0xFF00B4D8,
            points = listOf(
                RoutePoint(-38.0054, -57.5482, "Transbordo Independencia", isStop = true),
                RoutePoint(-38.0120, -57.5550, "Luro y Jara", isStop = true),
                RoutePoint(-38.0200, -57.5620, "Destino Sur", isStop = true)
            ),
            stops = listOf(
                RoutePoint(-38.0054, -57.5482, "Transbordo Independencia", isStop = true),
                RoutePoint(-38.0120, -57.5550, "Luro y Jara", isStop = true),
                RoutePoint(-38.0200, -57.5620, "Destino Sur", isStop = true)
            )
        )
        val isolated717 = RouteBranch(
            id = "717_0",
            name = "Sierra",
            colorHex = 0xFF06D6A0,
            points = listOf(
                RoutePoint(-37.9400, -57.7700, "Sierra A", isStop = true),
                RoutePoint(-37.9300, -57.7800, "Sierra B", isStop = true)
            ),
            stops = listOf(
                RoutePoint(-37.9400, -57.7700, "Sierra A", isStop = true),
                RoutePoint(-37.9300, -57.7800, "Sierra B", isStop = true)
            )
        )
        return mapOf(
            "511" to RouteTrack("511", "0", "Línea 511", branch511.points, branch511.stops, listOf(branch511)),
            "543" to RouteTrack("543", "0", "Línea 543", branch543.points, branch543.stops, listOf(branch543)),
            "717" to RouteTrack("717", "0", "Línea 717", isolated717.points, isolated717.stops, listOf(isolated717))
        )
    }

    @Test
    fun kruskalMst_connectsTransferringLinesAndKeepsIsolatedComponentSeparate() {
        val graph = TransitGraphRouter.buildGraph(sampleLines, sampleTracks())

        val node511 = graph.nodes.first { it.lineCode == "511" }
        val node543 = graph.nodes.first { it.lineCode == "543" }
        val node717 = graph.nodes.first { it.lineCode == "717" }

        assertEquals(graph.componentOfNode[node511.id], graph.componentOfNode[node543.id])
        assertTrue(graph.componentOfNode[node511.id] != graph.componentOfNode[node717.id])
        assertTrue(graph.mstEdges.size <= graph.nodes.size - 1)
        assertTrue(graph.mstEdges.any { it.isTransfer })
    }

    @Test
    fun dijkstra_findsDirectRouteWithin500mRadius() {
        val graph = TransitGraphRouter.buildGraph(sampleLines, sampleTracks())

        val plan = TransitGraphRouter.findOptimalConnection(
            graph = graph,
            originLat = -38.0008,
            originLon = -57.5504,
            destLat = -38.0104,
            destLon = -57.5453
        )

        assertNotNull(plan)
        assertEquals(0, plan!!.transfersCount)
        assertEquals(1, plan.legs.size)
        assertEquals("511", plan.legs.first().lineCode)
        assertTrue(plan.originWalkMeters <= 500)
        assertTrue(plan.destinationWalkMeters <= 500)
    }

    @Test
    fun dijkstra_findsTransferRouteAcrossNearbyStops() {
        val graph = TransitGraphRouter.buildGraph(sampleLines, sampleTracks())

        val plan = TransitGraphRouter.findOptimalConnection(
            graph = graph,
            originLat = -38.0002,
            originLon = -57.5501,
            destLat = -38.0203,
            destLon = -57.5622
        )

        assertNotNull(plan)
        assertEquals(1, plan!!.transfersCount)
        assertEquals(2, plan.legs.size)
        assertEquals("511", plan.legs[0].lineCode)
        assertEquals("543", plan.legs[1].lineCode)
    }

    @Test
    fun dijkstra_returnsNullForDisconnectedOrOutOfRangePoints() {
        val graph = TransitGraphRouter.buildGraph(sampleLines, sampleTracks())

        val disconnected = TransitGraphRouter.findOptimalConnection(
            graph = graph,
            originLat = -38.0002,
            originLon = -57.5501,
            destLat = -37.9301,
            destLon = -57.7801
        )
        assertNull(disconnected)

        val tooFar = TransitGraphRouter.findOptimalConnection(
            graph = graph,
            originLat = -38.0800,
            originLon = -57.6200,
            destLat = -38.0200,
            destLon = -57.5620
        )
        assertNull(tooFar)
    }

    @Test
    fun findAllConnections_returnsDirectFirstThenTransfersSortedByBusCount() {
        val direct511 = RouteBranch(
            id = "511_0",
            name = "Costa",
            colorHex = 0xFFFFB703,
            points = listOf(
                RoutePoint(-38.0000, -57.5500, "Inicio", isStop = true),
                RoutePoint(-38.0050, -57.5480, "Plaza", isStop = true),
                RoutePoint(-38.0200, -57.5620, "Destino Directo", isStop = true)
            ),
            stops = listOf(
                RoutePoint(-38.0000, -57.5500, "Inicio", isStop = true),
                RoutePoint(-38.0050, -57.5480, "Plaza", isStop = true),
                RoutePoint(-38.0200, -57.5620, "Destino Directo", isStop = true)
            )
        )
        val transfer543 = RouteBranch(
            id = "543_0",
            name = "Centro",
            colorHex = 0xFF00B4D8,
            points = listOf(
                RoutePoint(-38.0053, -57.5481, "Plaza 543", isStop = true),
                RoutePoint(-38.0201, -57.5621, "Destino 543", isStop = true)
            ),
            stops = listOf(
                RoutePoint(-38.0053, -57.5481, "Plaza 543", isStop = true),
                RoutePoint(-38.0201, -57.5621, "Destino 543", isStop = true)
            )
        )
        val tracks = mapOf(
            "511" to RouteTrack("511", "0", "511", direct511.points, direct511.stops, listOf(direct511)),
            "543" to RouteTrack("543", "0", "543", transfer543.points, transfer543.stops, listOf(transfer543))
        )
        val graph = TransitGraphRouter.buildGraph(sampleLines, tracks)

        val plans = TransitGraphRouter.findAllConnections(
            graph = graph,
            originLat = -38.0001,
            originLon = -57.5501,
            destLat = -38.0202,
            destLon = -57.5622
        )

        assertTrue(plans.size >= 2)
        assertEquals(1, plans.first().legs.size)
        assertEquals("511", plans.first().legs.first().lineCode)
        for (i in 1 until plans.size) {
            assertTrue(plans[i - 1].legs.size <= plans[i].legs.size)
        }
    }

    @Test
    fun findAllConnections_findsDirectBusAlongLongStraightSegment() {
        val longBranch = RouteBranch(
            id = "563_0",
            name = "AL PUERTO X A",
            colorHex = 0xFF00B4D8,
            points = listOf(
                RoutePoint(-37.9800, -57.5800, "Inicio", isStop = true),
                RoutePoint(-38.0100, -57.5800, "Fin", isStop = true)
            ),
            stops = listOf(
                RoutePoint(-37.9800, -57.5800, "Inicio", isStop = true),
                RoutePoint(-38.0100, -57.5800, "Fin", isStop = true)
            )
        )
        val tracks = mapOf(
            "563" to RouteTrack("563", "0", "563", longBranch.points, longBranch.stops, listOf(longBranch))
        )
        val graph = TransitGraphRouter.buildGraph(
            listOf(BusLine("563", "563", "12 de Octubre", 0xFF00B4D8)),
            tracks
        )

        val plans = TransitGraphRouter.findAllConnections(
            graph = graph,
            originLat = -37.9900,
            originLon = -57.5805,
            destLat = -38.0020,
            destLon = -57.5805
        )

        assertTrue(plans.isNotEmpty())
        assertEquals(1, plans.first().legs.size)
        assertEquals("563", plans.first().legs.first().lineCode)
    }

    @Test
    fun buildGraph_usesStopsAsNodesAndRetainsRouteGeometryBetweenStops() {
        val raw = javaClass.classLoader!!
            .getResourceAsStream("route_501_ida.json")!!
            .bufferedReader()
            .use { it.readText() }
        val track = MuniJsonParser.parseRoute(raw, lineCode = "93", subline = "0")
        val line = BusLine("93", "501", "MGP", 0xFF00B4D8)

        val graph = TransitGraphRouter.buildGraph(listOf(line), mapOf("93" to track))

        assertTrue(track.branches.flatMap { it.stops }.all { stop ->
            graph.nodes.any { node -> node.lat == stop.lat && node.lon == stop.lon }
        })
        assertTrue(
            graph.adjacency.values.flatten().any { edge ->
                !edge.isTransfer && edge.segmentPoints.size > 2
            }
        )
    }
}
