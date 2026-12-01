package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserPreferences
import com.example.data.local.HistoryEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Authenticated user-scoped Firestore Cloud Sync repository.
 * ALWAYS initializes Firestore using R.string.firestore_database_id (never parameterless).
 */
class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before syncing with Firestore.")
        }
        return uid
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    fun observeProfile(expectedUid: String): Flow<UserSyncProfile?> = flow {
        val uid = requireUserId()
        if (uid != expectedUid) return@flow
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserSyncProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(expectedUid: String): Flow<List<SyncedBookmark>> = flow {
        val uid = requireUserId()
        if (uid != expectedUid) return@flow
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SyncedBookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeHistory(expectedUid: String): Flow<List<SyncedHistoryEntry>> = flow {
        val uid = requireUserId()
        if (uid != expectedUid) return@flow
        val path = "users/$uid/history"
        emitAll(
            db.collection("users").document(uid).collection("history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SyncedHistoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun pushProfile(prefs: BrowserPreferences): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val existingSnap = docRef.get().await()
            val displayName = prefs.userDisplayName.trim().ifBlank { "TechieBeeOP" }.take(80)

            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "displayName" to displayName,
                    "darkMode" to prefs.isDarkMode,
                    "wallpaperMode" to prefs.wallpaperMode.name,
                    "rotationIntervalHours" to prefs.rotationIntervalHours.coerceIn(1, 168),
                    "adBlockEnabled" to prefs.adBlockEnabled,
                    "dohEnabled" to prefs.dohEnabled,
                    "dohProvider" to prefs.dohProvider.name,
                    "desktopModeEnabled" to prefs.desktopModeEnabled,
                    "showSpeedDial" to prefs.showSpeedDial,
                    "showWidgets" to prefs.showWidgets,
                    "showHistory" to prefs.showHistory,
                    "showMarket" to prefs.showMarket,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "darkMode" to prefs.isDarkMode,
                    "wallpaperMode" to prefs.wallpaperMode.name,
                    "rotationIntervalHours" to prefs.rotationIntervalHours.coerceIn(1, 168),
                    "adBlockEnabled" to prefs.adBlockEnabled,
                    "dohEnabled" to prefs.dohEnabled,
                    "dohProvider" to prefs.dohProvider.name,
                    "desktopModeEnabled" to prefs.desktopModeEnabled,
                    "showSpeedDial" to prefs.showSpeedDial,
                    "showWidgets" to prefs.showWidgets,
                    "showHistory" to prefs.showHistory,
                    "showMarket" to prefs.showMarket,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushBookmark(bookmark: BookmarkEntity): Result<Unit> {
        var path = "users/unauthenticated/bookmarks"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(bookmark.id)
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(docId)
            path = docRef.path
            val existingSnap = docRef.get().await()
            val safeTitle = bookmark.title.trim().ifBlank { "Bookmark" }.take(120)
            val safeUrl = bookmark.url.trim().ifBlank { "https://www.google.com" }.take(2048)
            val safeAccent = bookmark.accentHex.takeIf { it.length in 4..9 } ?: "#F59E0B"
            val safePos = bookmark.position.coerceIn(0, 500)

            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "url" to safeUrl,
                        "accentHex" to safeAccent,
                        "position" to safePos,
                        "speedDial" to bookmark.isSpeedDial,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to safeTitle,
                        "url" to safeUrl,
                        "accentHex" to safeAccent,
                        "position" to safePos,
                        "speedDial" to bookmark.isSpeedDial,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pushHistoryEntry(entry: HistoryEntity): Result<Unit> {
        var path = "users/unauthenticated/history"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(entry.id)
            val docRef = db.collection("users").document(uid).collection("history").document(docId)
            path = docRef.path
            val existingSnap = docRef.get().await()
            val safeTitle = entry.title.trim().ifBlank { entry.url }.take(200)
            val safeUrl = entry.url.trim().ifBlank { "https://www.google.com" }.take(2048)
            val safeVisited = entry.visitedAtMs.coerceAtLeast(1L)

            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "url" to safeUrl,
                        "visitedAtMs" to safeVisited,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to safeTitle,
                        "url" to safeUrl,
                        "visitedAtMs" to safeVisited,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
