package com.talkground.ipanalyzer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LinkDetectorTest {
    private fun assertBlocked(url: String, platform: String, type: String) {
        val info = LinkDetector.detect(url)
        assertEquals(url, platform, info.platform)
        assertEquals(url, type, info.type)
        assertNotNull(url, info.blockedMessage)
    }

    private fun assertDirect(url: String, type: String) {
        val info = LinkDetector.detect(url)
        assertEquals(url, "Direct link", info.platform)
        assertEquals(url, type, info.type)
        assertNull(url, info.blockedMessage)
    }

    @Test fun detectsYouTube() {
        assertBlocked("https://www.youtube.com/watch?v=abc", "YouTube", "Video")
        assertBlocked("https://youtu.be/abc", "YouTube", "Video")
        assertBlocked("https://m.youtube.com/shorts/abc", "YouTube", "Short")
        assertBlocked("https://youtube.com/@name", "YouTube", "Channel")
        assertBlocked("https://i.ytimg.com/vi/abc/maxresdefault.jpg", "YouTube", "Image")
    }

    @Test fun detectsInstagram() {
        assertBlocked("https://www.instagram.com/p/abc/", "Instagram", "Post")
        assertBlocked("https://instagram.com/reel/abc/", "Instagram", "Reel")
        assertBlocked("https://instagram.com/stories/name/123/", "Instagram", "Story")
        assertBlocked("https://instagram.com/name/", "Instagram", "Profile")
        assertBlocked("https://scontent.cdninstagram.com/a.jpg", "Instagram", "Media")
    }

    @Test fun detectsFacebook() {
        assertBlocked("https://www.facebook.com/photo.php?fbid=1", "Facebook", "Photo")
        assertBlocked("https://fb.watch/abc/", "Facebook", "Video")
        assertBlocked("https://facebook.com/reel/1", "Facebook", "Reel")
        assertBlocked("https://facebook.com/name", "Facebook", "Profile")
        assertBlocked("https://scontent.xx.fbcdn.net/a.jpg", "Facebook", "Media")
    }

    @Test fun allowsDirectLinks() {
        assertDirect("https://example.com/a.JPG?x=1", "Image")
        assertDirect("https://example.com/a.mp4", "Video")
        assertDirect("https://example.com/a.mp3", "Audio")
        assertDirect("https://example.com/download?id=1", "File")
        assertDirect("https://notyoutube.com/a.mp4", "Video")
        assertDirect("https://youtube.com.example.org/a.mp4", "Video")
    }

    @Test fun rejectsBadResponses() {
        val url = "https://example.com/a.mp4"
        assertNull(MediaInspector.rejection(RemoteInfo(200, "video/mp4", url)))
        assertNull(MediaInspector.rejection(RemoteInfo(405, "text/html", url)))
        assertNotNull(MediaInspector.rejection(RemoteInfo(200, "text/html; charset=utf-8", url)))
        assertNotNull(MediaInspector.rejection(RemoteInfo(302, null, url)))
        assertNotNull(MediaInspector.rejection(RemoteInfo(200, "image/jpeg", "https://i.ytimg.com/a.jpg")))
    }

    @Test fun choosesPreviewKind() {
        val url = "https://example.com/a.jpg"
        assertEquals(PreviewKind.IMAGE, MediaInspector.previewKind(url, null))
        assertEquals(PreviewKind.VIDEO, MediaInspector.previewKind(url, "video/mp4"))
        assertNull(MediaInspector.previewKind(url, "audio/mpeg"))
    }
}
