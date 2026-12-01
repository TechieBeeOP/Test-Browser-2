package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.BrowserPreferences
import com.example.ui.components.PastelTone
import com.example.ui.components.SolarIconType
import com.example.ui.components.SolarPastelIconBox
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette

/**
 * "Edit Home & Layout" Liquid Glass Customization Sheet:
 * Individual Show/Hide toggles for every iOS 26 widget & start-page card.
 * Disabling all toggles collapses the home layout to a minimal edge-to-edge wallpaper canvas.
 */
@Composable
fun EditHomeLayoutSheet(
    prefs: BrowserPreferences,
    onToggleClockCalendarWeather: (Boolean) -> Unit,
    onToggleSpeedDial: (Boolean) -> Unit,
    onToggleMarket: (Boolean) -> Unit,
    onTogglePrivacySync: (Boolean) -> Unit,
    onToggleHistory: (Boolean) -> Unit,
    onSelectWeatherCity: (String) -> Unit,
    onOpenWallpaperStudio: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    var showCityPicker by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.62f))
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(30.dp),
            elevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SolarPastelIconBox(
                            type = SolarIconType.WALLPAPER,
                            tone = PastelTone.LAVENDER,
                            boxSize = 42.dp,
                            iconSize = 21.dp,
                            cornerRadius = 13.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Edit Home & Layout", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Toggle widgets or strip down to pure wallpaper",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_edit_home_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close layout editor")
                    }
                }

                HomeWidgetToggleRow(
                    title = "Clock, Calendar & Weather",
                    subtitle = "iOS 26 glass widgets • City: ${prefs.weatherCity}",
                    iconType = SolarIconType.WEATHER,
                    tone = PastelTone.SOFT_BLUE,
                    checked = prefs.showClockCalendarWeather,
                    tag = "toggle_home_clock_weather",
                    onCheckedChange = onToggleClockCalendarWeather,
                    onRowClick = { showCityPicker = true }
                )

                HomeWidgetToggleRow(
                    title = "Speed Dial Shortcuts",
                    subtitle = "Horizontal quick-launch bookmark pills",
                    iconType = SolarIconType.STAR,
                    tone = PastelTone.WARM_AMBER,
                    checked = prefs.showSpeedDial,
                    tag = "toggle_home_speed_dial",
                    onCheckedChange = onToggleSpeedDial
                )

                HomeWidgetToggleRow(
                    title = "Crypto & Market Cards",
                    subtitle = "Live BTC, ETH, SOL & Web3 Bento card",
                    iconType = SolarIconType.MARKET,
                    tone = PastelTone.MINT_GREEN,
                    checked = prefs.showMarket,
                    tag = "toggle_home_market",
                    onCheckedChange = onToggleMarket
                )

                HomeWidgetToggleRow(
                    title = "Privacy & Cloud Sync Card",
                    subtitle = "Blocked tracker shield & Firebase Sync badge",
                    iconType = SolarIconType.SHIELD,
                    tone = PastelTone.LAVENDER,
                    checked = prefs.showPrivacySyncCard,
                    tag = "toggle_home_privacy_sync",
                    onCheckedChange = onTogglePrivacySync
                )

                HomeWidgetToggleRow(
                    title = "Recent History Card",
                    subtitle = "Jump back into recently visited sites",
                    iconType = SolarIconType.HISTORY,
                    tone = PastelTone.CORAL,
                    checked = prefs.showHistory,
                    tag = "toggle_home_history",
                    onCheckedChange = onToggleHistory
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onToggleClockCalendarWeather(false)
                            onToggleSpeedDial(false)
                            onToggleMarket(false)
                            onTogglePrivacySync(false)
                            onToggleHistory(false)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_minimal_mode_button")
                    ) {
                        Text("Minimal Mode", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onToggleClockCalendarWeather(true)
                            onToggleSpeedDial(true)
                            onToggleMarket(true)
                            onTogglePrivacySync(true)
                            onToggleHistory(true)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Show All", maxLines = 1)
                    }
                }

                Button(
                    onClick = onOpenWallpaperStudio,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Change Backdrop & Wallpaper")
                }
            }
        }
    }

    if (showCityPicker) {
        WeatherCityPickerDialog(
            currentCity = prefs.weatherCity,
            onSelectCity = { city ->
                onSelectWeatherCity(city)
                showCityPicker = false
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun HomeWidgetToggleRow(
    title: String,
    subtitle: String,
    iconType: SolarIconType,
    tone: PastelTone,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
    onRowClick: (() -> Unit)? = null
) {
    val palette = LocalLiquidGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.cardInnerSurface)
            .clickable { onRowClick?.invoke() ?: onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SolarPastelIconBox(
            type = iconType,
            tone = tone,
            boxSize = 36.dp,
            iconSize = 18.dp,
            cornerRadius = 11.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
fun WeatherCityPickerDialog(
    currentCity: String,
    onSelectCity: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var cityInput by remember { mutableStateOf(currentCity) }
    val presets = listOf("San Francisco", "New York", "London", "Tokyo", "Singapore", "Dubai", "Mumbai", "Bengaluru")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Weather Widget City") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Choose a city manually for the Liquid Glass Weather widget (no GPS needed).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = cityInput,
                    onValueChange = { cityInput = it },
                    label = { Text("City Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (cityInput.equals(preset, true)) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { cityInput = preset }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (cityInput.equals(preset, true)) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (cityInput.isNotBlank()) onSelectCity(cityInput.trim())
                }
            ) { Text("Update City") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
