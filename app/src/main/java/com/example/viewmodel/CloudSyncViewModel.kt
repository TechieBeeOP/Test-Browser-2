package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.SyncedBookmark
import com.example.data.cloud.SyncedHistoryEntry
import com.example.data.cloud.UserSyncProfile
import com.example.data.local.BeeSurfDatabase
import com.example.data.local.BookmarkEntity
import com.example.data.local.DohProvider
import com.example.data.local.HistoryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.WallpaperMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudSyncUiState {
    data object Idle : CloudSyncUiState
    data object Syncing : CloudSyncUiState
    data class Synced(
        val syncedBookmarksCount: Int,
        val syncedHistoryCount: Int,
        val lastSyncedMs: Long
    ) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

/**
 * Auth-scoped ViewModel instantiated ONLY inside `key(uid)` when a Firebase user is signed in.
 * Follows mandatory two-tier Flow error unwrapping and Result<Unit> mutation handling.
 */
class CloudSyncViewModel(
    private val uid: String,
    private val cloudRepo: CloudSyncRepository,
    private val localDb: BeeSurfDatabase,
    private val prefsRepo: PreferencesRepository
) : ViewModel() {

    constructor(
        uid: String,
        context: Context,
        localDb: BeeSurfDatabase,
        prefsRepo: PreferencesRepository
    ) : this(uid, CloudSyncRepository(context), localDb, prefsRepo)

    private val _syncState = MutableStateFlow<CloudSyncUiState>(CloudSyncUiState.Idle)
    val syncState: StateFlow<CloudSyncUiState> = _syncState.asStateFlow()

    val cloudProfile: StateFlow<UserSyncProfile?> = cloudRepo.observeProfile(uid)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _syncState.value = CloudSyncUiState.Error(
                firestoreError?.message ?: error.message ?: "Failed to observe cloud profile"
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val cloudBookmarks: StateFlow<List<SyncedBookmark>> = cloudRepo.observeBookmarks(uid)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _syncState.value = CloudSyncUiState.Error(
                firestoreError?.message ?: error.message ?: "Failed to observe cloud bookmarks"
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cloudHistory: StateFlow<List<SyncedHistoryEntry>> = cloudRepo.observeHistory(uid)
        .map { list -> list.sortedByDescending { it.visitedAtMs } }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _syncState.value = CloudSyncUiState.Error(
                firestoreError?.message ?: error.message ?: "Failed to observe cloud history"
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun pushAllLocalDataToCloud() {
        viewModelScope.launch {
            _syncState.value = CloudSyncUiState.Syncing
            val prefs = prefsRepo.preferencesFlow.first()
            val profileResult = cloudRepo.pushProfile(prefs)
            if (profileResult.isFailure) {
                _syncState.value = CloudSyncUiState.Error(
                    profileResult.exceptionOrNull()?.localizedMessage ?: "Profile sync failed"
                )
                return@launch
            }
            val localBookmarks = localDb.bookmarkDao().getAllOnce()
            localBookmarks.forEach { bm ->
                cloudRepo.pushBookmark(bm)
            }
            val localHistory = localDb.historyDao().getRecentOnce().take(25)
            localHistory.forEach { h ->
                cloudRepo.pushHistoryEntry(h)
            }
            _syncState.value = CloudSyncUiState.Synced(
                syncedBookmarksCount = localBookmarks.size,
                syncedHistoryCount = localHistory.size,
                lastSyncedMs = System.currentTimeMillis()
            )
        }
    }

    fun restoreFromCloudToLocal() {
        viewModelScope.launch {
            _syncState.value = CloudSyncUiState.Syncing
            val profile = cloudProfile.value
            if (profile != null) {
                prefsRepo.applyCloudProfile(
                    displayName = profile.displayName.ifBlank { "TechieBeeOP" },
                    darkMode = profile.darkMode,
                    wallpaperMode = WallpaperMode.entries.firstOrNull {
                        it.name == profile.wallpaperMode
                    } ?: WallpaperMode.BING_DAILY,
                    rotationIntervalHours = profile.rotationIntervalHours.toInt().coerceIn(1, 168),
                    adBlockEnabled = profile.adBlockEnabled,
                    dohEnabled = profile.dohEnabled,
                    dohProvider = DohProvider.entries.firstOrNull {
                        it.name == profile.dohProvider
                    } ?: DohProvider.CLOUDFLARE,
                    desktopModeEnabled = profile.desktopModeEnabled,
                    showSpeedDial = profile.showSpeedDial,
                    showWidgets = profile.showWidgets,
                    showHistory = profile.showHistory,
                    showMarket = profile.showMarket
                )
            }
            val remoteBookmarks = cloudBookmarks.value
            if (remoteBookmarks.isNotEmpty()) {
                localDb.bookmarkDao().upsertAll(
                    remoteBookmarks.map { rb ->
                        BookmarkEntity(
                            id = rb.id.ifBlank { "bm_${rb.url.hashCode()}" },
                            title = rb.title,
                            url = rb.url,
                            accentHex = rb.accentHex,
                            position = rb.position.toInt(),
                            isSpeedDial = rb.speedDial
                        )
                    }
                )
            }
            val remoteHistory = cloudHistory.value
            if (remoteHistory.isNotEmpty()) {
                localDb.historyDao().upsertAll(
                    remoteHistory.map { rh ->
                        HistoryEntity(
                            id = rh.id.ifBlank { "hist_${rh.visitedAtMs}" },
                            title = rh.title,
                            url = rh.url,
                            visitedAtMs = rh.visitedAtMs
                        )
                    }
                )
            }
            _syncState.value = CloudSyncUiState.Synced(
                syncedBookmarksCount = remoteBookmarks.size,
                syncedHistoryCount = remoteHistory.size,
                lastSyncedMs = System.currentTimeMillis()
            )
        }
    }

    fun syncBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            cloudRepo.pushBookmark(bookmark)
        }
    }

    fun syncHistory(entry: HistoryEntity) {
        viewModelScope.launch {
            cloudRepo.pushHistoryEntry(entry)
        }
    }

    fun syncPreferences() {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            cloudRepo.pushProfile(prefs)
        }
    }
}
