package com.example.data.remote

import android.content.Context
import android.webkit.URLUtil
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Sequential HTTP download queue with real OkHttp byte-range Pause/Resume support
 * persisted in Room and stored safely in app-private downloads directory.
 */
class DownloadEngine(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queueMutex = Mutex()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var activeDownloadId: String? = null

    @Volatile
    var activeSubfolder: String = "BeeSurf"

    @Volatile
    var customTreeUri: String = ""

    private fun downloadsDir(): File {
        val safeSub = activeSubfolder
            .substringAfterLast('/')
            .trim()
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .ifBlank { "BeeSurf" }
        val base = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        return File(base, safeSub).apply {
            if (!exists()) mkdirs()
        }
    }

    fun enqueue(url: String, suggestedFileName: String? = null, mimeType: String = "application/octet-stream") {
        scope.launch {
            val safeName = (suggestedFileName?.takeIf { it.isNotBlank() }
                ?: URLUtil.guessFileName(url, null, mimeType))
                .replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
                .take(80)
            val id = "dl_${UUID.randomUUID().toString().take(8)}"
            val destFile = File(downloadsDir(), "${id}_$safeName")
            val entity = DownloadEntity(
                id = id,
                fileName = safeName,
                url = url,
                mimeType = mimeType,
                downloadedBytes = 0L,
                totalBytes = 0L,
                status = DownloadStatus.QUEUED.name,
                localPath = destFile.absolutePath,
                createdAtMs = System.currentTimeMillis()
            )
            downloadDao.upsert(entity)
            pumpQueue()
        }
    }

    fun pause(id: String) {
        scope.launch {
            val item = downloadDao.getById(id) ?: return@launch
            if (activeDownloadId == id) {
                activeJob?.cancel()
                activeJob = null
                activeDownloadId = null
            }
            if (item.status == DownloadStatus.DOWNLOADING.name || item.status == DownloadStatus.QUEUED.name) {
                downloadDao.updateProgress(
                    id = id,
                    downloaded = item.downloadedBytes,
                    total = item.totalBytes,
                    status = DownloadStatus.PAUSED.name
                )
            }
            pumpQueue()
        }
    }

    fun resume(id: String) {
        scope.launch {
            val item = downloadDao.getById(id) ?: return@launch
            if (item.status == DownloadStatus.PAUSED.name || item.status == DownloadStatus.FAILED.name) {
                downloadDao.updateProgress(
                    id = id,
                    downloaded = item.downloadedBytes,
                    total = item.totalBytes,
                    status = DownloadStatus.QUEUED.name,
                    error = ""
                )
                pumpQueue()
            }
        }
    }

    fun delete(id: String) {
        scope.launch {
            val item = downloadDao.getById(id)
            if (activeDownloadId == id) {
                activeJob?.cancel()
                activeJob = null
                activeDownloadId = null
            }
            if (item != null && item.localPath.isNotBlank()) {
                runCatching { File(item.localPath).delete() }
            }
            downloadDao.deleteById(id)
            pumpQueue()
        }
    }

    private fun pumpQueue() {
        scope.launch {
            queueMutex.withLock {
                if (activeJob?.isActive == true) return@withLock
                val next = downloadDao.getNextQueued() ?: return@withLock
                activeDownloadId = next.id
                activeJob = scope.launch {
                    runDownload(next)
                }
            }
        }
    }

    private suspend fun runDownload(entity: DownloadEntity) {
        val destFile = File(entity.localPath.ifBlank { File(downloadsDir(), entity.fileName).absolutePath })
        val existingBytes = if (destFile.exists()) destFile.length() else 0L

        downloadDao.updateProgress(
            id = entity.id,
            downloaded = existingBytes,
            total = entity.totalBytes,
            status = DownloadStatus.DOWNLOADING.name
        )

        try {
            val reqBuilder = Request.Builder().url(entity.url)
            if (existingBytes > 0L) {
                reqBuilder.header("Range", "bytes=$existingBytes-")
            }
            client.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                    downloadDao.updateProgress(
                        id = entity.id,
                        downloaded = existingBytes,
                        total = entity.totalBytes,
                        status = DownloadStatus.FAILED.name,
                        error = "HTTP ${response.code}"
                    )
                    return
                }
                val isPartial = response.code == 206
                val startOffset = if (isPartial) existingBytes else 0L
                val body = response.body ?: error("Empty response body")
                val contentLength = body.contentLength()
                val totalSize = if (contentLength > 0) startOffset + contentLength else entity.totalBytes

                var downloaded = startOffset
                var lastDbPush = 0L

                RandomAccessFile(destFile, "rw").use { raf ->
                    if (!isPartial) {
                        raf.setLength(0L)
                    }
                    raf.seek(startOffset)
                    body.byteStream().use { input ->
                        val buffer = ByteArray(16 * 1024)
                        while (scope.isActive) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            raf.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastDbPush >= 220L) {
                                lastDbPush = now
                                downloadDao.updateProgress(
                                    id = entity.id,
                                    downloaded = downloaded,
                                    total = maxOf(totalSize, downloaded),
                                    status = DownloadStatus.DOWNLOADING.name
                                )
                            }
                        }
                    }
                }

                downloadDao.updateProgress(
                    id = entity.id,
                    downloaded = downloaded,
                    total = maxOf(totalSize, downloaded),
                    status = DownloadStatus.COMPLETED.name
                )
            }
        } catch (ce: CancellationException) {
            // Pause or Delete cancelled cleanly
            throw ce
        } catch (e: Exception) {
            downloadDao.updateProgress(
                id = entity.id,
                downloaded = if (destFile.exists()) destFile.length() else existingBytes,
                total = entity.totalBytes,
                status = DownloadStatus.FAILED.name,
                error = e.localizedMessage ?: "Download interrupted"
            )
        } finally {
            if (activeDownloadId == entity.id) {
                activeDownloadId = null
                activeJob = null
            }
            pumpQueue()
        }
    }
}
