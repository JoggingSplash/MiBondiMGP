package com.mibondimgp.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.ApiResult
import com.mibondimgp.app.data.model.ArrivalInfo
import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.data.model.FavoriteStop
import com.mibondimgp.app.data.model.IntersectionOption
import com.mibondimgp.app.data.model.RoutePoint
import com.mibondimgp.app.data.model.RouteTrack
import com.mibondimgp.app.data.model.StopOption
import com.mibondimgp.app.data.model.StreetOption
import com.mibondimgp.app.data.remote.SessionStatus
import com.mibondimgp.app.data.repository.DemoTransitData
import com.mibondimgp.app.data.repository.TransitRepository
import com.mibondimgp.app.domain.routing.ConnectionPlan
import com.mibondimgp.app.domain.routing.RouteStopMatcher
import com.mibondimgp.app.domain.routing.GraphEdge
import com.mibondimgp.app.domain.routing.TransitGraphRouter
import com.mibondimgp.app.domain.routing.TransitNetworkGraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

// Estado principal de la UI
data class MainUiState(
    val lines: List<BusLine> = DemoTransitData.busLines,
    val selectedLine: BusLine = DemoTransitData.busLines.first { it.code == AppConstants.Defaults.DEFAULT_LINE_CODE },
    val streets: List<StreetOption> = emptyList(),
    val selectedStreet: StreetOption? = null,
    val intersections: List<IntersectionOption> = emptyList(),
    val selectedIntersection: IntersectionOption? = null,
    val stops: List<StopOption> = emptyList(),
    val routeStops: List<StopOption> = emptyList(),
    val isLoadingRouteStops: Boolean = false,
    val routeStopsError: String? = null,
    val streetStops: List<StopOption> = emptyList(),
    val selectedStop: StopOption? = null,
    val quickStopCode: String = AppConstants.Defaults.DEFAULT_STOP_CODE,
    val arrivals: List<ArrivalInfo> = emptyList(),
    val isLoadingCatalog: Boolean = false,
    val isLoadingArrivals: Boolean = false,
    val arrivalsError: String? = null,
    val cloudflareRequired: Boolean = false,
    val selectedSubline: String = AppConstants.Defaults.SUBLINE_OUTBOUND,
    val routeTrack: RouteTrack? = null,
    val selectedBranchId: String? = null,
    val isLoadingRoute: Boolean = false,
    val routeError: String? = null,
    val favorites: List<FavoriteStop> = emptyList(),
    val demoMode: Boolean = true,
    val showStartupModePrompt: Boolean = false,
    val sessionStatus: SessionStatus = SessionStatus.UNKNOWN,
    val cookieSummary: String = AppConstants.Messages.NO_COOKIES,
    val showCloudflareDialog: Boolean = false,
    val connectionOrigin: RoutePoint? = null,
    val connectionDestination: RoutePoint? = null,
    val connectionPlans: List<ConnectionPlan> = emptyList(),
    val selectedConnectionIndex: Int = 0,
    val connectionPlan: ConnectionPlan? = null,
    val connectionSearched: Boolean = false,
    val isBuildingNetworkGraph: Boolean = false,
    val networkMstEdges: List<GraphEdge> = emptyList()
)

class MiBondiViewModel(
    private val repository: TransitRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val cachedTracks = ConcurrentHashMap<String, RouteTrack>()
    private val routeRequestLocks = ConcurrentHashMap<String, Mutex>()
    private val routeFetchSemaphore = Semaphore(PREFETCH_CONCURRENCY)
    private val networkGraphMutex = Mutex()
    private var cachedGraph: TransitNetworkGraph? = null
    private var cachedGraphKey: String = ""
    private var routeRequestGeneration = 0L

    private data class PrefsSnapshot(
        val favorites: List<FavoriteStop>,
        val demoMode: Boolean,
        val hasChosenMode: Boolean,
        val session: SessionStatus
    )

    init {
        viewModelScope.launch {
            combine(
                repository.favoritesFlow,
                repository.demoModeFlow,
                repository.hasChosenModeFlow,
                repository.sessionStatus
            ) { favorites, demoMode, hasChosenMode, session ->
                PrefsSnapshot(favorites, demoMode, hasChosenMode, session)
            }.collect { (favorites, demoMode, hasChosenMode, session) ->
                val demoChanged = _uiState.value.demoMode != demoMode
                if (demoChanged) {
                    cachedTracks.clear()
                    cachedGraph = null
                    cachedGraphKey = ""
                }
                _uiState.update {
                    it.copy(
                        favorites = favorites,
                        demoMode = demoMode,
                        showStartupModePrompt = !hasChosenMode,
                        sessionStatus = session,
                        cookieSummary = repository.cookieSummary()
                    )
                }
                if (demoChanged || _uiState.value.streets.isEmpty()) {
                    loadInitialForCurrentLine()
                }
            }
        }
    }

    private fun loadInitialForCurrentLine() {
        viewModelScope.launch {
            val demoMode = _uiState.value.demoMode
            when (val linesRes = repository.fetchLines(demoMode)) {
                is ApiResult.Success -> {
                    if (linesRes.data.isNotEmpty()) {
                        val currentCode = _uiState.value.selectedLine.code
                        val resolvedLine = linesRes.data.firstOrNull { it.code == currentCode }
                            ?: linesRes.data.first()
                        _uiState.update { it.copy(lines = linesRes.data, selectedLine = resolvedLine) }
                    }
                }
                is ApiResult.CloudflareRequired -> {
                    _uiState.update { it.copy(cloudflareRequired = true, arrivalsError = linesRes.message) }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update { it.copy(arrivalsError = linesRes.message) }
                }
            }
            val line = _uiState.value.selectedLine
            selectLine(line)
            loadRoute(line.code, _uiState.value.selectedSubline)
            prefetchRemainingRoutes(_uiState.value.lines, line.code, demoMode)
        }
    }

    private fun prefetchRemainingRoutes(
        lines: List<BusLine>,
        activeLineCode: String,
        demoMode: Boolean
    ) {
        if (demoMode) return
        viewModelScope.launch {
            coroutineScope {
                lines.filter { it.code != activeLineCode }.map { line ->
                    async { getOutboundRoute(line.code) }
                }.awaitAll()
            }
        }
    }

    private suspend fun getOutboundRoute(lineCode: String): ApiResult<RouteTrack> {
        val lock = routeRequestLocks.computeIfAbsent(lineCode) { Mutex() }
        return lock.withLock {
            cachedTracks[lineCode]?.let { return@withLock ApiResult.Success(it, fromCache = true) }
            routeFetchSemaphore.withPermit {
                val result = repository.getRoute(
                    lineCode,
                    AppConstants.Defaults.SUBLINE_OUTBOUND,
                    demoMode = false
                )
                if (result is ApiResult.Success && result.data.points.isNotEmpty()) {
                    cachedTracks[lineCode] = result.data
                }
                result
            }
        }
    }

    fun selectLine(line: BusLine) {
        _uiState.update {
            it.copy(
                selectedLine = line,
                streets = emptyList(),
                selectedStreet = null,
                intersections = emptyList(),
                selectedIntersection = null,
                stops = emptyList(),
                routeStops = emptyList(),
                isLoadingRouteStops = true,
                routeStopsError = null,
                streetStops = emptyList(),
                selectedStop = null,
                arrivals = emptyList(),
                arrivalsError = null,
                routeTrack = null,
                selectedBranchId = null,
                isLoadingCatalog = true
            )
        }
        loadRoute(line.code, _uiState.value.selectedSubline)
        loadRouteStops(line.code, _uiState.value.selectedSubline)
        viewModelScope.launch {
            when (val res = repository.getStreets(line.code, _uiState.value.demoMode)) {
                is ApiResult.Success -> {
                    val firstStreet = res.data.firstOrNull()
                    _uiState.update {
                        it.copy(
                            streets = res.data,
                            selectedStreet = firstStreet,
                            isLoadingCatalog = false,
                            cloudflareRequired = false
                        )
                    }
                    if (firstStreet != null) {
                        selectStreet(firstStreet)
                    }
                }
                is ApiResult.CloudflareRequired -> {
                    _uiState.update {
                        it.copy(
                            isLoadingCatalog = false,
                            cloudflareRequired = true,
                            arrivalsError = res.message
                        )
                    }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isLoadingCatalog = false,
                            arrivalsError = res.message
                        )
                    }
                }
            }
        }
    }

    fun selectStreet(street: StreetOption) {
        val lineCode = _uiState.value.selectedLine.code
        _uiState.update {
            it.copy(
                selectedStreet = street,
                intersections = emptyList(),
                selectedIntersection = null,
                stops = emptyList(),
                streetStops = emptyList(),
                selectedStop = null,
                isLoadingCatalog = true
            )
        }
        viewModelScope.launch {
            when (val res = repository.getIntersections(lineCode, street.code, _uiState.value.demoMode)) {
                is ApiResult.Success -> {
                    val firstIntersection = res.data.firstOrNull()
                    _uiState.update {
                        it.copy(
                            intersections = res.data,
                            selectedIntersection = firstIntersection,
                            isLoadingCatalog = false,
                            cloudflareRequired = false
                        )
                    }
                    if (firstIntersection != null) {
                        selectIntersection(firstIntersection)
                    }
                    loadStreetStops(lineCode, street.code, res.data)
                }
                is ApiResult.CloudflareRequired -> {
                    _uiState.update {
                        it.copy(isLoadingCatalog = false, cloudflareRequired = true, arrivalsError = res.message)
                    }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(isLoadingCatalog = false, arrivalsError = res.message)
                    }
                }
            }
        }
    }

    fun selectIntersection(intersection: IntersectionOption) {
        val state = _uiState.value
        val street = state.selectedStreet ?: return
        _uiState.update {
            it.copy(
                selectedIntersection = intersection,
                stops = emptyList(),
                selectedStop = null,
                isLoadingCatalog = true
            )
        }
        viewModelScope.launch {
            when (
                val res = repository.getStops(
                    lineCode = state.selectedLine.code,
                    streetCode = street.code,
                    intersectionCode = intersection.code,
                    demoMode = state.demoMode
                )
            ) {
                is ApiResult.Success -> {
                    val firstStop = res.data.firstOrNull()
                    val matchedBranchId = firstStop?.branchKey?.let { branchKey ->
                        state.routeTrack?.branches?.firstOrNull {
                            RouteStopMatcher.matchesBranchKey(branchKey, it.branchKey)
                        }?.id
                    } ?: state.selectedBranchId
                    _uiState.update {
                        it.copy(
                            stops = res.data,
                            selectedStop = firstStop,
                            selectedBranchId = matchedBranchId,
                            quickStopCode = firstStop?.id ?: it.quickStopCode,
                            isLoadingCatalog = false,
                            cloudflareRequired = false
                        )
                    }
                    if (firstStop != null) {
                        fetchArrivals(firstStop.id, state.selectedLine.code)
                    }
                }
                is ApiResult.CloudflareRequired -> {
                    _uiState.update {
                        it.copy(isLoadingCatalog = false, cloudflareRequired = true, arrivalsError = res.message)
                    }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(isLoadingCatalog = false, arrivalsError = res.message)
                    }
                }
            }
        }
    }

    private fun loadStreetStops(
        lineCode: String,
        streetCode: String,
        intersections: List<IntersectionOption>
    ) {
        val demoMode = _uiState.value.demoMode
        viewModelScope.launch {
            val collected = coroutineScope {
                intersections.take(5).map { inter ->
                    async {
                        val res = repository.getStops(lineCode, streetCode, inter.code, demoMode)
                        if (res is ApiResult.Success) {
                            res.data.map { st ->
                                val enrichedName = if (st.name.startsWith("Parada ") || st.name == st.id) {
                                    "${_uiState.value.selectedStreet?.name.orEmpty()} y ${inter.name}".trim()
                                } else {
                                    st.name
                                }
                                st.copy(name = enrichedName)
                            }
                        } else {
                            emptyList()
                        }
                    }
                }.awaitAll().flatten()
            }
            val unique = collected.distinctBy { "${it.id}_${it.flag}" }
            if (unique.isNotEmpty()) {
                _uiState.update { it.copy(streetStops = unique) }
            }
        }
    }

    fun selectStop(stop: StopOption) {
        _uiState.update {
            it.copy(selectedStop = stop, quickStopCode = stop.id)
        }
        fetchArrivals(stop.id, _uiState.value.selectedLine.code)
    }

    fun updateQuickStopCode(code: String) {
        _uiState.update { it.copy(quickStopCode = code.uppercase()) }
    }

    fun queryQuickStop() {
        val state = _uiState.value
        val code = state.quickStopCode.trim()
        if (code.isNotEmpty()) {
            fetchArrivals(code, state.selectedLine.code)
        }
    }

    fun refreshArrivals() {
        val state = _uiState.value
        val stopId = state.selectedStop?.id ?: state.quickStopCode.trim()
        if (stopId.isNotEmpty()) {
            fetchArrivals(stopId, state.selectedLine.code)
        }
    }

    private fun fetchArrivals(stopId: String, lineCode: String) {
        _uiState.update { it.copy(isLoadingArrivals = true, arrivalsError = null) }
        val state = _uiState.value
        viewModelScope.launch {
            when (val res = repository.getArrivals(stopId, lineCode, state.demoMode)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            arrivals = res.data,
                            isLoadingArrivals = false,
                            cloudflareRequired = false,
                            arrivalsError = if (res.data.isEmpty()) {
                                AppConstants.Messages.NO_ARRIVALS_FORMAT.format(stopId)
                            } else null
                        )
                    }
                }
                is ApiResult.CloudflareRequired -> {
                    _uiState.update {
                        it.copy(
                            isLoadingArrivals = false,
                            cloudflareRequired = true,
                            arrivalsError = res.message
                        )
                    }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        it.copy(isLoadingArrivals = false, arrivalsError = res.message)
                    }
                }
            }
        }
    }

    fun selectSubline(subline: String) {
        _uiState.update { it.copy(selectedSubline = subline) }
        val lineCode = _uiState.value.selectedLine.code
        loadRoute(lineCode, subline)
        loadRouteStops(lineCode, subline)
    }

    fun selectBranch(branchId: String) {
        _uiState.update { it.copy(selectedBranchId = branchId) }
    }

    private fun loadRouteStops(lineCode: String, subline: String) {
        val demoMode = _uiState.value.demoMode
        _uiState.update {
            if (it.selectedLine.code == lineCode && it.selectedSubline == subline) {
                it.copy(
                    routeStops = emptyList(),
                    isLoadingRouteStops = true,
                    routeStopsError = null
                )
            } else {
                it
            }
        }
        viewModelScope.launch {
            when (val res = repository.getRouteStops(lineCode, subline, demoMode)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        if (
                            it.selectedLine.code == lineCode &&
                            it.selectedSubline == subline &&
                            it.demoMode == demoMode
                        ) {
                            it.copy(
                                routeStops = res.data,
                                isLoadingRouteStops = false,
                                routeStopsError = null
                            )
                        } else {
                            it
                        }
                    }
                }
                is ApiResult.CloudflareRequired -> {
                    _uiState.update {
                        if (
                            it.selectedLine.code == lineCode &&
                            it.selectedSubline == subline &&
                            it.demoMode == demoMode
                        ) {
                            it.copy(
                                isLoadingRouteStops = false,
                                routeStopsError = res.message,
                                cloudflareRequired = true
                            )
                        } else {
                            it
                        }
                    }
                }
                is ApiResult.NetworkError -> {
                    _uiState.update {
                        if (
                            it.selectedLine.code == lineCode &&
                            it.selectedSubline == subline &&
                            it.demoMode == demoMode
                        ) {
                            it.copy(
                                isLoadingRouteStops = false,
                                routeStopsError = res.message
                            )
                        } else {
                            it
                        }
                    }
                }
            }
        }
    }

    fun chooseStartupMode(useDemo: Boolean) {
        viewModelScope.launch {
            repository.setDemoMode(useDemo)
            _uiState.update {
                it.copy(
                    showStartupModePrompt = false,
                    showCloudflareDialog = !useDemo
                )
            }
        }
    }

    fun loadRoute(lineCode: String = _uiState.value.selectedLine.code, subline: String = _uiState.value.selectedSubline) {
        val requestGeneration = ++routeRequestGeneration
        _uiState.update {
            it.copy(
                isLoadingRoute = true,
                routeError = null,
                routeTrack = null,
                selectedBranchId = null
            )
        }
        viewModelScope.launch {
            val demoMode = _uiState.value.demoMode
            val routeResult = if (!demoMode && subline == AppConstants.Defaults.SUBLINE_OUTBOUND) {
                getOutboundRoute(lineCode)
            } else {
                repository.getRoute(lineCode, subline, demoMode)
            }
            when (val res = routeResult) {
                is ApiResult.Success -> {
                    if (!isCurrentRouteRequest(requestGeneration, lineCode, subline)) return@launch
                    val resolvedTrack = if (
                        res.data.points.isEmpty() &&
                        subline == AppConstants.Defaults.SUBLINE_INBOUND &&
                        !demoMode
                    ) {
                        val idaRes = getOutboundRoute(lineCode)
                        if (!isCurrentRouteRequest(requestGeneration, lineCode, subline)) return@launch
                        if (idaRes is ApiResult.Success && idaRes.data.points.isNotEmpty()) {
                            val idaBranches = idaRes.data.branches
                            val vueltaBranches = idaBranches.map { br ->
                                br.copy(points = br.points.reversed(), stops = br.stops.reversed())
                            }
                            idaRes.data.copy(
                                subline = subline,
                                title = "Línea $lineCode · Recorrido Vuelta",
                                points = vueltaBranches.firstOrNull()?.points ?: idaRes.data.points.reversed(),
                                stops = vueltaBranches.firstOrNull()?.stops ?: idaRes.data.stops.reversed(),
                                branches = vueltaBranches
                            )
                        } else {
                            res.data
                        }
                    } else {
                        res.data
                    }
                    if (!isCurrentRouteRequest(requestGeneration, lineCode, subline)) return@launch
                    if (
                        resolvedTrack.points.isNotEmpty() &&
                        subline == AppConstants.Defaults.SUBLINE_OUTBOUND
                    ) {
                        cachedTracks[lineCode] = resolvedTrack
                    }
                    _uiState.update {
                        it.copy(
                            routeTrack = resolvedTrack,
                            selectedBranchId = resolvedTrack.branches.firstOrNull()?.id,
                            isLoadingRoute = false,
                            cloudflareRequired = false
                        )
                    }
                }
                is ApiResult.CloudflareRequired -> {
                    if (!isCurrentRouteRequest(requestGeneration, lineCode, subline)) return@launch
                    _uiState.update {
                        it.copy(
                            isLoadingRoute = false,
                            cloudflareRequired = true,
                            routeError = res.message
                        )
                    }
                }
                is ApiResult.NetworkError -> {
                    if (!isCurrentRouteRequest(requestGeneration, lineCode, subline)) return@launch
                    _uiState.update {
                        it.copy(isLoadingRoute = false, routeError = res.message)
                    }
                }

            }
        }
    }

    private fun isCurrentRouteRequest(
        requestGeneration: Long,
        lineCode: String,
        subline: String
    ): Boolean {
        val state = _uiState.value
        return requestGeneration == routeRequestGeneration &&
            state.selectedLine.code == lineCode &&
            state.selectedSubline == subline
    }

    fun toggleCurrentStopFavorite() {
        val state = _uiState.value
        val stopId = state.selectedStop?.id ?: state.quickStopCode.trim()
        if (stopId.isEmpty()) return
        val fav = FavoriteStop(
            stopId = stopId,
            lineCode = state.selectedLine.code,
            lineName = state.selectedLine.name,
            streetName = state.selectedStreet?.name ?: AppConstants.Messages.DIRECT_STOP_FALLBACK,
            intersectionName = state.selectedIntersection?.name ?: stopId
        )
        viewModelScope.launch { repository.toggleFavorite(fav) }
    }

    fun removeFavorite(stopId: String, lineCode: String) {
        viewModelScope.launch { repository.removeFavorite(stopId, lineCode) }
    }

    fun openFavorite(fav: FavoriteStop) {
        val matchingLine = _uiState.value.lines.firstOrNull { it.code == fav.lineCode }
            ?: BusLine(
                fav.lineCode,
                fav.lineName,
                AppConstants.Defaults.FALLBACK_COMPANY,
                AppConstants.Defaults.FALLBACK_COLOR_HEX
            )
        _uiState.update {
            it.copy(
                selectedLine = matchingLine,
                quickStopCode = fav.stopId
            )
        }
        fetchArrivals(fav.stopId, fav.lineCode)
        loadRoute(fav.lineCode, _uiState.value.selectedSubline)
        loadRouteStops(fav.lineCode, _uiState.value.selectedSubline)
    }

    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDemoMode(enabled)
        }
    }

    fun openCloudflareDialog() {
        _uiState.update { it.copy(showCloudflareDialog = true) }
    }

    fun dismissCloudflareDialog() {
        _uiState.update { it.copy(showCloudflareDialog = false) }
    }

    fun onCloudflareSessionReady(userAgent: String, extractedLines: List<BusLine>) {
        repository.onWebViewVerified(userAgent)
        _uiState.update { state ->
            val updatedLines = if (extractedLines.isNotEmpty()) extractedLines else state.lines
            val updatedSelected = updatedLines.firstOrNull { it.code == state.selectedLine.code }
                ?: updatedLines.firstOrNull()
                ?: state.selectedLine
            state.copy(
                lines = updatedLines,
                selectedLine = updatedSelected,
                showCloudflareDialog = false,
                cloudflareRequired = false,
                cookieSummary = repository.cookieSummary()
            )
        }
        loadInitialForCurrentLine()
    }

    fun clearCache() {
        repository.clearCache()
        cachedTracks.clear()
        cachedGraph = null
        cachedGraphKey = ""
    }

    fun setConnectionOrigin(point: RoutePoint) {
        _uiState.update {
            it.copy(
                connectionOrigin = point,
                connectionPlans = emptyList(),
                selectedConnectionIndex = 0,
                connectionPlan = null,
                connectionSearched = false
            )
        }
        if (_uiState.value.connectionDestination != null) {
            computeConnection()
        }
    }

    fun setConnectionDestination(point: RoutePoint) {
        _uiState.update {
            it.copy(
                connectionDestination = point,
                connectionPlans = emptyList(),
                selectedConnectionIndex = 0,
                connectionPlan = null,
                connectionSearched = false
            )
        }
        if (_uiState.value.connectionOrigin != null) {
            computeConnection()
        }
    }

    fun clearConnectionPoints() {
        _uiState.update {
            it.copy(
                connectionOrigin = null,
                connectionDestination = null,
                connectionPlans = emptyList(),
                selectedConnectionIndex = 0,
                connectionPlan = null,
                connectionSearched = false
            )
        }
    }

    fun selectConnectionPlan(index: Int) {
        _uiState.update { state ->
            val plan = state.connectionPlans.getOrNull(index) ?: return@update state
            state.copy(
                selectedConnectionIndex = index,
                connectionPlan = plan
            )
        }
    }

    fun ensureNetworkGraphReady() {
        if (cachedGraph != null && _uiState.value.networkMstEdges.isNotEmpty()) return
        viewModelScope.launch {
            val graph = getOrBuildNetworkGraph()
            _uiState.update { it.copy(networkMstEdges = graph.mstEdges) }
        }
    }

    private fun computeConnection() {
        val origin = _uiState.value.connectionOrigin ?: return
        val dest = _uiState.value.connectionDestination ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBuildingNetworkGraph = true) }
            val graph = getOrBuildNetworkGraph()
            val plans = withContext(Dispatchers.Default) {
                TransitGraphRouter.findAllConnections(
                    graph = graph,
                    originLat = origin.lat,
                    originLon = origin.lon,
                    destLat = dest.lat,
                    destLon = dest.lon
                )
            }
            _uiState.update {
                it.copy(
                    connectionPlans = plans,
                    selectedConnectionIndex = 0,
                    connectionPlan = plans.firstOrNull(),
                    connectionSearched = true,
                    isBuildingNetworkGraph = false,
                    networkMstEdges = graph.mstEdges
                )
            }
        }
    }

    private suspend fun getOrBuildNetworkGraph(): TransitNetworkGraph =
        networkGraphMutex.withLock {
            val state = _uiState.value
            val lines = state.lines
            val demoMode = state.demoMode
            val lineCodes = lines.map { it.code }.toSet()
            val targetKey = networkGraphKey(demoMode, lines, cachedTracks.keys)
            cachedGraph?.takeIf { cachedGraphKey == targetKey }?.let { return@withLock it }

            _uiState.update { it.copy(isBuildingNetworkGraph = true) }
            if (demoMode) {
                for (line in lines) {
                    cachedTracks.putIfAbsent(
                        line.code,
                        DemoTransitData.demoRoute(line.code, AppConstants.Defaults.SUBLINE_OUTBOUND)
                    )
                }
            } else {
                val missing = lines.filter { !cachedTracks.containsKey(it.code) }
                val routeResults = coroutineScope {
                    missing.map { line ->
                        async { getOutboundRoute(line.code) }
                    }.awaitAll()
                }
                if (
                    routeResults.any { it is ApiResult.CloudflareRequired } &&
                    cachedTracks.keys.none { it in lineCodes }
                ) {
                    _uiState.update { it.copy(cloudflareRequired = true) }
                }
            }

            val snapshot = cachedTracks.filterKeys { it in lineCodes }
            val built = withContext(Dispatchers.Default) {
                TransitGraphRouter.buildGraph(lines, snapshot)
            }
            cachedGraph = built
            cachedGraphKey = networkGraphKey(demoMode, lines, snapshot.keys)
            built
        }

    private fun networkGraphKey(
        demoMode: Boolean,
        lines: List<BusLine>,
        cachedLineCodes: Collection<String>
    ): String {
        val lineCodes = lines.map { it.code }.sorted().joinToString(",")
        val cachedCodes = cachedLineCodes.filter { cached -> lines.any { it.code == cached } }
            .sorted()
            .joinToString(",")
        return "$demoMode|$lineCodes|$cachedCodes"
    }

    fun clearCookies() {
        repository.clearCookies()
        _uiState.update { it.copy(cookieSummary = repository.cookieSummary()) }
    }

    class Factory(private val repository: TransitRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MiBondiViewModel(repository) as T
        }
    }

    companion object {
        private const val PREFETCH_CONCURRENCY = 3
    }
}
