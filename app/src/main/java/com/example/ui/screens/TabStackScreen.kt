package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.WebViewPool
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.liquidGlassSpring
import com.example.viewmodel.BrowserTabUi
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Vertical Stack Tab Manager:
 * - Overlapping, swipe-to-close vertical stack tab cards with title, domain URL, and live preview thumbnail.
 * - Top segmented toggle for Normal Tabs vs Private/Incognito Tabs.
 * - "Close All" action & floating Liquid Glass "+" New Tab button.
 */
@Composable
fun TabStackScreen(
    allTabs: List<BrowserTabUi>,
    activeTabId: String?,
    isIncognitoMode: Boolean,
    webViewPool: WebViewPool,
    onToggleIncognitoMode: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAll: (incognitoOnly: Boolean) -> Unit,
    onNewTab: (incognito: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val visibleTabs = remember(allTabs, isIncognitoMode) {
        allTabs.filter { it.isIncognito == isIncognitoMode }
    }
    val normalCount = allTabs.count { !it.isIncognito }
    val privateCount = allTabs.count { it.isIncognito }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            // Top Segmented Switch (Normal vs Private/Incognito) + Close All action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    elevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TabModeSegment(
                            label = "${stringResource(R.string.tab_normal)} ($normalCount)",
                            selected = !isIncognitoMode,
                            activeColor = palette.activeCapsuleFill,
                            activeContentColor = palette.activeCapsuleContent,
                            tag = "tabs_mode_normal",
                            onClick = { onToggleIncognitoMode(false) },
                            modifier = Modifier.weight(1f)
                        )
                        TabModeSegment(
                            label = "${stringResource(R.string.tab_private)} ($privateCount)",
                            selected = isIncognitoMode,
                            activeColor = MaterialTheme.colorScheme.tertiary,
                            activeContentColor = MaterialTheme.colorScheme.onTertiary,
                            tag = "tabs_mode_private",
                            onClick = { onToggleIncognitoMode(true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                LiquidGlassSurface(
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tabs_close_all_button")
                        .clickable(enabled = visibleTabs.isNotEmpty()) {
                            onCloseAll(isIncognitoMode)
                        },
                    shape = RoundedCornerShape(24.dp),
                    elevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .fillMaxSize(0f)
                            .height(48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.close_all),
                            tint = if (visibleTabs.isNotEmpty()) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.close_all),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (visibleTabs.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (visibleTabs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(0.86f),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (isIncognitoMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Tab,
                                contentDescription = null,
                                tint = if (isIncognitoMode) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (isIncognitoMode) "Private Space is Clear" else "No Open Tabs",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (isIncognitoMode) {
                                    "Private tabs isolate cookies and never save to your Bee Surf history."
                                } else {
                                    "Tap the floating + button below to open a fresh Liquid Glass tab."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // Overlapping vertical stack tab cards with swipe-to-close
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 190.dp),
                    verticalArrangement = Arrangement.spacedBy((-48).dp)
                ) {
                    itemsIndexed(visibleTabs, key = { _, tab -> tab.id }) { index, tab ->
                        SwipeableTabStackCard(
                            tab = tab,
                            index = index,
                            isActive = tab.id == activeTabId,
                            webViewPool = webViewPool,
                            onSelect = { onSelectTab(tab.id) },
                            onClose = { onCloseTab(tab.id) }
                        )
                    }
                }
            }
        }

        // Floating Liquid Glass "+" New Tab Button sitting cleanly above the floating bottom bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 22.dp, bottom = 92.dp)
        ) {
            Row(
                modifier = Modifier
                    .height(54.dp)
                    .liquidGlass(shape = RoundedCornerShape(27.dp), elevation = 14.dp)
                    .testTag("tabs_new_tab_fab")
                    .clickable { onNewTab(isIncognitoMode) }
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (isIncognitoMode) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.primary
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_new_tab),
                        tint = if (isIncognitoMode) MaterialTheme.colorScheme.onTertiary
                        else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (isIncognitoMode) "Private Tab" else "New Tab",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun TabModeSegment(
    label: String,
    selected: Boolean,
    activeColor: Color,
    activeContentColor: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) activeColor else Color.Transparent,
        animationSpec = liquidGlassSpring(),
        label = "tab_segment_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) activeContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = liquidGlassSpring(),
        label = "tab_segment_fg"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .testTag(tag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun SwipeableTabStackCard(
    tab: BrowserTabUi,
    index: Int,
    isActive: Boolean,
    webViewPool: WebViewPool,
    onSelect: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember(tab.id) { Animatable(0f) }
    val dismissThresholdPx = 240f
    val bitmap = remember(tab.id, tab.url, tab.lastActiveAtMs) {
        webViewPool.getThumbnail(tab.id)
    }
    val domain = remember(tab.url) {
        runCatching { Uri.parse(tab.url).host?.removePrefix("www.") }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: tab.url
    }
    val dragProgress = (abs(offsetX.value) / (dismissThresholdPx * 1.4f)).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(offsetX.value.roundToInt(), 0) }
            .graphicsLayer {
                rotationZ = (offsetX.value / 45f).coerceIn(-10f, 10f)
                val depthScale = (1f - (index.coerceAtMost(3) * 0.012f)).coerceAtLeast(0.94f)
                scaleX = depthScale
                scaleY = depthScale
            }
            .alpha(1f - dragProgress * 0.55f)
            .pointerInput(tab.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, dragAmount ->
                        scope.launch {
                            offsetX.snapTo(offsetX.value + dragAmount)
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            if (abs(offsetX.value) > dismissThresholdPx) {
                                val target = if (offsetX.value > 0) 1100f else -1100f
                                offsetX.animateTo(target, liquidGlassSpring())
                                onClose()
                            } else {
                                offsetX.animateTo(0f, liquidGlassSpring())
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { offsetX.animateTo(0f, liquidGlassSpring()) }
                    }
                )
            }
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .testTag("tab_card_${tab.id}")
                .clickable(onClick = onSelect),
            shape = RoundedCornerShape(26.dp),
            elevation = if (isActive) 16.dp else 10.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Card Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (tab.isIncognito) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                                else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (tab.isIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (tab.isIncognito) MaterialTheme.colorScheme.tertiary
                            else if (isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tab.title.ifBlank { domain },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = domain,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("close_tab_${tab.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_tab),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Captured WebView Thumbnail Preview Area
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                colors = if (tab.isIncognito) {
                                    listOf(Color(0xFF1E1633), Color(0xFF110D1F))
                                } else {
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        MaterialTheme.colorScheme.surface
                                    )
                                }
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Preview of ${tab.title}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = domain.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Swipe left or right to close",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}
