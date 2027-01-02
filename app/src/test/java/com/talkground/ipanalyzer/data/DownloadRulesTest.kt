package com.talkground.ipanalyzer.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadRulesTest {
    private fun cancel(latest: DownloadStatus): Pair<DownloadStatus, Boolean> {
        var removed = false
        val result = cancelSafely({ latest }, { removed = true })
        return result to removed
    }

    @Test fun cancelRemovesUnfinishedDownloads() {
        listOf(
            DownloadStatus.Queued,
            DownloadStatus.Running(50, 100),
            DownloadStatus.Running(50, -1),
            DownloadStatus.Paused("Waiting", 0, 100)
        ).forEach { assertEquals(DownloadStatus.Cancelled to true, cancel(it)) }
    }

    @Test fun cancelKeepsCompletedDownload() {
        assertEquals(DownloadStatus.Completed to false, cancel(DownloadStatus.Completed))
    }

    @Test fun cancelKeepsFullyReceivedDownload() {
        val finishing = DownloadStatus.Running(100, 100)
        assertEquals(finishing to false, cancel(finishing))
    }

    @Test fun addsExtensionFromContentType() {
        val url = "https://example.com/download?id=1"
        fun name(type: String) = correctedFileName(url, "download.bin", type)
        assertEquals("download.jpg", name("image/jpeg"))
        assertEquals("download.png", name("IMAGE/PNG"))
        assertEquals("download.mp4", name("video/mp4; codecs=avc1"))
        assertEquals("download.pdf", name("application/pdf"))
    }

    @Test fun keepsExtensionFromUrl() {
        assertEquals(
            "a.jpeg",
            correctedFileName("https://example.com/a.jpeg?x=1", "a.jpeg", "image/png")
        )
    }

    @Test fun keepsGuessWhenTypeIsUnknown() {
        val url = "https://example.com/file"
        assertEquals("file.bin", correctedFileName(url, "file.bin", null))
        assertEquals("file.bin", correctedFileName(url, "file.bin", "application/octet-stream"))
    }
}
