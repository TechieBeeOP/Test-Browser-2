package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.beeSurfDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bee_surf_prefs"
)

enum class ThemeMode(val label: String) {
    SYSTEM("Auto"),
    DAY("Day"),
    NIGHT("Night")
}

enum class WallpaperMode {
    GRADIENT,
    BING_DAILY,
    CUSTOM_GALLERY
}

enum class DohProvider(val label: String, val endpoint: String) {
    CLOUDFLARE("Cloudflare (1.1.1.1)", "https://cloudflare-dns.com/dns-query"),
    QUAD9("Quad9 (9.9.9.9)", "https://dns.quad9.net/dns-query"),
    GOOGLE("Google (8.8.8.8)", "https://dns.google/dns-query")
}

data class BrowserPreferences(
    val themeMode: ThemeMode = ThemeMode.NIGHT,
    val isDarkMode: Boolean = true,
    val userDisplayName: String = "TechieBeeOP",
    val wallpaperMode: WallpaperMode = WallpaperMode.BING_DAILY,
    val customWallpaperPath: String = "",
    val bingWallpaperUrl: String = "",
    val bingWallpaperTitle: String = "Daily Scenic Spotlight",
    val bingWallpaperIndex: Int = 0,
    val rotationIntervalHours: Int = 24,
    val lastWallpaperSyncMs: Long = 0L,
    val glassOverlayIntensity: Float = 0.35f,
    // Liquid Glass customization controls:
    // 0f..1f translucency (default 0.26f = true smoky 22-28% iOS glass in dark mode)
    val glassTranslucency: Float = 0.26f,
    // 0f..30f dp real-time backdrop blur intensity
    val glassBlurDp: Float = 18f,
    val adBlockEnabled: Boolean = true,
    val blockedTrackerCount: Long = 0L,
    val dohEnabled: Boolean = true,
    val dohProvider: DohProvider = DohProvider.CLOUDFLARE,
    val desktopModeEnabled: Boolean = false,
    // Granular Home Screen widget toggles
    val showClockCalendarWeather: Boolean = true,
    val showSpeedDial: Boolean = true,
    val showWidgets: Boolean = true,
    val showPrivacySyncCard: Boolean = true,
    val showHistory: Boolean = true,
    val showMarket: Boolean = true,
    // Weather manual city & Downloads folder customization
    val weatherCity: String = "San Francisco",
    val downloadDirectoryLabel: String = "Downloads / BeeSurf",
    val downloadTreeUri: String = "",
    // Web3 & Dark Reader customization
    val walletActiveNetwork: String = "Ethereum Mainnet",
    val walletWatchlist: String = "BTC,ETH,SOL,BNB",
    val darkReaderBrightness: Float = 1.0f,
    val darkReaderContrast: Float = 0.94f
) {
    fun resolveDarkTheme(systemDark: Boolean): Boolean = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DAY -> false
        ThemeMode.NIGHT -> true
    }

    fun watchlistSymbols(): List<String> = walletWatchlist
        .split(",")
        .map { it.trim().uppercase() }
        .filter { it.isNotBlank() }
        .ifEmpty { listOf("BTC", "ETH", "SOL", "BNB") }
}

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val USER_DISPLAY_NAME = stringPreferencesKey("user_display_name")
        val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val BING_WALLPAPER_URL = stringPreferencesKey("bing_wallpaper_url")
        val BING_WALLPAPER_TITLE = stringPreferencesKey("bing_wallpaper_title")
        val BING_WALLPAPER_INDEX = intPreferencesKey("bing_wallpaper_index")
        val ROTATION_INTERVAL_HOURS = intPreferencesKey("rotation_interval_hours")
        val LAST_WALLPAPER_SYNC_MS = longPreferencesKey("last_wallpaper_sync_ms")
        val GLASS_OVERLAY_INTENSITY = floatPreferencesKey("glass_overlay_intensity")
        val GLASS_TRANSLUCENCY = floatPreferencesKey("glass_translucency")
        val GLASS_BLUR_DP = floatPreferencesKey("glass_blur_dp")
        val AD_BLOCK_ENABLED = booleanPreferencesKey("ad_block_enabled")
        val BLOCKED_TRACKER_COUNT = longPreferencesKey("blocked_tracker_count")
        val DOH_ENABLED = booleanPreferencesKey("doh_enabled")
        val DOH_PROVIDER = stringPreferencesKey("doh_provider")
        val DESKTOP_MODE_ENABLED = booleanPreferencesKey("desktop_mode_enabled")
        val SHOW_CLOCK_CALENDAR_WEATHER = booleanPreferencesKey("show_clock_calendar_weather")
        val SHOW_SPEED_DIAL = booleanPreferencesKey("show_speed_dial")
        val SHOW_WIDGETS = booleanPreferencesKey("show_widgets")
        val SHOW_PRIVACY_SYNC_CARD = booleanPreferencesKey("show_privacy_sync_card")
        val SHOW_HISTORY = booleanPreferencesKey("show_history")
        val SHOW_MARKET = booleanPreferencesKey("show_market")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val DOWNLOAD_DIR_LABEL = stringPreferencesKey("download_dir_label")
        val DOWNLOAD_TREE_URI = stringPreferencesKey("download_tree_uri")
        val WALLET_ACTIVE_NETWORK = stringPreferencesKey("wallet_active_network")
        val WALLET_WATCHLIST = stringPreferencesKey("wallet_watchlist")
        val DARK_READER_BRIGHTNESS = floatPreferencesKey("dark_reader_brightness")
        val DARK_READER_CONTRAST = floatPreferencesKey("dark_reader_contrast")
    }

    val preferencesFlow: Flow<BrowserPreferences> = context.beeSurfDataStore.data.map { prefs ->
        val savedDark = prefs[Keys.IS_DARK_MODE] ?: true
        val savedThemeMode = ThemeMode.entries.firstOrNull {
            it.name == prefs[Keys.THEME_MODE]
        } ?: ThemeMode.SYSTEM

        BrowserPreferences(
            themeMode = savedThemeMode,
            isDarkMode = savedDark,
            userDisplayName = prefs[Keys.USER_DISPLAY_NAME] ?: "TechieBeeOP",
            wallpaperMode = WallpaperMode.entries.firstOrNull {
                it.name == prefs[Keys.WALLPAPER_MODE]
            } ?: WallpaperMode.BING_DAILY,
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH] ?: "",
            bingWallpaperUrl = prefs[Keys.BING_WALLPAPER_URL] ?: "",
            bingWallpaperTitle = prefs[Keys.BING_WALLPAPER_TITLE] ?: "Daily Scenic Spotlight",
            bingWallpaperIndex = prefs[Keys.BING_WALLPAPER_INDEX] ?: 0,
            rotationIntervalHours = (prefs[Keys.ROTATION_INTERVAL_HOURS] ?: 24).coerceIn(1, 168),
            lastWallpaperSyncMs = prefs[Keys.LAST_WALLPAPER_SYNC_MS] ?: 0L,
            glassOverlayIntensity = (prefs[Keys.GLASS_OVERLAY_INTENSITY] ?: 0.35f).coerceIn(0f, 1f),
            glassTranslucency = (prefs[Keys.GLASS_TRANSLUCENCY] ?: 0.26f).coerceIn(0f, 1f),
            glassBlurDp = (prefs[Keys.GLASS_BLUR_DP] ?: 18f).coerceIn(0f, 30f),
            adBlockEnabled = prefs[Keys.AD_BLOCK_ENABLED] ?: true,
            blockedTrackerCount = prefs[Keys.BLOCKED_TRACKER_COUNT] ?: 0L,
            dohEnabled = prefs[Keys.DOH_ENABLED] ?: true,
            dohProvider = DohProvider.entries.firstOrNull {
                it.name == prefs[Keys.DOH_PROVIDER]
            } ?: DohProvider.CLOUDFLARE,
            desktopModeEnabled = prefs[Keys.DESKTOP_MODE_ENABLED] ?: false,
            showClockCalendarWeather = prefs[Keys.SHOW_CLOCK_CALENDAR_WEATHER] ?: true,
            showSpeedDial = prefs[Keys.SHOW_SPEED_DIAL] ?: true,
            showWidgets = prefs[Keys.SHOW_WIDGETS] ?: true,
            showPrivacySyncCard = prefs[Keys.SHOW_PRIVACY_SYNC_CARD] ?: true,
            showHistory = prefs[Keys.SHOW_HISTORY] ?: true,
            showMarket = prefs[Keys.SHOW_MARKET] ?: true,
            weatherCity = prefs[Keys.WEATHER_CITY] ?: "San Francisco",
            downloadDirectoryLabel = prefs[Keys.DOWNLOAD_DIR_LABEL] ?: "Downloads / BeeSurf",
            downloadTreeUri = prefs[Keys.DOWNLOAD_TREE_URI] ?: "",
            walletActiveNetwork = prefs[Keys.WALLET_ACTIVE_NETWORK] ?: "Ethereum Mainnet",
            walletWatchlist = prefs[Keys.WALLET_WATCHLIST] ?: "BTC,ETH,SOL,BNB",
            darkReaderBrightness = (prefs[Keys.DARK_READER_BRIGHTNESS] ?: 1.0f).coerceIn(0.6f, 1.4f),
            darkReaderContrast = (prefs[Keys.DARK_READER_CONTRAST] ?: 0.94f).coerceIn(0.6f, 1.3f)
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.beeSurfDataStore.edit {
            it[Keys.THEME_MODE] = mode.name
            when (mode) {
                ThemeMode.DAY -> it[Keys.IS_DARK_MODE] = false
                ThemeMode.NIGHT -> it[Keys.IS_DARK_MODE] = true
                ThemeMode.SYSTEM -> Unit
            }
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.beeSurfDataStore.edit {
            it[Keys.IS_DARK_MODE] = enabled
            it[Keys.THEME_MODE] = if (enabled) ThemeMode.NIGHT.name else ThemeMode.DAY.name
        }
    }

    suspend fun setGlassTranslucency(translucency: Float) {
        context.beeSurfDataStore.edit {
            it[Keys.GLASS_TRANSLUCENCY] = translucency.coerceIn(0f, 1f)
        }
    }

    suspend fun setGlassBlurDp(blurDp: Float) {
        context.beeSurfDataStore.edit {
            it[Keys.GLASS_BLUR_DP] = blurDp.coerceIn(0f, 30f)
        }
    }

    suspend fun setWallpaperMode(mode: WallpaperMode) {
        context.beeSurfDataStore.edit { it[Keys.WALLPAPER_MODE] = mode.name }
    }

    suspend fun setCustomWallpaperPath(path: String) {
        context.beeSurfDataStore.edit {
            it[Keys.CUSTOM_WALLPAPER_PATH] = path
            it[Keys.WALLPAPER_MODE] = WallpaperMode.CUSTOM_GALLERY.name
        }
    }

    suspend fun setBingWallpaper(url: String, title: String, index: Int) {
        context.beeSurfDataStore.edit {
            it[Keys.BING_WALLPAPER_URL] = url
            it[Keys.BING_WALLPAPER_TITLE] = title
            it[Keys.BING_WALLPAPER_INDEX] = index
            it[Keys.LAST_WALLPAPER_SYNC_MS] = System.currentTimeMillis()
        }
    }

    suspend fun setRotationIntervalHours(hours: Int) {
        context.beeSurfDataStore.edit {
            it[Keys.ROTATION_INTERVAL_HOURS] = hours.coerceIn(1, 168)
        }
    }

    suspend fun setGlassOverlayIntensity(intensity: Float) {
        context.beeSurfDataStore.edit {
            it[Keys.GLASS_OVERLAY_INTENSITY] = intensity.coerceIn(0f, 1f)
        }
    }

    suspend fun setAdBlockEnabled(enabled: Boolean) {
        context.beeSurfDataStore.edit { it[Keys.AD_BLOCK_ENABLED] = enabled }
    }

    suspend fun incrementBlockedCount(delta: Long = 1L) {
        context.beeSurfDataStore.edit { prefs ->
            prefs[Keys.BLOCKED_TRACKER_COUNT] = (prefs[Keys.BLOCKED_TRACKER_COUNT] ?: 0L) + delta
        }
    }

    suspend fun resetBlockedCount() {
        context.beeSurfDataStore.edit { it[Keys.BLOCKED_TRACKER_COUNT] = 0L }
    }

    suspend fun setDohEnabled(enabled: Boolean) {
        context.beeSurfDataStore.edit { it[Keys.DOH_ENABLED] = enabled }
    }

    suspend fun setDohProvider(provider: DohProvider) {
        context.beeSurfDataStore.edit { it[Keys.DOH_PROVIDER] = provider.name }
    }

    suspend fun setDesktopModeEnabled(enabled: Boolean) {
        context.beeSurfDataStore.edit { it[Keys.DESKTOP_MODE_ENABLED] = enabled }
    }

    suspend fun setHomeModuleVisibility(
        showSpeedDial: Boolean? = null,
        showWidgets: Boolean? = null,
        showHistory: Boolean? = null,
        showMarket: Boolean? = null,
        showClockCalendarWeather: Boolean? = null,
        showPrivacySyncCard: Boolean? = null
    ) {
        context.beeSurfDataStore.edit { prefs ->
            showSpeedDial?.let { prefs[Keys.SHOW_SPEED_DIAL] = it }
            showWidgets?.let { prefs[Keys.SHOW_WIDGETS] = it }
            showHistory?.let { prefs[Keys.SHOW_HISTORY] = it }
            showMarket?.let { prefs[Keys.SHOW_MARKET] = it }
            showClockCalendarWeather?.let { prefs[Keys.SHOW_CLOCK_CALENDAR_WEATHER] = it }
            showPrivacySyncCard?.let { prefs[Keys.SHOW_PRIVACY_SYNC_CARD] = it }
        }
    }

    suspend fun setWeatherCity(city: String) {
        val trimmed = city.trim().ifBlank { "San Francisco" }
        context.beeSurfDataStore.edit { it[Keys.WEATHER_CITY] = trimmed }
    }

    suspend fun setDownloadDirectory(label: String, treeUri: String = "") {
        context.beeSurfDataStore.edit {
            it[Keys.DOWNLOAD_DIR_LABEL] = label
            it[Keys.DOWNLOAD_TREE_URI] = treeUri
        }
    }

    suspend fun setWalletActiveNetwork(network: String) {
        context.beeSurfDataStore.edit { it[Keys.WALLET_ACTIVE_NETWORK] = network }
    }

    suspend fun setWalletWatchlist(symbolsCsv: String) {
        context.beeSurfDataStore.edit { it[Keys.WALLET_WATCHLIST] = symbolsCsv }
    }

    suspend fun setDarkReaderCalibration(brightness: Float, contrast: Float) {
        context.beeSurfDataStore.edit {
            it[Keys.DARK_READER_BRIGHTNESS] = brightness.coerceIn(0.6f, 1.4f)
            it[Keys.DARK_READER_CONTRAST] = contrast.coerceIn(0.6f, 1.3f)
        }
    }

    suspend fun applyCloudProfile(
        displayName: String,
        darkMode: Boolean,
        wallpaperMode: WallpaperMode,
        rotationIntervalHours: Int,
        adBlockEnabled: Boolean,
        dohEnabled: Boolean,
        dohProvider: DohProvider,
        desktopModeEnabled: Boolean,
        showSpeedDial: Boolean,
        showWidgets: Boolean,
        showHistory: Boolean,
        showMarket: Boolean
    ) {
        context.beeSurfDataStore.edit { prefs ->
            prefs[Keys.USER_DISPLAY_NAME] = displayName
            prefs[Keys.IS_DARK_MODE] = darkMode
            prefs[Keys.THEME_MODE] = if (darkMode) ThemeMode.NIGHT.name else ThemeMode.DAY.name
            prefs[Keys.WALLPAPER_MODE] = wallpaperMode.name
            prefs[Keys.ROTATION_INTERVAL_HOURS] = rotationIntervalHours.coerceIn(1, 168)
            prefs[Keys.AD_BLOCK_ENABLED] = adBlockEnabled
            prefs[Keys.DOH_ENABLED] = dohEnabled
            prefs[Keys.DOH_PROVIDER] = dohProvider.name
            prefs[Keys.DESKTOP_MODE_ENABLED] = desktopModeEnabled
            prefs[Keys.SHOW_SPEED_DIAL] = showSpeedDial
            prefs[Keys.SHOW_WIDGETS] = showWidgets
            prefs[Keys.SHOW_HISTORY] = showHistory
            prefs[Keys.SHOW_MARKET] = showMarket
        }
    }
}
