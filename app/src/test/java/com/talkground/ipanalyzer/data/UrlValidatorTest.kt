package com.talkground.ipanalyzer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlValidatorTest {
    private fun assertValid(input: String, expected: String = input) =
        assertEquals(UrlCheck.Valid(expected), UrlValidator.check(input))

    private fun assertInvalid(input: String) =
        assertTrue("Expected invalid: $input", UrlValidator.check(input) is UrlCheck.Invalid)

    @Test fun acceptsHttpsLinks() {
        assertValid("https://example.com/video.mp4")
        assertValid("https://cdn.example.com:8443/a/b.mp3?token=abc%20d")
        assertValid("  https://example.com/a.jpg \n", "https://example.com/a.jpg")
    }

    @Test fun lowercasesScheme() {
        assertValid("HTTPS://example.com/A.mp4", "https://example.com/A.mp4")
    }

    @Test fun rejectsOtherSchemes() {
        assertInvalid("http://example.com/video.mp4")
        assertInvalid("ftp://example.com/video.mp4")
        assertInvalid("file:///sdcard/video.mp4")
        assertInvalid("example.com/video.mp4")
    }

    @Test fun rejectsMalformedLinks() {
        assertInvalid("")
        assertInvalid("   ")
        assertInvalid("https://")
        assertInvalid("https:///video.mp4")
        assertInvalid("https:video.mp4")
        assertInvalid("https://exa mple.com/a.mp4")
        assertInvalid("https://example.com:99999/a.mp4")
        assertInvalid("https://user:pass@example.com/a.mp4")
    }
}
