package com.talkground.ipanalyzer.data

import android.app.DownloadManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadStatusTest {
    private fun map(status: Int, reason: Int = 0, type: String? = "video/mp4") =
        mapStatus(status, reason, 50, 100, type)

    @Test fun mapsActiveStates() {
        assertEquals(DownloadStatus.Queued, map(DownloadManager.STATUS_PENDING))
        assertEquals(DownloadStatus.Running(50, 100), map(DownloadManager.STATUS_RUNNING))
        val paused = map(DownloadManager.STATUS_PAUSED, DownloadManager.PAUSED_WAITING_FOR_NETWORK)
        assertEquals(DownloadStatus.Paused("Waiting for a network connection", 50, 100), paused)
        assertTrue(paused.isActive)
    }

    @Test fun mapsSuccess() {
        val status = map(DownloadManager.STATUS_SUCCESSFUL)
        assertEquals(DownloadStatus.Completed, status)
        assertFalse(status.isActive)
    }

    @Test fun mapsFailures() {
        assertEquals(
            DownloadStatus.Failed("File not found (HTTP 404)."),
            map(DownloadManager.STATUS_FAILED, 404, "text/html")
        )
        assertEquals(
            DownloadStatus.Failed("Not enough storage space."),
            map(DownloadManager.STATUS_FAILED, DownloadManager.ERROR_INSUFFICIENT_SPACE)
        )
    }

    @Test fun rejectsWebPages() {
        val expected = DownloadStatus.Failed("This link is a web page, not a media file.")
        assertEquals(expected, map(DownloadManager.STATUS_SUCCESSFUL, type = "text/html; charset=utf-8"))
        assertEquals(expected, map(DownloadManager.STATUS_RUNNING, type = "TEXT/HTML"))
    }

    @Test fun calculatesProgress() {
        assertEquals(0.5f, progressFraction(50, 100)!!, 0.0001f)
        assertEquals(1f, progressFraction(150, 100)!!, 0.0001f)
        assertNull(progressFraction(50, -1))
        assertNull(progressFraction(0, 0))
    }
}
