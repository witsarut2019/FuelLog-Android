package com.fuellog.app.ui.components

import android.content.Context
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream

/**
 * Security-hardened HTTPS asset loader for WebView maps.
 * Serves bundled assets/leaflet.js & assets/leaflet.css over https://appassets.androidplatform.net/
 * so WebView runs on a real HTTPS origin with allowFileAccess = false and MIXED_CONTENT_NEVER_ALLOW.
 */
object MapWebViewHelper {
    const val BASE_URL = "https://appassets.androidplatform.net/"
    private const val ASSET_HOST = "appassets.androidplatform.net"

    fun configureSecureMapWebView(
        webView: WebView,
        context: Context,
        onPageReady: (WebView) -> Unit = {}
    ) {
        webView.layoutParams = android.view.ViewGroup.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT
        )
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            loadWithOverviewMode = true
            useWideViewPort = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36 FuelLog/1.0"
        }
        webView.setBackgroundColor(android.graphics.Color.parseColor("#E5E7EB"))
        webView.setOnTouchListener { v, event ->
            if (event.action == android.view.MotionEvent.ACTION_DOWN ||
                event.action == android.view.MotionEvent.ACTION_MOVE
            ) {
                v.parent?.requestDisallowInterceptTouchEvent(true)
            }
            false
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                // Block all external navigation from inside map WebViews
                return true
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val uri = request?.url ?: return null
                if (uri.scheme == "https" && uri.host == ASSET_HOST) {
                    val path = uri.path?.removePrefix("/")?.removePrefix("assets/") ?: return null
                    if (path == "leaflet.js" || path == "leaflet.css") {
                        return runCatching {
                            val mime = if (path.endsWith(".js")) "application/javascript" else "text/css"
                            val bytes = context.assets.open(path).use { it.readBytes() }
                            WebResourceResponse(mime, "UTF-8", ByteArrayInputStream(bytes))
                        }.getOrNull()
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (view != null) onPageReady(view)
            }
        }
        webView.webChromeClient = android.webkit.WebChromeClient()
    }
}
