package com.talkground.ipanalyzer.data

import java.net.URI

sealed interface UrlCheck {
    data class Valid(val url: String) : UrlCheck
    data class Invalid(val message: String) : UrlCheck
}

object UrlValidator {
    fun check(input: String): UrlCheck {
        val text = input.trim()
        if (text.isEmpty()) return UrlCheck.Invalid("Paste a media link first.")
        if (text.any { it.isWhitespace() }) return UrlCheck.Invalid("The link can't contain spaces.")

        val uri = runCatching { URI(text) }.getOrNull()
            ?: return UrlCheck.Invalid("This link isn't a valid URL.")

        if (!"https".equals(uri.scheme, ignoreCase = true)) {
            return UrlCheck.Invalid("Only https:// links are supported.")
        }
        if (uri.host.isNullOrBlank() || uri.port > 65535) {
            return UrlCheck.Invalid("This link has no valid website address.")
        }
        if (uri.rawUserInfo != null) {
            return UrlCheck.Invalid("Links containing a username or password aren't supported.")
        }
        // DownloadManager only accepts a lowercase scheme.
        return UrlCheck.Valid("https" + text.substring(5))
    }
}
