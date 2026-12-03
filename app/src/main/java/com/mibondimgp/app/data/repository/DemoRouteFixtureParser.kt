package com.mibondimgp.app.data.repository

import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.RouteBranch
import com.mibondimgp.app.data.model.RoutePoint
import com.mibondimgp.app.data.model.RouteTrack
import com.mibondimgp.app.data.remote.MuniJsonParser
import com.mibondimgp.app.domain.routing.PublicBranchAliases
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal object DemoRouteFixtureParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(raw: String, lineCode: String, subline: String): RouteTrack {
        val fixture = json.parseToJsonElement(raw).jsonObject
        if (fixture.keys.any { it.equals("puntos", ignoreCase = true) }) {
            val track = MuniJsonParser.parseRoute(raw, lineCode, subline)
            require(track.branches.isNotEmpty()) {
                "Demo route fixture for line $lineCode has no valid route points"
            }
            return track
        }

        val branchFixtures = fixture["branches"]?.jsonArray
            ?: error("Demo route fixture for line $lineCode is missing branches or puntos")
        val palette = AppConstants.Defaults.BRANCH_PALETTE
        val branches = branchFixtures.mapIndexed { index, branchFixture ->
            val branch = branchFixture.jsonObject
            val name = branch["name"]?.jsonPrimitive?.content
                ?: error("Demo route fixture for line $lineCode has a branch without a name")
            val pointFixtures = branch["points"]?.jsonArray
                ?: error("Demo route fixture branch $name is missing points")
            val points = pointFixtures.map { pointFixture ->
                val values = pointFixture.jsonArray
                require(values.size == 3) {
                    "Demo route fixture point in branch $name must contain latitude, longitude and pass-point flag"
                }
                RoutePoint(
                    lat = values[0].jsonPrimitive.doubleOrNull
                        ?: error("Demo route fixture point in branch $name has invalid latitude"),
                    lon = values[1].jsonPrimitive.doubleOrNull
                        ?: error("Demo route fixture point in branch $name has invalid longitude"),
                    isStop = values[2].jsonPrimitive.booleanOrNull
                        ?: error("Demo route fixture point in branch $name has invalid pass-point flag")
                )
            }
            require(points.isNotEmpty()) { "Demo route fixture branch $name has no points" }
            RouteBranch(
                id = "${lineCode}_$index",
                name = PublicBranchAliases.displayName(lineCode, name, name),
                colorHex = palette[index % palette.size],
                points = points,
                stops = points.filter { it.isStop },
                branchKey = name
            )
        }
        require(branches.isNotEmpty()) { "Demo route fixture for line $lineCode has no branches" }

        val direction = if (subline == AppConstants.Defaults.SUBLINE_OUTBOUND) "Ida" else "Vuelta"
        return RouteTrack(
            lineCode = lineCode,
            subline = subline,
            title = "Línea $lineCode · $direction (${branches.size} ramales)",
            points = branches.first().points,
            stops = branches.first().stops,
            branches = branches
        )
    }
}
