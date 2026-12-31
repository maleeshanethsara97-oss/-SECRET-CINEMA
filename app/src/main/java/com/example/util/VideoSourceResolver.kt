package com.example.util

import android.net.Uri

/** Identifies supported, administrator-supplied streaming URLs without extracting media from providers. */
enum class VideoSourceType { YOUTUBE_EMBED, INTERNET_ARCHIVE_MP4, DIRECT_MP4_OR_HLS, UNSUPPORTED }

object VideoSourceResolver {
    fun type(rawUrl: String): VideoSourceType {
        if (!UrlValidator.isValidHttpsUrl(rawUrl)) return VideoSourceType.UNSUPPORTED
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return VideoSourceType.UNSUPPORTED
        val host = uri.host?.lowercase().orEmpty()
        if (host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com") ||
            host == "youtube-nocookie.com" || host.endsWith(".youtube-nocookie.com")) {
            return if (youtubeVideoId(rawUrl) != null) VideoSourceType.YOUTUBE_EMBED else VideoSourceType.UNSUPPORTED
        }
        if (host == "archive.org" || host.endsWith(".archive.org")) {
            val path = uri.path.orEmpty().lowercase()
            return if (path.startsWith("/download/") &&
                (path.endsWith(".mp4") || path.endsWith(".m3u8") || path.endsWith(".m4v"))) {
                VideoSourceType.INTERNET_ARCHIVE_MP4
            } else VideoSourceType.UNSUPPORTED
        }
        val path = uri.path.orEmpty().lowercase()
        return if (path.endsWith(".mp4") || path.endsWith(".m3u8") || path.endsWith(".m4v")) {
            VideoSourceType.DIRECT_MP4_OR_HLS
        } else VideoSourceType.UNSUPPORTED
    }

    fun youtubeVideoId(rawUrl: String): String? {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return null
        val host = uri.host?.lowercase().orEmpty()
        val candidate = when {
            host == "youtu.be" -> uri.pathSegments.firstOrNull()
            host == "youtube.com" || host.endsWith(".youtube.com") ||
                host == "youtube-nocookie.com" || host.endsWith(".youtube-nocookie.com") -> {
                uri.getQueryParameter("v") ?: run {
                    val segments = uri.pathSegments
                    val marker = segments.indexOfFirst { it in setOf("embed", "shorts", "live", "v") }
                    if (marker >= 0) segments.getOrNull(marker + 1) else null
                }
            }
            else -> null
        }
        return candidate?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }
    }
}
