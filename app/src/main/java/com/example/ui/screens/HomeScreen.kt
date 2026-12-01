package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserPreferences
import com.example.data.local.HistoryEntity
import com.example.data.remote.MarketQuote
import com.example.data.remote.WeatherSnapshot
import com.example.ui.components.GoogleGIcon
import com.example.ui.components.GoogleLensIcon
import com.example.ui.components.GoogleMicIcon
import com.example.ui.components.PastelTone
import com.example.ui.components.SolarIconType
import com.example.ui.components.SolarOutlineIcon
import com.example.ui.components.SolarPastelIconBox
import com.example.ui.theme.LiquidGlassCircleButton
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    prefs: BrowserPreferences,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    marketQuotes: List<MarketQuote>,
    weather: WeatherSnapshot,
    walletTotalUsd: Double,
    openTabsCount: Int,
    focusSearchSignal: Int,
    isSignedIn: Boolean,
    onOpenUrl: (String) -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenEditHomeLayout: () -> Unit,
    onSelectWeatherCity: (String) -> Unit,
    onAddSpeedDialClick: () -> Unit,
    onRemoveSpeedDial: (String) -> Unit,
    onClearHistory: () -> Unit,
    onCycleWallpaper: () -> Unit,
    onOpenWallpaperStudio: () -> Unit,
    onRefreshMarket: () -> Unit,
    onVoiceError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showWeatherCityDialog by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val palette = LocalLiquidGlassPalette.current

    // Live ticking clock for iOS 26 Clock & Calendar glass widget
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(prefs.showClockCalendarWeather) {
        if (prefs.showClockCalendarWeather) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                searchQuery = spoken
                onOpenUrl(spoken)
            }
        }
    }

    LaunchedEffect(focusSearchSignal) {
        if (focusSearchSignal > 0) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val filteredQuotes = remember(marketQuotes, prefs.walletWatchlist) {
        val watch = prefs.watchlistSymbols()
        val matched = marketQuotes.filter { it.symbol in watch }
        if (matched.isNotEmpty()) matched.take(4) else marketQuotes.take(4)
    }

    val isMinimalMode = !prefs.showClockCalendarWeather &&
        !prefs.showSpeedDial &&
        !prefs.showMarket &&
        !prefs.showPrivacySyncCard &&
        !prefs.showHistory

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                // Generous open wallpaper breathing space above the floating capsule bar
                bottom = 196.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top Header: Circular Frosted-Glass Profile Avatar (left) + Two-line Greeting + Settings Gear (right)
            item(key = "home_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassCircleButton(
                        onClick = onProfileClick,
                        size = 48.dp,
                        modifier = Modifier.testTag("home_profile_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSignedIn) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            SolarOutlineIcon(
                                type = SolarIconType.PROFILE,
                                tint = if (isSignedIn) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                strokeWidth = 1.6.dp,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    // Clean two-line greeting ("Welcome,\nTechieBeeOP") so username never truncates
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_greeting_text")
                    ) {
                        Text(
                            text = "Welcome,",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                        Text(
                            text = prefs.userDisplayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            lineHeight = 28.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    LiquidGlassCircleButton(
                        onClick = onSettingsClick,
                        size = 48.dp,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        SolarOutlineIcon(
                            type = SolarIconType.SETTINGS,
                            tint = MaterialTheme.colorScheme.onSurface,
                            strokeWidth = 1.6.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // 2. Authentic Google Search Bar (4-Color 'G' Left, 4-Color Lens & 4-Color Mic Right)
            item(key = "home_search_bar") {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(29.dp),
                    elevation = 14.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Official 4-color Google 'G' logo
                        GoogleGIcon(modifier = Modifier.size(22.dp))

                        Spacer(Modifier.width(12.dp))

                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search or enter URL",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        if (searchQuery.isNotBlank()) {
                                            val q = searchQuery
                                            searchQuery = ""
                                            onOpenUrl(q)
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("home_search_input")
                            )
                        }

                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Right: Authentic 4-color Google Lens & 4-color Voice Mic side-by-side
                        IconButton(
                            onClick = { onOpenUrl("https://lens.google.com/") },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("home_lens_button")
                        ) {
                            GoogleLensIcon(modifier = Modifier.size(22.dp))
                        }

                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search on Bee Surf")
                                }
                                runCatching { voiceLauncher.launch(intent) }
                                    .onFailure { onVoiceError("Voice input is not available on this device") }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("home_voice_button")
                        ) {
                            GoogleMicIcon(modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }

            // 3. iOS 26 Liquid Glass Clock, Calendar & Compact Weather Widgets Row
            if (prefs.showClockCalendarWeather) {
                item(key = "section_clock_calendar_weather") {
                    ClockCalendarWeatherRow(
                        nowMs = nowMs,
                        weather = weather,
                        onWeatherClick = { showWeatherCityDialog = true }
                    )
                }
            }

            // 4. Compact Horizontal Speed Dial Pill Bar (+ quick Bookmarks pill)
            if (prefs.showSpeedDial) {
                item(key = "section_speed_dial_pills") {
                    val speedDialItems = bookmarks.filter { it.isSpeedDial }.take(10)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(speedDialItems, key = { it.id }) { item ->
                            SpeedDialPillChip(
                                bookmark = item,
                                onClick = { onOpenUrl(item.url) }
                            )
                        }
                        item(key = "home_bookmarks_pill") {
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("home_bookmarks_pill")
                                    .clickable(onClick = onOpenBookmarks),
                                shape = RoundedCornerShape(22.dp),
                                elevation = 6.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SolarOutlineIcon(
                                        type = SolarIconType.STAR,
                                        tint = Color(0xFFF59E0B),
                                        strokeWidth = 1.6.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Bookmarks",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        item(key = "add_speed_dial_pill") {
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("add_speed_dial_button")
                                    .clickable(onClick = onAddSpeedDialClick),
                                shape = RoundedCornerShape(22.dp),
                                elevation = 6.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add speed dial",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Add",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Asymmetric 2-Column Frosted Glass Bento Grid:
            //    Left: Tall 2-row Crypto & Market Glass Card (prefs.showMarket)
            //    Right: Stacked Web3 Wallet (prefs.showMarket) + Privacy & Cloud Sync Status Card (prefs.showPrivacySyncCard)
            if (prefs.showMarket || prefs.showPrivacySyncCard) {
                item(key = "section_asymmetric_bento") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left Tall 2-Row Liquid Glass Card: Crypto & Market Pulse
                        if (prefs.showMarket) {
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .weight(1.06f)
                                    .fillMaxHeight(),
                                shape = RoundedCornerShape(28.dp),
                                elevation = 12.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            SolarPastelIconBox(
                                                type = SolarIconType.MARKET,
                                                tone = PastelTone.SOFT_BLUE,
                                                boxSize = 36.dp,
                                                iconSize = 18.dp,
                                                cornerRadius = 11.dp
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "Markets",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Live Pulse",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .clickable(onClick = onRefreshMarket),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            SolarOutlineIcon(
                                                type = SolarIconType.REFRESH,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                strokeWidth = 1.5.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        filteredQuotes.forEach { quote ->
                                            val isUp = quote.change24hPct >= 0.0
                                            val deltaColor = if (isUp) palette.positiveAccent else palette.negativeAccent
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(palette.cardInnerSurface)
                                                    .clickable { onOpenUrl(quote.chartUrl) }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(
                                                        text = quote.symbol,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFamily = MonoFontFamily,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = quote.category,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 9.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = "$" + String.format(Locale.US, "%,.0f", quote.priceUsd),
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFamily = MonoFontFamily
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = (if (isUp) "+" else "") + String.format(Locale.US, "%.1f%%", quote.change24hPct),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = deltaColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Right Column: Stacked Web3 Wallet + Privacy & Cloud Sync Status Cards
                        Column(
                            modifier = Modifier
                                .weight(if (prefs.showMarket) 0.94f else 1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (prefs.showMarket) {
                                LiquidGlassSurface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .testTag("bento_wallet_card")
                                        .clickable(onClick = onOpenWallet),
                                    shape = RoundedCornerShape(26.dp),
                                    elevation = 12.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            SolarPastelIconBox(
                                                type = SolarIconType.WALLET,
                                                tone = PastelTone.WARM_AMBER,
                                                boxSize = 38.dp,
                                                iconSize = 19.dp,
                                                cornerRadius = 12.dp
                                            )
                                            Text(
                                                text = prefs.walletActiveNetwork,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1
                                            )
                                        }

                                        Spacer(Modifier.height(10.dp))

                                        Column {
                                            Text(
                                                text = "Web3 Wallet",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "$" + String.format(Locale.US, "%,.0f", walletTotalUsd),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "ETH • BNB • SOL",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // Privacy & Cloud Sync Status Card
                            if (prefs.showPrivacySyncCard) {
                                LiquidGlassSurface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (prefs.showMarket) Modifier.weight(1f) else Modifier)
                                        .testTag("widget_privacy_sync_card")
                                        .clickable(onClick = onOpenWallpaperStudio),
                                    shape = RoundedCornerShape(26.dp),
                                    elevation = 12.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            SolarPastelIconBox(
                                                type = if (isSignedIn) SolarIconType.CLOUD_SYNC else SolarIconType.SHIELD,
                                                tone = PastelTone.MINT_GREEN,
                                                boxSize = 38.dp,
                                                iconSize = 19.dp,
                                                cornerRadius = 12.dp
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .clickable(onClick = onCycleWallpaper),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                SolarOutlineIcon(
                                                    type = SolarIconType.WALLPAPER,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    strokeWidth = 1.5.dp,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(10.dp))

                                        Column {
                                            Text(
                                                text = if (isSignedIn) "Cloud Synced" else "Privacy Shield",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${prefs.blockedTrackerCount} blocked",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = MonoFontFamily
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "$openTabsCount tabs • ${if (prefs.dohEnabled) "DoH On" else "DoH Off"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Compact Recent History Strip (when enabled & populated)
            if (prefs.showHistory && history.isNotEmpty()) {
                item(key = "section_history") {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        elevation = 10.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SolarOutlineIcon(
                                        type = SolarIconType.HISTORY,
                                        tint = MaterialTheme.colorScheme.primary,
                                        strokeWidth = 1.6.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Recent History",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onClearHistory)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                history.take(3).forEach { entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(palette.cardInnerSurface)
                                            .clickable { onOpenUrl(entry.url) }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = entry.url.removePrefix("https://").removePrefix("http://"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Compact "Edit Home" Frosted Pill — stays accessible even in Minimal Edge-to-Edge Wallpaper Mode
            item(key = "home_edit_layout_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isMinimalMode) 10.dp else 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("home_edit_layout_button")
                            .clickable(onClick = onOpenEditHomeLayout),
                        shape = RoundedCornerShape(20.dp),
                        elevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            SolarOutlineIcon(
                                type = SolarIconType.EDIT,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                strokeWidth = 1.6.dp,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isMinimalMode) "Customize Widgets" else "Edit Home",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWeatherCityDialog) {
        WeatherCityPickerDialog(
            currentCity = prefs.weatherCity,
            onSelectCity = { city ->
                onSelectWeatherCity(city)
                showWeatherCityDialog = false
            },
            onDismiss = { showWeatherCityDialog = false }
        )
    }
}

@Composable
private fun ClockCalendarWeatherRow(
    nowMs: Long,
    weather: WeatherSnapshot,
    onWeatherClick: () -> Unit
) {
    val date = remember(nowMs) { Date(nowMs) }
    val timeText = remember(nowMs / 1000L) {
        SimpleDateFormat("h:mm", Locale.getDefault()).format(date)
    }
    val amPmText = remember(nowMs / 60_000L) {
        SimpleDateFormat("a", Locale.getDefault()).format(date)
    }
    val weekdayText = remember(nowMs / 60_000L) {
        SimpleDateFormat("EEE", Locale.getDefault()).format(date).uppercase()
    }
    val dayNumberText = remember(nowMs / 60_000L) {
        SimpleDateFormat("dd", Locale.getDefault()).format(date)
    }
    val monthText = remember(nowMs / 60_000L) {
        SimpleDateFormat("MMM", Locale.getDefault()).format(date)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Card: Live iOS 26 Clock & Calendar Glass Widget
        LiquidGlassSurface(
            modifier = Modifier
                .weight(1.06f)
                .fillMaxHeight()
                .testTag("home_clock_calendar_widget"),
            shape = RoundedCornerShape(26.dp),
            elevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SolarPastelIconBox(
                            type = SolarIconType.CLOCK,
                            tone = PastelTone.LAVENDER,
                            boxSize = 32.dp,
                            iconSize = 16.dp,
                            cornerRadius = 10.dp
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = weekdayText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SolarOutlineIcon(
                            type = SolarIconType.CALENDAR,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            strokeWidth = 1.5.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$monthText $dayNumberText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = amPmText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }

        // Right Card: Compact Manual-City Weather Glass Widget
        LiquidGlassSurface(
            modifier = Modifier
                .weight(0.94f)
                .fillMaxHeight()
                .testTag("home_weather_widget")
                .clickable(onClick = onWeatherClick),
            shape = RoundedCornerShape(26.dp),
            elevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SolarPastelIconBox(
                        type = SolarIconType.WEATHER,
                        tone = PastelTone.WARM_AMBER,
                        boxSize = 32.dp,
                        iconSize = 17.dp,
                        cornerRadius = 10.dp
                    )
                    Text(
                        text = "H:${weather.highC}° L:${weather.lowC}°",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Spacer(Modifier.height(6.dp))

                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${weather.tempC}°",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = weather.condition,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    Text(
                        text = weather.city,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedDialPillChip(
    bookmark: BookmarkEntity,
    onClick: () -> Unit
) {
    val badgeColor = remember(bookmark.accentHex) {
        runCatching { Color(bookmark.accentHex.toColorInt()) }.getOrDefault(Color(0xFFD97706))
    }

    LiquidGlassSurface(
        modifier = Modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        elevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 7.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.22f))
                    .border(0.8.dp, badgeColor.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bookmark.title.take(1).uppercase(),
                    color = badgeColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = bookmark.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
