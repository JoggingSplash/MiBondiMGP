package com.mibondimgp.app.domain.routing

import com.mibondimgp.app.data.model.RouteBranch
import com.mibondimgp.app.data.model.RoutePoint
import com.mibondimgp.app.data.model.StopOption
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot

internal object RouteStopMatcher {
    private const val MAX_DISTANCE_METERS = 125.0
    private const val METERS_PER_DEGREE_LATITUDE = 111_320.0

    fun match(stops: List<StopOption>, branch: RouteBranch?): List<StopOption> {
        val selectedBranch = branch ?: return emptyList()
        val points = selectedBranch.points
        if (points.isEmpty()) return emptyList()

        return stops
            .filter { stop ->
                val lat = stop.lat
                val lon = stop.lon
                lat != null && lon != null && lat != 0.0 && lon != 0.0 &&
                    matchesBranchKey(stop.branchKey, selectedBranch.branchKey) &&
                    distanceToRoute(lat, lon, points) <= MAX_DISTANCE_METERS
            }
            .distinctBy { "${it.id}_${it.lat}_${it.lon}" }
            .sortedBy { stop -> nearestRoutePointIndex(stop.lat!!, stop.lon!!, points) }
    }

    fun matchesBranchKey(stopKey: String, branchKey: String): Boolean {
        if (stopKey.isBlank()) return true
        val normalizedFlag = normalize(stopKey)
        val normalizedBranch = normalize(branchKey)
        if (normalizedFlag == normalizedBranch) return true

        val suffix = " RAMAL "
        val suffixIndex = normalizedBranch.lastIndexOf(suffix)
        if (suffixIndex <= 0) return false
        val segmentLabel = normalizedBranch.substring(suffixIndex + suffix.length)
        if (segmentLabel.length != 1 || segmentLabel[0] !in 'A'..'Z') return false

        val branchBase = normalizedBranch.substring(0, suffixIndex).trimEnd().dropLast(1).trimEnd()
        return normalizedFlag == branchBase
    }

    private fun normalize(value: String): String =
        value.trim().replace(Regex("\\s+"), " ").uppercase(Locale.ROOT)

    private fun distanceToRoute(lat: Double, lon: Double, points: List<RoutePoint>): Double {
        if (points.size == 1) return distanceToSegment(lat, lon, points.first(), points.first())
        return points.zipWithNext().minOf { (start, end) ->
            distanceToSegment(lat, lon, start, end)
        }
    }

    private fun nearestRoutePointIndex(lat: Double, lon: Double, points: List<RoutePoint>): Int =
        points.indices.minByOrNull { index ->
            distanceMeters(lat, lon, points[index].lat, points[index].lon)
        } ?: 0

    private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val latitudeRadians = Math.toRadians((lat1 + lat2) / 2.0)
        val metersPerDegreeLongitude = METERS_PER_DEGREE_LATITUDE * cos(latitudeRadians)
        return hypot(
            (lon2 - lon1) * metersPerDegreeLongitude,
            (lat2 - lat1) * METERS_PER_DEGREE_LATITUDE
        )
    }

    private fun distanceToSegment(
        lat: Double,
        lon: Double,
        start: RoutePoint,
        end: RoutePoint
    ): Double {
        val latitudeRadians = Math.toRadians((lat + start.lat + end.lat) / 3.0)
        val metersPerDegreeLongitude = METERS_PER_DEGREE_LATITUDE * cos(latitudeRadians)
        val pointX = (lon - start.lon) * metersPerDegreeLongitude
        val pointY = (lat - start.lat) * METERS_PER_DEGREE_LATITUDE
        val segmentX = (end.lon - start.lon) * metersPerDegreeLongitude
        val segmentY = (end.lat - start.lat) * METERS_PER_DEGREE_LATITUDE
        val segmentLengthSquared = segmentX * segmentX + segmentY * segmentY
        val projection = if (segmentLengthSquared == 0.0) {
            0.0
        } else {
            (pointX * segmentX + pointY * segmentY) / segmentLengthSquared
        }.coerceIn(0.0, 1.0)

        return hypot(
            pointX - projection * segmentX,
            pointY - projection * segmentY
        )
    }
}
