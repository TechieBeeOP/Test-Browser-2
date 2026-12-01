package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.WebView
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import com.example.data.local.BrowserPreferences
import com.example.data.local.ExtensionEntity
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.MonoFontFamily

/**
 * Dynamic Floating Liquid Glass Extensions Popover:
 * - Lists ALL installed extensions dynamically (built-in 4 + any Chrome Web Store or manually imported add-ons).
 * - Tapping any extension opens its interactive popup UI right inside this floating Liquid Glass window.
 * - Bottom "Manage Extensions" button opens the full Extensions Manager screen.
 */
@Composable
fun ExtensionsPopoverCard(
    extensions: List<ExtensionEntity>,
    prefs: BrowserPreferences,
    activePageHost: String,
    walletAddress: String,
    isWalletUnlocked: Boolean,
    connectedDapps: Set<String>,
    pendingDappHost: String?,
    onToggleExtensionEnabled: (ExtensionEntity) -> Unit,
    onToggleWalletUnlock: () -> Unit,
    onSelectWalletNetwork: (String) -> Unit,
    onApproveDapp: () -> Unit,
    onRejectDapp: () -> Unit,
    onToggleDapp: (String) -> Unit,
    onOpenFullWallet: () -> Unit,
    onResetBlockedCount: () -> Unit,
    onUpdateDarkReader: (brightness: Float, contrast: Float) -> Unit,
    onSaveExtensionScript: (ExtensionEntity, String) -> Unit,
    onRunExtensionNow: (ExtensionEntity) -> Unit,
    onOpenManageExtensions: () -> Unit,
    onOpenChromeWebStore: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val installed = remember(extensions) { extensions.filter { it.isInstalled } }
    var selectedExtId by remember { mutableStateOf<String?>(null) }
    val selectedExt = remember(installed, selectedExtId) {
        installed.firstOrNull { it.id == selectedExtId }
    }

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
                .widthIn(max = 480.dp)
                .heightIn(max = 560.dp),
            shape = RoundedCornerShape(30.dp),
            elevation = 18.dp
        ) {
            AnimatedContent(
                targetState = selectedExt,
                label = "extensions_popover_content"
            ) { activeExtension ->
                if (activeExtension == null) {
                    ExtensionsPopoverListView(
                        installed = installed,
                        activePageHost = activePageHost,
                        onSelectExtension = { selectedExtId = it.id },
                        onToggleEnabled = onToggleExtensionEnabled,
                        onOpenManageExtensions = onOpenManageExtensions,
                        onOpenChromeWebStore = onOpenChromeWebStore,
                        onDismiss = onDismiss
                    )
                } else {
                    ExtensionInteractivePopupView(
                        ext = activeExtension,
                        prefs = prefs,
                        activePageHost = activePageHost,
                        walletAddress = walletAddress,
                        isWalletUnlocked = isWalletUnlocked,
                        connectedDapps = connectedDapps,
                        pendingDappHost = pendingDappHost,
                        onBack = { selectedExtId = null },
                        onToggleEnabled = { onToggleExtensionEnabled(activeExtension) },
                        onToggleWalletUnlock = onToggleWalletUnlock,
                        onSelectWalletNetwork = onSelectWalletNetwork,
                        onApproveDapp = onApproveDapp,
                        onRejectDapp = onRejectDapp,
                        onToggleDapp = onToggleDapp,
                        onOpenFullWallet = onOpenFullWallet,
                        onResetBlockedCount = onResetBlockedCount,
                        onUpdateDarkReader = onUpdateDarkReader,
                        onSaveScript = { script -> onSaveExtensionScript(activeExtension, script) },
                        onRunNow = { onRunExtensionNow(activeExtension) },
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtensionsPopoverListView(
    installed: List<ExtensionEntity>,
    activePageHost: String,
    onSelectExtension: (ExtensionEntity) -> Unit,
    onToggleEnabled: (ExtensionEntity) -> Unit,
    onOpenManageExtensions: () -> Unit,
    onOpenChromeWebStore: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                SolarPastelIconBox(
                    type = SolarIconType.EXTENSIONS,
                    tone = PastelTone.LAVENDER,
                    boxSize = 40.dp,
                    iconSize = 20.dp,
                    cornerRadius = 13.dp
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Extensions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (activePageHost.isNotBlank()) "${installed.size} installed • $activePageHost"
                        else "${installed.size} installed • Tap to open popup",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_extensions_popover_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close extensions popover",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (installed.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.cardInnerSurface)
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No extensions installed yet. Add from Chrome Web Store or Manage Extensions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(installed, key = { it.id }) { ext ->
                    val accent = remember(ext.accentHex) {
                        runCatching { Color(ext.accentHex.toColorInt()) }.getOrDefault(Color(0xFF6366F1))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.cardInnerSurface)
                            .testTag("popover_ext_${ext.id}")
                            .clickable { onSelectExtension(ext) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.22f))
                                .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ext.name.take(2).uppercase(),
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = ext.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ext.sourceType != "BUILTIN") {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (ext.sourceType == "CHROME_WEB_STORE") "CWS" else "Import",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = if (ext.isEnabled) "Active • Tap for popup UI" else "Paused • Tap to configure",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Switch(
                            checked = ext.isEnabled,
                            onCheckedChange = { onToggleEnabled(ext) }
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open ${ext.name} popup",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenChromeWebStore,
                modifier = Modifier
                    .weight(1f)
                    .testTag("popover_open_cws_button")
            ) {
                Text("Web Store", maxLines = 1)
            }
            Button(
                onClick = onOpenManageExtensions,
                modifier = Modifier
                    .weight(1.25f)
                    .testTag("popover_manage_extensions_button")
            ) {
                Text("Manage Extensions", maxLines = 1)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ExtensionInteractivePopupView(
    ext: ExtensionEntity,
    prefs: BrowserPreferences,
    activePageHost: String,
    walletAddress: String,
    isWalletUnlocked: Boolean,
    connectedDapps: Set<String>,
    pendingDappHost: String?,
    onBack: () -> Unit,
    onToggleEnabled: () -> Unit,
    onToggleWalletUnlock: () -> Unit,
    onSelectWalletNetwork: (String) -> Unit,
    onApproveDapp: () -> Unit,
    onRejectDapp: () -> Unit,
    onToggleDapp: (String) -> Unit,
    onOpenFullWallet: () -> Unit,
    onResetBlockedCount: () -> Unit,
    onUpdateDarkReader: (brightness: Float, contrast: Float) -> Unit,
    onSaveScript: (String) -> Unit,
    onRunNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        // Popup Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("ext_popup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to extensions list",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ext.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "v${ext.version} • ${ext.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(checked = ext.isEnabled, onCheckedChange = { onToggleEnabled() })
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(12.dp))

        when (ext.id) {
            "ext_metamask" -> {
                // Interactive MetaMask Popup UI: Unlock/Lock, Network Switch, Approvals & Connected dApps
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.cardInnerSurface)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isWalletUnlocked) "Vault Unlocked" else "Vault Locked",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isWalletUnlocked) palette.positiveAccent else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "${walletAddress.take(10)}...${walletAddress.takeLast(6)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onToggleWalletUnlock,
                            modifier = Modifier.testTag("metamask_unlock_toggle")
                        ) {
                            Icon(
                                imageVector = if (isWalletUnlocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isWalletUnlocked) "Lock" else "Unlock")
                        }
                    }

                    if (isWalletUnlocked) {
                        Text(
                            text = "Active Network",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val networks = listOf(
                            "Ethereum Mainnet",
                            "BNB Smart Chain",
                            "Polygon",
                            "Arbitrum One",
                            "Base",
                            "Solana"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(networks) { net ->
                                val selected = prefs.walletActiveNetwork == net
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else palette.cardInnerSurface
                                        )
                                        .clickable { onSelectWalletNetwork(net) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = net,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (pendingDappHost != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Pending dApp Approval", style = MaterialTheme.typography.labelMedium)
                                    Text(pendingDappHost, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = onRejectDapp) { Text("Deny") }
                                    Button(onClick = onApproveDapp) { Text("Approve") }
                                }
                            }
                        }

                        if (activePageHost.isNotBlank()) {
                            val isConnected = activePageHost in connectedDapps
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.cardInnerSurface)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(activePageHost, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        if (isConnected) "Connected via EIP-1193" else "Not connected to active site",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { onToggleDapp(activePageHost) }) {
                                    Text(if (isConnected) "Disconnect" else "Connect")
                                }
                            }
                        }

                        Button(
                            onClick = onOpenFullWallet,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Open Full Web3 Wallet Dashboard")
                        }
                    }
                }
            }

            "ext_adguard" -> {
                // Interactive AdGuard Shield Popup
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.cardInnerSurface)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SolarPastelIconBox(
                                type = SolarIconType.SHIELD,
                                tone = PastelTone.MINT_GREEN,
                                boxSize = 44.dp,
                                iconSize = 22.dp,
                                cornerRadius = 14.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${prefs.blockedTrackerCount} Requests Blocked",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily)
                                )
                                Text(
                                    text = if (ext.isEnabled) "Active on ${activePageHost.ifBlank { "all sites" }}" else "Shield paused",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = onResetBlockedCount, modifier = Modifier.weight(1f)) {
                            Text("Reset Counter")
                        }
                        Button(onClick = onToggleEnabled, modifier = Modifier.weight(1f)) {
                            Text(if (ext.isEnabled) "Pause Shield" else "Enable Shield")
                        }
                    }
                }
            }

            "ext_dark_reader" -> {
                // Interactive Dark Reader Live CSS Calibration Popup
                var brightness by remember(prefs.darkReaderBrightness) { mutableStateOf(prefs.darkReaderBrightness) }
                var contrast by remember(prefs.darkReaderContrast) { mutableStateOf(prefs.darkReaderContrast) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Adaptive CSS Filter for ${activePageHost.ifBlank { "Webpages" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.cardInnerSurface)
                            .padding(12.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Brightness", style = MaterialTheme.typography.labelMedium)
                            Text("${(brightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                        }
                        Slider(
                            value = brightness,
                            onValueChange = {
                                brightness = it
                                onUpdateDarkReader(brightness, contrast)
                            },
                            valueRange = 0.65f..1.35f
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Contrast", style = MaterialTheme.typography.labelMedium)
                            Text("${(contrast * 100).toInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                        }
                        Slider(
                            value = contrast,
                            onValueChange = {
                                contrast = it
                                onUpdateDarkReader(brightness, contrast)
                            },
                            valueRange = 0.70f..1.25f
                        )
                    }
                }
            }

            "ext_tampermonkey" -> {
                // Interactive Tampermonkey Script Runner & Inline Editor
                var scriptDraft by remember(ext.id, ext.customScript) { mutableStateOf(ext.customScript) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = scriptDraft,
                        onValueChange = { scriptDraft = it },
                        label = { Text("Active Userscript (JavaScript)") },
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSaveScript(scriptDraft) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save Script") }
                        Button(
                            onClick = {
                                onSaveScript(scriptDraft)
                                onRunNow()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Run Now") }
                    }
                }
            }

            else -> {
                // Dynamic Interactive Popup for ANY Chrome Web Store or Manually Imported Extension
                var showScriptEditor by remember { mutableStateOf(false) }
                var customScript by remember(ext.id, ext.customScript) { mutableStateOf(ext.customScript) }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (ext.popupHtml.isNotBlank() && !showScriptEditor) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.cardInnerSurface)
                        ) {
                            AndroidView(
                                modifier = Modifier.fillMaxWidth().height(210.dp),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        setBackgroundColor(AndroidColor.TRANSPARENT)
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        loadDataWithBaseURL(
                                            "https://extension.beesurf.local/",
                                            ext.popupHtml,
                                            "text/html",
                                            "UTF-8",
                                            null
                                        )
                                    }
                                },
                                update = { wv ->
                                    if (wv.tag != ext.id) {
                                        wv.tag = ext.id
                                        wv.loadDataWithBaseURL(
                                            "https://extension.beesurf.local/",
                                            ext.popupHtml,
                                            "text/html",
                                            "UTF-8",
                                            null
                                        )
                                    }
                                }
                            )
                        }
                    } else if (showScriptEditor) {
                        OutlinedTextField(
                            value = customScript,
                            onValueChange = { customScript = it },
                            label = { Text("Content Script (JavaScript)") },
                            minLines = 4,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.cardInnerSurface)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(ext.description, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "Permissions: ${ext.permissionsSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (showScriptEditor) {
                                    onSaveScript(customScript)
                                    showScriptEditor = false
                                } else {
                                    showScriptEditor = true
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (showScriptEditor) "Save JS" else "Edit Script")
                        }
                        Button(
                            onClick = onRunNow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Run on Tab")
                        }
                    }
                }
            }
        }
    }
}
