package com.example.data.remote

import android.content.Context
import android.net.Uri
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
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.URL
import java.util.UUID
import java.util.concurrent.TimeUnit

class DownloadEngine(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queueMutex = Mutex()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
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

    companion object {
        private const val BROWSER_UA =
            "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }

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

    private fun buildRequest(url: String, rangeHeader: String? = null): Request {
        val referer = runCatching {
            val uri = Uri.parse(url)
            if (!uri.scheme.isNullOrBlank() && !uri.host.isNullOrBlank()) {
                "${uri.scheme}://${uri.host}/"
            } else null
        }.getOrNull()

        return Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
            .apply {
                if (!referer.isNullOrBlank()) {
                    header("Referer", referer)
                }
                if (!rangeHeader.isNullOrBlank()) {
                    header("Range", rangeHeader)
                }
            }
            .build()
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

    private fun resolveUrl(baseUrl: String, relativeOrAbsolute: String): String {
        val trimmed = relativeOrAbsolute.trim()
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            return trimmed
        }
        return runCatching { URL(URL(baseUrl), trimmed).toString() }.getOrDefault(trimmed)
    }

    private fun fetchPlaylistText(url: String): String? {
        client.newCall(buildRequest(url)).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }

    private fun extractHlsSegments(masterOrMediaUrl: String): List<String> {
        val playlistText = fetchPlaylistText(masterOrMediaUrl) ?: return emptyList()
        val lines = playlistText.lines().map { it.trim() }.filter { it.isNotEmpty() }

        // Check if this is a master playlist with variant streams (#EXT-X-STREAM-INF)
        val variantEntries = mutableListOf<Pair<Long, String>>()
        var pendingBandwidth = 0L
        for (line in lines) {
            if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                val bwMatch = Regex("BANDWIDTH=(\\d+)").find(line)
                pendingBandwidth = bwMatch?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
            } else if (!line.startsWith("#")) {
                if (pendingBandwidth > 0L) {
                    variantEntries.add(pendingBandwidth to resolveUrl(masterOrMediaUrl, line))
                    pendingBandwidth = 0L
                }
            }
        }

        if (variantEntries.isNotEmpty()) {
            val highestVariantUrl = variantEntries.maxByOrNull { it.first }?.second
            if (!highestVariantUrl.isNullOrBlank()) {
                val mediaPlaylistText = fetchPlaylistText(highestVariantUrl)
                if (!mediaPlaylistText.isNullOrBlank()) {
                    val segs = mediaPlaylistText.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.startsWith("#") }
                        .map { resolveUrl(highestVariantUrl, it) }
                    if (segs.isNotEmpty()) return segs
                }
            }
        }

        return lines
            .filter { !it.startsWith("#") }
            .map { resolveUrl(masterOrMediaUrl, it) }
    }

    private suspend fun runHlsDownload(entity: DownloadEntity, destFile: File) {
        val segments = extractHlsSegments(entity.url)
        if (segments.isEmpty()) {
            downloadDao.updateProgress(
                id = entity.id,
                downloaded = 0L,
                total = 0L,
                status = DownloadStatus.FAILED.name,
                error = "No HLS segments found"
            )
            return
        }

        val totalSegments = segments.size.toLong()
        var mergedBytes = 0L
        var lastDbPush = 0L

        FileOutputStream(destFile, false).use { out ->
            val buffer = ByteArray(16 * 1024)
            segments.forEachIndexed { index, segUrl ->
                if (!scope.isActive) throw CancellationException("Paused or deleted")
                client.newCall(buildRequest(segUrl)).execute().use { resp ->
                    if (resp.isSuccessful) {
                        resp.body?.byteStream()?.use { input ->
                            while (scope.isActive) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                out.write(buffer, 0, read)
                                mergedBytes += read
                            }
                        }
                    }
                }
                val now = System.currentTimeMillis()
                if (now - lastDbPush >= 220L || index == segments.lastIndex) {
                    lastDbPush = now
                    val estimatedTotal = if (mergedBytes > 0L && index + 1 < totalSegments) {
                        (mergedBytes / (index + 1)) * totalSegments
                    } else {
                        mergedBytes
                    }
                    downloadDao.updateProgress(
                        id = entity.id,
                        downloaded = mergedBytes,
                        total = maxOf(estimatedTotal, mergedBytes),
                        status = DownloadStatus.DOWNLOADING.name
                    )
                }
            }
            out.flush()
        }

        if (mergedBytes <= 0L || !destFile.exists()) {
            downloadDao.updateProgress(
                id = entity.id,
                downloaded = 0L,
                total = 0L,
                status = DownloadStatus.FAILED.name,
                error = "Merged HLS file is empty"
            )
            return
        }

        downloadDao.updateProgress(
            id = entity.id,
            downloaded = mergedBytes,
            total = mergedBytes,
            status = DownloadStatus.COMPLETED.name
        )
    }

    private suspend fun runDownload(entity: DownloadEntity) {
        val isHlsStream = entity.url.lowercase().substringBefore('?').endsWith(".m3u8") ||
            entity.mimeType.contains("mpegurl", ignoreCase = true)
        val rawDest = File(entity.localPath.ifBlank { File(downloadsDir(), entity.fileName).absolutePath })
        val destFile = if (isHlsStream && rawDest.name.endsWith(".m3u8", ignoreCase = true)) {
            File(rawDest.parentFile, rawDest.name.removeSuffix(".m3u8") + ".ts")
        } else {
            rawDest
        }

        downloadDao.updateProgress(
            id = entity.id,
            downloaded = if (destFile.exists()) destFile.length() else 0L,
            total = entity.totalBytes,
            status = DownloadStatus.DOWNLOADING.name
        )

        try {
            if (isHlsStream) {
                runHlsDownload(entity, destFile)
                return
            }

            val existingBytes = if (destFile.exists()) destFile.length() else 0L
            val rangeHeader = if (existingBytes > 0L) "bytes=$existingBytes-" else null
            client.newCall(buildRequest(entity.url, rangeHeader)).execute().use { response ->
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
            throw ce
        } catch (e: Exception) {
            downloadDao.updateProgress(
                id = entity.id,
                downloaded = if (destFile.exists()) destFile.length() else 0L,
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
