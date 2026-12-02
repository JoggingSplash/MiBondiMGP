package com.mibondimgp.app.ui.components

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mibondimgp.app.core.AppConstants
import com.mibondimgp.app.data.model.BusLine
import com.mibondimgp.app.ui.theme.MgpColors
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

// Diálogo con WebView ante Cloudflare (cuando el servidor responde HTTP 403)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CloudflareWebViewDialog(
    onDismiss: () -> Unit,
    onSessionReady: (userAgent: String, extractedLines: List<BusLine>) -> Unit
) {
    var currentUserAgent by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf(AppConstants.Messages.CLOUDFLARE_LOADING) }
    var extractedLines by remember { mutableStateOf<List<BusLine>>(emptyList()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MgpColors.OceanSurface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppConstants.Messages.CLOUDFLARE_DIALOG_TITLE,
                            style = MaterialTheme.typography.titleMedium,
                            color = MgpColors.TextPrimary
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MgpColors.TextSecondary
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(AppConstants.Messages.CLOUDFLARE_CLOSE, color = MgpColors.TextSecondary)
                    }
                }

                var webViewRef: WebView? = null
                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    factory = { context ->
                        WebView(context).apply {
                            webViewRef = this
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.cacheMode = WebSettings.LOAD_NO_CACHE
                            clearCache(true)
                            currentUserAgent = settings.userAgentString
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    CookieManager.getInstance().flush()
                                    val cookies = CookieManager.getInstance()
                                        .getCookie(AppConstants.Api.MUNI_BASE_URL)
                                        .orEmpty()
                                    statusText = if (
                                        cookies.contains(AppConstants.Api.COOKIE_CF_CLEARANCE) ||
                                        cookies.contains(AppConstants.Api.COOKIE_PHP_SESSION)
                                    ) {
                                        AppConstants.Messages.CLOUDFLARE_READY
                                    } else {
                                        AppConstants.Messages.CLOUDFLARE_PROMPT
                                    }
                                    view?.evaluateJavascript(
                                        """
                                        (function() {
                                            var out = [];
                                            var sels = document.querySelectorAll('select');
                                            for (var s = 0; s < sels.length; s++) {
                                                var opts = sels[s].options;
                                                if (opts.length > 5) {
                                                    for (var i = 0; i < opts.length; i++) {
                                                        var v = (opts[i].value || '').trim();
                                                        var t = (opts[i].text || '').trim();
                                                        if (v && t && v !== '0' && v !== '-1' && !t.toLowerCase().includes('seleccione')) {
                                                            out.push({code: v, name: t});
                                                        }
                                                    }
                                                    if (out.length > 0) break;
                                                }
                                            }
                                            return JSON.stringify(out);
                                        })();
                                        """.trimIndent()
                                    ) { rawJson ->
                                        val parsed = parseDomLines(rawJson)
                                        if (parsed.isNotEmpty()) {
                                            extractedLines = parsed
                                        }
                                    }
                                }
                            }
                            loadUrl(AppConstants.Api.MUNI_BASE_URL)
                        }
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            CookieManager.getInstance().removeAllCookies(null)
                            CookieManager.getInstance().flush()
                            statusText = AppConstants.Messages.CLOUDFLARE_LOADING
                            webViewRef?.clearCache(true)
                            webViewRef?.loadUrl(AppConstants.Api.MUNI_BASE_URL)
                        }
                    ) {
                        Text("Recargar sesión", color = MgpColors.AtlanticCyan)
                    }
                    Button(
                        onClick = {
                            CookieManager.getInstance().flush()
                            onSessionReady(currentUserAgent, extractedLines)
                        }
                    ) {
                        Text(AppConstants.Messages.CLOUDFLARE_DONE)
                    }
                }
            }
        }
    }
}

private fun parseDomLines(rawJson: String?): List<BusLine> {
    if (rawJson.isNullOrBlank() || rawJson == "null") return emptyList()
    return runCatching {
        val unquoted = Json.parseToJsonElement(rawJson).jsonPrimitive.content
        val arr = Json.parseToJsonElement(unquoted).jsonArray
        val palette = AppConstants.Defaults.BRANCH_PALETTE
        arr.mapIndexedNotNull { idx, el ->
            val obj = el.jsonObject
            val code = obj["code"]?.jsonPrimitive?.content ?: return@mapIndexedNotNull null
            val name = obj["name"]?.jsonPrimitive?.content ?: code
            BusLine(
                code = code,
                name = name,
                company = AppConstants.Defaults.FALLBACK_COMPANY,
                colorHex = palette[idx % palette.size]
            )
        }
    }.getOrDefault(emptyList())
}
