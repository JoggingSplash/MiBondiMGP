package com.mibondimgp.app.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.mibondimgp.app.core.AppConstants
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds

// Ejecuta peticiones POST dentro del contexto Chromium del WebView para compartir
// exactamente la misma sesión, cookies y huella TLS ante Cloudflare.
class MuniWebViewBridge(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pending = ConcurrentHashMap<String, CompletableDeferred<Pair<Int, String>>>()

    @Volatile
    private var webView: WebView? = null

    @Volatile
    private var pageLoaded = false

    @SuppressLint("SetJavaScriptEnabled")
    private fun ensureWebView(): WebView {
        webView?.let { return it }
        val created = WebView(context.applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(JsBridge(), "MuniBridge")
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    pageLoaded = true
                }
            }
            loadUrl(AppConstants.Api.MUNI_BASE_URL)
        }
        webView = created
        return created
    }

    suspend fun postForm(url: String, encodedBody: String): Pair<Int, String>? {
        val requestId = UUID.randomUUID().toString()
        val deferred = CompletableDeferred<Pair<Int, String>>()
        pending[requestId] = deferred

        mainHandler.post {
            val wv = ensureWebView()
            if (!pageLoaded) {
                wv.loadUrl(AppConstants.Api.MUNI_BASE_URL)
            }
            val jsUrl = JSONObject.quote(url)
            val jsBody = JSONObject.quote(encodedBody)
            val jsId = JSONObject.quote(requestId)
            val script = """
                (function() {
                    fetch($jsUrl, {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Accept': 'application/json, text/javascript, */*; q=0.01',
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: $jsBody
                    }).then(function(r) {
                        return r.text().then(function(t) {
                            window.MuniBridge.onResult($jsId, r.status, t);
                        });
                    }).catch(function(err) {
                        window.MuniBridge.onResult($jsId, 0, String(err));
                    });
                })();
            """.trimIndent()
            wv.evaluateJavascript(script, null)
        }

        return withTimeoutOrNull(15_000L.milliseconds) {
            deferred.await()
        }.also {
            pending.remove(requestId)
        }
    }

    fun reloadSessionPage() {
        mainHandler.post {
            pageLoaded = false
            webView?.clearCache(true)
            webView?.loadUrl(AppConstants.Api.MUNI_BASE_URL)
        }
    }

    private inner class JsBridge {
        @JavascriptInterface
        fun onResult(requestId: String, status: Int, body: String) {
            pending.remove(requestId)?.complete(status to body)
        }
    }
}
