package com.talkground.ipanalyzer.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil

class DownloadRepository(context: Context) {
    private val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val prefs = context.getSharedPreferences("downloads", Context.MODE_PRIVATE)

    fun load(): List<DownloadRecord> {
        val records = decode(prefs.getString("records", "").orEmpty())
        // Carry over a download that the previous version was still tracking.
        val oldId = prefs.getLong("id", -1L)
        if (oldId == -1L) return records
        val old = DownloadRecord(oldId, "", prefs.getString("name", null).orEmpty(), System.currentTimeMillis())
        return records.adding(old).also {
            prefs.edit().remove("id").remove("name").apply()
            save(it)
        }
    }

    fun save(records: List<DownloadRecord>) {
        prefs.edit().putString("records", encode(records)).apply()
    }

    /** [keepName] preserves the original file name when retrying. */
    fun start(url: String, contentType: String?, keepName: String?): DownloadRecord {
        val fileName = keepName ?: correctedFileName(
            url, URLUtil.guessFileName(url, null, null).ifBlank { "downloaded_media" }, contentType
        )
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setDescription("Downloading media")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        return DownloadRecord(manager.enqueue(request), url, fileName, System.currentTimeMillis())
    }

    fun query(id: Long): DownloadStatus = read(id) { int, long, text ->
        mapStatus(
            status = int(DownloadManager.COLUMN_STATUS),
            reason = int(DownloadManager.COLUMN_REASON),
            downloaded = long(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),
            total = long(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),
            mediaType = text(DownloadManager.COLUMN_MEDIA_TYPE)
        )
    } ?: DownloadStatus.Failed("The download was removed.")

    fun size(id: Long): Long =
        read(id) { _, long, _ -> long(DownloadManager.COLUMN_TOTAL_SIZE_BYTES) } ?: 0

    private fun <T> read(
        id: Long,
        block: ((String) -> Int, (String) -> Long, (String) -> String?) -> T
    ): T? {
        val cursor = manager.query(DownloadManager.Query().setFilterById(id))
            ?: error("Download service unavailable")
        return cursor.use {
            if (!it.moveToFirst()) null else block(
                { column -> it.getInt(it.getColumnIndexOrThrow(column)) },
                { column -> it.getLong(it.getColumnIndexOrThrow(column)) },
                { column -> it.getString(it.getColumnIndexOrThrow(column)) }
            )
        }
    }

    /** Content address and type of a completed file, or null if Android can't provide it. */
    fun file(id: Long): Pair<Uri, String>? = runCatching {
        manager.getUriForDownloadedFile(id)?.let { it to (manager.getMimeTypeForDownloadedFile(id) ?: "*/*") }
    }.getOrNull()

    /** Stops the download and deletes its file. Never call this for a completed download. */
    fun remove(id: Long) {
        manager.remove(id)
    }
}
