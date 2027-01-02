package com.talkground.ipanalyzer.data

import java.net.URL

data class LinkInfo(val platform: String, val type: String, val blockedMessage: String? = null)

/** Classifies a link from its address only; nothing is fetched. */
object LinkDetector {
    private val youtube = listOf(
        "youtube.com", "youtu.be", "youtube-nocookie.com", "ytimg.com",
        "googlevideo.com", "ggpht.com", "yt3.googleusercontent.com"
    )
    private val instagram = listOf("instagram.com", "instagr.am", "cdninstagram.com")
    private val facebook = listOf("facebook.com", "fb.com", "fb.watch", "fbcdn.net", "fbsbx.com")

    fun detect(url: String): LinkInfo {
        val parsed = runCatching { URL(url) }.getOrNull()
        val host = parsed?.host.orEmpty().lowercase().trimEnd('.')
        val parts = parsed?.path.orEmpty().split('/').filter { it.isNotEmpty() }
        fun on(domains: List<String>) = domains.any { host == it || host.endsWith(".$it") }

        return when {
            on(youtube) -> blocked("YouTube", youtubeType(host, parts))
            on(instagram) -> blocked("Instagram", instagramType(host, parts))
            on(facebook) -> blocked("Facebook", facebookType(host, parts))
            else -> LinkInfo("Direct link", fileType(parts.lastOrNull().orEmpty()))
        }
    }

    private fun blocked(platform: String, type: String) = LinkInfo(
        platform,
        type,
        "SnapLoad doesn't download from $platform links. No permitted download method is set up for this platform."
    )

    private fun youtubeType(host: String, parts: List<String>): String {
        val first = parts.firstOrNull().orEmpty()
        return when {
            host.endsWith("ytimg.com") || host.endsWith("ggpht.com") ||
                host.endsWith("googleusercontent.com") -> "Image"
            host.endsWith("youtu.be") && first.isNotEmpty() -> "Video"
            first == "shorts" -> "Short"
            first == "watch" || first == "live" -> "Video"
            first == "playlist" -> "Playlist"
            first.startsWith("@") || first in listOf("channel", "c", "user") -> "Channel"
            else -> "Link"
        }
    }

    private fun instagramType(host: String, parts: List<String>): String {
        val first = parts.firstOrNull().orEmpty()
        return when {
            host.endsWith("cdninstagram.com") -> "Media"
            "reel" in parts || "reels" in parts -> "Reel"
            "p" in parts -> "Post"
            first == "stories" -> "Story"
            first == "tv" -> "Video"
            parts.size == 1 && first !in listOf("explore", "accounts", "direct") -> "Profile"
            else -> "Link"
        }
    }

    private fun facebookType(host: String, parts: List<String>): String {
        val first = parts.firstOrNull().orEmpty()
        return when {
            host.endsWith("fbcdn.net") || host.endsWith("fbsbx.com") -> "Media"
            host.endsWith("fb.watch") -> "Video"
            first == "share" -> "Link"
            first == "reel" -> "Reel"
            first == "stories" -> "Story"
            first == "watch" || "videos" in parts -> "Video"
            first == "photo" || first == "photo.php" || "photos" in parts -> "Photo"
            parts.size == 1 -> "Profile"
            else -> "Link"
        }
    }

    private fun fileType(name: String) = when (name.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg", "png", "gif", "webp" -> "Image"
        "mp4", "webm", "mkv", "3gp", "mov" -> "Video"
        "mp3", "m4a", "wav", "ogg", "flac" -> "Audio"
        else -> "File"
    }
}
