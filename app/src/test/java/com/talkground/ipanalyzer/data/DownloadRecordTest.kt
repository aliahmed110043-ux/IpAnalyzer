package com.talkground.ipanalyzer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadRecordTest {
    private fun record(id: Long, state: EntryState = EntryState.QUEUED) =
        DownloadRecord(id, "https://example.com/$id.mp4", "$id.mp4", 1000, state)

    @Test fun queuesMultipleDownloadsNewestFirst() {
        val list = emptyList<DownloadRecord>().adding(record(1)).adding(record(2))
        assertEquals(listOf(2L, 1L), list.map { it.id })
    }

    @Test fun detectsOnlyActiveDuplicates() {
        val url = record(1).url
        assertTrue(listOf(record(1)).hasActive(url))
        assertFalse(listOf(record(1, EntryState.COMPLETED)).hasActive(url))
    }

    @Test fun tracksProgressAndResults() {
        var list = listOf(record(1)).applying(1, DownloadStatus.Running(5, 10))
        assertEquals(EntryState.DOWNLOADING, list[0].state)
        assertEquals(5L, list[0].downloaded)
        list = list.applying(1, DownloadStatus.Paused("Waiting for a network connection", 5, 10))
        assertTrue(list[0].isActive)
        list = list.applying(1, DownloadStatus.Failed("Not enough storage space."))
        assertEquals(EntryState.FAILED, list[0].state)
        assertEquals("Not enough storage space.", list[0].message)
    }

    @Test fun lateResultsDoNotChangeFinishedEntries() {
        val list = listOf(record(1, EntryState.CANCELLED))
        assertEquals(list, list.applying(1, DownloadStatus.Running(5, 10)))
    }

    @Test fun retriesOnlyFailedOrCancelled() {
        assertTrue(record(1, EntryState.FAILED).canRetry)
        assertTrue(record(1, EntryState.CANCELLED).canRetry)
        assertFalse(record(1, EntryState.COMPLETED).canRetry)
        assertFalse(record(1).canRetry)
        assertFalse(record(1, EntryState.FAILED).copy(url = "").canRetry)
    }

    @Test fun retryReplacesTheOldEntryAndKeepsTheName() {
        val old = record(1, EntryState.FAILED)
        val list = listOf(old).adding(old.copy(id = 2, state = EntryState.QUEUED), replacing = 1)
        assertEquals(listOf(2L), list.map { it.id })
        assertEquals("1.mp4", list[0].fileName)
    }

    @Test fun removingAndClearingKeepActiveDownloads() {
        val list = listOf(record(1), record(2, EntryState.COMPLETED), record(3, EntryState.FAILED))
        assertEquals(list, list.removing(1))
        assertEquals(listOf(1L, 3L), list.removing(2).map { it.id })
        assertEquals(listOf(1L), list.clearingHistory().map { it.id })
    }

    @Test fun savesAndRestoresHistory() {
        val list = listOf(
            record(1, EntryState.FAILED).copy(downloaded = 3, total = 9, message = "HTTP 404"),
            record(2)
        )
        assertEquals(list, decode(encode(list)))
    }

    @Test fun survivesOddTextAndDamagedData() {
        val odd = record(1).copy(fileName = "a\tb\nc.mp4")
        assertEquals("a b c.mp4", decode(encode(listOf(odd)))[0].fileName)
        assertEquals(1, decode("broken\n" + encode(listOf(record(1)))).size)
        assertTrue(decode("").isEmpty())
    }
}
