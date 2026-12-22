package pt.paulinoo.mediagetter.domain.model

import java.net.URI

/** Knowledge about the addresses of media pages. Pure. */
object MediaUrl {

    private val MEDIA_SITES = setOf(
        "youtube.com", "youtu.be", "vimeo.com", "dailymotion.com", "twitch.tv", "tiktok.com",
        "instagram.com", "facebook.com", "x.com", "twitter.com", "reddit.com", "soundcloud.com", "bandcamp.com",
        "rtp.pt", "tviplayer.iol.pt"
    )

    private val YOUTUBE_ID = Regex("""(?:youtu\.be/|youtube\.com/shorts/|youtube\.com/watch\?(?:.*&)?v=)([\w-]{11})""")

    /** The address in [text], when that is all it holds. */
    fun fromText(text: String): String? = text.trim()
        .takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }
        ?.takeIf { url -> url.none { it.isWhitespace() } }

    /** Whether [url] belongs to a site known for its media, so that it's worth offering to open. */
    fun isMediaSite(url: String): Boolean {
        val host = runCatching { URI(url).host }.getOrNull()?.lowercase() ?: return false
        return MEDIA_SITES.any { host == it || host.endsWith(".$it") }
    }

    /** One spelling for every address of the same video. */
    fun canonical(url: String): String =
        YOUTUBE_ID.find(url)?.let { "https://www.youtube.com/watch?v=${it.groupValues[1]}" } ?: url
}
