package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.graphics.createBitmap

/**
 * Custom WebView subclass emitting vertical scroll deltas for the scroll-responsive
 * Liquid Glass Top Bar condensation animation.
 */
class BeeSurfWebView(context: Context) : WebView(context) {
    var onScrollDelta: ((dy: Int, scrollY: Int) -> Unit)? = null

    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        onScrollDelta?.invoke(t - oldt, t)
    }
}

data class ChromeWebStoreListing(
    val extensionId: String,
    val name: String,
    val storeUrl: String
)

data class WebViewCallbacks(
    val onUrlChanged: (tabId: String, url: String, isSecure: Boolean) -> Unit,
    val onTitleChanged: (tabId: String, title: String) -> Unit,
    val onProgressChanged: (tabId: String, progress: Int) -> Unit,
    val onNavStateChanged: (tabId: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    val onPageFinished: (tabId: String, url: String, title: String, webView: WebView) -> Unit,
    val onAdBlocked: () -> Unit,
    val onMediaDetected: (tabId: String, stream: DetectedMediaStream) -> Unit,
    val onDownloadRequested: (url: String, fileName: String?, mimeType: String) -> Unit,
    val onDappConnectRequested: (host: String) -> Unit,
    val onChromeWebStoreDetected: (ChromeWebStoreListing?) -> Unit,
    val onScrollDelta: (dy: Int, scrollY: Int) -> Unit,
    val isAdBlockActive: () -> Boolean,
    val isDesktopModeActive: () -> Boolean
)

/**
 * Persistent pool of real Android WebViews keyed by tab ID.
 * Supports true Desktop View mode (Desktop Chrome User-Agent + forced 1280px desktop viewport scaling
 * + navigator desktop hints so chromewebstore.google.com & crypto dApps render full desktop UI).
 */
class WebViewPool(private val context: Context) {
    private val pool = LinkedHashMap<String, BeeSurfWebView>()
    private val thumbnails = LinkedHashMap<String, Bitmap>()

    companion object {
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        fun buildDesktopViewportJs(): String = """
            (function() {
                try {
                    var targetW = 1280;
                    var deviceW = Math.max(window.innerWidth || 390, 360);
                    var scale = Math.min(1, Math.max(0.25, deviceW / targetW)).toFixed(3);
                    var meta = document.querySelector('meta[name="viewport"]');
                    if (!meta) {
                        meta = document.createElement('meta');
                        meta.name = 'viewport';
                        (document.head || document.documentElement).appendChild(meta);
                    }
                    meta.setAttribute('content', 'width=' + targetW + ', initial-scale=' + scale + ', minimum-scale=0.25, maximum-scale=5.0, user-scalable=yes');
                    document.documentElement.style.minWidth = targetW + 'px';
                    try {
                        Object.defineProperty(navigator, 'platform', { get: function() { return 'Win32'; }, configurable: true });
                        Object.defineProperty(navigator, 'maxTouchPoints', { get: function() { return 0; }, configurable: true });
                        if (!navigator.userAgentData || navigator.userAgentData.mobile) {
                            Object.defineProperty(navigator, 'userAgentData', {
                                get: function() {
                                    return {
                                        mobile: false,
                                        platform: 'Windows',
                                        brands: [
                                            { brand: 'Chromium', version: '131' },
                                            { brand: 'Google Chrome', version: '131' }
                                        ]
                                    };
                                },
                                configurable: true
                            });
                        }
                    } catch(innerErr) {}
                } catch(e) {}
            })();
        """.trimIndent()

        fun parseChromeWebStoreListing(url: String, pageTitle: String?): ChromeWebStoreListing? {
            val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return null
            val host = uri.host?.lowercase().orEmpty()
            if (!host.contains("chromewebstore.google.com") && !host.contains("chrome.google.com")) return null
            val segments = uri.pathSegments.orEmpty()
            val detailIdx = segments.indexOf("detail")
            if (detailIdx == -1 || detailIdx + 1 >= segments.size) return null
            val extId = segments.last().takeIf { it.length >= 16 } ?: "cws_${url.hashCode().toUInt()}"
            val slug = if (segments.size > detailIdx + 2) segments[detailIdx + 1] else segments[detailIdx + 1]
            val cleanTitle = pageTitle
                ?.substringBefore(" - Chrome Web Store")
                ?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals("Chrome Web Store", ignoreCase = true) }
                ?: slug.replace('-', ' ').split(' ')
                    .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
            return ChromeWebStoreListing(
                extensionId = "cws_$extId",
                name = cleanTitle.take(48),
                storeUrl = url
            )
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreate(
        tabId: String,
        initialUrl: String,
        isIncognito: Boolean,
        callbacks: WebViewCallbacks
    ): BeeSurfWebView {
        pool[tabId]?.let { existing ->
            existing.onScrollDelta = callbacks.onScrollDelta
            applyDesktopSettings(existing, callbacks.isDesktopModeActive(), reload = false)
            return existing
        }

        val webView = BeeSurfWebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            onScrollDelta = callbacks.onScrollDelta

            settings.apply {
                javaScriptEnabled = true
                javaScriptCanOpenWindowsAutomatically = true
                setSupportMultipleWindows(true)
                domStorageEnabled = !isIncognito
                databaseEnabled = !isIncognito
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = true
                displayZoomControls = false
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                if (callbacks.isDesktopModeActive()) {
                    userAgentString = DESKTOP_USER_AGENT
                }
            }

            CookieManager.getInstance().setAcceptCookie(!isIncognito)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, !isIncognito)

            addJavascriptInterface(
                BeeSurfJsBridge(
                    onDappConnect = { host -> callbacks.onDappConnectRequested(host) },
                    onDomMedia = { urls, pageTitle ->
                        urls.forEach { mediaUrl ->
                            val (fmt, qual) = ExtensionBridge.detectMediaFormatFromUrl(mediaUrl)
                                ?: ("MP4" to "Embedded Video")
                            callbacks.onMediaDetected(
                                tabId,
                                DetectedMediaStream(
                                    id = "${tabId}_${mediaUrl.hashCode()}",
                                    url = mediaUrl,
                                    title = pageTitle,
                                    format = fmt,
                                    qualityLabel = qual
                                )
                            )
                        }
                    }
                ),
                ExtensionBridge.JS_BRIDGE_NAME
            )

            setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                val guessed = android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType)
                callbacks.onDownloadRequested(url, guessed, mimeType ?: "application/octet-stream")
            }

            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    val targetView = view ?: return false
                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                    val dummyPopupView = WebView(context).apply {
                        settings.javaScriptEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                popupView: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val popupUrl = request?.url?.toString()
                                if (!popupUrl.isNullOrBlank()) {
                                    val scheme = Uri.parse(popupUrl).scheme?.lowercase()
                                    if (scheme == "http" || scheme == "https") {
                                        targetView.loadUrl(popupUrl)
                                    }
                                }
                                popupView?.destroy()
                                return true
                            }
                        }
                    }
                    transport.webView = dummyPopupView
                    resultMsg.sendToTarget()
                    return true
                }

                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    callbacks.onProgressChanged(tabId, newProgress)
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        callbacks.onTitleChanged(tabId, title)
                        val currentUrl = view?.url.orEmpty()
                        callbacks.onChromeWebStoreDetected(parseChromeWebStoreListing(currentUrl, title))
                    }
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase()
                    return scheme != "http" && scheme != "https"
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val urlStr = request?.url?.toString() ?: return null
                    if (callbacks.isAdBlockActive() && AdBlockerFilter.isAdOrTracker(urlStr)) {
                        callbacks.onAdBlocked()
                        return AdBlockerFilter.emptyBlockedResponse()
                    }
                    ExtensionBridge.detectMediaFormatFromUrl(urlStr)?.let { (fmt, quality) ->
                        val host = runCatching { Uri.parse(urlStr).host }.getOrNull() ?: "Stream"
                        callbacks.onMediaDetected(
                            tabId,
                            DetectedMediaStream(
                                id = "${tabId}_${urlStr.hashCode()}",
                                url = urlStr,
                                title = "$host media",
                                format = fmt,
                                qualityLabel = quality
                            )
                        )
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageCommitVisible(view: WebView?, url: String?) {
                    super.onPageCommitVisible(view, url)
                    if (view != null && callbacks.isDesktopModeActive()) {
                        view.evaluateJavascript(buildDesktopViewportJs(), null)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val finalUrl = url ?: return
                    val finalTitle = view?.title?.takeIf { it.isNotBlank() }
                        ?: Uri.parse(finalUrl).host
                        ?: finalUrl
                    if (view != null && callbacks.isDesktopModeActive()) {
                        view.evaluateJavascript(buildDesktopViewportJs(), null)
                    }
                    callbacks.onUrlChanged(tabId, finalUrl, finalUrl.startsWith("https://"))
                    callbacks.onTitleChanged(tabId, finalTitle)
                    callbacks.onChromeWebStoreDetected(parseChromeWebStoreListing(finalUrl, finalTitle))
                    callbacks.onNavStateChanged(
                        tabId,
                        view?.canGoBack() == true,
                        view?.canGoForward() == true
                    )
                    if (view != null) {
                        callbacks.onPageFinished(tabId, finalUrl, finalTitle, view)
                    }
                }
            }

            if (initialUrl.isNotBlank()) {
                loadUrl(initialUrl)
            }
        }

        pool[tabId] = webView
        return webView
    }

    fun get(tabId: String): BeeSurfWebView? = pool[tabId]

    fun getThumbnail(tabId: String): Bitmap? = thumbnails[tabId]

    fun captureThumbnail(tabId: String) {
        val wv = pool[tabId] ?: return
        if (wv.width <= 0 || wv.height <= 0) return
        runCatching {
            val scale = 0.25f
            val targetW = (wv.width * scale).toInt().coerceIn(120, 420)
            val targetH = (wv.height * scale).toInt().coerceIn(160, 560)
            val bitmap = createBitmap(targetW, targetH)
            val canvas = Canvas(bitmap)
            canvas.scale(targetW.toFloat() / wv.width, targetH.toFloat() / wv.height)
            wv.draw(canvas)
            thumbnails[tabId] = bitmap
        }
    }

    fun applyDesktopSettings(webView: WebView, desktopMode: Boolean, reload: Boolean) {
        val targetUa = if (desktopMode) DESKTOP_USER_AGENT else WebSettings.getDefaultUserAgent(context)
        val uaChanged = webView.settings.userAgentString != targetUa
        webView.settings.userAgentString = targetUa
        webView.settings.useWideViewPort = true
        webView.settings.loadWithOverviewMode = true
        webView.settings.setSupportZoom(true)
        if (desktopMode) {
            val widthPx = webView.width.takeIf { it > 0 } ?: context.resources.displayMetrics.widthPixels
            val initialScalePct = ((widthPx.toFloat() / 1280f) * 100f).toInt().coerceIn(25, 100)
            webView.setInitialScale(initialScalePct)
        } else {
            webView.setInitialScale(0)
        }
        if (reload && (uaChanged || desktopMode)) {
            webView.reload()
        } else if (reload) {
            webView.reload()
        }
    }

    fun applyDesktopModeToAll(desktopMode: Boolean, activeTabId: String? = null) {
        pool.forEach { (id, wv) ->
            applyDesktopSettings(wv, desktopMode, reload = (id == activeTabId || activeTabId == null))
        }
    }

    fun destroyTab(tabId: String, isIncognito: Boolean) {
        thumbnails.remove(tabId)
        pool.remove(tabId)?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            if (isIncognito) {
                wv.clearHistory()
                wv.clearCache(true)
                wv.clearFormData()
            }
            wv.destroy()
        }
    }

    fun destroyAll() {
        thumbnails.clear()
        pool.values.forEach { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.destroy()
        }
        pool.clear()
    }
}
