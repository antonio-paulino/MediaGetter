package pt.paulinoo.mediagetter.domain.model

/** A video as listed in a search or playlist, before its formats are known. */
data class SearchResult(
    val title: String,
    val url: String,
    val thumbnail: String?,
    val uploader: String = "",
    val duration: Long = 0
)

/** A playlist or channel and its entries. */
data class PlaylistInfo(
    val title: String,
    val entries: List<SearchResult>
)
