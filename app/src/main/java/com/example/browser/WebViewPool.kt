package com.example.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.createBitmap
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.WebRequestError
import java.util.concurrent.ConcurrentHashMap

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
    val onPageFinished: (tabId: String, url: String, title: String, session: GeckoSession) -> Unit,
    val onAdBlocked: () -> Unit,
    val onMediaDetected: (tabId: String, stream: DetectedMediaStream) -> Unit,
    val onDownloadRequested: (url: String, fileName: String?, mimeType: String?) -> Unit,
    val onDappConnectRequested: (host: String) -> Unit,
    val onChromeWebStoreDetected: (ChromeWebStoreListing?) -> Unit,
    val onScrollDelta: (dy: Float, scrollY: Int) -> Unit,
    val isAdBlockActive: () -> Boolean,
    val isDesktopModeActive: () -> Boolean
)

private data class TabEngineEntry(
    val session: GeckoSession,
    val view: GeckoView,
    val isIncognito: Boolean,
    var currentUrl: String,
    var currentTitle: String,
    var canGoBack: Boolean = false,
    var canGoForward: Boolean = false
)

class WebViewPool(context: Context) {
    private val appContext: Context = context.applicationContext
    private val entries = ConcurrentHashMap<String, TabEngineEntry>()
    private val thumbnails = ConcurrentHashMap<String, Bitmap>()

    companion object {
        @Volatile
        private var sharedRuntime: GeckoRuntime? = null

        fun getOrCreateRuntime(context: Context): GeckoRuntime {
            return sharedRuntime ?: synchronized(this) {
                sharedRuntime ?: GeckoRuntime.getDefault(context.applicationContext).also {
                    sharedRuntime = it
                }
            }
        }

        private val adHostKeywords = listOf(
            "doubleclick.net",
            "googlesyndication.com",
            "googletagmanager.com",
            "google-analytics.com",
            "adservice.google.",
            "pagead2.googlesyndication.com",
            "ads.",
            "adserver",
            "taboola.com",
            "outbrain.com",
            "criteo.com",
            "pubmatic.com",
            "rubiconproject.com",
            "scorecardresearch.com",
            "moatads.com"
        )

        fun isAdOrTrackerUrl(url: String): Boolean {
            val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull().orEmpty()
            if (host.isBlank()) return false
            return adHostKeywords.any { keyword ->
                host == keyword.trimEnd('.') || host.contains(keyword)
            }
        }

        fun parseChromeWebStoreListing(url: String?, pageTitle: String?): ChromeWebStoreListing? {
            if (url.isNullOrBlank()) return null
            val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return null
            val host = uri.host?.lowercase().orEmpty()
            if (!host.contains("chromewebstore.google.com") && !host.contains("chrome.google.com")) {
                return null
            }
            val segments = uri.pathSegments.orEmpty()
            val detailIdx = segments.indexOfFirst { it == "detail" }
            val rawSlugOrId = if (detailIdx >= 0 && detailIdx + 1 < segments.size) {
                segments[detailIdx + 1]
            } else {
                segments.lastOrNull { it.length >= 16 }
            } ?: return null

            val extId = rawSlugOrId.substringAfterLast('-').ifBlank { rawSlugOrId }
            val cleanTitle = pageTitle
                ?.substringBefore(" - Chrome Web Store")
                ?.substringBefore(" — Chrome Web Store")
                ?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals("Chrome Web Store", ignoreCase = true) }
                ?: rawSlugOrId.substringBefore('-').replace('_', ' ').replaceFirstChar { it.uppercase() }

            return ChromeWebStoreListing(
                extensionId = "ext_cws_${extId.take(24)}",
                name = cleanTitle.take(48),
                storeUrl = url
            )
        }
    }

    fun getOrCreate(
        tabId: String,
        initialUrl: String,
        isIncognito: Boolean,
        callbacks: WebViewCallbacks
    ): GeckoView {
        val existing = entries[tabId]
        if (existing != null) {
            attachDelegates(tabId, existing, callbacks)
            if (existing.view.session !== existing.session) {
                existing.view.setSession(existing.session)
            }
            return existing.view
        }

        val runtime = getOrCreateRuntime(appContext)
        val session = GeckoSession(
            GeckoSession.Builder()
                .privateBrowsing(isIncognito)
        )
        val geckoView = GeckoView(appContext).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(AndroidColor.TRANSPARENT)
        }

        session.open(runtime)
        geckoView.setSession(session)

        val entry = TabEngineEntry(
            session = session,
            view = geckoView,
            isIncognito = isIncognito,
            currentUrl = initialUrl,
            currentTitle = initialUrl
        )
        entries[tabId] = entry
        attachDelegates(tabId, entry, callbacks)

        if (initialUrl.isNotBlank()) {
            session.loadUri(initialUrl)
        }
        return geckoView
    }

    private fun attachDelegates(
        tabId: String,
        entry: TabEngineEntry,
        callbacks: WebViewCallbacks
    ) {
        entry.session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                val safeUrl = url.orEmpty()
                entry.currentUrl = safeUrl
                val isSecure = safeUrl.startsWith("https://", ignoreCase = true)
                callbacks.onUrlChanged(tabId, safeUrl, isSecure)
                callbacks.onChromeWebStoreDetected(
                    parseChromeWebStoreListing(safeUrl, entry.currentTitle)
                )
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                entry.canGoBack = canGoBack
                callbacks.onNavStateChanged(tabId, canGoBack, entry.canGoForward)
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                entry.canGoForward = canGoForward
                callbacks.onNavStateChanged(tabId, entry.canGoBack, canGoForward)
            }

            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): org.mozilla.geckoview.GeckoResult<org.mozilla.geckoview.AllowOrDeny>? {
                val reqUrl = request.uri
                if (callbacks.isAdBlockActive() && isAdOrTrackerUrl(reqUrl)) {
                    callbacks.onAdBlocked()
                    return org.mozilla.geckoview.GeckoResult.fromValue(
                        org.mozilla.geckoview.AllowOrDeny.DENY
                    )
                }
                ExtensionBridge.detectMediaFormatFromUrl(reqUrl)?.let { (fmt, quality) ->
                    val title = entry.currentTitle.ifBlank { "Media Stream" }
                    callbacks.onMediaDetected(
                        tabId,
                        DetectedMediaStream(
                            id = "stream_${reqUrl.hashCode()}",
                            url = reqUrl,
                            title = title,
                            format = fmt,
                            qualityLabel = quality
                        )
                    )
                }
                return org.mozilla.geckoview.GeckoResult.fromValue(
                    org.mozilla.geckoview.AllowOrDeny.ALLOW
                )
            }

            override fun onSubframeLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): org.mozilla.geckoview.GeckoResult<org.mozilla.geckoview.AllowOrDeny>? {
                val reqUrl = request.uri
                if (callbacks.isAdBlockActive() && isAdOrTrackerUrl(reqUrl)) {
                    callbacks.onAdBlocked()
                    return org.mozilla.geckoview.GeckoResult.fromValue(
                        org.mozilla.geckoview.AllowOrDeny.DENY
                    )
                }
                return org.mozilla.geckoview.GeckoResult.fromValue(
                    org.mozilla.geckoview.AllowOrDeny.ALLOW
                )
            }

            override fun onLoadError(
                session: GeckoSession,
                uri: String?,
                error: WebRequestError
            ): org.mozilla.geckoview.GeckoResult<String>? {
                callbacks.onProgressChanged(tabId, 100)
                return null
            }
        }

        entry.session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                entry.currentUrl = url
                callbacks.onProgressChanged(tabId, 15)
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                callbacks.onProgressChanged(tabId, 100)
                callbacks.onPageFinished(
                    tabId,
                    entry.currentUrl,
                    entry.currentTitle.ifBlank { entry.currentUrl },
                    session
                )
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                callbacks.onProgressChanged(tabId, progress.coerceIn(0, 100))
            }

            override fun onSecurityChange(
                session: GeckoSession,
                securityInfo: GeckoSession.ProgressDelegate.SecurityInformation
            ) {
                callbacks.onUrlChanged(tabId, entry.currentUrl, securityInfo.isSecure)
            }
        }

        entry.session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                val safeTitle = title.orEmpty()
                entry.currentTitle = safeTitle
                callbacks.onTitleChanged(tabId, safeTitle)
                callbacks.onChromeWebStoreDetected(
                    parseChromeWebStoreListing(entry.currentUrl, safeTitle)
                )
            }

            override fun onExternalResponse(
                session: GeckoSession,
                response: org.mozilla.geckoview.WebResponse
            ) {
                val fileName = response.filename
                    ?: Uri.parse(response.uri).lastPathSegment
                callbacks.onDownloadRequested(
                    response.uri,
                    fileName,
                    response.contentType
                )
            }
        }

        entry.session.scrollDelegate = object : GeckoSession.ScrollDelegate {
            override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                callbacks.onScrollDelta(scrollY.toFloat(), scrollY)
            }
        }
    }

    fun get(tabId: String): GeckoView? = entries[tabId]?.view

    fun getSession(tabId: String): GeckoSession? = entries[tabId]?.session

    fun applyDesktopModeToAll(enabled: Boolean, activeTabId: String? = null) {
        entries.values.forEach { entry ->
            entry.session.settings.userAgentMode = if (enabled) {
                GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
            } else {
                GeckoSessionSettings.USER_AGENT_MODE_MOBILE
            }
        }
        activeTabId?.let { id ->
            entries[id]?.session?.reload()
        }
    }

    fun captureThumbnail(tabId: String) {
        val view = entries[tabId]?.view ?: return
        if (view.width <= 0 || view.height <= 0) return
        runCatching {
            val scale = 0.35f
            val w = (view.width * scale).toInt().coerceAtLeast(1)
            val h = (view.height * scale).toInt().coerceAtLeast(1)
            val bmp = createBitmap(w, h)
            val canvas = Canvas(bmp)
            canvas.scale(scale, scale)
            view.draw(canvas)
            thumbnails[tabId] = bmp
        }
    }

    fun getThumbnail(tabId: String): Bitmap? = thumbnails[tabId]

    fun destroyTab(tabId: String, isIncognito: Boolean) {
        thumbnails.remove(tabId)?.recycle()
        entries.remove(tabId)?.let { entry ->
            runCatching { entry.view.releaseSession() }
            runCatching { entry.session.close() }
        }
        if (isIncognito) {
            runCatching { getOrCreateRuntime(appContext).purgeHistory() }
        }
    }

    fun destroyAll() {
        thumbnails.values.forEach { runCatching { it.recycle() } }
        thumbnails.clear()
        entries.values.forEach { entry ->
            runCatching { entry.view.releaseSession() }
            runCatching { entry.session.close() }
        }
        entries.clear()
    }
}
