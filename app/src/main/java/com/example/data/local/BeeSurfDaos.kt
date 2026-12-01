package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY position ASC, updatedAtMs DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY position ASC, updatedAtMs DESC")
    suspend fun getAllOnce(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(bookmarks: List<BookmarkEntity>)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitedAtMs DESC LIMIT 100")
    fun observeRecent(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history ORDER BY visitedAtMs DESC LIMIT 100")
    suspend fun getRecentOnce(): List<HistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: HistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<HistoryEntity>)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface TabDao {
    @Query("SELECT * FROM tabs WHERE isIncognito = 0 ORDER BY lastActiveAtMs DESC")
    fun observeNormalTabs(): Flow<List<TabEntity>>

    @Query("SELECT * FROM tabs WHERE isIncognito = 0 ORDER BY lastActiveAtMs DESC")
    suspend fun getNormalTabsOnce(): List<TabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tab: TabEntity)

    @Query("DELETE FROM tabs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tabs WHERE isIncognito = 0")
    suspend fun deleteAllNormal()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE status = 'QUEUED' ORDER BY createdAtMs ASC LIMIT 1")
    suspend fun getNextQueued(): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DownloadEntity)

    @Query(
        "UPDATE downloads SET downloadedBytes = :downloaded, totalBytes = :total, status = :status, errorMessage = :error WHERE id = :id"
    )
    suspend fun updateProgress(
        id: String,
        downloaded: Long,
        total: Long,
        status: String,
        error: String = ""
    )

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExtensionDao {
    @Query("SELECT * FROM extensions ORDER BY isInstalled DESC, name ASC")
    fun observeAll(): Flow<List<ExtensionEntity>>

    @Query("SELECT * FROM extensions")
    suspend fun getAllOnce(): List<ExtensionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ExtensionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ExtensionEntity>)

    @Update
    suspend fun update(item: ExtensionEntity)

    @Query("DELETE FROM extensions WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallet_assets ORDER BY (balance * usdPrice) DESC")
    fun observeAssets(): Flow<List<WalletAssetEntity>>

    @Query("SELECT * FROM wallet_assets WHERE symbol = :symbol LIMIT 1")
    suspend fun getAsset(symbol: String): WalletAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(asset: WalletAssetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssets(assets: List<WalletAssetEntity>)

    @Query("UPDATE wallet_assets SET usdPrice = :usdPrice, change24hPct = :change24h WHERE symbol = :symbol")
    suspend fun updateMarketPrice(symbol: String, usdPrice: Double, change24h: Double)

    @Query("SELECT * FROM wallet_transactions ORDER BY timestampMs DESC LIMIT 50")
    fun observeTransactions(): Flow<List<WalletTxEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: WalletTxEntity)
}
