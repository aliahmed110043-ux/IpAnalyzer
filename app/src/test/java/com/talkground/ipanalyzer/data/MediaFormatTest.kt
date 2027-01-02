package com.talkground.ipanalyzer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MediaFormatTest {
    @Test fun detectsVideoFormats() {
        listOf("mp4", "m4v", "webm", "mov", "3gp", "mkv").forEach {
            val info = LinkDetector.detect("https://example.com/a.$it")
            assertEquals(it, "Video", info.type)
            assertNull(it, info.blockedMessage)
        }
    }

    @Test fun blocksStreamLinks() {
        assertNotNull(LinkDetector.detect("https://example.com/a.m3u8?t=1").blockedMessage)
        assertNotNull(LinkDetector.detect("https://example.com/a.MPD").blockedMessage)
    }

    @Test fun blocksStreamContentTypes() {
        val url = "https://example.com/watch"
        listOf("application/vnd.apple.mpegurl", "application/x-mpegURL", "application/dash+xml").forEach {
            assertEquals(it, LinkDetector.STREAM_MESSAGE, MediaInspector.rejection(RemoteInfo(200, it, url)))
        }
    }

    @Test fun addsM4vExtension() {
        assertEquals(
            "file.m4v",
            correctedFileName("https://example.com/file", "file.bin", "video/x-m4v")
        )
    }
}
