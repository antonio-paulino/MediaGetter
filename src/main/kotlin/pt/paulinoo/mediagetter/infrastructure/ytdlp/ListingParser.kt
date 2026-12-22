package pt.paulinoo.mediagetter.infrastructure.ytdlp

import org.json.JSONObject
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.domain.model.PlaylistInfo
import pt.paulinoo.mediagetter.domain.model.SearchResult

/** Turns yt-dlp's search results and playlists into our models. Pure. */
object ListingParser {

    fun playlist(listing: JSONObject): PlaylistInfo {
        if (!listing.has("entries")) throw UserFacingException("Este URL não é uma playlist.")
        return PlaylistInfo(listing.optString("title").ifBlank { "Playlist" }, entries(listing))
    }

    /** The videos listed, without repeats. */
    fun entries(listing: JSONObject): List<SearchResult> =
        flatten(listing).mapNotNull(::entry).distinctBy { it.url }

    /** A channel nests its tabs (videos, shorts, …) as playlists; we want what's inside. */
    private fun flatten(listing: JSONObject): List<JSONObject> =
        listing.objects("entries").flatMap { if (it.has("entries")) flatten(it) else listOf(it) }

    private fun entry(item: JSONObject): SearchResult? {
        val id = item.optString("id")
        val url = item.optString("url").takeIf { it.startsWith("http") }
            ?: id.takeIf { it.isNotBlank() }?.let { "https://www.youtube.com/watch?v=$it" }
            ?: return null
        return SearchResult(
            title = item.optString("title").ifBlank { id },
            url = url,
            thumbnail = thumbnail(item, url, id),
            uploader = item.optString("uploader").ifBlank { item.optString("channel") },
            duration = item.optLong("duration")
        )
    }

    private fun thumbnail(item: JSONObject, url: String, id: String): String? =
        if ("youtube.com" in url || "youtu.be" in url) "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        else item.objects("thumbnails").lastOrNull()?.optString("url")

    private fun JSONObject.objects(key: String): List<JSONObject> =
        optJSONArray(key)?.filterIsInstance<JSONObject>().orEmpty()
}
