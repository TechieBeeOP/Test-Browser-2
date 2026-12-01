package com.example.browser

import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.example.data.local.ExtensionEntity

data class DetectedMediaStream(
    val id: String,
    val url: String,
    val title: String,
    val format: String, // MP4, HLS, WEBM, DASH, AUDIO
    val qualityLabel: String = "HD Stream"
)

object ExtensionBridge {
    const val JS_BRIDGE_NAME = "BeeSurfBridge"

    private val junkUrlPatterns = listOf(
        "/ads", "/ad_", "adserver", "doubleclick", "googlesyndication", "googletagmanager",
        "analytics", "beacon", "pixel", "telemetry", "preroll", "midroll", "postroll",
        "vast", "vpaid", "preview", "teaser", "thumb", "poster", "sprite", "blank.mp4",
        "empty.mp4", "spinner", "loading"
    )

    fun isLikelyJunkMediaUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) return true
        if (lower.startsWith("blob:") || lower.startsWith("data:")) return true
        return junkUrlPatterns.any { pattern -> lower.contains(pattern) }
    }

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
            var junk = ['doubleclick','googlesyndication','adserver','preroll','midroll','postroll','vast','vpaid','preview','teaser','thumb','blank.mp4','empty.mp4'];
            function isCleanUrl(u) {
                if (!u || typeof u !== 'string') return false;
                var low = u.toLowerCase();
                if (low.indexOf('http://') !== 0 && low.indexOf('https://') !== 0) return false;
                for (var i = 0; i < junk.length; i++) {
                    if (low.indexOf(junk[i]) !== -1) return false;
                }
                return true;
            }
            var candidates = [];
            document.querySelectorAll('video').forEach(function(v) {
                var rect = v.getBoundingClientRect ? v.getBoundingClientRect() : { width: 0, height: 0 };
                var area = (rect.width || 0) * (rect.height || 0);
                var dur = isFinite(v.duration) ? v.duration : 0;
                var srcs = [];
                if (v.currentSrc) srcs.push(v.currentSrc);
                if (v.src) srcs.push(v.src);
                v.querySelectorAll('source').forEach(function(s) {
                    if (s.src) srcs.push(s.src);
                });
                srcs.forEach(function(s) {
                    if (isCleanUrl(s)) {
                        candidates.push({ url: s, area: area, dur: dur, isVideo: true });
                    }
                });
            });
            candidates.sort(function(a, b) {
                return (b.dur - a.dur) || (b.area - a.area);
            });
            var ordered = candidates.map(function(c) { return c.url; });
            if (ordered.length === 0) {
                document.querySelectorAll('audio').forEach(function(a) {
                    var s = a.currentSrc || a.src;
                    if (isCleanUrl(s)) ordered.push(s);
                });
            }
            var unique = Array.from(new Set(ordered)).slice(0, 8);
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
        if (isLikelyJunkMediaUrl(url)) return null
        val lower = url.lowercase().substringBefore('?')
        return when {
            lower.endsWith(".mp4") -> "MP4" to "Direct Video File"
            lower.endsWith(".webm") -> "WEBM" to "Direct WebM Video"
            lower.endsWith(".mkv") -> "MKV" to "Direct MKV Video"
            lower.endsWith(".m3u8") -> "HLS" to "HLS Playlist Stream"
            lower.endsWith(".mpd") -> "DASH" to "MPEG-DASH Stream"
            lower.endsWith(".mp3") || lower.endsWith(".m4a") -> "AUDIO" to "Audio File"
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
                    if (!ExtensionBridge.isLikelyJunkMediaUrl(u)) {
                        add(u)
                    }
                }
            }
            if (urls.isNotEmpty()) {
                onDomMedia(urls, pageTitle)
            }
        }
    }
}
