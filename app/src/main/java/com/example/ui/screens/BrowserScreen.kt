package com.example.ui.screens

import android.net.Uri
import android.view.MotionEvent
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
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
    val keyboardController = LocalSoftwareKeyboardController.current
    val urlFocusRequester = remember { FocusRequester() }
    var isEditingUrl by remember { mutableStateOf(false) }
    var urlInput by remember(tab.id, tab.url) { mutableStateOf(tab.url) }
    val isEditingUrlRef = remember { mutableStateOf(false) }

    val domainHost = remember(tab.url) {
        runCatching { Uri.parse(tab.url).host?.removePrefix("www.") }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: tab.url
    }

    LaunchedEffect(focusSearchSignal) {
        if (focusSearchSignal > 0) {
            onExpandTopBar()
            isEditingUrl = true
            isEditingUrlRef.value = true
        }
    }

    LaunchedEffect(isEditingUrl) {
        isEditingUrlRef.value = isEditingUrl
        if (isEditingUrl) {
            runCatching {
                urlFocusRequester.requestFocus()
                keyboardController?.show()
            }
        } else {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    LaunchedEffect(tab.id, tab.url) {
        if (!isEditingUrl) {
            urlInput = tab.url
        }
    }

    val topBarHeight by animateDpAsState(
        targetValue = if (isCondensed && !isEditingUrl) 40.dp else 50.dp,
        animationSpec = liquidGlassSpring(),
        label = "browser_top_bar_height"
    )
    val webViewTopInset by animateDpAsState(
        targetValue = if (isCondensed && !isEditingUrl) 52.dp else 64.dp,
        animationSpec = liquidGlassSpring(),
        label = "webview_top_inset"
    )

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // WebView container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0f)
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
                        descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                        isFocusable = true
                        isFocusableInTouchMode = true
                    }
                },
                update = { container ->
                    val wv = webViewPool.getOrCreate(
                        tabId = tab.id,
                        initialUrl = tab.url,
                        isIncognito = tab.isIncognito,
                        callbacks = callbacks
                    )
                    wv.isFocusable = true
                    wv.isFocusableInTouchMode = true
                    wv.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS

                    wv.setOnTouchListener { view, event ->
                        if (event.action == MotionEvent.ACTION_DOWN) {
                            if (isEditingUrlRef.value) {
                                isEditingUrl = false
                                isEditingUrlRef.value = false
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                            }
                            if (!view.hasFocus()) {
                                view.requestFocus()
                                view.requestFocusFromTouch()
                            }
                        }
                        false
                    }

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

        // Non-interactive bottom fade scrim
        val scrimColor = if (palette.isDark)
            Color(0xFF070A12).copy(alpha = 0.52f)
        else
            Color(0xFFF3F6FB).copy(alpha = 0.48f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .align(Alignment.BottomCenter)
                .zIndex(1f)
                .clearAndSetSemantics {}
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, scrimColor)
                    )
                )
        )

        // Top Floating Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(2f)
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
                AnimatedVisibility(visible = !isCondensed || isEditingUrl) {
                    LiquidGlassCircleButton(
                        onClick = {
                            isEditingUrl = false
                            isEditingUrlRef.value = false
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onProfileClick()
                        },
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

                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(topBarHeight)
                        .clickable {
                            if (isCondensed && !isEditingUrl) {
                                onExpandTopBar()
                            }
                            urlInput = tab.url
                            isEditingUrl = true
                            isEditingUrlRef.value = true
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

                                Box(modifier = Modifier.weight(1f)) {
                                    if (isEditingUrl) {
                                        BasicTextField(
                                            value = urlInput,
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
                                                    val target = urlInput
                                                    isEditingUrl = false
                                                    isEditingUrlRef.value = false
                                                    focusManager.clearFocus(force = true)
                                                    keyboardController?.hide()
                                                    webViewPool.get(tab.id)?.requestFocus()
                                                    if (target.isNotBlank()) {
                                                        onNavigateUrl(target)
                                                    }
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(urlFocusRequester)
                                                .onFocusChanged { state ->
                                                    if (!state.isFocused && isEditingUrl) {
                                                        isEditingUrl = false
                                                        isEditingUrlRef.value = false
                                                        keyboardController?.hide()
                                                    }
                                                }
                                                .testTag("browser_url_input")
                                        )
                                    } else {
                                        Text(
                                            text = domainHost,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = MonoFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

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

                                IconButton(
                                    onClick = {
                                        if (isEditingUrl) {
                                            if (urlInput.isNotEmpty()) {
                                                urlInput = ""
                                            } else {
                                                isEditingUrl = false
                                                isEditingUrlRef.value = false
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                            }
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
