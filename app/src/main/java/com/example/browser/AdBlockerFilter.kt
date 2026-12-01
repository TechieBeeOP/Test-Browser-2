package com.example.browser

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

/**
 * Curated network-layer ad & tracker filter used by Bee Surf's Built-in Ad Blocker
 * and AdGuard Shield extension inside WebViewClient.shouldInterceptRequest.
 */
object AdBlockerFilter {
    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "ads.pubmatic.com",
        "adnxs.com",
        "amazon-adsystem.com",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "criteo.net",
        "scorecardresearch.com",
        "quantserve.com",
        "rubiconproject.com",
        "openx.net",
        "moatads.com",
        "adroll.com",
        "hotjar.com",
        "mixpanel.com",
        "segment.io",
        "appsflyer.com",
        "branch.io",
        "facebook.net",
        "connect.facebook.net",
        "ads-twitter.com",
        "analytics.tiktok.com",
        "zedo.com",
        "popads.net",
        "propellerads.com",
        "revcontent.com"
    )

    fun isAdOrTracker(url: String): Boolean {
        val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull() ?: return false
        return blockedHosts.any { blocked ->
            host == blocked || host.endsWith(".$blocked")
        }
    }

    fun emptyBlockedResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }
}
