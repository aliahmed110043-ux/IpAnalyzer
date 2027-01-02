package com.talkground.ipanalyzer.data

import android.app.DownloadManager

sealed interface DownloadStatus {
    data object Idle : DownloadStatus
    data object Queued : DownloadStatus
    data class Running(val downloaded: Long, val total: Long) : DownloadStatus
    data class Paused(val message: String, val downloaded: Long, val total: Long) : DownloadStatus
    data object Completed : DownloadStatus
    data object Cancelled : DownloadStatus
    data class Failed(val message: String) : DownloadStatus

    val isActive: Boolean
        get() = this is Queued || this is Running || this is Paused
}

/** Returns 0..1, or null when the server didn't report a size. */
fun progressFraction(downloaded: Long, total: Long): Float? =
    if (total > 0) (downloaded.toFloat() / total).coerceIn(0f, 1f) else null

fun mapStatus(
    status: Int,
    reason: Int,
    downloaded: Long,
    total: Long,
    mediaType: String?
): DownloadStatus {
    if (status == DownloadManager.STATUS_FAILED) return DownloadStatus.Failed(failureMessage(reason))

    val type = mediaType?.substringBefore(';')?.trim()?.lowercase()
    if (type == "text/html" || type == "application/xhtml+xml") {
        return DownloadStatus.Failed("This link is a web page, not a media file.")
    }

    return when (status) {
        DownloadManager.STATUS_PENDING -> DownloadStatus.Queued
        DownloadManager.STATUS_RUNNING -> DownloadStatus.Running(downloaded, total)
        DownloadManager.STATUS_PAUSED -> DownloadStatus.Paused(pauseMessage(reason), downloaded, total)
        DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.Completed
        else -> DownloadStatus.Failed("Unknown download status.")
    }
}

private fun pauseMessage(reason: Int) = when (reason) {
    DownloadManager.PAUSED_WAITING_FOR_NETWORK -> "Waiting for a network connection"
    DownloadManager.PAUSED_QUEUED_FOR_WIFI -> "Waiting for Wi-Fi"
    DownloadManager.PAUSED_WAITING_TO_RETRY -> "Connection problem, retrying soon"
    else -> "Download paused"
}

private fun failureMessage(reason: Int) = when (reason) {
    401, 403 -> "The server refused access (HTTP $reason)."
    404 -> "File not found (HTTP 404)."
    in 400..599 -> "The server returned an error (HTTP $reason)."
    DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Not enough storage space."
    DownloadManager.ERROR_DEVICE_NOT_FOUND -> "Storage isn't available."
    DownloadManager.ERROR_FILE_ERROR -> "The file couldn't be saved."
    DownloadManager.ERROR_FILE_ALREADY_EXISTS -> "A file with this name already exists."
    DownloadManager.ERROR_HTTP_DATA_ERROR -> "The connection failed while receiving data."
    DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "The link redirects too many times."
    DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "The server sent an unexpected response."
    DownloadManager.ERROR_CANNOT_RESUME -> "The download couldn't be resumed."
    else -> "Download failed (code $reason)."
}
