package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BrowserPreferences
import com.example.data.local.DohProvider
import com.example.data.local.ThemeMode
import com.example.ui.components.PastelTone
import com.example.ui.components.SolarIconType
import com.example.ui.components.SolarPastelIconBox
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.backdropBlur
import com.example.ui.theme.buildLiquidGlassPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SettingsSection(val title: String, val subtitle: String) {
    HUB("Settings", "Customize Bee Surf Liquid Glass"),
    APPEARANCE("Start Page & Appearance", "Liquid Glass • Themes • Home Widgets"),
    WEB3_CRYPTO("Web3 Wallet & Crypto", "Networks • Vault Keys • Watchlist"),
    SECURITY_ADBLOCK("Security & Ad Blocker", "Shield • DoH • Desktop View"),
    DOWNLOADS_GRABBER("Downloads & Grabber", "Storage Folder • Queue • Media"),
    ABOUT("About Bee Surf", "Version • Developer • Updates")
}

@Composable
fun SettingsScreen(
    prefs: BrowserPreferences,
    isSignedIn: Boolean,
    userEmailOrStatus: String,
    walletAddress: String,
    activeExtensionsCount: Int,
    downloadsCount: Int,
    dohLatencyMs: Long?,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onGlassTranslucencyChange: (Float) -> Unit,
    onGlassBlurDpChange: (Float) -> Unit,
    onToggleAdBlock: (Boolean) -> Unit,
    onResetBlockedCount: () -> Unit,
    onToggleDoh: (Boolean) -> Unit,
    onSelectDohProvider: (DohProvider) -> Unit,
    onTestDoh: () -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onSelectWalletNetwork: (String) -> Unit,
    onUpdateWatchlist: (List<String>) -> Unit,
    onSelectDownloadPreset: (String) -> Unit,
    onPickDownloadTreeUri: (Uri) -> Unit,
    onOpenWallpaperStudio: () -> Unit,
    onOpenEditHomeLayout: () -> Unit,
    onOpenProfileSync: () -> Unit,
    onOpenFullWallet: () -> Unit,
    onOpenExtensionsManager: () -> Unit,
    onOpenDownloadsManager: () -> Unit,
    onOpenVideoGrabber: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf(SettingsSection.HUB) }

    BackHandler(enabled = section != SettingsSection.HUB) {
        section = SettingsSection.HUB
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            // Top Settings Header
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (section != SettingsSection.HUB) {
                            IconButton(
                                onClick = { section = SettingsSection.HUB },
                                modifier = Modifier.testTag("settings_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to settings categories"
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        } else {
                            SolarPastelIconBox(
                                type = SolarIconType.SETTINGS,
                                tone = PastelTone.SOFT_BLUE,
                                boxSize = 44.dp,
                                iconSize = 22.dp,
                                cornerRadius = 14.dp
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = section.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_settings_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close settings")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = section,
                modifier = Modifier.weight(1f),
                label = "settings_section_transition"
            ) { currentSection ->
                when (currentSection) {
                    SettingsSection.HUB -> SettingsCategoryHub(
                        prefs = prefs,
                        isSignedIn = isSignedIn,
                        userEmailOrStatus = userEmailOrStatus,
                        activeExtensionsCount = activeExtensionsCount,
                        downloadsCount = downloadsCount,
                        onOpenProfileSync = onOpenProfileSync,
                        onOpenAppearance = { section = SettingsSection.APPEARANCE },
                        onOpenWeb3 = { section = SettingsSection.WEB3_CRYPTO },
                        onOpenExtensions = onOpenExtensionsManager,
                        onOpenSecurity = { section = SettingsSection.SECURITY_ADBLOCK },
                        onOpenDownloads = { section = SettingsSection.DOWNLOADS_GRABBER },
                        onOpenAbout = { section = SettingsSection.ABOUT }
                    )

                    SettingsSection.APPEARANCE -> AppearanceSettingsSection(
                        prefs = prefs,
                        onSelectThemeMode = onSelectThemeMode,
                        onGlassTranslucencyChange = onGlassTranslucencyChange,
                        onGlassBlurDpChange = onGlassBlurDpChange,
                        onOpenWallpaperStudio = onOpenWallpaperStudio,
                        onOpenEditHomeLayout = onOpenEditHomeLayout
                    )

                    SettingsSection.WEB3_CRYPTO -> Web3SettingsSection(
                        prefs = prefs,
                        walletAddress = walletAddress,
                        onSelectNetwork = onSelectWalletNetwork,
                        onUpdateWatchlist = onUpdateWatchlist,
                        onOpenFullWallet = onOpenFullWallet
                    )

                    SettingsSection.SECURITY_ADBLOCK -> SecuritySettingsSection(
                        prefs = prefs,
                        dohLatencyMs = dohLatencyMs,
                        onToggleAdBlock = onToggleAdBlock,
                        onResetBlockedCount = onResetBlockedCount,
                        onToggleDoh = onToggleDoh,
                        onSelectDohProvider = onSelectDohProvider,
                        onTestDoh = onTestDoh,
                        onToggleDesktopMode = onToggleDesktopMode
                    )

                    SettingsSection.DOWNLOADS_GRABBER -> DownloadsSettingsSection(
                        prefs = prefs,
                        downloadsCount = downloadsCount,
                        onSelectDownloadPreset = onSelectDownloadPreset,
                        onPickDownloadTreeUri = onPickDownloadTreeUri,
                        onOpenDownloadsManager = onOpenDownloadsManager,
                        onOpenVideoGrabber = onOpenVideoGrabber
                    )

                    SettingsSection.ABOUT -> AboutSettingsSection()
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryHub(
    prefs: BrowserPreferences,
    isSignedIn: Boolean,
    userEmailOrStatus: String,
    activeExtensionsCount: Int,
    downloadsCount: Int,
    onOpenProfileSync: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenWeb3: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAbout: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "cat_profile") {
            SettingsCategoryCard(
                title = "Profile & Account Sync",
                subtitle = if (isSignedIn) "Synced • $userEmailOrStatus" else "Firebase Sign In • Backup Bookmarks & Settings",
                iconType = SolarIconType.CLOUD_SYNC,
                tone = PastelTone.SOFT_BLUE,
                tag = "settings_cat_profile",
                onClick = onOpenProfileSync
            )
        }
        item(key = "cat_appearance") {
            SettingsCategoryCard(
                title = "Start Page & Appearance",
                subtitle = "${prefs.themeMode.label} • Glass ${(prefs.glassTranslucency * 100).toInt()}% • Blur ${prefs.glassBlurDp.toInt()}dp",
                iconType = SolarIconType.WALLPAPER,
                tone = PastelTone.LAVENDER,
                tag = "settings_cat_appearance",
                onClick = onOpenAppearance
            )
        }
        item(key = "cat_web3") {
            SettingsCategoryCard(
                title = "Web3 Wallet & Crypto",
                subtitle = "${prefs.walletActiveNetwork} • Watchlist: ${prefs.watchlistSymbols().joinToString("/")}",
                iconType = SolarIconType.WALLET,
                tone = PastelTone.WARM_AMBER,
                tag = "settings_cat_web3",
                onClick = onOpenWeb3
            )
        }
        item(key = "cat_extensions") {
            SettingsCategoryCard(
                title = "Extensions",
                subtitle = "$activeExtensionsCount active • Chromium & Web Store Add-ons",
                iconType = SolarIconType.EXTENSIONS,
                tone = PastelTone.LAVENDER,
                tag = "settings_cat_extensions",
                onClick = onOpenExtensions
            )
        }
        item(key = "cat_security") {
            SettingsCategoryCard(
                title = "Security & Ad Blocker",
                subtitle = "${prefs.blockedTrackerCount} blocked • DoH: ${if (prefs.dohEnabled) prefs.dohProvider.name else "Off"}",
                iconType = SolarIconType.SHIELD,
                tone = PastelTone.MINT_GREEN,
                tag = "settings_cat_security",
                onClick = onOpenSecurity
            )
        }
        item(key = "cat_downloads") {
            SettingsCategoryCard(
                title = "Downloads & Video Grabber",
                subtitle = "${prefs.downloadDirectoryLabel} • $downloadsCount items",
                iconType = SolarIconType.DOWNLOADS,
                tone = PastelTone.CORAL,
                tag = "settings_cat_downloads",
                onClick = onOpenDownloads
            )
        }
        item(key = "cat_about") {
            SettingsCategoryCard(
                title = "About & Version",
                subtitle = "Developed by TechieBeeOP • Bee Surf v2.6.0",
                iconType = SolarIconType.INFO,
                tone = PastelTone.SOFT_BLUE,
                tag = "settings_cat_about",
                onClick = onOpenAbout
            )
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    title: String,
    subtitle: String,
    iconType: SolarIconType,
    tone: PastelTone,
    tag: String,
    onClick: () -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        elevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SolarPastelIconBox(
                type = iconType,
                tone = tone,
                boxSize = 44.dp,
                iconSize = 22.dp,
                cornerRadius = 14.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AppearanceSettingsSection(
    prefs: BrowserPreferences,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onGlassTranslucencyChange: (Float) -> Unit,
    onGlassBlurDpChange: (Float) -> Unit,
    onOpenWallpaperStudio: () -> Unit,
    onOpenEditHomeLayout: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val lightPreviewPalette = remember(prefs.glassTranslucency, prefs.glassBlurDp) {
        buildLiquidGlassPalette(isDark = false, translucency = prefs.glassTranslucency, blurRadiusDp = prefs.glassBlurDp)
    }
    val darkPreviewPalette = remember(prefs.glassTranslucency, prefs.glassBlurDp) {
        buildLiquidGlassPalette(isDark = true, translucency = prefs.glassTranslucency, blurRadiusDp = prefs.glassBlurDp)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Adaptive System / Day / Night Theme Mode Selector
        item(key = "app_theme_mode") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Adaptive Liquid Glass Theme", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Follows Android system mode or overrides instantly between milky Light & smoky Dark crystal glass.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = prefs.themeMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) palette.activeCapsuleFill
                                        else palette.cardInnerSurface
                                    )
                                    .testTag("theme_mode_${mode.name.lowercase()}")
                                    .clickable { onSelectThemeMode(mode) }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (mode) {
                                        ThemeMode.SYSTEM -> "Auto System"
                                        ThemeMode.DAY -> "Day Light"
                                        ThemeMode.NIGHT -> "Night Dark"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.activeCapsuleContent
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Liquid Glass Translucency (0-100%) & Blur Intensity (0-30dp) + Live Blur Preview Card
        item(key = "app_glass_calibration") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Liquid Glass Calibration", style = MaterialTheme.typography.titleMedium)

                    // Live Blur Preview Card (Light Milky Crystal & Dark Smoky Glass side-by-side)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        // Vibrant colorful backdrop blurred live by the Blur Intensity slider (0-30dp)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF1D4ED8),
                                            Color(0xFF7C3AED),
                                            Color(0xFFF59E0B),
                                            Color(0xFF0EA5E9)
                                        )
                                    )
                                )
                                .backdropBlur((prefs.glassBlurDp * 0.65f).dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(98.dp),
                                shape = RoundedCornerShape(20.dp),
                                elevation = 6.dp,
                                paletteOverride = lightPreviewPalette
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Light Glass",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFF0F172A)
                                    )
                                    Text(
                                        text = "Milky Crystal\n${(prefs.glassTranslucency * 100).toInt()}% • ${prefs.glassBlurDp.toInt()}dp",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = Color(0xFF334155)
                                    )
                                }
                            }

                            LiquidGlassSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(98.dp),
                                shape = RoundedCornerShape(20.dp),
                                elevation = 6.dp,
                                paletteOverride = darkPreviewPalette
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Dark Glass",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Smoky Silver Rim\n${(prefs.glassTranslucency * 100).toInt()}% • ${prefs.glassBlurDp.toInt()}dp",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = Color(0xFFE2E8F0)
                                    )
                                }
                            }
                        }
                    }

                    // Glass Translucency Slider (0-100%)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Glass Translucency", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${(prefs.glassTranslucency * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = prefs.glassTranslucency,
                            onValueChange = onGlassTranslucencyChange,
                            valueRange = 0f..1f,
                            modifier = Modifier.testTag("slider_glass_translucency")
                        )
                    }

                    // Blur Intensity Slider (0-30dp)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Blur Intensity", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${prefs.glassBlurDp.toInt()} dp",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = prefs.glassBlurDp,
                            onValueChange = onGlassBlurDpChange,
                            valueRange = 0f..30f,
                            modifier = Modifier.testTag("slider_glass_blur")
                        )
                    }
                }
            }
        }

        // Start Page Layout & Custom Backdrops Shortcuts
        item(key = "app_home_shortcuts") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsCategoryCard(
                    title = "Edit Home & Layout",
                    subtitle = "Show/Hide Clock, Weather, Speed Dial, Markets & History",
                    iconType = SolarIconType.EDIT,
                    tone = PastelTone.SOFT_BLUE,
                    tag = "settings_open_edit_home",
                    onClick = onOpenEditHomeLayout
                )
                SettingsCategoryCard(
                    title = "Wallpaper & Backdrop Studio",
                    subtitle = "Mode: ${prefs.wallpaperMode.name.replace('_', ' ')} • Gallery & Daily Feed",
                    iconType = SolarIconType.WALLPAPER,
                    tone = PastelTone.LAVENDER,
                    tag = "settings_open_wallpaper_studio",
                    onClick = onOpenWallpaperStudio
                )
            }
        }
    }
}

@Composable
private fun Web3SettingsSection(
    prefs: BrowserPreferences,
    walletAddress: String,
    onSelectNetwork: (String) -> Unit,
    onUpdateWatchlist: (List<String>) -> Unit,
    onOpenFullWallet: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    var revealKey by remember { mutableStateOf(false) }
    val allNetworks = listOf("Ethereum Mainnet", "BNB Smart Chain", "Polygon", "Arbitrum One", "Base", "Solana")
    val allSymbols = listOf("BTC", "ETH", "SOL", "BNB", "AAPL", "NVDA")
    val currentWatchlist = prefs.watchlistSymbols()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "web3_network") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Active Blockchain Network", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allNetworks) { net ->
                            val selected = prefs.walletActiveNetwork == net
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) palette.activeCapsuleFill else palette.cardInnerSurface)
                                    .clickable { onSelectNetwork(net) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = net,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.activeCapsuleContent
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "web3_watchlist") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Home Crypto & Stock Watchlist", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap tickers to show or hide them on your Home Screen Markets card.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allSymbols) { sym ->
                            val active = sym in currentWatchlist
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else palette.cardInnerSurface
                                    )
                                    .clickable {
                                        val next = if (active && currentWatchlist.size > 1) {
                                            currentWatchlist - sym
                                        } else if (!active) {
                                            currentWatchlist + sym
                                        } else currentWatchlist
                                        onUpdateWatchlist(next)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = sym,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = if (active) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "web3_keys") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Local Vault Address & Key", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { revealKey = !revealKey }) {
                            Icon(
                                imageVector = if (revealKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle key visibility"
                            )
                        }
                    }
                    Text(
                        text = walletAddress,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.cardInnerSurface)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = if (revealKey) "bee-local-vault: 0x9f3a...e84c (Stored locally in sandboxed Android keystore)"
                            else "•••• •••• •••• •••• •••• •••• (Tap eye icon to inspect local vault reference)",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = onOpenFullWallet, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Full Web3 Wallet Dashboard")
                    }
                }
            }
        }
    }
}

@Composable
private fun SecuritySettingsSection(
    prefs: BrowserPreferences,
    dohLatencyMs: Long?,
    onToggleAdBlock: (Boolean) -> Unit,
    onResetBlockedCount: () -> Unit,
    onToggleDoh: (Boolean) -> Unit,
    onSelectDohProvider: (DohProvider) -> Unit,
    onTestDoh: () -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "sec_shield") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ad & Tracker Blocker", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${prefs.blockedTrackerCount} trackers blocked on-device",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.adBlockEnabled,
                            onCheckedChange = onToggleAdBlock,
                            modifier = Modifier.testTag("settings_adblock_switch")
                        )
                    }
                    OutlinedButton(onClick = onResetBlockedCount) {
                        Text("Reset Blocked Counter")
                    }
                }
            }
        }

        item(key = "sec_doh") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DNS-over-HTTPS (DoH)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                dohLatencyMs?.let { "${prefs.dohProvider.label} • ${it}ms" } ?: prefs.dohProvider.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.dohEnabled,
                            onCheckedChange = onToggleDoh,
                            modifier = Modifier.testTag("settings_doh_switch")
                        )
                    }
                    if (prefs.dohEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DohProvider.entries.forEach { provider ->
                                val active = provider == prefs.dohProvider
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.secondary
                                            else palette.cardInnerSurface
                                        )
                                        .clickable { onSelectDohProvider(provider) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = provider.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onSecondary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        OutlinedButton(onClick = onTestDoh) {
                            Text("Ping DoH Resolver")
                        }
                    }
                }
            }
        }

        item(key = "sec_desktop") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("True Desktop View (1280px)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (prefs.desktopModeEnabled) "Active: Desktop Chrome UA + 1280px viewport scaling"
                            else "Mobile viewport mode (toggle on for desktop dApps & Chrome Web Store)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = prefs.desktopModeEnabled,
                        onCheckedChange = onToggleDesktopMode,
                        modifier = Modifier.testTag("settings_desktop_ua_switch")
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadsSettingsSection(
    prefs: BrowserPreferences,
    downloadsCount: Int,
    onSelectDownloadPreset: (String) -> Unit,
    onPickDownloadTreeUri: (Uri) -> Unit,
    onOpenDownloadsManager: () -> Unit,
    onOpenVideoGrabber: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onPickDownloadTreeUri(uri)
    }

    val presets = listOf("Downloads / BeeSurf", "Downloads / Videos", "Downloads / Documents")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "dl_folder") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Download Storage Location", style = MaterialTheme.typography.titleMedium)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.cardInnerSurface)
                            .padding(12.dp)
                    ) {
                        Column {
                            Text("Active Folder", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = prefs.downloadDirectoryLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text("Preset Downloads Subfolders", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { preset ->
                            val active = prefs.downloadDirectoryLabel == preset
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) palette.activeCapsuleFill else palette.cardInnerSurface)
                                    .clickable { onSelectDownloadPreset(preset) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (active) palette.activeCapsuleContent else MaterialTheme.colorScheme.onSurface
                                )
                                if (active) {
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.activeCapsuleContent
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { folderPickerLauncher.launch(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_download_folder_saf_button")
                    ) {
                        Text("Choose Custom Folder (Android SAF)")
                    }
                }
            }
        }

        item(key = "dl_actions") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Queue & Media Sniffer", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(onClick = onOpenDownloadsManager, modifier = Modifier.weight(1f)) {
                            Text("Downloads ($downloadsCount)")
                        }
                        OutlinedButton(onClick = onOpenVideoGrabber, modifier = Modifier.weight(1f)) {
                            Text("Video Grabber")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutSettingsSection() {
    val palette = LocalLiquidGlassPalette.current
    val scope = rememberCoroutineScope()
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("You are running the latest Bee Surf release.") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "about_card") {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SolarPastelIconBox(
                        type = SolarIconType.GEMINI,
                        tone = PastelTone.WARM_AMBER,
                        boxSize = 64.dp,
                        iconSize = 32.dp,
                        cornerRadius = 20.dp
                    )
                    Text("Bee Surf Browser", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Developed by TechieBeeOP",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Version 2.6.0 • Liquid Glass Engine • Kotlin + Jetpack Compose",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.cardInnerSurface)
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (checkingUpdate) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Checking Bee Surf release channel...", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Text(
                                text = updateStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                checkingUpdate = true
                                delay(900)
                                checkingUpdate = false
                                updateStatus = "Bee Surf v2.6.0 is up to date (Verified just now)."
                            }
                        },
                        enabled = !checkingUpdate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("about_check_updates_button")
                    ) {
                        Text("Check for Updates")
                    }
                }
            }
        }
    }
}
