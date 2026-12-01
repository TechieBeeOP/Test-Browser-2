package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.example.data.local.WalletAssetEntity
import com.example.data.local.WalletTxEntity
import com.example.ui.components.PastelTone
import com.example.ui.components.SolarIconType
import com.example.ui.components.SolarPastelIconBox
import com.example.ui.theme.LiquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

private enum class WalletDialogMode { NONE, SEND, RECEIVE, SWAP }

@Composable
fun Web3WalletScreen(
    walletAddress: String,
    assets: List<WalletAssetEntity>,
    transactions: List<WalletTxEntity>,
    connectedDapps: Set<String>,
    onSendToken: (symbol: String, recipient: String, amount: Double) -> Unit,
    onSwapTokens: (fromSymbol: String, toSymbol: String, amount: Double) -> Unit,
    onToggleDapp: (String) -> Unit,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val clipboard = LocalClipboardManager.current
    var dialogMode by remember { mutableStateOf(WalletDialogMode.NONE) }
    val totalPortfolioUsd = remember(assets) { assets.sumOf { it.balance * it.usdPrice } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.76f))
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

            // Top Header
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SolarPastelIconBox(
                            type = SolarIconType.WALLET,
                            tone = PastelTone.WARM_AMBER,
                            boxSize = 44.dp,
                            iconSize = 22.dp,
                            cornerRadius = 14.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Bee Surf Web3 Wallet",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${walletAddress.take(8)}...${walletAddress.takeLast(6)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_wallet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close wallet",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Portfolio Overview + Send / Receive / Swap Pills
                item(key = "wallet_hero") {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Text(
                                text = "Total Multi-Chain Balance",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "$" + String.format(Locale.US, "%,.2f", totalPortfolioUsd),
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        clipboard.setText(AnnotatedString(walletAddress))
                                        onCopyMessage("Wallet address copied")
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = "ETH • BNB • SOL • USDT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy address",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            Spacer(Modifier.height(18.dp))

                            // Send / Receive / Swap Pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WalletActionPill(
                                    label = "Send",
                                    icon = Icons.AutoMirrored.Rounded.CallMade,
                                    accent = MaterialTheme.colorScheme.primary,
                                    tag = "wallet_send_pill",
                                    onClick = { dialogMode = WalletDialogMode.SEND },
                                    modifier = Modifier.weight(1f)
                                )
                                WalletActionPill(
                                    label = "Receive",
                                    icon = Icons.AutoMirrored.Rounded.CallReceived,
                                    accent = MaterialTheme.colorScheme.secondary,
                                    tag = "wallet_receive_pill",
                                    onClick = { dialogMode = WalletDialogMode.RECEIVE },
                                    modifier = Modifier.weight(1f)
                                )
                                WalletActionPill(
                                    label = "Swap",
                                    icon = Icons.Rounded.SwapHoriz,
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    tag = "wallet_swap_pill",
                                    onClick = { dialogMode = WalletDialogMode.SWAP },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Active dApp Connection Indicator
                item(key = "wallet_dapps") {
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (connectedDapps.isNotEmpty()) MaterialTheme.colorScheme.secondary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Active dApp Bridge (${connectedDapps.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            if (connectedDapps.isEmpty()) {
                                Text(
                                    text = "No dApps connected. Visit a Web3 site with MetaMask Bridge enabled.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    connectedDapps.forEach { host ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(palette.cardInnerSurface)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = host,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Disconnect",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onToggleDapp(host) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Multi-Chain Assets List
                item(key = "assets_label") {
                    Text(
                        text = "Assets",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                items(assets, key = { it.symbol }) { asset ->
                    val badgeColor = remember(asset.accentHex) {
                        runCatching { Color(asset.accentHex.toColorInt()) }.getOrDefault(Color(0xFF6366F1))
                    }
                    val usdVal = asset.balance * asset.usdPrice
                    val isUp = asset.change24hPct >= 0.0
                    LiquidGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = asset.symbol,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = asset.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = asset.chain,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = String.format(Locale.US, "%.4f %s", asset.balance, asset.symbol),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "$" + String.format(Locale.US, "%,.2f", usdVal),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = (if (isUp) "+" else "") + String.format(Locale.US, "%.1f%%", asset.change24hPct),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUp) palette.positiveAccent else palette.negativeAccent
                                    )
                                }
                            }
                        }
                    }
                }

                // Recent Activity Ledger
                if (transactions.isNotEmpty()) {
                    item(key = "tx_header") {
                        Text(
                            text = "Recent Activity",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    items(transactions.take(6), key = { it.id }) { tx ->
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${tx.type} • ${tx.symbol}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = tx.counterparty,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "%.4f %s", tx.amount, tx.symbol),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    when (dialogMode) {
        WalletDialogMode.SEND -> {
            var selectedSymbol by remember { mutableStateOf(assets.firstOrNull()?.symbol ?: "ETH") }
            var recipient by remember { mutableStateOf("") }
            var amountStr by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { dialogMode = WalletDialogMode.NONE },
                title = { Text("Send Token") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            assets.forEach { a ->
                                val active = a.symbol == selectedSymbol
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { selectedSymbol = a.symbol }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = a.symbol,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = recipient,
                            onValueChange = { recipient = it },
                            label = { Text("Recipient Address (0x... / SOL)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it },
                            label = { Text("Amount ($selectedSymbol)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        onSendToken(selectedSymbol, recipient, amt)
                        dialogMode = WalletDialogMode.NONE
                    }) { Text("Confirm Send") }
                },
                dismissButton = {
                    TextButton(onClick = { dialogMode = WalletDialogMode.NONE }) { Text("Cancel") }
                }
            )
        }

        WalletDialogMode.RECEIVE -> {
            AlertDialog(
                onDismissRequest = { dialogMode = WalletDialogMode.NONE },
                title = { Text("Receive Multi-Chain Assets") },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Deterministic stylized QR code Canvas derived from walletAddress
                        DeterministicQrCanvas(
                            seed = walletAddress,
                            modifier = Modifier
                                .size(164.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .padding(12.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = walletAddress,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        clipboard.setText(AnnotatedString(walletAddress))
                        onCopyMessage("Wallet address copied")
                        dialogMode = WalletDialogMode.NONE
                    }) { Text("Copy Address") }
                },
                dismissButton = {
                    TextButton(onClick = { dialogMode = WalletDialogMode.NONE }) { Text("Done") }
                }
            )
        }

        WalletDialogMode.SWAP -> {
            var fromSym by remember { mutableStateOf("USDT") }
            var toSym by remember { mutableStateOf("ETH") }
            var amountStr by remember { mutableStateOf("100") }
            val fromAsset = assets.firstOrNull { it.symbol == fromSym }
            val toAsset = assets.firstOrNull { it.symbol == toSym }
            val inputAmt = amountStr.toDoubleOrNull() ?: 0.0
            val estOutput = if (fromAsset != null && toAsset != null && toAsset.usdPrice > 0) {
                (inputAmt * fromAsset.usdPrice) / toAsset.usdPrice
            } else 0.0

            AlertDialog(
                onDismissRequest = { dialogMode = WalletDialogMode.NONE },
                title = { Text("Instant Token Swap") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("From:", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            assets.forEach { a ->
                                val active = a.symbol == fromSym
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { fromSym = a.symbol }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        a.symbol,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Text("To:", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            assets.forEach { a ->
                                val active = a.symbol == toSym
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { toSym = a.symbol }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        a.symbol,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it },
                            label = { Text("Amount ($fromSym)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Estimated output: ${String.format(Locale.US, "%.4f %s", estOutput, toSym)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        onSwapTokens(fromSym, toSym, inputAmt)
                        dialogMode = WalletDialogMode.NONE
                    }) { Text("Execute Swap") }
                },
                dismissButton = {
                    TextButton(onClick = { dialogMode = WalletDialogMode.NONE }) { Text("Cancel") }
                }
            )
        }

        WalletDialogMode.NONE -> Unit
    }
}

@Composable
private fun WalletActionPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.cardInnerSurface)
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DeterministicQrCanvas(seed: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val grid = 15
        val cellW = size.width / grid
        val cellH = size.height / grid
        val hash = seed.hashCode()

        fun isFinder(r: Int, c: Int): Boolean {
            val topLeft = r < 5 && c < 5
            val topRight = r < 5 && c >= grid - 5
            val bottomLeft = r >= grid - 5 && c < 5
            return topLeft || topRight || bottomLeft
        }

        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val fill = if (isFinder(r, c)) {
                    val lr = if (r >= grid - 5) r - (grid - 5) else r
                    val lc = if (c >= grid - 5) c - (grid - 5) else c
                    lr == 0 || lr == 4 || lc == 0 || lc == 4 || (lr == 2 && lc == 2)
                } else {
                    ((hash xor (r * 31 + c * 17) xor seed[(r + c) % seed.length].code) and 1) == 0
                }
                if (fill) {
                    drawRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(c * cellW, r * cellH),
                        size = Size(cellW + 0.5f, cellH + 0.5f)
                    )
                }
            }
        }
    }
}
