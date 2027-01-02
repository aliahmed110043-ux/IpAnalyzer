package com.talkground.ipanalyzer.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil

data class SavedDownload(val id: Long, val fileName: String)

class DownloadRepository(context: Context) {
    private val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val prefs = context.getSharedPreferences("downloads", Context.MODE_PRIVATE)

    fun saved(): SavedDownload? {
        val id = prefs.getLong("id", -1L)
        return if (id == -1L) null else SavedDownload(id, prefs.getString("name", null).orEmpty())
    }

    fun start(url: String, contentType: String?): SavedDownload {
        val guessed = URLUtil.guessFileName(url, null, null).ifBlank { "downloaded_media" }
        val fileName = correctedFileName(url, guessed, contentType)
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setDescription("Downloading media")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        val id = manager.enqueue(request)
        prefs.edit().putLong("id", id).putString("name", fileName).apply()
        return SavedDownload(id, fileName)
    }

    fun query(id: Long): DownloadStatus {
        val cursor = manager.query(DownloadManager.Query().setFilterById(id))
            ?: error("Download service unavailable")
        cursor.use {
            if (!it.moveToFirst()) return DownloadStatus.Failed("The download was removed.")
            fun int(column: String) = it.getInt(it.getColumnIndexOrThrow(column))
            fun long(column: String) = it.getLong(it.getColumnIndexOrThrow(column))
            return mapStatus(
                status = int(DownloadManager.COLUMN_STATUS),
                reason = int(DownloadManager.COLUMN_REASON),
                downloaded = long(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
                total = long(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),
                mediaType = it.getString(it.getColumnIndexOrThrow(DownloadManager.COLUMN_MEDIA_TYPE))
            )
        }
    }

    /** Stops the download and deletes its file. */
    fun remove(id: Long) {
        manager.remove(id)
        forget()
    }

    /** Stops tracking the download but keeps its file. */
    fun forget() {
        prefs.edit().clear().apply()
    }
}
