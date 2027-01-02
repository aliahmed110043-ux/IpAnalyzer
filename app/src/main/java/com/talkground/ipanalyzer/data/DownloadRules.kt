package com.talkground.ipanalyzer.data

import java.net.URI

/** DownloadManager.remove() also deletes the file, so only unfinished downloads may be removed. */
fun canCancel(status: DownloadStatus): Boolean = when (status) {
    DownloadStatus.Queued -> true
    is DownloadStatus.Running -> !allReceived(status.downloaded, status.total)
    is DownloadStatus.Paused -> !allReceived(status.downloaded, status.total)
    else -> false
}

private fun allReceived(downloaded: Long, total: Long) = total > 0 && downloaded >= total

/**
 * Reads the latest status before removing anything. Returns Cancelled if the download
 * was removed, otherwise the latest status with the download left untouched.
 */
fun cancelSafely(query: () -> DownloadStatus, remove: () -> Unit): DownloadStatus {
    val latest = query()
    if (!canCancel(latest)) return latest
    remove()
    return DownloadStatus.Cancelled
}

private val extensions = mapOf(
    "image/jpeg" to "jpg",
    "image/png" to "png",
    "image/gif" to "gif",
    "image/webp" to "webp",
    "image/heic" to "heic",
    "image/avif" to "avif",
    "image/svg+xml" to "svg",
    "video/mp4" to "mp4",
    "video/webm" to "webm",
    "video/x-m4v" to "m4v",
    "video/quicktime" to "mov",
    "video/x-matroska" to "mkv",
    "video/3gpp" to "3gp",
    "audio/mpeg" to "mp3",
    "audio/mp4" to "m4a",
    "audio/ogg" to "ogg",
    "audio/wav" to "wav",
    "audio/x-wav" to "wav",
    "audio/flac" to "flac",
    "application/pdf" to "pdf",
    "application/zip" to "zip",
    "text/plain" to "txt"
)

private val hasExtension = Regex(".+\\.[A-Za-z0-9]{1,5}")

/** Replaces the guessed extension with the server's type, only if the URL has none. */
fun correctedFileName(url: String, guessed: String, contentType: String?): String {
    val lastSegment = runCatching { URI(url).path }.getOrNull().orEmpty().substringAfterLast('/')
    if (hasExtension.matches(lastSegment)) return guessed
    val type = contentType?.substringBefore(';')?.trim()?.lowercase()
    val extension = extensions[type] ?: return guessed
    return guessed.substringBeforeLast('.') + "." + extension
}
