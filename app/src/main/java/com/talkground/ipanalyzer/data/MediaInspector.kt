package com.talkground.ipanalyzer.data

import java.net.HttpURLConnection
import java.net.URL

data class RemoteInfo(val code: Int, val contentType: String?, val finalUrl: String)

enum class PreviewKind { IMAGE, VIDEO }

data class MediaPreview(val url: String, val kind: PreviewKind)

object MediaInspector {
    private val streamTypes = setOf(
        "application/vnd.apple.mpegurl", "application/x-mpegurl",
        "audio/mpegurl", "audio/x-mpegurl", "application/dash+xml"
    )

    /** Asks the server for headers only. Returns null if the server can't be asked. */
    fun inspect(url: String): RemoteInfo? = runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "HEAD"
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            val code = connection.responseCode
            RemoteInfo(code, connection.contentType, connection.url.toString())
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    fun rejection(info: RemoteInfo): String? {
        if (info.code in 300..399 || !info.finalUrl.startsWith("https://", ignoreCase = true)) {
            return "This link redirects to an insecure or unsupported address."
        }
        LinkDetector.detect(info.finalUrl).blockedMessage?.let { return it }
        val type = mime(info.contentType)
        if (info.code in 200..299 && type in streamTypes) return LinkDetector.STREAM_MESSAGE
        if (info.code in 200..299 && (type == "text/html" || type == "application/xhtml+xml")) {
            return "This link is a web page, not a media file."
        }
        return null
    }

    /** The server's content type wins; the file extension is only a fallback. */
    fun previewKind(url: String, contentType: String?): PreviewKind? {
        val type = mime(contentType)
        return when {
            type.startsWith("image/") && type != "image/svg+xml" -> PreviewKind.IMAGE
            type.startsWith("video/") -> PreviewKind.VIDEO
            type.isNotEmpty() && type != "application/octet-stream" -> null
            else -> when (LinkDetector.detect(url).type) {
                "Image" -> PreviewKind.IMAGE
                "Video" -> PreviewKind.VIDEO
                else -> null
            }
        }
    }

    private fun mime(contentType: String?) =
        contentType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
}
