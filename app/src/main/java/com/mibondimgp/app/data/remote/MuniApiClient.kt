package com.mibondimgp.app.data.remote

import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.ApiResult
import com.mibondimgp.app.data.model.ArrivalInfo
import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.data.model.IntersectionOption
import com.mibondimgp.app.data.model.RouteTrack
import com.mibondimgp.app.data.model.StopOption
import com.mibondimgp.app.data.model.StreetOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

// Cliente HTTP de la Municipalidad de General Pueyrredon
// Traduce cada consulta a POST application/x-www-form-urlencoded con cache
class MuniApiClient(
    private val sessionStore: CloudflareSessionStore,
    private val webViewBridge: MuniWebViewBridge? = null
) {
    private data class CacheEntry(val timestampMs: Long, val payload: String)

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(sessionStore)
        .connectTimeout(AppConstants.Api.HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(AppConstants.Api.HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    suspend fun getLines(): ApiResult<List<BusLine>> {
        return executeAction(
            action = AppConstants.Api.ACTION_LINES,
            params = emptyMap(),
            cacheTtlMs = AppConstants.Api.STATIC_CACHE_MS
        ) { MuniJsonParser.parseLines(it) }
    }

    suspend fun getStreets(lineCode: String): ApiResult<List<StreetOption>> {
        return executeAction(
            action = AppConstants.Api.ACTION_STREETS,
            params = mapOf(AppConstants.Api.PARAM_LINE_CODE to lineCode),
            cacheTtlMs = AppConstants.Api.STATIC_CACHE_MS
        ) { MuniJsonParser.parseStreets(it) }
    }

    suspend fun getIntersections(lineCode: String, streetCode: String): ApiResult<List<IntersectionOption>> {
        return executeAction(
            action = AppConstants.Api.ACTION_INTERSECTIONS,
            params = mapOf(
                AppConstants.Api.PARAM_LINE_CODE to lineCode,
                AppConstants.Api.PARAM_STREET_CODE to streetCode
            ),
            cacheTtlMs = AppConstants.Api.STATIC_CACHE_MS
        ) { MuniJsonParser.parseIntersections(it) }
    }

    suspend fun getStops(
        lineCode: String,
        streetCode: String,
        intersectionCode: String
    ): ApiResult<List<StopOption>> {
        return executeAction(
            action = AppConstants.Api.ACTION_STOPS,
            params = mapOf(
                AppConstants.Api.PARAM_LINE_CODE to lineCode,
                AppConstants.Api.PARAM_STREET_CODE to streetCode,
                AppConstants.Api.PARAM_INTERSECTION_CODE to intersectionCode
            ),
            cacheTtlMs = AppConstants.Api.STATIC_CACHE_MS
        ) { MuniJsonParser.parseStops(it) }
    }

    suspend fun getRouteStops(
        lineCode: String,
        subline: String = AppConstants.Defaults.SUBLINE_OUTBOUND
    ): ApiResult<List<StopOption>> {
        return executeAction(
            action = AppConstants.Api.ACTION_ROUTE_STOPS,
            params = mapOf(
                AppConstants.Api.PARAM_LINE_CODE to lineCode,
                AppConstants.Api.PARAM_IS_SUBLINE to subline
            ),
            cacheTtlMs = AppConstants.Api.STATIC_CACHE_MS
        ) { MuniJsonParser.parseStops(it) }
    }

    suspend fun getRoute(
        lineCode: String,
        subline: String = AppConstants.Defaults.SUBLINE_OUTBOUND
    ): ApiResult<RouteTrack> {
        return executeAction(
            action = AppConstants.Api.ACTION_ROUTE,
            params = mapOf(
                AppConstants.Api.PARAM_LINE_CODE to lineCode,
                AppConstants.Api.PARAM_IS_SUBLINE to subline
            ),
            cacheTtlMs = AppConstants.Api.STATIC_CACHE_MS
        ) { MuniJsonParser.parseRoute(it, lineCode, subline) }
    }

    suspend fun getArrivals(
        stopId: String,
        lineCode: String
    ): ApiResult<List<ArrivalInfo>> {
        return executeAction(
            action = AppConstants.Api.ACTION_ARRIVALS,
            params = mapOf(
                AppConstants.Api.PARAM_STOP_ID to stopId,
                AppConstants.Api.PARAM_ARRIVAL_LINE_CODE to lineCode
            ),
            cacheTtlMs = AppConstants.Api.ARRIVAL_CACHE_MS
        ) { MuniJsonParser.parseArrivals(it, lineCode) }
    }

    fun clearCache() {
        cache.clear()
    }

    private suspend fun <T> executeAction(
        action: String,
        params: Map<String, String>,
        cacheTtlMs: Long,
        parser: (String) -> T
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        val cacheKey = "$action:${params.toSortedMap()}"
        val now = System.currentTimeMillis()
        val cached = cache[cacheKey]
        if (cached != null && now - cached.timestampMs < cacheTtlMs) {
            return@withContext ApiResult.Success(parser(cached.payload), fromCache = true)
        }

        val formBuilder = FormBody.Builder().add(AppConstants.Api.ACTION_PARAM, action)
        params.forEach { (k, v) -> formBuilder.add(k, v) }

        val request = Request.Builder()
            .url(AppConstants.Api.MUNI_WS_URL)
            .post(formBuilder.build())
            .header(AppConstants.Api.HEADER_USER_AGENT, sessionStore.webViewUserAgent)
            .header(AppConstants.Api.HEADER_ACCEPT, AppConstants.Api.HEADER_ACCEPT_VALUE)
            .header(AppConstants.Api.HEADER_CONTENT_TYPE, AppConstants.Api.HEADER_CONTENT_TYPE_VALUE)
            .header(AppConstants.Api.HEADER_ORIGIN, AppConstants.Api.BASE_ORIGIN)
            .header(AppConstants.Api.HEADER_REFERER, AppConstants.Api.MUNI_BASE_URL)
            .header(AppConstants.Api.HEADER_X_REQUESTED_WITH, AppConstants.Api.HEADER_X_REQUESTED_WITH_VALUE)
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                val isBlocked = response.code in listOf(403, 429, 503) ||
                        bodyText.contains(AppConstants.Api.CLOUDFLARE_CHALLENGE_MARKER)
                if (isBlocked) {
                    val encodedBody = buildString {
                        append(URLEncoder.encode(AppConstants.Api.ACTION_PARAM, "UTF-8"))
                        append("=")
                        append(URLEncoder.encode(action, "UTF-8"))
                        params.forEach { (k, v) ->
                            append("&")
                            append(URLEncoder.encode(k, "UTF-8"))
                            append("=")
                            append(URLEncoder.encode(v, "UTF-8"))
                        }
                    }
                    val bridgeRes = webViewBridge?.postForm(AppConstants.Api.MUNI_WS_URL, encodedBody)
                    if (bridgeRes != null && bridgeRes.first in 200..299 &&
                        !bridgeRes.second.contains(AppConstants.Api.CLOUDFLARE_CHALLENGE_MARKER)
                    ) {
                        sessionStore.markActive()
                        cache[cacheKey] = CacheEntry(now, bridgeRes.second)
                        return@withContext ApiResult.Success(parser(bridgeRes.second), fromCache = false)
                    }
                    sessionStore.markChallengeRequired()
                    return@withContext ApiResult.CloudflareRequired(
                        httpCode = response.code,
                        message = AppConstants.Messages.ERROR_CLOUDFLARE_TEMPLATE.format(response.code)
                    )
                }
                if (!response.isSuccessful) {
                    sessionStore.markError()
                    return@withContext ApiResult.NetworkError(
                        AppConstants.Messages.ERROR_HTTP_TEMPLATE.format(response.code)
                    )
                }
                sessionStore.markActive()
                cache[cacheKey] = CacheEntry(now, bodyText)
                ApiResult.Success(parser(bodyText), fromCache = false)
            }
        }.onFailure {
            if (it is CancellationException) {
                ensureActive()
            }
        }.getOrElse { ex ->
            sessionStore.markError()
            ApiResult.NetworkError(
                "${AppConstants.Messages.ERROR_NETWORK_PREFIX}${ex.localizedMessage ?: AppConstants.Messages.ERROR_UNKNOWN}"
            )
        }
    }
}
