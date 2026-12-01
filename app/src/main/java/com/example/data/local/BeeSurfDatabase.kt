package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        BookmarkEntity::class,
        HistoryEntity::class,
        TabEntity::class,
        DownloadEntity::class,
        ExtensionEntity::class,
        WalletAssetEntity::class,
        WalletTxEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BeeSurfDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun tabDao(): TabDao
    abstract fun downloadDao(): DownloadDao
    abstract fun extensionDao(): ExtensionDao
    abstract fun walletDao(): WalletDao

    companion object {
        @Volatile
        private var INSTANCE: BeeSurfDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bookmarks ADD COLUMN folder TEXT NOT NULL DEFAULT 'General'")
                db.execSQL("ALTER TABLE extensions ADD COLUMN sourceType TEXT NOT NULL DEFAULT 'BUILTIN'")
                db.execSQL("ALTER TABLE extensions ADD COLUMN storeUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE extensions ADD COLUMN popupHtml TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE extensions ADD COLUMN permissionsSummary TEXT NOT NULL DEFAULT 'Active tab • Storage'")
            }
        }

        fun getInstance(context: Context): BeeSurfDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BeeSurfDatabase::class.java,
                    "bee_surf_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

suspend fun seedInitialBrowserData(db: BeeSurfDatabase) = withContext(Dispatchers.IO) {
    if (db.bookmarkDao().getAllOnce().isEmpty()) {
        db.bookmarkDao().upsertAll(
            listOf(
                BookmarkEntity("sd_google", "Google", "https://www.google.com", "#2563EB", 0, true, folder = "Favorites"),
                BookmarkEntity("sd_youtube", "YouTube", "https://m.youtube.com", "#DC2626", 1, true, folder = "Media"),
                BookmarkEntity("sd_github", "GitHub", "https://github.com", "#334155", 2, true, folder = "Work"),
                BookmarkEntity("sd_wiki", "Wikipedia", "https://en.m.wikipedia.org", "#64748B", 3, true, folder = "Reading"),
                BookmarkEntity("sd_x", "X", "https://x.com", "#0F172A", 4, true, folder = "Favorites"),
                BookmarkEntity("sd_reddit", "Reddit", "https://www.reddit.com", "#EA580C", 5, true, folder = "Reading"),
                BookmarkEntity("sd_hn", "Hacker News", "https://news.ycombinator.com", "#D97706", 6, true, folder = "Work"),
                BookmarkEntity("sd_coingecko", "CoinGecko", "https://www.coingecko.com", "#0284C7", 7, true, folder = "Crypto")
            )
        )
    }

    if (db.extensionDao().getAllOnce().isEmpty()) {
        db.extensionDao().upsertAll(
            listOf(
                ExtensionEntity(
                    id = "ext_metamask",
                    name = "MetaMask",
                    author = "Bee Surf Web3 EIP-1193",
                    version = "12.4.1",
                    description = "Injects an EIP-1193 window.ethereum provider connecting dApps directly to Bee Surf's built-in Web3 Wallet.",
                    category = "Web3",
                    isInstalled = true,
                    isEnabled = true,
                    isPinned = true,
                    accentHex = "#EA580C",
                    sourceType = "BUILTIN",
                    permissionsSummary = "EIP-1193 Provider • Sign Requests • Active Tab"
                ),
                ExtensionEntity(
                    id = "ext_adguard",
                    name = "AdGuard Shield",
                    author = "AdGuard Open Filter",
                    version = "4.3.2",
                    description = "Blocks display ads, pop-ups, telemetry scripts, and third-party trackers at the network request layer.",
                    category = "Privacy",
                    isInstalled = true,
                    isEnabled = true,
                    isPinned = true,
                    accentHex = "#2563EB",
                    sourceType = "BUILTIN",
                    permissionsSummary = "Network Request Filter • Cosmetic Rules"
                ),
                ExtensionEntity(
                    id = "ext_dark_reader",
                    name = "Dark Reader",
                    author = "Dark Reader Bridge",
                    version = "4.9.88",
                    description = "Generates adaptive low-glare dark themes on any bright website using live CSS filter injection.",
                    category = "Appearance",
                    isInstalled = true,
                    isEnabled = false,
                    isPinned = true,
                    accentHex = "#6366F1",
                    sourceType = "BUILTIN",
                    permissionsSummary = "Active Tab CSS Injection • Theme Sync"
                ),
                ExtensionEntity(
                    id = "ext_tampermonkey",
                    name = "Tampermonkey",
                    author = "Userscript Engine",
                    version = "5.3.0",
                    description = "Runs custom JavaScript userscripts automatically when matching web pages finish loading.",
                    category = "Developer",
                    isInstalled = true,
                    isEnabled = false,
                    isPinned = false,
                    customScript = "// Bee Surf Userscript: Smooth scroll & clean reader typography\ndocument.documentElement.style.scrollBehavior = 'smooth';",
                    accentHex = "#D97706",
                    sourceType = "BUILTIN",
                    permissionsSummary = "Custom JS Content Scripts • Storage"
                ),
                ExtensionEntity(
                    id = "ext_sponsorblock",
                    name = "Sponsor Skip",
                    author = "Community Media Tools",
                    version = "5.9.1",
                    description = "Detects media chapter overlays and exposes quick skip hints inside mobile web video players.",
                    category = "Media",
                    isInstalled = false,
                    isEnabled = false,
                    isPinned = false,
                    accentHex = "#7C3AED",
                    sourceType = "CHROME_WEB_STORE",
                    storeUrl = "https://chromewebstore.google.com/detail/sponsorblock-for-youtube/mnjggcdmjocbbbhaepdhchncahnbgone",
                    permissionsSummary = "Video Player DOM • Chapter API"
                )
            )
        )
    }

    if (db.walletDao().getAsset("ETH") == null) {
        db.walletDao().upsertAssets(
            listOf(
                WalletAssetEntity("ETH", "Ethereum", "Ethereum Mainnet", 1.4820, 3280.0, 2.45, "#6366F1"),
                WalletAssetEntity("BNB", "BNB", "BNB Smart Chain", 4.6500, 615.0, 1.18, "#F59E0B"),
                WalletAssetEntity("SOL", "Solana", "Solana Mainnet", 22.4000, 194.5, 4.12, "#8B5CF6"),
                WalletAssetEntity("USDT", "Tether USD", "Multi-Chain ERC20", 1250.00, 1.00, 0.01, "#0284C7")
            )
        )
        db.walletDao().insertTransaction(
            WalletTxEntity(
                id = "tx_init_1",
                type = "RECEIVE",
                symbol = "ETH",
                amount = 0.50,
                counterparty = "0x8A3c...4F91",
                status = "Confirmed",
                timestampMs = System.currentTimeMillis() - 86_400_000L
            )
        )
        db.walletDao().insertTransaction(
            WalletTxEntity(
                id = "tx_init_2",
                type = "SWAP",
                symbol = "SOL",
                amount = 5.0,
                counterparty = "USDT → SOL",
                status = "Confirmed",
                timestampMs = System.currentTimeMillis() - 172_800_000L
            )
        )
    }
}
