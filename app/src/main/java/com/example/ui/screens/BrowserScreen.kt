package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.ChromeWebStoreListing
import com.example.browser.WebViewCallbacks
import com.example.browser.WebViewPool
import com.example.ui.components.PastelTone
import com.example.ui.components.SolarIconType
import com.example.ui.components.SolarOutlineIcon
import com.example.ui.components.SolarPastelIconBox
import com.example.ui.theme.LiquidGlassCircleButton
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.liquidGlassSpring
import com.example.viewmodel.BrowserTabUi

/**
 * Browser Webpage View (Infinite Edge-to-Edge Scroll):
 * - Top Floating Bar below status bar: Circular frosted-glass profile avatar on left +
 *   translucent pill-shaped Liquid Glass address bar on right (lock icon, domain URL,
 *   1-tap Add-to-Bookmark Star ☆/★ button, and refresh/stop icon).
 * - Includes live banners for Web3 MetaMask dApp approvals and Chrome Web Store one-tap install.
 * - Webpage starts cleanly below the top floating address bar (zero status bar overlap),
 *   while scrolling infinitely underneath the bottom floating capsule bar.
 */
@Composable
fun BrowserScreen(
    tab: BrowserTabUi,
    webViewPool: WebViewPool,
    callbacks: WebViewCallbacks,
    isCondensed: Boolean,
    focusSearchSignal: Int,
    adBlockEnabled: Boolean,
    desktopModeEnabled: Boolean,
    isBookmarked: Boolean,
    isSignedIn: Boolean,
    pendingDappHost: String?,
    detectedCwsListing: ChromeWebStoreListing?,
    onProfileClick: () -> Unit,
    onNavigateUrl: (String) -> Unit,
    onToggleBookmark: () -> Unit,
    onReloadOrStop: () -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onExpandTopBar: () -> Unit,
    onApproveDapp: () -> Unit,
    onRejectDapp: () -> Unit,
    onInstallCwsExtension: (ChromeWebStoreListing) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val focusManager = LocalFocusManager.current
    val urlFocusRequester = remember { FocusRequester() }
    var isEditingUrl by remember { mutableStateOf(false) }
    var urlInput by remember(tab.id, tab.url) { mutableStateOf(tab.url) }

    val domainHost = remember(tab.url) {
        runCatching { Uri.parse(tab.url).host?.removePrefix("www.") }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: tab.url
    }

    LaunchedEffect(focusSearchSignal) {
        if (focusSearchSignal > 0) {
            onExpandTopBar()
            isEditingUrl = true
            runCatching { urlFocusRequester.requestFocus() }
        }
    }

    val topBarHeight by animateDpAsState(
        targetValue = if (isCondensed && !isEditingUrl) 40.dp else 50.dp,
        animationSpec = liquidGlassSpring(),
        label = "browser_top_bar_height"
    )
    // Clean clearance below status bar + floating top bar so page headers never overlap status bar
    val webViewTopInset by animateDpAsState(
        targetValue = if (isCondensed && !isEditingUrl) 52.dp else 64.dp,
        animationSpec = liquidGlassSpring(),
        label = "webview_top_inset"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Infinite Edge-to-Edge Android WebView:
        // Starts cleanly below the top floating bar, scrolls all the way underneath the bottom floating bar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = webViewTopInset)
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("browser_webview"),
                factory = { ctx ->
                    android.widget.FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { container ->
                    val wv = webViewPool.getOrCreate(
                        tabId = tab.id,
                        initialUrl = tab.url,
                        isIncognito = tab.isIncognito,
                        callbacks = callbacks
                    )
                    if (container.childCount == 0 || container.getChildAt(0) !== wv) {
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        container.removeAllViews()
                        container.addView(
                            wv,
                            ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            )
        }

        // Subtle atmospheric bottom edge diffusion behind the floating capsule bar so scrolling content fades gracefully
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.52f)
                        )
                    )
                )
        )

        // Top Floating Bar: Circular Profile Avatar (Left) + Translucent Pill Address Bar (Right)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 6.dp, start = 14.dp, end = 14.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Circular frosted-glass profile icon on the left
                AnimatedVisibility(visible = !isCondensed || isEditingUrl) {
                    LiquidGlassCircleButton(
                        onClick = onProfileClick,
                        size = 48.dp,
                        modifier = Modifier.testTag("browser_profile_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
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
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Translucent pill-shaped Liquid Glass address bar on the right
                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(topBarHeight)
                        .clickable(enabled = isCondensed && !isEditingUrl) {
                            onExpandTopBar()
                        },
                    shape = RoundedCornerShape(26.dp),
                    elevation = 12.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (isCondensed && !isEditingUrl) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                SolarOutlineIcon(
                                    type = SolarIconType.LOCK,
                                    tint = if (tab.isIncognito) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.primary,
                                    strokeWidth = 1.5.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = domainHost,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (desktopModeEnabled) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "PC",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (tab.canGoBack && !isEditingUrl) {
                                    IconButton(
                                        onClick = onGoBack,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("browser_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = stringResource(R.string.cd_navigate_back),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                                if (tab.canGoForward && !isEditingUrl) {
                                    IconButton(
                                        onClick = onGoForward,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("browser_forward_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = stringResource(R.string.cd_navigate_forward),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                // Lock / Incognito / Shield icon
                                Box(
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                tab.isIncognito -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                                                adBlockEnabled -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                                                else -> palette.cardInnerSurface
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (tab.isIncognito) {
                                        Icon(
                                            imageVector = Icons.Rounded.VisibilityOff,
                                            contentDescription = stringResource(R.string.cd_security_lock),
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        SolarOutlineIcon(
                                            type = if (tab.isSecure) SolarIconType.LOCK else SolarIconType.SHIELD,
                                            tint = if (tab.isSecure) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.primary,
                                            strokeWidth = 1.5.dp,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.width(7.dp))

                                // Editable URL / Domain Field
                                Box(modifier = Modifier.weight(1f)) {
                                    BasicTextField(
                                        value = if (isEditingUrl) urlInput else domainHost,
                                        onValueChange = { urlInput = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = MonoFontFamily,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                        keyboardActions = KeyboardActions(
                                            onGo = {
                                                focusManager.clearFocus()
                                                isEditingUrl = false
                                                if (urlInput.isNotBlank()) {
                                                    onNavigateUrl(urlInput)
                                                }
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(urlFocusRequester)
                                            .onFocusChanged { state ->
                                                isEditingUrl = state.isFocused
                                                if (state.isFocused) {
                                                    urlInput = tab.url
                                                }
                                            }
                                            .testTag("browser_url_input")
                                    )
                                }

                                // Subtle 1280px Desktop View badge when active
                                if (desktopModeEnabled && !isEditingUrl) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "PC",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = MonoFontFamily,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.width(2.dp))
                                }

                                // Dedicated 1-Tap "Add to Bookmark" Star Button (☆ / ★)
                                if (!isEditingUrl) {
                                    IconButton(
                                        onClick = onToggleBookmark,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .semantics {
                                                contentDescription = if (isBookmarked) {
                                                    "Remove page from bookmarks"
                                                } else {
                                                    "Add page to bookmarks"
                                                }
                                            }
                                            .testTag("browser_bookmark_star_button")
                                    ) {
                                        if (isBookmarked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = "Bookmarked",
                                                tint = Color(0xFFF59E0B),
                                                modifier = Modifier.size(19.dp)
                                            )
                                        } else {
                                            SolarOutlineIcon(
                                                type = SolarIconType.STAR,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                strokeWidth = 1.6.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Curved-Outline Refresh / Stop button
                                IconButton(
                                    onClick = {
                                        if (isEditingUrl) {
                                            urlInput = ""
                                        } else {
                                            onReloadOrStop()
                                        }
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("browser_reload_button")
                                ) {
                                    if (tab.isLoading || isEditingUrl) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_stop_loading),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        SolarOutlineIcon(
                                            type = SolarIconType.REFRESH,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            strokeWidth = 1.6.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (tab.isLoading) {
                            LinearProgressIndicator(
                                progress = { (tab.progress / 100f).coerceIn(0.05f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .align(Alignment.BottomCenter),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            )
                        }
                    }
                }
            }

            // Live Chrome Web Store Extension Detection Banner (1-tap install into Extensions Popover)
            AnimatedVisibility(
                visible = detectedCwsListing != null,
                enter = fadeIn(liquidGlassSpring()),
                exit = fadeOut(liquidGlassSpring())
            ) {
                detectedCwsListing?.let { listing ->
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(22.dp),
                        elevation = 12.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                SolarPastelIconBox(
                                    type = SolarIconType.EXTENSIONS,
                                    tone = PastelTone.LAVENDER,
                                    boxSize = 34.dp,
                                    iconSize = 17.dp,
                                    cornerRadius = 10.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = listing.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Chrome Web Store • Add to Bee Surf Popover",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { onInstallCwsExtension(listing) },
                                modifier = Modifier.testTag("cws_install_button")
                            ) {
                                Text("Add")
                            }
                        }
                    }
                }
            }

            // Live Web3 MetaMask dApp connection prompt banner
            AnimatedVisibility(
                visible = pendingDappHost != null,
                enter = fadeIn(liquidGlassSpring()),
                exit = fadeOut(liquidGlassSpring())
            ) {
                pendingDappHost?.let { host ->
                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Connect Web3 Wallet?",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = host,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = onRejectDapp) { Text("Deny") }
                                Button(onClick = onApproveDapp) { Text("Connect") }
                            }
                        }
                    }
                }
            }
        }
    }
}
