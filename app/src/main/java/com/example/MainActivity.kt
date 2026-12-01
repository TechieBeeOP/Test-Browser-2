package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.cloud.attemptAutoSignIn
import com.example.ui.components.BrowserMenuSheetCard
import com.example.ui.components.ExtensionsPopoverCard
import com.example.ui.components.FloatingLiquidGlassBottomBar
import com.example.ui.components.HomeBackdrop
import com.example.ui.components.QuickActionSheetCard
import com.example.ui.screens.AddSpeedDialDialog
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.CastDevicePickerDialog
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.EditHomeLayoutSheet
import com.example.ui.screens.ExtensionsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileSyncScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TabStackScreen
import com.example.ui.screens.VideoGrabberSheet
import com.example.ui.screens.WallpaperStudioScreen
import com.example.ui.screens.Web3WalletScreen
import com.example.ui.theme.BeeSurfTheme
import com.example.ui.theme.liquidGlassSpring
import com.example.viewmodel.BrowserViewModel
import com.example.viewmodel.CloudSyncUiState
import com.example.viewmodel.CloudSyncViewModel
import com.example.viewmodel.MainDestination
import com.example.viewmodel.ToolOverlay
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val browserVm: BrowserViewModel = viewModel()
            val prefs by browserVm.preferences.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val resolvedDark = prefs.resolveDarkTheme(systemDark)

            LaunchedEffect(resolvedDark) {
                if (resolvedDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        )
                    )
                }
            }

            BeeSurfTheme(
                darkTheme = resolvedDark,
                glassTranslucency = prefs.glassTranslucency,
                glassBlurDp = prefs.glassBlurDp
            ) {
                BeeSurfRootApp(
                    browserVm = browserVm,
                    resolvedDarkMode = resolvedDark
                )
            }
        }
    }
}

@Composable
fun BeeSurfRootApp(
    browserVm: BrowserViewModel,
    resolvedDarkMode: Boolean
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by browserVm.preferences.collectAsStateWithLifecycle()
    val destination by browserVm.destination.collectAsStateWithLifecycle()
    val activeOverlay by browserVm.activeOverlay.collectAsStateWithLifecycle()
    val tabs by browserVm.tabs.collectAsStateWithLifecycle()
    val activeTabId by browserVm.activeTabId.collectAsStateWithLifecycle()
    val tabManagerIncognito by browserVm.tabManagerIncognitoMode.collectAsStateWithLifecycle()
    val isTopBarCondensed by browserVm.isTopBarCondensed.collectAsStateWithLifecycle()
    val focusSearchSignal by browserVm.focusSearchBarSignal.collectAsStateWithLifecycle()
    val bookmarks by browserVm.bookmarks.collectAsStateWithLifecycle()
    val history by browserVm.history.collectAsStateWithLifecycle()
    val downloads by browserVm.downloads.collectAsStateWithLifecycle()
    val extensions by browserVm.extensions.collectAsStateWithLifecycle()
    val walletAssets by browserVm.walletAssets.collectAsStateWithLifecycle()
    val walletTxs by browserVm.walletTransactions.collectAsStateWithLifecycle()
    val marketQuotes by browserVm.marketQuotes.collectAsStateWithLifecycle()
    val weather by browserVm.weather.collectAsStateWithLifecycle()
    val bingWallpapers by browserVm.bingWallpapers.collectAsStateWithLifecycle()
    val detectedStreamsMap by browserVm.detectedStreams.collectAsStateWithLifecycle()
    val connectedDapps by browserVm.connectedDapps.collectAsStateWithLifecycle()
    val pendingDappHost by browserVm.pendingDappRequest.collectAsStateWithLifecycle()
    val detectedCwsListing by browserVm.detectedCwsListing.collectAsStateWithLifecycle()
    val isWalletUnlocked by browserVm.isWalletUnlocked.collectAsStateWithLifecycle()
    val castDevices by browserVm.castDevices.collectAsStateWithLifecycle()
    val isCastScanning by browserVm.isCastScanning.collectAsStateWithLifecycle()
    val connectedCastDevice by browserVm.connectedCastDevice.collectAsStateWithLifecycle()
    val dohLatencyMs by browserVm.dohLatencyMs.collectAsStateWithLifecycle()
    val snackbarEvent by browserVm.snackbarEvent.collectAsStateWithLifecycle()

    var revealBottomBarInBrowser by remember { mutableStateOf(false) }

    fun dismissFocusAndKeyboard() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    // Bug fix: Bottom bar was permanently hidden in browser.
    // Now: briefly show bar when entering browser or switching tabs, then auto-hide.
    // User can always swipe DOWN from top-96dp zone to reveal it again.
    LaunchedEffect(destination, activeTabId) {
        if (destination == MainDestination.BROWSER) {
            revealBottomBarInBrowser = true
            kotlinx.coroutines.delay(2200L)
            revealBottomBarInBrowser = false
        } else {
            revealBottomBarInBrowser = false
        }
    }

    LaunchedEffect(activeOverlay) {
        dismissFocusAndKeyboard()
        if (activeOverlay != ToolOverlay.NONE && destination == MainDestination.BROWSER) {
            revealBottomBarInBrowser = false
        }
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val cm = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = cm,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = { },
            scope = scope
        )
    }

    var cloudSyncVmRef by remember { mutableStateOf<CloudSyncViewModel?>(null) }
    var cloudSyncState by remember { mutableStateOf<CloudSyncUiState>(CloudSyncUiState.Idle) }

    val signedInUser = currentUser
    if (signedInUser != null) {
        val uid = signedInUser.uid
        key(uid) {
            val syncVm: CloudSyncViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        CloudSyncViewModel(
                            uid = uid,
                            context = context.applicationContext,
                            localDb = browserVm.database,
                            prefsRepo = browserVm.prefsRepo
                        )
                    }
                }
            )
            val observedSyncState by syncVm.syncState.collectAsStateWithLifecycle()
            cloudSyncState = observedSyncState
            cloudSyncVmRef = syncVm

            DisposableEffect(uid) {
                browserVm.onBookmarkMutated = { bm -> syncVm.syncBookmark(bm) }
                browserVm.onHistoryRecorded = { h -> syncVm.syncHistory(h) }
                browserVm.onPreferencesMutated = { _ -> syncVm.syncPreferences() }
                onDispose {
                    browserVm.onBookmarkMutated = null
                    browserVm.onHistoryRecorded = null
                    browserVm.onPreferencesMutated = null
                    cloudSyncVmRef = null
                    cloudSyncState = CloudSyncUiState.Idle
                }
            }
        }
    } else {
        cloudSyncVmRef = null
        cloudSyncState = CloudSyncUiState.Idle
    }

    LaunchedEffect(snackbarEvent?.id) {
        snackbarEvent?.let { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && event.bookmarkIdToPin != null) {
                browserVm.pinBookmarkToSpeedDial(event.bookmarkIdToPin)
            }
            browserVm.clearMessage()
        }
    }

    val activeTab = remember(tabs, activeTabId) {
        tabs.firstOrNull { it.id == activeTabId }
    }
    val activePageHost = remember(activeTab?.url) {
        activeTab?.url?.let { raw ->
            runCatching { Uri.parse(raw).host?.removePrefix("www.") }.getOrNull()
        }?.takeIf { it.isNotBlank() } ?: "Home Start Page"
    }
    val isActivePageBookmarked = remember(activeTab?.url, bookmarks) {
        val u = activeTab?.url?.trim()?.lowercase()?.removeSuffix("/") ?: return@remember false
        bookmarks.any { it.url.trim().lowercase().removeSuffix("/") == u }
    }
    val activeStreams = remember(detectedStreamsMap, activeTabId) {
        detectedStreamsMap[activeTabId].orEmpty()
    }
    val activeExtensionsCount = remember(extensions) {
        extensions.count { it.isInstalled && it.isEnabled }
    }
    val webViewCallbacks = remember(browserVm) { browserVm.webViewCallbacks() }

    BackHandler(enabled = activeOverlay != ToolOverlay.NONE || destination != MainDestination.HOME) {
        dismissFocusAndKeyboard()
        when {
            activeOverlay != ToolOverlay.NONE -> browserVm.dismissOverlay()
            destination == MainDestination.BROWSER -> {
                if (!browserVm.goBackActiveTab()) {
                    browserVm.navigateTo(MainDestination.HOME)
                }
            }
            destination == MainDestination.TABS -> {
                if (activeTab != null) browserVm.navigateTo(MainDestination.BROWSER)
                else browserVm.navigateTo(MainDestination.HOME)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeBackdrop(
            prefs = prefs,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0f)
        )

        val walletTotalUsd = remember(walletAssets) {
            walletAssets.sumOf { it.balance * it.usdPrice }
        }
        Crossfade(
            targetState = destination,
            label = "main_destination_crossfade",
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f)
        ) { currentDest ->
            when (currentDest) {
                MainDestination.HOME -> {
                    HomeScreen(
                        prefs = prefs,
                        bookmarks = bookmarks,
                        history = history,
                        marketQuotes = marketQuotes,
                        weather = weather,
                        walletTotalUsd = walletTotalUsd,
                        openTabsCount = tabs.size,
                        focusSearchSignal = focusSearchSignal,
                        isSignedIn = currentUser != null,
                        onOpenUrl = { input -> browserVm.openUrl(input) },
                        onProfileClick = { browserVm.openOverlay(ToolOverlay.PROFILE) },
                        onSettingsClick = { browserVm.openOverlay(ToolOverlay.SETTINGS) },
                        onOpenWallet = { browserVm.openOverlay(ToolOverlay.WALLET) },
                        onOpenBookmarks = { browserVm.openOverlay(ToolOverlay.BOOKMARKS) },
                        onOpenEditHomeLayout = { browserVm.openOverlay(ToolOverlay.EDIT_HOME_LAYOUT) },
                        onSelectWeatherCity = { city -> browserVm.setWeatherCity(city) },
                        onAddSpeedDialClick = { browserVm.openOverlay(ToolOverlay.ADD_SPEED_DIAL) },
                        onRemoveSpeedDial = { id -> browserVm.removeBookmark(id) },
                        onClearHistory = { browserVm.clearHistory() },
                        onCycleWallpaper = { browserVm.cycleNextScenicWallpaper() },
                        onOpenWallpaperStudio = { browserVm.openOverlay(ToolOverlay.WALLPAPER_STUDIO) },
                        onRefreshMarket = { browserVm.refreshMarketQuotes() },
                        onVoiceError = { msg -> browserVm.showMessage(msg) }
                    )
                }

                MainDestination.BROWSER -> {
                    val tabToShow = activeTab
                    if (tabToShow != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            BrowserScreen(
                                tab = tabToShow,
                                webViewPool = browserVm.webViewPool,
                                callbacks = webViewCallbacks,
                                isCondensed = isTopBarCondensed,
                                focusSearchSignal = focusSearchSignal,
                                adBlockEnabled = prefs.adBlockEnabled,
                                desktopModeEnabled = prefs.desktopModeEnabled,
                                isBookmarked = isActivePageBookmarked,
                                isSignedIn = currentUser != null,
                                pendingDappHost = pendingDappHost,
                                detectedCwsListing = detectedCwsListing,
                                onProfileClick = { browserVm.openOverlay(ToolOverlay.PROFILE) },
                                onNavigateUrl = { input -> browserVm.openUrl(input) },
                                onToggleBookmark = {
                                    browserVm.toggleBookmarkForPage(tabToShow.title, tabToShow.url)
                                },
                                onReloadOrStop = { browserVm.reloadOrStopActiveTab() },
                                onGoBack = { browserVm.goBackActiveTab() },
                                onGoForward = { browserVm.goForwardActiveTab() },
                                onExpandTopBar = { browserVm.triggerSearchFocus() },
                                onApproveDapp = { browserVm.approvePendingDapp() },
                                onRejectDapp = { browserVm.rejectPendingDapp() },
                                onInstallCwsExtension = { listing -> browserVm.installFromChromeWebStore(listing) }
                            )

                            // Bug fix: drag zone was only top 96dp — user couldn't find the bar.
                            // Now full-screen gesture: swipe UP anywhere → reveal bar, swipe DOWN → hide.
                            var dragAccumY by remember { mutableStateOf(0f) }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .fillMaxSize()
                                    .pointerInput(destination, activeOverlay) {
                                        detectVerticalDragGestures(
                                            onDragStart = { dragAccumY = 0f },
                                            onVerticalDrag = { _, dragAmount ->
                                                dragAccumY += dragAmount
                                                // Swipe UP (negative dragAmount) → show bar
                                                if (dragAccumY < -40f) {
                                                    revealBottomBarInBrowser = true
                                                }
                                                // Swipe DOWN (positive dragAmount) → hide bar
                                                else if (dragAccumY > 40f) {
                                                    revealBottomBarInBrowser = false
                                                }
                                            }
                                        )
                                    }
                            )
                        }
                    } else {
                        LaunchedEffect(Unit) {
                            browserVm.navigateTo(MainDestination.HOME)
                        }
                    }
                }

                MainDestination.TABS -> {
                    TabStackScreen(
                        allTabs = tabs,
                        activeTabId = activeTabId,
                        isIncognitoMode = tabManagerIncognito,
                        webViewPool = browserVm.webViewPool,
                        onToggleIncognitoMode = { browserVm.setTabManagerIncognitoMode(it) },
                        onSelectTab = { browserVm.selectTab(it) },
                        onCloseTab = { browserVm.closeTab(it) },
                        onCloseAll = { browserVm.closeAllTabs(it) },
                        onNewTab = { browserVm.createNewTab(it) }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = activeOverlay == ToolOverlay.QUICK_ACTIONS ||
                activeOverlay == ToolOverlay.BROWSER_MENU ||
                activeOverlay == ToolOverlay.APPS_TOOLS ||
                activeOverlay == ToolOverlay.EXTENSIONS_POPOVER,
            enter = fadeIn(liquidGlassSpring()),
            exit = fadeOut(liquidGlassSpring()),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            dismissFocusAndKeyboard()
                            browserVm.dismissOverlay()
                        }
                    )
            )
        }

        AnimatedVisibility(
            visible = activeOverlay == ToolOverlay.QUICK_ACTIONS,
            enter = slideInVertically(liquidGlassSpring()) { it / 2 } + fadeIn(liquidGlassSpring()),
            exit = slideOutVertically(liquidGlassSpring()) { it / 2 } + fadeOut(liquidGlassSpring()),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(25f)
        ) {
            QuickActionSheetCard(
                detectedMediaCount = activeStreams.size,
                activeExtensionsCount = activeExtensionsCount,
                onNewTab = { browserVm.createNewTab(incognito = false) },
                onVideoGrabber = { browserVm.openOverlay(ToolOverlay.VIDEO_GRABBER) },
                onExtensions = { browserVm.openOverlay(ToolOverlay.EXTENSIONS_POPOVER) },
                onGeminiAi = { browserVm.openUrl("https://gemini.google.com", openInNewTab = true) },
                onMuseAi = { browserVm.openUrl("https://ai.meta.com/muse", openInNewTab = true) },
                onBrowserMenu = { browserVm.openOverlay(ToolOverlay.BROWSER_MENU) },
                onDismiss = { browserVm.dismissOverlay() }
            )
        }

        AnimatedVisibility(
            visible = activeOverlay == ToolOverlay.EXTENSIONS_POPOVER,
            enter = slideInVertically(liquidGlassSpring()) { it / 2 } + fadeIn(liquidGlassSpring()),
            exit = slideOutVertically(liquidGlassSpring()) { it / 2 } + fadeOut(liquidGlassSpring()),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(25f)
        ) {
            ExtensionsPopoverCard(
                extensions = extensions,
                prefs = prefs,
                activePageHost = activePageHost,
                walletAddress = browserVm.walletAddress,
                isWalletUnlocked = isWalletUnlocked,
                connectedDapps = connectedDapps,
                pendingDappHost = pendingDappHost,
                onToggleExtensionEnabled = { browserVm.toggleExtensionEnabled(it) },
                onToggleWalletUnlock = { browserVm.toggleWalletUnlock() },
                onSelectWalletNetwork = { browserVm.setWalletActiveNetwork(it) },
                onApproveDapp = { browserVm.approvePendingDapp() },
                onRejectDapp = { browserVm.rejectPendingDapp() },
                onToggleDapp = { browserVm.toggleDappConnection(it) },
                onOpenFullWallet = { browserVm.openOverlay(ToolOverlay.WALLET) },
                onResetBlockedCount = { browserVm.resetBlockedCounter() },
                onUpdateDarkReader = { b, c -> browserVm.setDarkReaderCalibration(b, c) },
                onSaveExtensionScript = { ext, script -> browserVm.updateExtensionScript(ext, script) },
                onRunExtensionNow = { ext -> browserVm.runExtensionNowOnActiveTab(ext) },
                onOpenManageExtensions = { browserVm.openOverlay(ToolOverlay.EXTENSIONS) },
                onOpenChromeWebStore = { browserVm.openChromeWebStoreInDesktopMode() },
                onDismiss = { browserVm.dismissOverlay() }
            )
        }

        AnimatedVisibility(
            visible = activeOverlay == ToolOverlay.BROWSER_MENU || activeOverlay == ToolOverlay.APPS_TOOLS,
            enter = slideInVertically(liquidGlassSpring()) { it / 2 } + fadeIn(liquidGlassSpring()),
            exit = slideOutVertically(liquidGlassSpring()) { it / 2 } + fadeOut(liquidGlassSpring()),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(25f)
        ) {
            BrowserMenuSheetCard(
                title = if (activeOverlay == ToolOverlay.APPS_TOOLS) "Apps & Power Tools" else "Browser Menu",
                themeMode = prefs.themeMode,
                isDarkMode = resolvedDarkMode,
                desktopModeEnabled = prefs.desktopModeEnabled,
                adBlockEnabled = prefs.adBlockEnabled,
                bookmarksCount = bookmarks.size,
                hasActivePage = activeTab != null,
                isActivePageBookmarked = isActivePageBookmarked,
                onWeb3Wallet = { browserVm.openOverlay(ToolOverlay.WALLET) },
                onBookmarksManager = { browserVm.openOverlay(ToolOverlay.BOOKMARKS) },
                onDownloads = { browserVm.openOverlay(ToolOverlay.DOWNLOADS) },
                onExtensions = { browserVm.openOverlay(ToolOverlay.EXTENSIONS_POPOVER) },
                onToggleAdBlock = { browserVm.setAdBlockEnabled(!prefs.adBlockEnabled) },
                onCastToTv = { browserVm.openOverlay(ToolOverlay.CAST_PICKER) },
                onSettings = { browserVm.openOverlay(ToolOverlay.SETTINGS) },
                onBookmarkCurrentPage = {
                    activeTab?.let {
                        browserVm.toggleBookmarkForPage(it.title, it.url)
                        browserVm.dismissOverlay()
                    }
                },
                onShareCurrentPage = {
                    activeTab?.let { t ->
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, t.title)
                            putExtra(Intent.EXTRA_TEXT, t.url)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Share link")) }
                        browserVm.dismissOverlay()
                    }
                },
                onToggleDesktopMode = {
                    browserVm.setDesktopModeEnabled(!prefs.desktopModeEnabled)
                    browserVm.dismissOverlay()
                },
                onCycleThemeMode = {
                    browserVm.cycleThemeMode()
                },
                onHistory = {
                    browserVm.setHomeModuleVisibility(showHistory = true)
                    browserVm.navigateTo(MainDestination.HOME)
                },
                onDismiss = { browserVm.dismissOverlay() }
            )
        }

        val hasOpenBottomSheet = activeOverlay in setOf(
            ToolOverlay.QUICK_ACTIONS,
            ToolOverlay.BROWSER_MENU,
            ToolOverlay.APPS_TOOLS,
            ToolOverlay.EXTENSIONS_POPOVER
        )
        val showBottomBar = hasOpenBottomSheet || when (destination) {
            MainDestination.HOME, MainDestination.TABS -> activeOverlay == ToolOverlay.NONE
            MainDestination.BROWSER -> revealBottomBarInBrowser
        }
        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically(liquidGlassSpring()) { it } + fadeIn(),
            exit = slideOutVertically(liquidGlassSpring()) { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(20f)
        ) {
            FloatingLiquidGlassBottomBar(
                destination = destination,
                activeOverlay = activeOverlay,
                openTabsCount = tabs.size,
                onHomeClick = {
                    dismissFocusAndKeyboard()
                    browserVm.dismissOverlay()
                    browserVm.navigateTo(MainDestination.HOME)
                },
                onSearchClick = {
                    browserVm.dismissOverlay()
                    browserVm.triggerSearchFocus()
                },
                onCenterActionClick = {
                    dismissFocusAndKeyboard()
                    if (activeOverlay == ToolOverlay.QUICK_ACTIONS) browserVm.dismissOverlay()
                    else browserVm.openOverlay(ToolOverlay.QUICK_ACTIONS)
                },
                onTabsClick = {
                    dismissFocusAndKeyboard()
                    browserVm.dismissOverlay()
                    if (destination == MainDestination.TABS && activeTab != null) {
                        browserVm.navigateTo(MainDestination.BROWSER)
                    } else {
                        browserVm.navigateTo(MainDestination.TABS)
                    }
                },
                onToolsClick = {
                    dismissFocusAndKeyboard()
                    if (activeOverlay == ToolOverlay.APPS_TOOLS) browserVm.dismissOverlay()
                    else browserVm.openOverlay(ToolOverlay.APPS_TOOLS)
                }
            )
        }

        Box(modifier = Modifier.fillMaxSize().zIndex(30f)) {
            when (activeOverlay) {
                ToolOverlay.BOOKMARKS -> BookmarksScreen(
                    bookmarks = bookmarks,
                    onOpenUrl = { url -> browserVm.openUrl(url) },
                    onAddBookmark = { title, url, folder, isSpeedDial, accent ->
                        browserVm.addBookmark(
                            title = title,
                            url = url,
                            accentHex = accent,
                            isSpeedDial = isSpeedDial,
                            folder = folder
                        )
                    },
                    onUpdateBookmark = { browserVm.updateBookmark(it) },
                    onDeleteBookmark = { browserVm.removeBookmark(it) },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                ToolOverlay.EDIT_HOME_LAYOUT -> EditHomeLayoutSheet(
                    prefs = prefs,
                    onToggleClockCalendarWeather = { browserVm.setHomeModuleVisibility(showClockCalendarWeather = it) },
                    onToggleSpeedDial = { browserVm.setHomeModuleVisibility(showSpeedDial = it) },
                    onToggleMarket = { browserVm.setHomeModuleVisibility(showMarket = it) },
                    onTogglePrivacySync = { browserVm.setHomeModuleVisibility(showPrivacySyncCard = it) },
                    onToggleHistory = { browserVm.setHomeModuleVisibility(showHistory = it) },
                    onSelectWeatherCity = { browserVm.setWeatherCity(it) },
                    onOpenWallpaperStudio = { browserVm.openOverlay(ToolOverlay.WALLPAPER_STUDIO) },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                ToolOverlay.EXTENSIONS -> ExtensionsScreen(
                    extensions = extensions,
                    blockedTrackerCount = prefs.blockedTrackerCount,
                    onToggleInstall = { browserVm.toggleExtensionInstalled(it) },
                    onToggleEnabled = { browserVm.toggleExtensionEnabled(it) },
                    onTogglePin = { browserVm.toggleExtensionPinned(it) },
                    onSaveScript = { ext, script -> browserVm.updateExtensionScript(ext, script) },
                    onOpenChromeWebStore = { browserVm.openChromeWebStoreInDesktopMode() },
                    onImportExtensionUri = { uri -> browserVm.importExtensionFromDocumentUri(uri) },
                    onAddManualExtension = { name, author, desc, cat, script, html ->
                        browserVm.addManualExtension(
                            name = name,
                            author = author,
                            description = desc,
                            category = cat,
                            customScript = script,
                            popupHtml = html
                        )
                    },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                ToolOverlay.WALLET -> Web3WalletScreen(
                    walletAddress = browserVm.walletAddress,
                    assets = walletAssets,
                    transactions = walletTxs,
                    connectedDapps = connectedDapps,
                    onSendToken = { sym, to, amt -> browserVm.sendToken(sym, to, amt) },
                    onSwapTokens = { from, to, amt -> browserVm.swapTokens(from, to, amt) },
                    onToggleDapp = { host -> browserVm.toggleDappConnection(host) },
                    onCopyMessage = { msg -> browserVm.showMessage(msg) },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                ToolOverlay.DOWNLOADS -> DownloadsScreen(
                    downloads = downloads,
                    onEnqueueUrl = { browserVm.enqueueManualDownload(it) },
                    onPause = { browserVm.downloadEngine.pause(it) },
                    onResume = { browserVm.downloadEngine.resume(it) },
                    onDelete = { browserVm.downloadEngine.delete(it) },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                ToolOverlay.VIDEO_GRABBER -> VideoGrabberSheet(
                    pageTitle = activeTab?.title ?: "Bee Surf",
                    streams = activeStreams,
                    onDownloadStream = { browserVm.downloadMediaStream(it) },
                    onCastStream = { s -> browserVm.castCurrentOrStreamUrl(s.url, s.title) },
                    onRescan = { browserVm.openOverlay(ToolOverlay.VIDEO_GRABBER) },
                    onOpenCastPicker = { browserVm.openOverlay(ToolOverlay.CAST_PICKER) },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                ToolOverlay.CAST_PICKER -> CastDevicePickerDialog(
                    devices = castDevices,
                    isScanning = isCastScanning,
                    connectedDevice = connectedCastDevice,
                    onSelectDevice = { dev ->
                        browserVm.castManager.selectDevice(dev)
                        browserVm.showMessage("Casting ready on ${dev.name}")
                    },
                    onDisconnect = {
                        browserVm.castManager.disconnect()
                        browserVm.showMessage("Disconnected cast device")
                    },
                    onRescan = { browserVm.castManager.startDiscovery() },
                    onSystemCastShare = {
                        browserVm.castCurrentOrStreamUrl(
                            activeStreams.firstOrNull()?.url ?: activeTab?.url,
                            activeTab?.title ?: "Bee Surf Media"
                        )
                    },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                ToolOverlay.SETTINGS -> SettingsScreen(
                    prefs = prefs,
                    isSignedIn = currentUser != null,
                    userEmailOrStatus = currentUser?.email ?: "Local-first • Tap to sync",
                    walletAddress = browserVm.walletAddress,
                    activeExtensionsCount = activeExtensionsCount,
                    downloadsCount = downloads.size,
                    dohLatencyMs = dohLatencyMs,
                    onSelectThemeMode = { browserVm.setThemeMode(it) },
                    onGlassTranslucencyChange = { browserVm.setGlassTranslucency(it) },
                    onGlassBlurDpChange = { browserVm.setGlassBlurDp(it) },
                    onToggleAdBlock = { browserVm.setAdBlockEnabled(it) },
                    onResetBlockedCount = { browserVm.resetBlockedCounter() },
                    onToggleDoh = { browserVm.setDohEnabled(it) },
                    onSelectDohProvider = { browserVm.setDohProvider(it) },
                    onTestDoh = { browserVm.testDohConnection() },
                    onToggleDesktopMode = { browserVm.setDesktopModeEnabled(it) },
                    onSelectWalletNetwork = { browserVm.setWalletActiveNetwork(it) },
                    onUpdateWatchlist = { browserVm.setWalletWatchlist(it) },
                    onSelectDownloadPreset = { browserVm.setDownloadPresetFolder(it) },
                    onPickDownloadTreeUri = { browserVm.setDownloadTreeUri(it) },
                    onOpenWallpaperStudio = { browserVm.openOverlay(ToolOverlay.WALLPAPER_STUDIO) },
                    onOpenEditHomeLayout = { browserVm.openOverlay(ToolOverlay.EDIT_HOME_LAYOUT) },
                    onOpenProfileSync = { browserVm.openOverlay(ToolOverlay.PROFILE) },
                    onOpenFullWallet = { browserVm.openOverlay(ToolOverlay.WALLET) },
                    onOpenExtensionsManager = { browserVm.openOverlay(ToolOverlay.EXTENSIONS) },
                    onOpenDownloadsManager = { browserVm.openOverlay(ToolOverlay.DOWNLOADS) },
                    onOpenVideoGrabber = { browserVm.openOverlay(ToolOverlay.VIDEO_GRABBER) },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                ToolOverlay.WALLPAPER_STUDIO -> WallpaperStudioScreen(
                    prefs = prefs,
                    bingWallpapers = bingWallpapers,
                    onSelectMode = { browserVm.setWallpaperMode(it) },
                    onSelectRotationHours = { browserVm.setRotationIntervalHours(it) },
                    onOverlayIntensityChange = { browserVm.setGlassOverlayIntensity(it) },
                    onPickCustomImageUri = { browserVm.importCustomGalleryWallpaper(it) },
                    onCycleBingWallpaper = { browserVm.cycleNextScenicWallpaper() },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                ToolOverlay.PROFILE -> ProfileSyncScreen(
                    currentUser = currentUser,
                    syncState = cloudSyncState,
                    onAuthChanged = { currentUser = Firebase.auth.currentUser },
                    onPushSyncNow = { cloudSyncVmRef?.pushAllLocalDataToCloud() },
                    onRestoreFromCloud = { cloudSyncVmRef?.restoreFromCloudToLocal() },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                ToolOverlay.ADD_SPEED_DIAL -> AddSpeedDialDialog(
                    onAdd = { title, url -> browserVm.addBookmark(title, url) },
                    onDismiss = { browserVm.dismissOverlay() }
                )

                else -> Unit
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(35f)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
        )
    }
}
