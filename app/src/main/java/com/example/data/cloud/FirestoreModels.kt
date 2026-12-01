package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserSyncProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "TechieBeeOP",
    val darkMode: Boolean = true,
    val wallpaperMode: String = "BING_DAILY",
    val rotationIntervalHours: Long = 24L,
    val adBlockEnabled: Boolean = true,
    val dohEnabled: Boolean = true,
    val dohProvider: String = "CLOUDFLARE",
    val desktopModeEnabled: Boolean = false,
    val showSpeedDial: Boolean = true,
    val showWidgets: Boolean = true,
    val showHistory: Boolean = true,
    val showMarket: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val url: String = "",
    val accentHex: String = "#F59E0B",
    val position: Long = 0L,
    val speedDial: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val url: String = "",
    val visitedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
