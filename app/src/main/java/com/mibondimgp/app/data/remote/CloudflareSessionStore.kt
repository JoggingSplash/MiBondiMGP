package com.mibondimgp.app.data.remote

import android.webkit.CookieManager
import com.mibondimgp.app.core.AppConstants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

// Estado de la sesión HTTP frente a Cloudflare y el servidor municipal.
enum class SessionStatus {
    UNKNOWN,
    ACTIVE,
    CHALLENGE_REQUIRED,
    ERROR
}

// Puente entre android.webkit.CookieManager y OkHttp.
class CloudflareSessionStore : CookieJar {

    private val _status = MutableStateFlow(SessionStatus.UNKNOWN)
    val status: StateFlow<SessionStatus> = _status.asStateFlow()

    @Volatile
    var webViewUserAgent: String = AppConstants.Api.DEFAULT_USER_AGENT

    fun markActive() {
        _status.value = SessionStatus.ACTIVE
    }

    fun markChallengeRequired() {
        _status.value = SessionStatus.CHALLENGE_REQUIRED
    }

    fun markError() {
        _status.value = SessionStatus.ERROR
    }

    fun hasCookiesForMuni(): Boolean {
        val raw = runCatching {
            CookieManager.getInstance().getCookie(AppConstants.Api.MUNI_BASE_URL)
        }.getOrNull().orEmpty()
        return raw.contains(AppConstants.Api.COOKIE_CF_CLEARANCE) ||
            raw.contains(AppConstants.Api.COOKIE_PHP_SESSION)
    }

    fun currentCookieSummary(): String {
        val raw = runCatching {
            CookieManager.getInstance().getCookie(AppConstants.Api.MUNI_BASE_URL)
        }.getOrNull().orEmpty()
        if (raw.isBlank()) return AppConstants.Messages.NO_COOKIES
        val names = raw.split(";").mapNotNull {
            it.trim().substringBefore("=").takeIf { name -> name.isNotBlank() }
        }
        return if (names.isEmpty()) AppConstants.Messages.NO_COOKIES
        else "${AppConstants.Messages.ACTIVE_COOKIES_PREFIX}${names.joinToString(", ")}"
    }

    fun clearCookies() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        _status.value = SessionStatus.UNKNOWN
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val manager = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        val urlString = url.toString()
        cookies.forEach { cookie ->
            manager.setCookie(urlString, cookie.toString())
        }
        manager.flush()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val raw = runCatching {
            CookieManager.getInstance().getCookie(url.toString())
        }.getOrNull().orEmpty()
        if (raw.isBlank()) return emptyList()

        return raw.split(";").mapNotNull { part ->
            val trimmed = part.trim()
            val eqIdx = trimmed.indexOf('=')
            if (eqIdx <= 0) return@mapNotNull null
            val name = trimmed.substring(0, eqIdx).trim()
            val value = trimmed.substring(eqIdx + 1).trim()
            Cookie.Builder()
                .name(name)
                .value(value)
                .domain(url.host)
                .path("/")
                .build()
        }
    }
}
