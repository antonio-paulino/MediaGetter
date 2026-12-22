package pt.paulinoo.mediagetter.domain.model

/** What the user has already downloaded and still has. Video and audio count separately. */
class OwnedMedia(private val keys: Set<String> = emptySet()) {

    fun has(url: String, isVideo: Boolean): Boolean = keys.isNotEmpty() && key(url, isVideo) in keys

    companion object {
        fun key(url: String, isVideo: Boolean): String =
            (if (isVideo) "video " else "audio ") + MediaUrl.canonical(url)
    }
}
