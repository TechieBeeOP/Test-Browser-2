package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.ChromeWebStoreListing
import com.example.browser.DetectedMediaStream
import com.example.browser.ExtensionBridge
import com.example.browser.WebViewCallbacks
import com.example.browser.WebViewPool
import com.example.data.local.BeeSurfDatabase
import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserPreferences
import com.example.data.local.DohProvider
import com.example.data.local.DownloadEntity
import com.example.data.local.ExtensionEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.TabEntity
import com.example.data.local.ThemeMode
import com.example.data.local.WalletAssetEntity
import com.example.data.local.WalletTxEntity
import com.example.data.local.WallpaperMode
import com.example.data.local.seedInitialBrowserData
import com.example.data.remote.CastDevice
import com.example.data.remote.CastDiscoveryManager
import com.example.data.remote.DownloadEngine
import com.example.data.remote.MarketQuote
import com.example.data.remote.NetworkRepository
import com.example.data.remote.ScenicWallpaper
import com.example.data.remote.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.UUID
import java.util.zip.ZipInputStream

enum class MainDestination {
    HOME,
    BROWSER,
    TABS
}

enum class ToolOverlay {
    NONE,
    QUICK_ACTIONS,
    BROWSER_MENU,
    APPS_TOOLS,
    EXTENSIONS_POPOVER,
    EXTENSIONS,
    BOOKMARKS,
    EDIT_HOME_LAYOUT,
    WALLET,
    DOWNLOADS,
    VIDEO_GRABBER,
    CAST_PICKER,
    SETTINGS,
    PROFILE,
    WALLPAPER_STUDIO,
    ADD_SPEED_DIAL
}

data class BrowserTabUi(
    val id: String,
    val title: String,
    val url: String,
    val isIncognito: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 100,
    val isSecure: Boolean = true,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val lastActiveAtMs: Long = System.currentTimeMillis()
)

data class SnackbarEvent(
    val id: String = UUID.randomUUID().toString(),
    val message: String,
    val actionLabel: String? = null,
    val bookmarkIdToPin: String? = null
)

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    val database: BeeSurfDatabase = BeeSurfDatabase.getInstance(application)
    val prefsRepo: PreferencesRepository = PreferencesRepository(application)
    val networkRepo: NetworkRepository = NetworkRepository()
    val downloadEngine: DownloadEngine = DownloadEngine(application, database.downloadDao())
    val castManager: CastDiscoveryManager = CastDiscoveryManager(application)
    val webViewPool: WebViewPool = WebViewPool(application)

    val walletAddress: String = "0x71C9F84A3B2e60D4c81E52A09B3f4D68c1B9E204"

    val preferences: StateFlow<BrowserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, BrowserPreferences())

    val bookmarks: StateFlow<List<BookmarkEntity>> = database.bookmarkDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = database.historyDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = database.downloadDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val extensions: StateFlow<List<ExtensionEntity>> = database.extensionDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val walletAssets: StateFlow<List<WalletAssetEntity>> = database.walletDao().observeAssets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val walletTransactions: StateFlow<List<WalletTxEntity>> = database.walletDao().observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val castDevices: StateFlow<List<CastDevice>> = castManager.devices
    val isCastScanning: StateFlow<Boolean> = castManager.isScanning
    val connectedCastDevice: StateFlow<CastDevice?> = castManager.connectedDevice

    private val _destination = MutableStateFlow(MainDestination.HOME)
    val destination: StateFlow<MainDestination> = _destination.asStateFlow()

    private val _activeOverlay = MutableStateFlow(ToolOverlay.NONE)
    val activeOverlay: StateFlow<ToolOverlay> = _activeOverlay.asStateFlow()

    private val _tabs = MutableStateFlow<List<BrowserTabUi>>(emptyList())
    val tabs: StateFlow<List<BrowserTabUi>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    private val _tabManagerIncognitoMode = MutableStateFlow(false)
    val tabManagerIncognitoMode: StateFlow<Boolean> = _tabManagerIncognitoMode.asStateFlow()

    private val _isTopBarCondensed = MutableStateFlow(false)
    val isTopBarCondensed: StateFlow<Boolean> = _isTopBarCondensed.asStateFlow()

    private val _focusSearchBarSignal = MutableStateFlow(0)
    val focusSearchBarSignal: StateFlow<Int> = _focusSearchBarSignal.asStateFlow()

    private val _detectedStreams = MutableStateFlow>>(emptyMap())
    val detectedStreams: StateFlow>> = _detectedStreams.asStateFlow()

    private val _connectedDapps = MutableStateFlow<Set<String>>(setOf("app.uniswap.org"))
    val connectedDapps: StateFlow<Set<String>> = _connectedDapps.asStateFlow()

    private val _pendingDappRequest = MutableStateFlow<String?>(null)
    val pendingDappRequest: StateFlow<String?> = _pendingDappRequest.asStateFlow()

    private val _detectedCwsListing = MutableStateFlow<ChromeWebStoreListing?>(null)
    val detectedCwsListing: StateFlow<ChromeWebStoreListing?> = _detectedCwsListing.asStateFlow()

    private val _isWalletUnlocked = MutableStateFlow(true)
    val isWalletUnlocked: StateFlow<Boolean> = _isWalletUnlocked.asStateFlow()

    private val _marketQuotes = MutableStateFlow(NetworkRepository.defaultMarketQuotes())
    val marketQuotes: StateFlow<List<MarketQuote>> = _marketQuotes.asStateFlow()

    private val _weather = MutableStateFlow(NetworkRepository.fallbackWeather("San Francisco"))
    val weather: StateFlow<WeatherSnapshot> = _weather.asStateFlow()

    private val _bingWallpapers = MutableStateFlow<List<ScenicWallpaper>>(emptyList())
    val bingWallpapers: StateFlow<List<ScenicWallpaper>> = _bingWallpapers.asStateFlow()

    private val _dohLatencyMs = MutableStateFlow<Long?>(null)
    val dohLatencyMs: StateFlow<Long?> = _dohLatencyMs.asStateFlow()

    private val _snackbarEvent = MutableStateFlow<SnackbarEvent?>(null)
    val snackbarEvent: StateFlow<SnackbarEvent?> = _snackbarEvent.asStateFlow()

    var onBookmarkMutated: ((BookmarkEntity) -> Unit)? = null
    var onHistoryRecorded: ((HistoryEntity) -> Unit)? = null
    var onPreferencesMutated: ((BrowserPreferences) -> Unit)? = null

    init {
        viewModelScope.launch {
            seedInitialBrowserData(database)
            restoreSavedNormalTabs()
            val initialPrefs = prefsRepo.preferencesFlow.first()
            downloadEngine.activeSubfolder = initialPrefs.downloadDirectoryLabel
            downloadEngine.customTreeUri = initialPrefs.downloadTreeUri
            refreshMarketQuotes()
            refreshWeather(initialPrefs.weatherCity)
            refreshBingWallpapers(rotateIfDue = true)
        }
    }

    private fun streamPriorityRank(format: String): Int = when (format.uppercase()) {
        "MP4" -> 1
        "WEBM" -> 2
        "MKV" -> 3
        "HLS" -> 4
        "DASH" -> 5
        "AUDIO" -> 6
        else -> 9
    }

    private suspend fun restoreSavedNormalTabs() {
        val saved = database.tabDao().getNormalTabsOnce()
        if (saved.isNotEmpty()) {
            _tabs.value = saved.map {
                BrowserTabUi(
                    id = it.id,
                    title = it.title,
                    url = it.url,
                    isIncognito = false,
                    isSecure = it.url.startsWith("https://"),
                    lastActiveAtMs = it.lastActiveAtMs
                )
            }
            _activeTabId.value = saved.first().id
        }
    }

    fun webViewCallbacks(): WebViewCallbacks = WebViewCallbacks(
        onUrlChanged = { tabId, url, isSecure ->
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) it.copy(url = url, isSecure = isSecure) else it
                }
            }
            persistNormalTab(tabId)
        },
        onTitleChanged = { tabId, title ->
            _tabs.update { list ->
                list.map { if (it.id == tabId) it.copy(title = title) else it }
            }
            persistNormalTab(tabId)
        },
        onProgressChanged = { tabId, progress ->
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) it.copy(progress = progress, isLoading = progress in 1..99)
                    else it
                }
            }
        },
        onNavStateChanged = { tabId, canGoBack, canGoForward ->
            _tabs.update { list ->
                list.map {
                    if (it.id == tabId) it.copy(canGoBack = canGoBack, canGoForward = canGoForward)
                    else it
                }
            }
        },
        onPageFinished = { tabId, url, title, webView ->
            val currentTab = _tabs.value.firstOrNull { it.id == tabId }
            if (currentTab != null && !currentTab.isIncognito && url.startsWith("http")) {
                recordHistory(title, url)
            }
            val p = preferences.value
            ExtensionBridge.applyExtensionsToWebView(
                webView = webView,
                extensions = extensions.value,
                walletAddress = walletAddress,
                activeNetwork = p.walletActiveNetwork,
                darkReaderBrightness = p.darkReaderBrightness,
                darkReaderContrast = p.darkReaderContrast
            )
            ExtensionBridge.scanDomForMedia(webView)
            webViewPool.captureThumbnail(tabId)
        },
        onAdBlocked = {
            viewModelScope.launch { prefsRepo.incrementBlockedCount(1L) }
        },
        onMediaDetected = { tabId, stream ->
            if (ExtensionBridge.isLikelyJunkMediaUrl(stream.url)) return@WebViewCallbacks
            _detectedStreams.update { map ->
                val list = map[tabId].orEmpty()
                if (list.any { it.url == stream.url }) map
                else {
                    val ranked = (list + stream)
                        .sortedBy { streamPriorityRank(it.format) }
                        .take(12)
                    map + (tabId to ranked)
                }
            }
        },
        onDownloadRequested = { url, fileName, mimeType ->
            if (ExtensionBridge.isLikelyJunkMediaUrl(url)) return@WebViewCallbacks
            downloadEngine.enqueue(url, fileName, mimeType)
            showMessage("Downloading ${fileName ?: "file"}...")
        },
        onDappConnectRequested = { host ->
            if (host !in _connectedDapps.value) {
                _pendingDappRequest.value = host
            }
        },
        onChromeWebStoreDetected = { listing ->
            _detectedCwsListing.value = listing
        },
        onScrollDelta = { dy, scrollY ->
            if (scrollY < 48) {
                _isTopBarCondensed.value = false
            } else if (dy > 18) {
                _isTopBarCondensed.value = true
            } else if (dy < -14) {
                _isTopBarCondensed.value = false
            }
        },
        isAdBlockActive = {
            preferences.value.adBlockEnabled ||
                extensions.value.any { it.id == "ext_adguard" && it.isInstalled && it.isEnabled }
        },
        isDesktopModeActive = { preferences.value.desktopModeEnabled }
    )

    fun activeTab(): BrowserTabUi? =
        _tabs.value.firstOrNull { it.id == _activeTabId.value }

    fun normalizeInputToUrl(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return "https://www.google.com"
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        val looksLikeDomain = !trimmed.contains(" ") &&
            (Patterns.WEB_URL.matcher(trimmed).matches() || trimmed.contains("."))
        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            "https://www.google.com/search?q=$encoded"
        }
    }

    fun openUrl(rawInput: String, openInNewTab: Boolean = false, incognito: Boolean = false) {
        val targetUrl = normalizeInputToUrl(rawInput)
        val current = activeTab()
        _isTopBarCondensed.value = false
        _activeOverlay.value = ToolOverlay.NONE
        _detectedCwsListing.value = WebViewPool.parseChromeWebStoreListing(targetUrl, null)

        if (openInNewTab || current == null || (incognito && !current.isIncognito)) {
            val newId = "tab_${UUID.randomUUID().toString().take(8)}"
            val host = runCatching { Uri.parse(targetUrl).host }.getOrNull() ?: "New Tab"
            val newTab = BrowserTabUi(
                id = newId,
                title = host,
                url = targetUrl,
                isIncognito = incognito,
                isLoading = true,
                progress = 15,
                isSecure = targetUrl.startsWith("https://"),
                lastActiveAtMs = System.currentTimeMillis()
            )
            _tabs.update { listOf(newTab) + it }
            _activeTabId.value = newId
            _destination.value = MainDestination.BROWSER
            persistNormalTab(newId)
        } else {
            _tabs.update { list ->
                list.map {
                    if (it.id == current.id) {
                        it.copy(
                            url = targetUrl,
                            isLoading = true,
                            progress = 15,
                            isSecure = targetUrl.startsWith("https://"),
                            lastActiveAtMs = System.currentTimeMillis()
                        )
                    } else it
                }
            }
            _detectedStreams.update { it - current.id }
            webViewPool.get(current.id)?.loadUrl(targetUrl)
            _destination.value = MainDestination.BROWSER
            persistNormalTab(current.id)
        }
    }

    fun openChromeWebStoreInDesktopMode() {
        viewModelScope.launch {
            if (!preferences.value.desktopModeEnabled) {
                prefsRepo.setDesktopModeEnabled(true)
                webViewPool.applyDesktopModeToAll(true, _activeTabId.value)
            }
            openUrl("https://chromewebstore.google.com/", openInNewTab = true)
            showMessage("Opened Chrome Web Store in 1280px Desktop View")
        }
    }

    fun createNewTab(incognito: Boolean = _tabManagerIncognitoMode.value) {
        _activeTabId.value?.let { webViewPool.captureThumbnail(it) }
        val newId = "tab_${UUID.randomUUID().toString().take(8)}"
        val startUrl = if (incognito) "https://duckduckgo.com" else "https://www.google.com"
        val newTab = BrowserTabUi(
            id = newId,
            title = if (incognito) "Private Tab" else "New Tab",
            url = startUrl,
            isIncognito = incognito,
            isLoading = true,
            progress = 15,
            isSecure = true,
            lastActiveAtMs = System.currentTimeMillis()
        )
        _tabs.update { listOf(newTab) + it }
        _activeTabId.value = newId
        _activeOverlay.value = ToolOverlay.NONE
        _isTopBarCondensed.value = false
        _destination.value = MainDestination.BROWSER
        persistNormalTab(newId)
    }

    fun selectTab(tabId: String) {
        _activeTabId.value?.let { webViewPool.captureThumbnail(it) }
        _activeTabId.value = tabId
        _isTopBarCondensed.value = false
        _destination.value = MainDestination.BROWSER
        _activeOverlay.value = ToolOverlay.NONE
        val tab = _tabs.value.firstOrNull { it.id == tabId }
        _detectedCwsListing.value = tab?.let { WebViewPool.parseChromeWebStoreListing(it.url, it.title) }
    }

    fun closeTab(tabId: String) {
        val target = _tabs.value.firstOrNull { it.id == tabId } ?: return
        webViewPool.destroyTab(tabId, target.isIncognito)
        _detectedStreams.update { it - tabId }
        val remaining = _tabs.value.filterNot { it.id == tabId }
        _tabs.value = remaining
        if (!target.isIncognito) {
            viewModelScope.launch { database.tabDao().deleteById(tabId) }
        }
        if (_activeTabId.value == tabId) {
            _activeTabId.value = remaining.firstOrNull()?.id
            if (remaining.isEmpty() && _destination.value == MainDestination.BROWSER) {
                _destination.value = MainDestination.HOME
            }
        }
    }

    fun closeAllTabs(incognitoOnly: Boolean) {
        val toClose = _tabs.value.filter { it.isIncognito == incognitoOnly }
        toClose.forEach { tab ->
            webViewPool.destroyTab(tab.id, tab.isIncognito)
            _detectedStreams.update { it - tab.id }
        }
        val remaining = _tabs.value.filterNot { it.isIncognito == incognitoOnly }
        _tabs.value = remaining
        if (!incognitoOnly) {
            viewModelScope.launch { database.tabDao().deleteAllNormal() }
        }
        if (_activeTabId.value !in remaining.map { it.id }) {
            _activeTabId.value = remaining.firstOrNull()?.id
        }
        showMessage(if (incognitoOnly) "Closed all private tabs" else "Closed all normal tabs")
    }

    fun setTabManagerIncognitoMode(incognito: Boolean) {
        _tabManagerIncognitoMode.value = incognito
    }

    fun navigateTo(dest: MainDestination) {
        if (_destination.value == MainDestination.BROWSER) {
            _activeTabId.value?.let { webViewPool.captureThumbnail(it) }
        }
        _destination.value = dest
        _activeOverlay.value = ToolOverlay.NONE
        if (dest == MainDestination.HOME) {
            _isTopBarCondensed.value = false
        }
    }

    fun openOverlay(overlay: ToolOverlay) {
        if (overlay == ToolOverlay.CAST_PICKER) {
            castManager.startDiscovery()
        } else if (overlay == ToolOverlay.VIDEO_GRABBER) {
            _activeTabId.value?.let { tabId ->
                webViewPool.get(tabId)?.let { ExtensionBridge.scanDomForMedia(it) }
            }
        }
        _activeOverlay.value = overlay
    }

    fun dismissOverlay() {
        if (_activeOverlay.value == ToolOverlay.CAST_PICKER) {
            castManager.stopDiscovery()
        }
        _activeOverlay.value = ToolOverlay.NONE
    }

    fun triggerSearchFocus() {
        _activeOverlay.value = ToolOverlay.NONE
        _isTopBarCondensed.value = false
        if (_destination.value == MainDestination.TABS) {
            _destination.value = MainDestination.HOME
        }
        _focusSearchBarSignal.update { it + 1 }
    }

    fun reloadOrStopActiveTab() {
        val tab = activeTab() ?: return
        val wv = webViewPool.get(tab.id) ?: return
        if (tab.isLoading) wv.stopLoading() else wv.reload()
    }

    fun goBackActiveTab(): Boolean {
        val tab = activeTab() ?: return false
        val wv = webViewPool.get(tab.id) ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun goForwardActiveTab() {
        val tab = activeTab() ?: return
        webViewPool.get(tab.id)?.takeIf { it.canGoForward() }?.goForward()
    }

    private fun persistNormalTab(tabId: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (tab.isIncognito) return
        viewModelScope.launch {
            database.tabDao().upsert(
                TabEntity(
                    id = tab.id,
                    title = tab.title,
                    url = tab.url,
                    isIncognito = false,
                    lastActiveAtMs = tab.lastActiveAtMs
                )
            )
        }
    }

    private fun recordHistory(title: String, url: String) {
        viewModelScope.launch {
            val entry = HistoryEntity(
                id = "hist_${System.currentTimeMillis()}_${url.hashCode().toUInt()}",
                title = title.take(200),
                url = url.take(2048),
                visitedAtMs = System.currentTimeMillis()
            )
            database.historyDao().upsert(entry)
            onHistoryRecorded?.invoke(entry)
        }
    }

    private fun canonicalUrl(raw: String): String =
        raw.trim().lowercase().removeSuffix("/")

    fun findBookmarkForUrl(url: String): BookmarkEntity? {
        val key = canonicalUrl(url)
        return bookmarks.value.firstOrNull { canonicalUrl(it.url) == key }
    }

    fun toggleBookmarkForPage(title: String, url: String, folder: String = "Favorites") {
        val existing = findBookmarkForUrl(url)
        viewModelScope.launch {
            if (existing != null) {
                database.bookmarkDao().deleteById(existing.id)
                showMessage("Removed ${existing.title} from Bookmarks")
            } else {
                val cleanUrl = normalizeInputToUrl(url)
                val cleanTitle = title.trim().ifBlank {
                    runCatching { Uri.parse(cleanUrl).host?.removePrefix("www.") }.getOrNull() ?: "Site"
                }
                val id = "bm_${UUID.randomUUID().toString().take(8)}"
                val entity = BookmarkEntity(
                    id = id,
                    title = cleanTitle.take(120),
                    url = cleanUrl.take(2048),
                    accentHex = "#2563EB",
                    position = bookmarks.value.size,
                    isSpeedDial = false,
                    updatedAtMs = System.currentTimeMillis(),
                    folder = folder
                )
                database.bookmarkDao().upsert(entity)
                onBookmarkMutated?.invoke(entity)
                _snackbarEvent.value = SnackbarEvent(
                    message = "Bookmarked $cleanTitle",
                    actionLabel = "Pin to Speed Dial",
                    bookmarkIdToPin = id
                )
            }
        }
    }

    fun pinBookmarkToSpeedDial(bookmarkId: String) {
        viewModelScope.launch {
            val target = database.bookmarkDao().getAllOnce().firstOrNull { it.id == bookmarkId }
                ?: return@launch
            val updated = target.copy(isSpeedDial = true, updatedAtMs = System.currentTimeMillis())
            database.bookmarkDao().upsert(updated)
            onBookmarkMutated?.invoke(updated)
            showMessage("Pinned ${target.title} to Home Speed Dial")
        }
    }

    fun addBookmark(
        title: String,
        url: String,
        accentHex: String = "#F59E0B",
        isSpeedDial: Boolean = true,
        folder: String = "Favorites"
    ) {
        val cleanUrl = normalizeInputToUrl(url)
        val cleanTitle = title.trim().ifBlank {
            runCatching { Uri.parse(cleanUrl).host?.removePrefix("www.") }.getOrNull() ?: "Site"
        }
        viewModelScope.launch {
            val entity = BookmarkEntity(
                id = "bm_${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle.take(120),
                url = cleanUrl.take(2048),
                accentHex = accentHex,
                position = bookmarks.value.size,
                isSpeedDial = isSpeedDial,
                updatedAtMs = System.currentTimeMillis(),
                folder = folder.trim().ifBlank { "General" }
            )
            database.bookmarkDao().upsert(entity)
            onBookmarkMutated?.invoke(entity)
            showMessage(if (isSpeedDial) "Added $cleanTitle to Speed Dial" else "Saved $cleanTitle to Bookmarks")
        }
    }

    fun updateBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            val clean = bookmark.copy(
                title = bookmark.title.trim().ifBlank { "Bookmark" }.take(120),
                url = normalizeInputToUrl(bookmark.url).take(2048),
                folder = bookmark.folder.trim().ifBlank { "General" },
                updatedAtMs = System.currentTimeMillis()
            )
            database.bookmarkDao().upsert(clean)
            onBookmarkMutated?.invoke(clean)
            showMessage("Updated ${clean.title}")
        }
    }

    fun removeBookmark(id: String) {
        viewModelScope.launch {
            database.bookmarkDao().deleteById(id)
            showMessage("Bookmark removed")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            database.historyDao().clearAll()
            showMessage("Browsing history cleared")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
            notifyPreferencesChanged()
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDarkMode(enabled)
            notifyPreferencesChanged()
        }
    }

    fun cycleThemeMode() {
        val next = when (preferences.value.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.DAY
            ThemeMode.DAY -> ThemeMode.NIGHT
            ThemeMode.NIGHT -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
        showMessage("Theme: ${next.label} Liquid Glass")
    }

    fun setGlassTranslucency(translucency: Float) {
        viewModelScope.launch {
            prefsRepo.setGlassTranslucency(translucency)
        }
    }

    fun setGlassBlurDp(blurDp: Float) {
        viewModelScope.launch {
            prefsRepo.setGlassBlurDp(blurDp)
        }
    }

    fun setAdBlockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAdBlockEnabled(enabled)
            val adguard = extensions.value.firstOrNull { it.id == "ext_adguard" }
            if (adguard != null && adguard.isEnabled != enabled) {
                database.extensionDao().update(adguard.copy(isEnabled = enabled))
            }
            notifyPreferencesChanged()
        }
    }

    fun resetBlockedCounter() {
        viewModelScope.launch {
            prefsRepo.resetBlockedCount()
            showMessage("Tracker counter reset")
        }
    }

    fun setDohEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDohEnabled(enabled)
            notifyPreferencesChanged()
            if (enabled) testDohConnection()
        }
    }

    fun setDohProvider(provider: DohProvider) {
        viewModelScope.launch {
            prefsRepo.setDohProvider(provider)
            notifyPreferencesChanged()
            if (preferences.value.dohEnabled) testDohConnection()
        }
    }

    fun testDohConnection() {
        viewModelScope.launch {
            val provider = preferences.value.dohProvider
            networkRepo.testDohLatencyMs(provider)
                .onSuccess { ms -> _dohLatencyMs.value = ms }
                .onFailure { _dohLatencyMs.value = null }
        }
    }

    fun setDesktopModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDesktopModeEnabled(enabled)
            webViewPool.applyDesktopModeToAll(enabled, activeTabId = _activeTabId.value)
            notifyPreferencesChanged()
            showMessage(if (enabled) "Desktop View (1280px) active" else "Mobile View active")
        }
    }

    fun setHomeModuleVisibility(
        showSpeedDial: Boolean? = null,
        showWidgets: Boolean? = null,
        showHistory: Boolean? = null,
        showMarket: Boolean? = null,
        showClockCalendarWeather: Boolean? = null,
        showPrivacySyncCard: Boolean? = null
    ) {
        viewModelScope.launch {
            prefsRepo.setHomeModuleVisibility(
                showSpeedDial = showSpeedDial,
                showWidgets = showWidgets,
                showHistory = showHistory,
                showMarket = showMarket,
                showClockCalendarWeather = showClockCalendarWeather,
                showPrivacySyncCard = showPrivacySyncCard
            )
            notifyPreferencesChanged()
        }
    }

    fun setWeatherCity(city: String) {
        viewModelScope.launch {
            val clean = city.trim().ifBlank { "San Francisco" }
            prefsRepo.setWeatherCity(clean)
            refreshWeather(clean)
            showMessage("Weather city set to $clean")
        }
    }

    fun refreshWeather(city: String = preferences.value.weatherCity) {
        viewModelScope.launch {
            _weather.value = NetworkRepository.fallbackWeather(city)
            val prefs = prefsRepo.preferencesFlow.first()
            networkRepo.fetchWeatherForCity(city, prefs.dohEnabled, prefs.dohProvider)
                .onSuccess { snap -> _weather.value = snap }
        }
    }

    fun setDownloadPresetFolder(label: String) {
        viewModelScope.launch {
            prefsRepo.setDownloadDirectory(label, "")
            downloadEngine.activeSubfolder = label
            downloadEngine.customTreeUri = ""
            showMessage("Downloads folder set to $label")
        }
    }

    fun setDownloadTreeUri(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val friendlyName = uri.lastPathSegment
                ?.substringAfter(':')
                ?.takeIf { it.isNotBlank() }
                ?: "Custom Folder"
            val label = "SAF / $friendlyName"
            prefsRepo.setDownloadDirectory(label, uri.toString())
            downloadEngine.activeSubfolder = friendlyName
            downloadEngine.customTreeUri = uri.toString()
            showMessage("Downloads location: $label")
        }
    }

    fun setWalletActiveNetwork(network: String) {
        viewModelScope.launch {
            prefsRepo.setWalletActiveNetwork(network)
            reapplyExtensionsToActiveTab()
            showMessage("Active Web3 Network: $network")
        }
    }

    fun toggleWalletUnlock() {
        _isWalletUnlocked.update { !it }
    }

    fun setWalletWatchlist(symbols: List<String>) {
        val clean = symbols.map { it.trim().uppercase() }.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            prefsRepo.setWalletWatchlist(clean.joinToString(","))
            showMessage("Watchlist updated (${clean.joinToString(", ")})")
        }
    }

    fun setDarkReaderCalibration(brightness: Float, contrast: Float) {
        viewModelScope.launch {
            prefsRepo.setDarkReaderCalibration(brightness, contrast)
            reapplyExtensionsToActiveTab()
        }
    }

    fun setWallpaperMode(mode: WallpaperMode) {
        viewModelScope.launch {
            prefsRepo.setWallpaperMode(mode)
            if (mode == WallpaperMode.BING_DAILY && _bingWallpapers.value.isEmpty()) {
                refreshBingWallpapers(rotateIfDue = true)
            }
            notifyPreferencesChanged()
        }
    }

    fun setRotationIntervalHours(hours: Int) {
        viewModelScope.launch {
            prefsRepo.setRotationIntervalHours(hours)
            notifyPreferencesChanged()
        }
    }

    fun setGlassOverlayIntensity(intensity: Float) {
        viewModelScope.launch {
            prefsRepo.setGlassOverlayIntensity(intensity)
        }
    }

    fun importCustomGalleryWallpaper(uri: Uri) {
        viewModelScope.launch {
            val copiedPath = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(getApplication<Application>().filesDir, "wallpapers").apply {
                        if (!exists()) mkdirs()
                    }
                    val dest = File(dir, "custom_home_${System.currentTimeMillis()}.jpg")
                    dir.listFiles()?.forEach { old -> if (old != dest) old.delete() }
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                    dest.absolutePath
                }.getOrNull()
            }
            if (!copiedPath.isNullOrBlank()) {
                prefsRepo.setCustomWallpaperPath(copiedPath)
                notifyPreferencesChanged()
                showMessage("Custom gallery wallpaper applied")
            } else {
                showMessage("Unable to import selected image")
            }
        }
    }

    fun refreshBingWallpapers(rotateIfDue: Boolean = false) {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            networkRepo.fetchBingWallpapers(prefs.dohEnabled, prefs.dohProvider)
                .onSuccess { list ->
                    if (list.isNotEmpty()) {
                        _bingWallpapers.value = list
                        val intervalMs = prefs.rotationIntervalHours * 3_600_000L
                        val due = (System.currentTimeMillis() - prefs.lastWallpaperSyncMs) >= intervalMs
                        if (prefs.bingWallpaperUrl.isBlank() || (rotateIfDue && due)) {
                            val nextIdx = if (prefs.bingWallpaperUrl.isBlank()) 0
                            else (prefs.bingWallpaperIndex + 1) % list.size
                            val chosen = list[nextIdx]
                            prefsRepo.setBingWallpaper(chosen.fullUrl, chosen.title, nextIdx)
                        }
                    }
                }
        }
    }

    fun cycleNextScenicWallpaper() {
        viewModelScope.launch {
            val list = _bingWallpapers.value
            if (list.isEmpty()) {
                refreshBingWallpapers(rotateIfDue = true)
                return@launch
            }
            val nextIdx = (preferences.value.bingWallpaperIndex + 1) % list.size
            val chosen = list[nextIdx]
            prefsRepo.setWallpaperMode(WallpaperMode.BING_DAILY)
            prefsRepo.setBingWallpaper(chosen.fullUrl, chosen.title, nextIdx)
            showMessage("Wallpaper: ${chosen.title}")
        }
    }

    fun refreshMarketQuotes() {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            networkRepo.fetchLiveCryptoQuotes(prefs.dohEnabled, prefs.dohProvider)
                .onSuccess { prices ->
                    val mapBySymbol = mapOf(
                        "BTC" to prices["bitcoin"],
                        "ETH" to prices["ethereum"],
                        "SOL" to prices["solana"],
                        "BNB" to prices["binancecoin"],
                        "USDT" to prices["tether"]
                    )
                    _marketQuotes.update { current ->
                        current.map { quote ->
                            val live = mapBySymbol[quote.symbol]
                            if (live != null && live.usd > 0.0) {
                                quote.copy(
                                    priceUsd = live.usd,
                                    change24hPct = live.usd24hChange,
                                    isLive = true
                                )
                            } else quote
                        }
                    }
                    mapBySymbol.forEach { (symbol, live) ->
                        if (live != null && live.usd > 0.0 && symbol != "BTC") {
                            database.walletDao().updateMarketPrice(symbol, live.usd, live.usd24hChange)
                        }
                    }
                }
        }
    }

    fun toggleExtensionInstalled(ext: ExtensionEntity) {
        viewModelScope.launch {
            if (ext.sourceType != "BUILTIN" && ext.isInstalled) {
                database.extensionDao().deleteById(ext.id)
                showMessage("Removed ${ext.name}")
            } else {
                val updated = ext.copy(
                    isInstalled = !ext.isInstalled,
                    isEnabled = !ext.isInstalled
                )
                database.extensionDao().update(updated)
            }
            reapplyExtensionsToActiveTab()
        }
    }

    fun toggleExtensionEnabled(ext: ExtensionEntity) {
        viewModelScope.launch {
            val updated = ext.copy(isEnabled = !ext.isEnabled)
            database.extensionDao().update(updated)
            if (ext.id == "ext_adguard") {
                prefsRepo.setAdBlockEnabled(updated.isEnabled)
            }
            reapplyExtensionsToActiveTab()
        }
    }

    fun toggleExtensionPinned(ext: ExtensionEntity) {
        viewModelScope.launch {
            database.extensionDao().update(ext.copy(isPinned = !ext.isPinned))
        }
    }

    fun updateExtensionScript(ext: ExtensionEntity, script: String) {
        viewModelScope.launch {
            database.extensionDao().update(ext.copy(customScript = script))
            reapplyExtensionsToActiveTab()
            showMessage("${ext.name} script saved & injected")
        }
    }

    fun runExtensionNowOnActiveTab(ext: ExtensionEntity) {
        val tabId = _activeTabId.value
        val wv = tabId?.let { webViewPool.get(it) }
        if (wv == null) {
            showMessage("Open a webpage first to run ${ext.name}")
            return
        }
        val script = ext.customScript.ifBlank {
            "console.log('[BeeSurf Extension] ${ext.name} triggered');"
        }
        ExtensionBridge.runExtensionScriptNow(wv, script)
        showMessage("Ran ${ext.name} on active tab")
    }

    fun installFromChromeWebStore(listing: ChromeWebStoreListing) {
        viewModelScope.launch {
            val existing = extensions.value.firstOrNull { it.id == listing.extensionId }
            if (existing != null) {
                database.extensionDao().update(existing.copy(isInstalled = true, isEnabled = true))
                showMessage("${listing.name} is already in Extensions Popover")
                return@launch
            }
            val defaultPopupHtml = buildDefaultExtensionPopupHtml(
                name = listing.name,
                version = "1.0.0",
                source = "Chrome Web Store",
                description = "Installed from Chrome Web Store into Bee Surf's dynamic Extension Bridge."
            )
            val entity = ExtensionEntity(
                id = listing.extensionId,
                name = listing.name,
                author = "Chrome Web Store",
                version = "1.0.0",
                description = "Added from Chrome Web Store (${listing.storeUrl.substringAfter("://").take(46)}).",
                category = "Web Store",
                isInstalled = true,
                isEnabled = true,
                isPinned = true,
                customScript = "// ${listing.name} content bridge\nwindow.__beeSurfExt_${listing.extensionId.takeLast(6)} = true;",
                accentHex = "#0EA5E9",
                sourceType = "CHROME_WEB_STORE",
                storeUrl = listing.storeUrl,
                popupHtml = defaultPopupHtml,
                permissionsSummary = "Active Tab • Storage • Web Store Bridge"
            )
            database.extensionDao().upsert(entity)
            reapplyExtensionsToActiveTab()
            showMessage("Installed ${listing.name} — ready in Extensions Popover")
        }
    }

    fun addManualExtension(
        name: String,
        author: String,
        description: String,
        category: String,
        customScript: String,
        popupHtml: String,
        accentHex: String = "#8B5CF6"
    ) {
        val cleanName = name.trim().ifBlank { "Custom Extension" }
        viewModelScope.launch {
            val id = "ext_custom_${UUID.randomUUID().toString().take(8)}"
            val resolvedHtml = popupHtml.trim().ifBlank {
                buildDefaultExtensionPopupHtml(
                    name = cleanName,
                    version = "1.0.0",
                    source = "Manual Import",
                    description = description.ifBlank { "Custom user-imported web extension." }
                )
            }
            val entity = ExtensionEntity(
                id = id,
                name = cleanName.take(48),
                author = author.trim().ifBlank { "TechieBeeOP" },
                version = "1.0.0",
                description = description.trim().ifBlank { "Imported Chromium-compatible JS/HTML extension." },
                category = category.trim().ifBlank { "Custom" },
                isInstalled = true,
                isEnabled = true,
                isPinned = true,
                customScript = customScript.trim(),
                accentHex = accentHex,
                sourceType = "MANUAL_IMPORT",
                popupHtml = resolvedHtml,
                permissionsSummary = "Active Tab • Custom JS/HTML Popup"
            )
            database.extensionDao().upsert(entity)
            reapplyExtensionsToActiveTab()
            showMessage("Imported $cleanName into Extensions Popover")
        }
    }

    fun importExtensionFromDocumentUri(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val displayName = app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                    } ?: "Imported Extension"

                    val lowerName = displayName.lowercase()
                    var extName = displayName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ')
                    var extVersion = "1.0.0"
                    var extDesc = "Manually imported web extension package ($displayName)."
                    var extPopupHtml = ""
                    var extScript = ""

                    app.contentResolver.openInputStream(uri)?.use { stream ->
                        when {
                            lowerName.endsWith(".js") -> {
                                extScript = stream.bufferedReader().readText().take(24_000)
                                extDesc = "Imported JavaScript userscript ($displayName)."
                            }
                            lowerName.endsWith(".html") || lowerName.endsWith(".htm") -> {
                                extPopupHtml = stream.bufferedReader().readText().take(32_000)
                                extDesc = "Imported HTML interactive popup extension ($displayName)."
                            }
                            lowerName.endsWith(".json") -> {
                                val text = stream.bufferedReader().readText().take(24_000)
                                val json = JSONObject(text)
                                extName = json.optString("name", extName)
                                extVersion = json.optString("version", extVersion)
                                extDesc = json.optString("description", extDesc)
                            }
                            else -> {
                                val rawBytes = stream.readBytes()
                                val zipStart = findZipSignatureOffset(rawBytes)
                                if (zipStart >= 0) {
                                    ZipInputStream(rawBytes.inputStream(zipStart, rawBytes.size - zipStart)).use { zis ->
                                        var entry = zis.nextEntry
                                        while (entry != null) {
                                            val entryName = entry.name.lowercase()
                                            if (!entry.isDirectory) {
                                                when {
                                                    entryName.endsWith("manifest.json") -> {
                                                        val json = JSONObject(zis.readBytes().decodeToString())
                                                        extName = json.optString("name", extName)
                                                        extVersion = json.optString("version", extVersion)
                                                        extDesc = json.optString("description", extDesc)
                                                    }
                                                    entryName.endsWith("popup.html") || (extPopupHtml.isBlank() && entryName.endsWith(".html")) -> {
                                                        extPopupHtml = zis.readBytes().decodeToString().take(32_000)
                                                    }
                                                    extScript.isBlank() && entryName.endsWith(".js") -> {
                                                        extScript = zis.readBytes().decodeToString().take(24_000)
                                                    }
                                                }
                                            }
                                            zis.closeEntry()
                                            entry = zis.nextEntry
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ExtensionEntity(
                        id = "ext_imp_${UUID.randomUUID().toString().take(8)}",
                        name = extName.ifBlank { "Imported Extension" }.take(48),
                        author = "Local Package",
                        version = extVersion.take(16),
                        description = extDesc.take(220),
                        category = "Imported",
                        isInstalled = true,
                        isEnabled = true,
                        isPinned = true,
                        customScript = extScript,
                        accentHex = "#10B981",
                        sourceType = "MANUAL_IMPORT",
                        popupHtml = extPopupHtml.ifBlank {
                            buildDefaultExtensionPopupHtml(extName, extVersion, "Imported Package", extDesc)
                        },
                        permissionsSummary = "Sandboxed Popup • Active Tab JS"
                    )
                }.getOrNull()
            }

            if (parsed != null) {
                database.extensionDao().upsert(parsed)
                reapplyExtensionsToActiveTab()
                showMessage("Imported ${parsed.name} — ready in Extensions Popover")
            } else {
                showMessage("Could not parse extension package")
            }
        }
    }

    private fun findZipSignatureOffset(bytes: ByteArray): Int {
        for (i in 0 until (bytes.size - 3).coerceAtMost(4096)) {
            if (bytes[i] == 0x50.toByte() && bytes[i + 1] == 0x4B.toByte() &&
                bytes[i + 2] == 0x03.toByte() && bytes[i + 3] == 0x04.toByte()
            ) {
                return i
            }
        }
        return -1
    }

    private fun buildDefaultExtensionPopupHtml(
        name: String,
        version: String,
        source: String,
        description: String
    ): String {
        val safeName = name.replace("<", "&lt;").replace(">", "&gt;")
        val safeDesc = description.replace("<", "&lt;").replace(">", "&gt;")
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <style>
                body { margin:0; padding:16px; font-family:-apple-system,system-ui,sans-serif;
                       background:transparent; color:#F8FAFC; }
                .card { background:rgba(255,255,255,0.08); border:1px solid rgba(255,255,255,0.16);
                        border-radius:16px; padding:14px; }
                .badge { display:inline-block; padding:3px 9px; border-radius:999px; font-size:11px;
                         background:rgba(56,189,248,0.22); color:#7DD3FC; margin-bottom:8px; }
                h3 { margin:0 0 6px 0; font-size:16px; }
                p { margin:0 0 12px 0; font-size:12px; color:#CBD5E1; line-height:1.45; }
                .row { display:flex; gap:8px; }
                button { flex:1; border:0; border-radius:12px; padding:10px; font-weight:600;
                         font-size:12px; background:#38BDF8; color:#090C16; cursor:pointer; }
                #status { margin-top:10px; font-size:11px; color:#86EFAC; }
              </style>
            </head>
            <body>
              <div class="card">
                <div class="badge">$source • v$version</div>
                <h3>$safeName</h3>
                <p>$safeDesc</p>
                <div class="row">
                  <button onclick="document.getElementById('status').innerText='✓ Extension bridge pinged active tab'">
                    Ping Active Tab
                  </button>
                </div>
                <div id="status">Status: Ready in Bee Surf sandbox</div>
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    private fun reapplyExtensionsToActiveTab() {
        val tabId = _activeTabId.value ?: return
        val wv = webViewPool.get(tabId) ?: return
        viewModelScope.launch {
            val latestExts = database.extensionDao().getAllOnce()
            val p = preferences.value
            ExtensionBridge.applyExtensionsToWebView(
                webView = wv,
                extensions = latestExts,
                walletAddress = walletAddress,
                activeNetwork = p.walletActiveNetwork,
                darkReaderBrightness = p.darkReaderBrightness,
                darkReaderContrast = p.darkReaderContrast
            )
        }
    }

    fun sendToken(symbol: String, recipient: String, amount: Double) {
        if (recipient.trim().length < 6 || amount <= 0.0) {
            showMessage("Enter a valid address and amount")
            return
        }
        viewModelScope.launch {
            val asset = database.walletDao().getAsset(symbol) ?: return@launch
            if (amount > asset.balance) {
                showMessage("Insufficient $symbol balance")
                return@launch
            }
            database.walletDao().upsertAsset(asset.copy(balance = (asset.balance - amount).coerceAtLeast(0.0)))
            database.walletDao().insertTransaction(
                WalletTxEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    type = "SEND",
                    symbol = symbol,
                    amount = amount,
                    counterparty = recipient.trim().take(24)
                )
            )
            showMessage("Sent ${"%.4f".format(amount)} $symbol")
        }
    }

    fun swapTokens(fromSymbol: String, toSymbol: String, fromAmount: Double) {
        if (fromSymbol == toSymbol || fromAmount <= 0.0) {
            showMessage("Choose two different tokens and a valid amount")
            return
        }
        viewModelScope.launch {
            val fromAsset = database.walletDao().getAsset(fromSymbol) ?: return@launch
            val toAsset = database.walletDao().getAsset(toSymbol) ?: return@launch
            if (fromAmount > fromAsset.balance) {
                showMessage("Insufficient $fromSymbol balance")
                return@launch
            }
            val usdValue = fromAmount * fromAsset.usdPrice
            val receivedAmount = if (toAsset.usdPrice > 0) usdValue / toAsset.usdPrice else 0.0
            database.walletDao().upsertAsset(fromAsset.copy(balance = (fromAsset.balance - fromAmount).coerceAtLeast(0.0)))
            database.walletDao().upsertAsset(toAsset.copy(balance = toAsset.balance + receivedAmount))
            database.walletDao().insertTransaction(
                WalletTxEntity(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    type = "SWAP",
                    symbol = toSymbol,
                    amount = receivedAmount,
                    counterparty = "$fromSymbol → $toSymbol"
                )
            )
            showMessage("Swapped ${"%.3f".format(fromAmount)} $fromSymbol → ${"%.3f".format(receivedAmount)} $toSymbol")
        }
    }

    fun approvePendingDapp() {
        val host = _pendingDappRequest.value ?: return
        _connectedDapps.update { it + host }
        _pendingDappRequest.value = null
        showMessage("Connected Web3 Wallet to $host")
    }

    fun rejectPendingDapp() {
        _pendingDappRequest.value = null
    }

    fun toggleDappConnection(host: String) {
        _connectedDapps.update { current ->
            if (host in current) current - host else current + host
        }
    }

    fun downloadMediaStream(stream: DetectedMediaStream) {
        if (ExtensionBridge.isLikelyJunkMediaUrl(stream.url)) {
            showMessage("Skipped invalid or preview stream URL")
            return
        }
        val cleanBase = stream.title
            .take(36)
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
            .ifBlank { "beesurf_media" }

        when (stream.format.uppercase()) {
            "HLS", "DASH" -> {
                val manifestExt = if (stream.format.equals("DASH", ignoreCase = true)) "mpd" else "m3u8"
                val mime = if (manifestExt == "mpd") "application/dash+xml" else "application/vnd.apple.mpegurl"
                downloadEngine.enqueue(stream.url, "${cleanBase}.$manifestExt", mime)
                showMessage("Queued ${stream.format} stream manifest (large HLS streams require segment merge)")
            }
            "WEBM" -> {
                downloadEngine.enqueue(stream.url, "${cleanBase}.webm", "video/webm")
                showMessage("Downloading WebM video...")
            }
            "MKV" -> {
                downloadEngine.enqueue(stream.url, "${cleanBase}.mkv", "video/x-matroska")
                showMessage("Downloading MKV video...")
            }
            "AUDIO" -> {
                val audioExt = if (stream.url.lowercase().substringBefore('?').endsWith(".m4a")) "m4a" else "mp3"
                val audioMime = if (audioExt == "m4a") "audio/mp4" else "audio/mpeg"
                downloadEngine.enqueue(stream.url, "${cleanBase}.$audioExt", audioMime)
                showMessage("Downloading audio stream...")
            }
            else -> {
                downloadEngine.enqueue(stream.url, "${cleanBase}.mp4", "video/mp4")
                showMessage("Downloading MP4 video...")
            }
        }
    }

    fun enqueueManualDownload(url: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            showMessage("Enter a valid http(s) download URL")
            return
        }
        downloadEngine.enqueue(url)
        showMessage("Download queued")
    }

    fun castCurrentOrStreamUrl(url: String?, title: String) {
        val target = url?.takeIf { it.isNotBlank() } ?: activeTab()?.url ?: "https://www.google.com"
        castManager.launchSystemCastShare(target, title)
    }

    fun showMessage(message: String) {
        _snackbarEvent.value = SnackbarEvent(message = message)
    }

    fun clearMessage() {
        _snackbarEvent.value = null
    }

    private suspend fun notifyPreferencesChanged() {
        onPreferencesMutated?.invoke(prefsRepo.preferencesFlow.first())
    }

    override fun onCleared() {
        super.onCleared()
        castManager.stopDiscovery()
        webViewPool.destroyAll()
    }
}
