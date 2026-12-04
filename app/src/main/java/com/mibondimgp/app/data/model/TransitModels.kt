package com.mibondimgp.app.data.model

import kotlinx.serialization.Serializable

// Representa una línea de colectivo
data class BusLine(
    val code: String,
    val name: String,
    val company: String,
    val colorHex: Long
)

// Calle principal asociada a una línea.
data class StreetOption(
    val code: String,
    val name: String
)

// Intersección disponible para una línea y calle.
data class IntersectionOption(
    val code: String,
    val name: String
)

// Parada con bandera/sentido devuelta por la API municipal.
data class StopOption(
    val id: String,
    val name: String,
    val flag: String,
    val lat: Double? = null,
    val lon: Double? = null,
    val branchKey: String = flag
)

// Próximo arribo en tiempo real (o simulado en modo demo).
data class ArrivalInfo(
    val lineCode: String,
    val lineName: String,
    val destination: String,
    val branchName: String? = null,
    val etaText: String,
    val etaMinutes: Int?,
    val distanceMeters: Int? = null,
    val unitId: String? = null,
    val lat: Double? = null,
    val lon: Double? = null
)

// Punto geográfico de un recorrido o parada sobre el mapa .
data class RoutePoint(
    val lat: Double,
    val lon: Double,
    val label: String? = null,
    val isStop: Boolean = false
)

// Ramal específico dentro de un recorrido, con su propio trazado y color.
data class RouteBranch(
    val id: String,
    val name: String,
    val colorHex: Long,
    val points: List<RoutePoint>,
    val stops: List<RoutePoint>,
    val branchKey: String = name
)

// Trazado completo de un recorrido (ida o vuelta), incluyendo sus ramales.
data class RouteTrack(
    val lineCode: String,
    val subline: String,
    val title: String,
    val points: List<RoutePoint>,
    val stops: List<RoutePoint>,
    val branches: List<RouteBranch> = emptyList()
)

// Parada favorita persistida localmente.
@Serializable
data class FavoriteStop(
    val stopId: String,
    val lineCode: String,
    val lineName: String,
    val streetName: String,
    val intersectionName: String
)

// Resultado tipado de llamadas a la API
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T, val fromCache: Boolean = false) : ApiResult<T>
    data class CloudflareRequired(val httpCode: Int, val message: String) : ApiResult<Nothing>
    data class NetworkError(val message: String) : ApiResult<Nothing>
}
