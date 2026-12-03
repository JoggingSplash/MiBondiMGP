package com.mibondimgp.app.data.repository

import android.content.Context
import com.mibondimgp.app.data.model.ApiResult
import com.mibondimgp.app.data.model.ArrivalInfo
import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.data.model.FavoriteStop
import com.mibondimgp.app.data.model.IntersectionOption
import com.mibondimgp.app.data.model.RouteTrack
import com.mibondimgp.app.data.model.StopOption
import com.mibondimgp.app.data.model.StreetOption
import com.mibondimgp.app.data.remote.CloudflareSessionStore
import com.mibondimgp.app.data.remote.MuniApiClient
import com.mibondimgp.app.data.remote.SessionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

// Repositorio unificado de transporte de Mar del Plata.
// Combina la API municipal real (webWS.php) con el Modo Demo local cuando está activo.
class TransitRepository(
    private val context: Context,
    private val apiClient: MuniApiClient,
    private val sessionStore: CloudflareSessionStore,
    private val favoritesStore: FavoritesStore
) {
    val sessionStatus: StateFlow<SessionStatus> = sessionStore.status
    val favoritesFlow: Flow<List<FavoriteStop>> = favoritesStore.favoritesFlow
    val demoModeFlow: Flow<Boolean> = favoritesStore.demoModeFlow
    val hasChosenModeFlow: Flow<Boolean> = favoritesStore.hasChosenModeFlow

    fun getBusLines(): List<BusLine> = DemoTransitData.busLines

    suspend fun fetchLines(demoMode: Boolean): ApiResult<List<BusLine>> {
        if (demoMode) return ApiResult.Success(DemoTransitData.busLines, fromCache = true)
        return apiClient.getLines()
    }

    suspend fun getStreets(lineCode: String, demoMode: Boolean): ApiResult<List<StreetOption>> {
        if (demoMode) return ApiResult.Success(DemoTransitData.demoStreets(lineCode), fromCache = true)
        return apiClient.getStreets(lineCode)
    }

    suspend fun getIntersections(
        lineCode: String,
        streetCode: String,
        demoMode: Boolean
    ): ApiResult<List<IntersectionOption>> {
        if (demoMode) {
            return ApiResult.Success(DemoTransitData.demoIntersections(lineCode, streetCode), fromCache = true)
        }
        return apiClient.getIntersections(lineCode, streetCode)
    }

    suspend fun getStops(
        lineCode: String,
        streetCode: String,
        intersectionCode: String,
        demoMode: Boolean
    ): ApiResult<List<StopOption>> {
        if (demoMode) {
            return ApiResult.Success(
                DemoTransitData.demoStops(lineCode, streetCode, intersectionCode),
                fromCache = true
            )
        }
        return apiClient.getStops(lineCode, streetCode, intersectionCode)
    }

    suspend fun getRouteStops(
        lineCode: String,
        subline: String,
        demoMode: Boolean
    ): ApiResult<List<StopOption>> {
        if (demoMode) {
            return withContext(Dispatchers.IO) {
                ApiResult.Success(
                    DemoTransitData.demoRouteStops(context, lineCode, subline),
                    fromCache = true
                )
            }
        }
        return apiClient.getRouteStops(lineCode, subline)
    }

    suspend fun getArrivals(
        stopId: String,
        lineCode: String,
        demoMode: Boolean
    ): ApiResult<List<ArrivalInfo>> {
        return if (demoMode) {
            ApiResult.Success(DemoTransitData.demoArrivals(lineCode, stopId), fromCache = true)
        } else {
            apiClient.getArrivals(stopId, lineCode)
        }
    }

    suspend fun getRoute(
        lineCode: String,
        subline: String,
        demoMode: Boolean
    ): ApiResult<RouteTrack> {
        if (demoMode) {
            return ApiResult.Success(DemoTransitData.demoRoute(context, lineCode, subline), fromCache = true)
        }
        return apiClient.getRoute(lineCode, subline)
    }

    suspend fun toggleFavorite(stop: FavoriteStop) = favoritesStore.toggleFavorite(stop)

    suspend fun removeFavorite(stopId: String, lineCode: String) =
        favoritesStore.removeFavorite(stopId, lineCode)

    suspend fun setDemoMode(enabled: Boolean) = favoritesStore.setDemoMode(enabled)

    fun clearCache() = apiClient.clearCache()

    fun clearCookies() = sessionStore.clearCookies()

    fun cookieSummary(): String = sessionStore.currentCookieSummary()

    fun onWebViewVerified(userAgent: String) {
        sessionStore.webViewUserAgent = userAgent
        if (sessionStore.hasCookiesForMuni()) {
            sessionStore.markActive()
        }
    }
}
