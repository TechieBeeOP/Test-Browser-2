package com.example.browser

import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.example.data.local.ExtensionEntity

data class DetectedMediaStream(
    val id: String,
    val url: String,
    val title: String,
    val format: String, // MP4, HLS, WEBM, AUDIO
    val qualityLabel: String = "HD Stream"
)

/**
 * Chromium/Mises-style in-process Extension Bridge for Bee Surf.
 * Safely injects CSS/JS content scripts for built-in and dynamically installed extensions
 * plus an EIP-1193 window.ethereum provider without any dynamic native/DEX code loading.
 */
object ExtensionBridge {
    const val JS_BRIDGE_NAME = "BeeSurfBridge"

    fun buildDarkReaderInjectJs(brightness: Float = 1.0f, contrast: Float = 0.94f): String {
        val b = brightness.coerceIn(0.6f, 1.4f)
        val c = contrast.coerceIn(0.6f, 1.3f)
        return """
            (function() {
                var id = 'beesurf-dark-reader-style';
                var existing = document.getElementById(id);
                if (!existing) {
                    existing = document.createElement('style');
                    existing.id = id;
                    (document.head || document.documentElement).appendChild(existing);
                }
                existing.innerHTML = 'html { filter: invert(0.92) hue-rotate(180deg) brightness($b) contrast($c) !important; background: #0B0E17 !important; } ' +
                    'img, video, picture, canvas, iframe { filter: invert(1) hue-rotate(180deg) !important; }';
            })();
        """.trimIndent()
    }

    private const val DARK_READER_REMOVE_JS = """
        (function() {
            var existing = document.getElementById('beesurf-dark-reader-style');
            if (existing) existing.remove();
        })();
    """

    fun buildMetaMaskBridgeJs(walletAddress: String, chainHex: String = "0x1"): String = """
        (function() {
            window.ethereum = {
                isMetaMask: true,
                isBeeSurf: true,
                selectedAddress: '$walletAddress',
                chainId: '$chainHex',
                request: function(args) {
                    return new Promise(function(resolve) {
                        var method = (args && args.method) ? args.method : '';
                        if (method === 'eth_requestAccounts' || method === 'eth_accounts') {
                            if (window.$JS_BRIDGE_NAME) {
                                window.$JS_BRIDGE_NAME.onDappConnectRequest(window.location.hostname || 'dApp');
                            }
                            resolve(['$walletAddress']);
                        } else if (method === 'eth_chainId') {
                            resolve('$chainHex');
                        } else {
                            resolve(null);
                        }
                    });
                },
                on: function() {},
                removeListener: function() {}
            };
            window.dispatchEvent(new Event('ethereum#initialized'));
        })();
    """.trimIndent()

    const val VIDEO_DOM_SCAN_JS = """
        (function() {
            var found = [];
            document.querySelectorAll('video').forEach(function(v) {
                if (v.currentSrc) found.push(v.currentSrc);
                if (v.src) found.push(v.src);
                v.querySelectorAll('source').forEach(function(s) {
                    if (s.src) found.push(s.src);
                });
            });
            document.querySelectorAll('audio').forEach(function(a) {
                if (a.currentSrc) found.push(a.currentSrc);
                if (a.src) found.push(a.src);
            });
            var unique = Array.from(new Set(found.filter(function(u) { return u && u.indexOf('http') === 0; })));
            if (window.$JS_BRIDGE_NAME && unique.length > 0) {
                window.$JS_BRIDGE_NAME.onDomMediaFound(JSON.stringify(unique), document.title || 'Page Media');
            }
        })();
    """

    fun chainNameToHex(network: String): String = when {
        network.contains("BNB", ignoreCase = true) -> "0x38"
        network.contains("Polygon", ignoreCase = true) -> "0x89"
        network.contains("Arbitrum", ignoreCase = true) -> "0xa4b1"
        network.contains("Base", ignoreCase = true) -> "0x2105"
        else -> "0x1"
    }

    fun applyExtensionsToWebView(
        webView: WebView,
        extensions: List<ExtensionEntity>,
        walletAddress: String,
        activeNetwork: String = "Ethereum Mainnet",
        darkReaderBrightness: Float = 1.0f,
        darkReaderContrast: Float = 0.94f
    ) {
        val darkReaderActive = extensions.any { it.id == "ext_dark_reader" && it.isInstalled && it.isEnabled }
        webView.evaluateJavascript(
            if (darkReaderActive) buildDarkReaderInjectJs(darkReaderBrightness, darkReaderContrast)
            else DARK_READER_REMOVE_JS,
            null
        )

        val metamaskActive = extensions.any { it.id == "ext_metamask" && it.isInstalled && it.isEnabled }
        if (metamaskActive) {
            webView.evaluateJavascript(
                buildMetaMaskBridgeJs(walletAddress, chainNameToHex(activeNetwork)),
                null
            )
        }

        // Inject custom JS content scripts for Tampermonkey AND any user-installed / imported extension
        extensions
            .filter { it.isInstalled && it.isEnabled && it.customScript.isNotBlank() }
            .forEach { ext ->
                val wrapped = "(function(){ try { ${ext.customScript} } catch(e) {} })();"
                webView.evaluateJavascript(wrapped, null)
            }
    }

    fun runExtensionScriptNow(webView: WebView, script: String) {
        if (script.isBlank()) return
        val wrapped = "(function(){ try { $script } catch(e) {} })();"
        webView.evaluateJavascript(wrapped, null)
    }

    fun scanDomForMedia(webView: WebView) {
        webView.evaluateJavascript(VIDEO_DOM_SCAN_JS, null)
    }

    fun detectMediaFormatFromUrl(url: String): Pair<String, String>? {
        val lower = url.lowercase().substringBefore('?')
        return when {
            lower.endsWith(".mp4") -> "MP4" to "1080p MP4"
            lower.endsWith(".m3u8") -> "HLS" to "Adaptive HLS"
            lower.endsWith(".webm") -> "WEBM" to "WebM Video"
            lower.endsWith(".mpd") -> "DASH" to "MPEG-DASH"
            lower.endsWith(".mp3") || lower.endsWith(".m4a") -> "AUDIO" to "Audio Stream"
            else -> null
        }
    }
}

class BeeSurfJsBridge(
    private val onDappConnect: (String) -> Unit,
    private val onDomMedia: (List<String>, String) -> Unit
) {
    @JavascriptInterface
    fun onDappConnectRequest(host: String) {
        if (host.isNotBlank()) {
            onDappConnect(host)
        }
    }

    @JavascriptInterface
    fun onDomMediaFound(urlsJson: String, pageTitle: String) {
        runCatching {
            val arr = org.json.JSONArray(urlsJson)
            val urls = buildList {
                for (i in 0 until arr.length()) {
                    val u = arr.optString(i)
                    if (u.startsWith("http")) add(u)
                }
            }
            if (urls.isNotEmpty()) {
                onDomMedia(urls, pageTitle)
            }
        }
    }
}
