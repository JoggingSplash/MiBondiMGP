package com.mibondimgp.app.data.repository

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

// Repositorio unificado de transporte de Mar del Plata.
// Combina la API municipal real (webWS.php) con el Modo Demo local cuando está activo.
class TransitRepository(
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

    suspend fun getArrivals(
        stopId: String,
        lineCode: String,
        demoMode: Boolean,
        fallbackBranchName: String? = null
    ): ApiResult<List<ArrivalInfo>> {
        val result = if (demoMode) {
            ApiResult.Success(DemoTransitData.demoArrivals(lineCode, stopId), fromCache = true)
        } else {
            apiClient.getArrivals(stopId, lineCode, fallbackBranchName)
        }
        return if (result is ApiResult.Success) {
            ApiResult.Success(
                data = filterArrivalsByBranch(result.data, fallbackBranchName),
                fromCache = result.fromCache
            )
        } else {
            result
        }
    }

    private fun filterArrivalsByBranch(
        arrivals: List<ArrivalInfo>,
        branchName: String?
    ): List<ArrivalInfo> {
        if (branchName.isNullOrBlank()) return arrivals
        val selected = normalizeBranchName(branchName)
        if (selected.isEmpty()) return arrivals

        val selectedRamal = extractRamalCode(selected)
        val matching = arrivals.filter { arrival ->
            val candidate = normalizeBranchName(arrival.branchName ?: arrival.destination)
            if (candidate.isEmpty()) return@filter false

            val candidateRamal = extractRamalCode(candidate)
            if (selectedRamal != null && candidateRamal != null) {
                selectedRamal == candidateRamal
            } else if (selectedRamal == null && candidateRamal == null) {
                val selectedWords = selected.split(" ").filter { it.length >= 4 }.toSet()
                val candidateWords = candidate.split(" ").filter { it.length >= 4 }.toSet()
                selectedWords.intersect(candidateWords).isNotEmpty()
            } else {
                candidate.contains(selected) ||
                    selected.contains(candidate) ||
                    sharesSignificantWords(selected, candidate)
            }
        }

        return matching.ifEmpty { arrivals }
    }

    private fun sharesSignificantWords(selected: String, candidate: String): Boolean {
        val selectedWords = selected.split(" ").filter { it.length >= 4 }.toSet()
        val candidateWords = candidate.split(" ").filter { it.length >= 4 }.toSet()
        return selectedWords.intersect(candidateWords).isNotEmpty()
    }

    private fun normalizeBranchName(value: String): String {
        return value.lowercase()
            .replace(Regex("[áàäâ]"), "a")
            .replace(Regex("[éèëê]"), "e")
            .replace(Regex("[íìïî]"), "i")
            .replace(Regex("[óòöô]"), "o")
            .replace(Regex("[úùüû]"), "u")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }

    private fun extractRamalCode(normalizedBranchName: String): String? {
        val match = Regex("""(?:ramal|ramales|r)[\s]*([a-z0-9])""")
            .find(normalizedBranchName)
        if (match != null) return match.groupValues[1]

        val standaloneLetter = Regex("""(?:^|\s)([a-z])(?:\s|$)""")
            .find(normalizedBranchName)
        return standaloneLetter?.groupValues?.get(1)
    }

    suspend fun getRoute(
        lineCode: String,
        subline: String,
        demoMode: Boolean
    ): ApiResult<RouteTrack> {
        if (demoMode) return ApiResult.Success(DemoTransitData.demoRoute(lineCode, subline), fromCache = true)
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
