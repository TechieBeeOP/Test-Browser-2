package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette

/**
 * Clean 2-row x 3-column Center Orb Quick Actions Popover (6 items total, zero duplicates):
 * - Top Row: New Tab, Video Grabber, Extensions (opens floating interactive Extensions Popover)
 * - Bottom Row: Gemini AI (https://gemini.google.com), Muse AI (https://ai.meta.com/muse), Browser Menu
 */
@Composable
fun QuickActionSheetCard(
    detectedMediaCount: Int,
    activeExtensionsCount: Int,
    onNewTab: () -> Unit,
    onVideoGrabber: () -> Unit,
    onExtensions: () -> Unit,
    onGeminiAi: () -> Unit,
    onMuseAi: () -> Unit,
    onBrowserMenu: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 88.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(30.dp),
            elevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Quick Actions",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Bee Surf Command Center",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_quick_actions_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close quick actions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Top Row: New Tab, Video Grabber, Extensions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SolarPastelFeatureTile(
                        title = "New Tab",
                        subtitle = "Instant",
                        iconType = SolarIconType.NEW_TAB,
                        tone = PastelTone.SOFT_BLUE,
                        tag = "quick_action_new_tab",
                        onClick = onNewTab,
                        modifier = Modifier.weight(1f)
                    )
                    SolarPastelFeatureTile(
                        title = "Video Grabber",
                        subtitle = if (detectedMediaCount > 0) "$detectedMediaCount found" else "Sniffer",
                        iconType = SolarIconType.VIDEO_GRABBER,
                        tone = PastelTone.CORAL,
                        tag = "quick_action_video_grabber",
                        onClick = onVideoGrabber,
                        modifier = Modifier.weight(1f)
                    )
                    SolarPastelFeatureTile(
                        title = "Extensions",
                        subtitle = "$activeExtensionsCount active",
                        iconType = SolarIconType.EXTENSIONS,
                        tone = PastelTone.LAVENDER,
                        tag = "quick_action_extensions",
                        onClick = onExtensions,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Bottom Row: Gemini AI, Muse AI, Browser Menu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SolarPastelFeatureTile(
                        title = "Gemini AI",
                        subtitle = "Google AI",
                        iconType = SolarIconType.GEMINI,
                        tone = PastelTone.SOFT_BLUE,
                        tag = "quick_action_gemini_ai",
                        onClick = onGeminiAi,
                        modifier = Modifier.weight(1f)
                    )
                    SolarPastelFeatureTile(
                        title = "Muse AI",
                        subtitle = "Meta Agent",
                        iconType = SolarIconType.MUSE_AI,
                        tone = PastelTone.MINT_GREEN,
                        tag = "quick_action_muse_ai",
                        onClick = onMuseAi,
                        modifier = Modifier.weight(1f)
                    )
                    SolarPastelFeatureTile(
                        title = "Browser Menu",
                        subtitle = "All Tools",
                        iconType = SolarIconType.MENU,
                        tone = PastelTone.WARM_AMBER,
                        tag = "quick_action_browser_menu",
                        onClick = onBrowserMenu,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * Full Browser Menu / Apps & Tools Sheet:
 * - Includes Web3 Wallet, Bookmarks Manager, Downloads, Extensions Popover, Ad-Blocker Toggle,
 *   Wallpapers, True Active Desktop View Toggle (Desktop View / Mobile View), Day/Night/Auto Theme Toggle,
 *   Settings, AND preserves the dedicated bottom utility row: History, Save (Bookmark), Share.
 */
@Composable
fun BrowserMenuSheetCard(
    title: String,
    themeMode: ThemeMode,
    isDarkMode: Boolean,
    desktopModeEnabled: Boolean,
    adBlockEnabled: Boolean,
    bookmarksCount: Int,
    hasActivePage: Boolean,
    isActivePageBookmarked: Boolean,
    onWeb3Wallet: () -> Unit,
    onBookmarksManager: () -> Unit,
    onDownloads: () -> Unit,
    onExtensions: () -> Unit,
    onToggleAdBlock: () -> Unit,
    onCastToTv: () -> Unit,
    onSettings: () -> Unit,
    onBookmarkCurrentPage: () -> Unit,
    onShareCurrentPage: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onHistory: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 88.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            shape = RoundedCornerShape(30.dp),
            elevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close menu",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Row 1: Web3 Wallet, Bookmarks Manager, Downloads
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SolarPastelFeatureTile(
                        title = "Web3 Wallet",
                        subtitle = "Multi-chain",
                        iconType = SolarIconType.WALLET,
                        tone = PastelTone.WARM_AMBER,
                        tag = "menu_wallet_button",
                        onClick = onWeb3Wallet,
                        modifier = Modifier.weight(1f)
                    )
                    SolarPastelFeatureTile(
                        title = "Bookmarks",
                        subtitle = "$bookmarksCount saved",
                        iconType = SolarIconType.BOOKMARK,
                        tone = PastelTone.CORAL,
                        tag = "menu_bookmarks_manager_button",
                        onClick = onBookmarksManager,
                        modifier = Modifier.weight(1f)
                    )
                    SolarPastelFeatureTile(
                        title = "Downloads",
                        subtitle = "Queue",
                        iconType = SolarIconType.DOWNLOADS,
                        tone = PastelTone.SOFT_BLUE,
                        tag = "menu_downloads_button",
                        onClick = onDownloads,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Row 2: Extensions Popover, Ad-Blocker Toggle, Cast TV
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SolarPastelFeatureTile(
                        title = "Extensions",
                        subtitle = "Popup Hub",
                        iconType = SolarIconType.EXTENSIONS,
                        tone = PastelTone.LAVENDER,
                        tag = "menu_extensions_button",
                        onClick = onExtensions,
                        modifier = Modifier.weight(1f)
                    )
                    SolarPastelFeatureTile(
                        title = "Ad-Blocker",
                        subtitle = if (adBlockEnabled) "Shield On" else "Paused",
                        iconType = SolarIconType.SHIELD,
                        tone = PastelTone.MINT_GREEN,
                        tag = "menu_adblock_toggle",
                        isActive = adBlockEnabled,
                        onClick = onToggleAdBlock,
                        modifier = Modifier.weight(1f)
                    )
                    SolarPastelFeatureTile(
                        title = "Cast TV",
                        subtitle = "Chromecast",
                        iconType = SolarIconType.CAST,
                        tone = PastelTone.SOFT_BLUE,
                        tag = "menu_cast_button",
                        onClick = onCastToTv,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Row 3: Active Desktop View Toggle, Adaptive Theme Switcher (Day/Night/Auto), Settings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SolarOutlineUtilityTile(
                        title = if (desktopModeEnabled) "Desktop View" else "Mobile View",
                        subtitle = if (desktopModeEnabled) "1280px Active" else "Tap for 1280px",
                        iconType = SolarIconType.DESKTOP,
                        isActive = desktopModeEnabled,
                        tag = "menu_desktop_toggle",
                        onClick = onToggleDesktopMode,
                        modifier = Modifier.weight(1f)
                    )
                    SolarOutlineUtilityTile(
                        title = when (themeMode) {
                            ThemeMode.SYSTEM -> "Auto Theme"
                            ThemeMode.DAY -> "Day Glass"
                            ThemeMode.NIGHT -> "Night Glass"
                        },
                        subtitle = if (isDarkMode) "Dark Active" else "Light Active",
                        iconType = if (isDarkMode) SolarIconType.THEME_MOON else SolarIconType.THEME_SUN,
                        isActive = false,
                        tag = "menu_theme_toggle",
                        onClick = onCycleThemeMode,
                        modifier = Modifier.weight(1f)
                    )
                    SolarOutlineUtilityTile(
                        title = "Settings",
                        subtitle = "Customize",
                        iconType = SolarIconType.SETTINGS,
                        isActive = false,
                        tag = "menu_settings_button",
                        onClick = onSettings,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Row 4: Dedicated Bottom Utility Pills — History, Save (Bookmark), Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactSolarPill(
                        label = "History",
                        iconType = SolarIconType.HISTORY,
                        onClick = onHistory,
                        tag = "menu_history_pill",
                        modifier = Modifier.weight(1f)
                    )
                    CompactSolarPill(
                        label = if (isActivePageBookmarked && hasActivePage) "Saved" else "Save",
                        iconType = if (isActivePageBookmarked && hasActivePage) SolarIconType.STAR else SolarIconType.BOOKMARK,
                        isHighlighted = isActivePageBookmarked && hasActivePage,
                        onClick = {
                            if (hasActivePage) onBookmarkCurrentPage()
                            else onBookmarksManager()
                        },
                        tag = "menu_bookmark_pill",
                        modifier = Modifier.weight(1f)
                    )
                    CompactSolarPill(
                        label = "Share",
                        iconType = SolarIconType.SHARE,
                        onClick = onShareCurrentPage,
                        tag = "menu_share_pill",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SolarPastelFeatureTile(
    title: String,
    subtitle: String,
    iconType: SolarIconType,
    tone: PastelTone,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false
) {
    val palette = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(20.dp)
    // Light mode: use brighter white glass tile; dark mode: existing cardInnerSurface
    val tileBg = when {
        isActive -> MaterialTheme.colorScheme.primary.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
        palette.isDark -> palette.cardInnerSurface
        else -> Color(0xFFFFFFFF).copy(alpha = 0.76f)
    }
    val tileBorder = when {
        isActive -> Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), shape)
        !palette.isDark -> Modifier.border(0.8.dp, Color(0xBBFFFFFF), shape)
        else -> Modifier
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(tileBg)
            .then(tileBorder)
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SolarPastelIconBox(
            type = iconType,
            tone = tone,
            boxSize = 42.dp,
            iconSize = 21.dp,
            cornerRadius = 14.dp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SolarOutlineUtilityTile(
    title: String,
    subtitle: String,
    iconType: SolarIconType,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false
) {
    val palette = LocalLiquidGlassPalette.current
    val shape = RoundedCornerShape(20.dp)
    val utilTileBg = when {
        isActive -> MaterialTheme.colorScheme.primary.copy(alpha = if (palette.isDark) 0.24f else 0.15f)
        palette.isDark -> palette.cardInnerSurface
        else -> Color(0xFFFFFFFF).copy(alpha = 0.76f)
    }
    val utilTileBorder = when {
        isActive -> Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), shape)
        !palette.isDark -> Modifier.border(0.8.dp, Color(0xBBFFFFFF), shape)
        else -> Modifier
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(utilTileBg)
            .then(utilTileBorder)
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = if (palette.isDark) 0.06f else 0.08f)
                ),
            contentAlignment = Alignment.Center
        ) {
            SolarOutlineIcon(
                type = iconType,
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                strokeWidth = 1.6.dp,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompactSolarPill(
    label: String,
    iconType: SolarIconType,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false
) {
    val palette = LocalLiquidGlassPalette.current
    val pillShape = RoundedCornerShape(22.dp)
    val pillBg = when {
        isHighlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
        palette.isDark -> palette.cardInnerSurface
        else -> Color(0xFFFFFFFF).copy(alpha = 0.76f)
    }
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(pillShape)
            .background(pillBg)
            .then(
                if (!palette.isDark && !isHighlighted)
                    Modifier.border(0.8.dp, Color(0xBBFFFFFF), pillShape)
                else Modifier
            )
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        SolarOutlineIcon(
            type = iconType,
            tint = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            twoToneFill = if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else androidx.compose.ui.graphics.Color.Transparent,
            strokeWidth = 1.5.dp,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
