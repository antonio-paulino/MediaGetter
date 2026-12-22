package pt.paulinoo.mediagetter.domain.model

/** What the user means by the text in the search box. */
sealed interface BrowseRequest {
    data class Search(val query: String) : BrowseRequest
    data class Video(val url: String) : BrowseRequest
    data class Playlist(val url: String) : BrowseRequest

    companion object {
        private val SINGLE_VIDEO = listOf("watch?v=", "/shorts/", "youtu.be/")
        private val COLLECTION =
            listOf("list=", "/playlist", "/channel/", "youtube.com/@", "/c/", "/user/")

        /** Interprets [text], or returns null when it is blank. */
        fun parse(text: String): BrowseRequest? {
            val input = text.trim()
            val url = input.lowercase()
            return when {
                input.isEmpty() -> null
                !url.startsWith("http://") && !url.startsWith("https://") -> Search(input)
                // A video opened from a playlist carries both ids; the video is what's on screen.
                SINGLE_VIDEO.any { it in url } -> Video(input)
                COLLECTION.any { it in url } -> Playlist(input)
                else -> Video(input)
            }
        }
    }
}
