package com.mibondimgp.app

import com.mibondimgp.app.data.model.RouteBranch
import com.mibondimgp.app.data.model.RoutePoint
import com.mibondimgp.app.data.model.StopOption
import com.mibondimgp.app.domain.routing.RouteStopMatcher
import org.junit.Assert.assertEquals
import org.junit.Test

class RouteStopMatcherTest {

    @Test
    fun matchKeepsStopsAlongRouteAndExcludesStopsFromOtherBranches() {
        val branch = RouteBranch(
            id = "camet",
            name = "A CAMET",
            colorHex = 0,
            points = listOf(
                RoutePoint(-38.0, -57.55),
                RoutePoint(-38.01, -57.55)
            ),
            stops = emptyList()
        )
        val stops = listOf(
            StopOption("on-segment", "Parada sobre el tramo", "A CAMET", -38.005, -57.55),
            StopOption("nearby", "Parada cercana", "A CAMET", -38.005, -57.548),
            StopOption("other-branch", "Otra bandera en el mismo tramo", "A CAMET X B", -38.005, -57.55),
            StopOption("duplicate", "Misma parada", "A CAMET", -38.005, -57.55),
            StopOption("duplicate", "Misma parada duplicada", "A CAMET", -38.005, -57.55)
        )

        val matched = RouteStopMatcher.match(stops, branch)

        assertEquals(listOf("on-segment", "duplicate"), matched.map { it.id })
    }

    @Test
    fun matchUsesTheMunicipalCompositeFlagToSeparateBranches() {
        val branch = RouteBranch(
            id = "port-a",
            name = "Puerto",
            colorHex = 0,
            points = listOf(RoutePoint(-38.0, -57.55), RoutePoint(-38.01, -57.55)),
            stops = emptyList(),
            branchKey = "PUERTO por A"
        )
        val stops = listOf(
            StopOption("correct", "Parada correcta", "PUERTO", -38.005, -57.55, "PUERTO por A"),
            StopOption("wrong", "Otra bandera", "PUERTO", -38.005, -57.55, "PUERTO por B")
        )

        assertEquals(listOf("correct"), RouteStopMatcher.match(stops, branch).map { it.id })
    }

    @Test
    fun matchAcceptsBaseFlagWhenParserAddsSegmentSuffix() {
        val branch = RouteBranch(
            "camet-segment",
            "A CAMET · Ramal A",
            0,
            listOf(RoutePoint(-38.0, -57.55), RoutePoint(-38.01, -57.55)),
            emptyList()
        )
        val stop = StopOption("base-flag", "Parada", "A CAMET", -38.005, -57.55)

        assertEquals(listOf(stop), RouteStopMatcher.match(listOf(stop), branch))
    }

    @Test
    fun matchReturnsStopsInRouteOrder() {
        val branch = RouteBranch(
            "ordered",
            "A CAMET",
            0,
            listOf(RoutePoint(-38.0, -57.55), RoutePoint(-38.01, -57.55)),
            emptyList()
        )
        val stops = listOf(
            StopOption("last", "Última", "A CAMET", -38.009, -57.55),
            StopOption("first", "Primera", "A CAMET", -38.001, -57.55)
        )

        assertEquals(listOf("first", "last"), RouteStopMatcher.match(stops, branch).map { it.id })
    }

    @Test
    fun matchReturnsNoStopsWhenBranchHasNoGeometry() {
        val branch = RouteBranch("empty", "Empty branch", 0, emptyList(), emptyList())

        assertEquals(emptyList<StopOption>(), RouteStopMatcher.match(emptyList(), branch))
    }
}
