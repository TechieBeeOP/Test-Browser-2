package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val accentHex: String = "#F59E0B",
    val position: Int = 0,
    val isSpeedDial: Boolean = true,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val folder: String = "General"
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val visitedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "tabs")
data class TabEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val isIncognito: Boolean = false,
    val lastActiveAtMs: Long = System.currentTimeMillis()
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val url: String,
    val mimeType: String = "application/octet-stream",
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val status: String = DownloadStatus.QUEUED.name,
    val localPath: String = "",
    val errorMessage: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "extensions")
data class ExtensionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val author: String,
    val version: String,
    val description: String,
    val category: String,
    val isInstalled: Boolean,
    val isEnabled: Boolean,
    val isPinned: Boolean,
    val customScript: String = "",
    val accentHex: String = "#2563EB",
    val sourceType: String = "BUILTIN", // BUILTIN, CHROME_WEB_STORE, MANUAL_IMPORT
    val storeUrl: String = "",
    val popupHtml: String = "",
    val permissionsSummary: String = "Active tab • Storage"
)

@Entity(tableName = "wallet_assets")
data class WalletAssetEntity(
    @PrimaryKey val symbol: String,
    val name: String,
    val chain: String,
    val balance: Double,
    val usdPrice: Double,
    val change24hPct: Double,
    val accentHex: String
)

@Entity(tableName = "wallet_transactions")
data class WalletTxEntity(
    @PrimaryKey val id: String,
    val type: String, // SEND, RECEIVE, SWAP, DAPP
    val symbol: String,
    val amount: Double,
    val counterparty: String,
    val status: String = "Confirmed",
    val timestampMs: Long = System.currentTimeMillis()
)
