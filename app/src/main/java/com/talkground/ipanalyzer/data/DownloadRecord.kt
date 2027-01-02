package com.talkground.ipanalyzer.data

enum class EntryState { QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED }

data class DownloadRecord(
    val id: Long,
    val url: String,
    val fileName: String,
    val date: Long,
    val state: EntryState = EntryState.QUEUED,
    val downloaded: Long = 0,
    val total: Long = 0,
    val message: String = ""
) {
    val isActive get() = state <= EntryState.PAUSED
    val canRetry get() = (state == EntryState.FAILED || state == EntryState.CANCELLED) && url.isNotEmpty()
    val fileType get() = fileName.substringAfterLast('.', "").uppercase().ifEmpty { "FILE" }

    fun apply(status: DownloadStatus) = when (status) {
        DownloadStatus.Idle -> this
        DownloadStatus.Queued -> copy(state = EntryState.QUEUED, message = "")
        is DownloadStatus.Running -> copy(
            state = EntryState.DOWNLOADING, message = "",
            downloaded = status.downloaded, total = status.total
        )
        is DownloadStatus.Paused -> copy(
            state = EntryState.PAUSED, message = status.message,
            downloaded = status.downloaded, total = status.total
        )
        DownloadStatus.Completed -> copy(state = EntryState.COMPLETED, message = "")
        DownloadStatus.Cancelled -> copy(state = EntryState.CANCELLED, message = "")
        is DownloadStatus.Failed -> copy(state = EntryState.FAILED, message = status.message)
    }
}

fun List<DownloadRecord>.hasActive(url: String) = any { it.isActive && it.url == url }

/** Puts a new download first, replacing the entry being retried. */
fun List<DownloadRecord>.adding(record: DownloadRecord, replacing: Long? = null) =
    listOf(record) + filterNot { it.id == record.id || it.id == replacing }

/** Late status results must not overwrite an entry that already finished. */
fun List<DownloadRecord>.applying(id: Long, status: DownloadStatus) =
    map { if (it.id == id && it.isActive) it.apply(status) else it }

/** Only history is removed here. Active downloads stay, and files are never touched. */
fun List<DownloadRecord>.removing(id: Long) = filterNot { it.id == id && !it.isActive }

fun List<DownloadRecord>.clearingHistory() = filter { it.isActive }

private fun clean(text: String) = text.replace(Regex("[\t\r\n]"), " ")

fun encode(records: List<DownloadRecord>) = records.joinToString("\n") { r ->
    listOf(r.id, clean(r.url), clean(r.fileName), r.date, r.state.name, r.downloaded, r.total, clean(r.message))
        .joinToString("\t")
}

/** Damaged lines are skipped so one bad entry can't lose the rest. */
fun decode(text: String): List<DownloadRecord> = text.split('\n').mapNotNull { line ->
    runCatching {
        val f = line.split('\t')
        DownloadRecord(
            f[0].toLong(), f[1], f[2], f[3].toLong(), EntryState.valueOf(f[4]),
            f[5].toLong(), f[6].toLong(), f[7]
        )
    }.getOrNull()
}
