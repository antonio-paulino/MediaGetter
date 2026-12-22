package pt.paulinoo.mediagetter.ui.browse

import pt.paulinoo.mediagetter.domain.format.DownloadSelection
import pt.paulinoo.mediagetter.domain.model.OwnedMedia
import pt.paulinoo.mediagetter.domain.model.PlaylistInfo
import pt.paulinoo.mediagetter.domain.model.SearchResult

data class BrowseState(
    val query: String = "",
    val content: BrowseContent = BrowseContent.Results,
    /** Kept while a result is open, so that going back returns to the list. */
    val results: List<SearchResult> = emptyList(),
    val error: String? = null,
    /** A link the user copied elsewhere and may want to use. */
    val copiedLink: String? = null
) {
    val canGoBack: Boolean
        get() = content is BrowseContent.Video || content is BrowseContent.Playlist
}

/** What fills the main screen, below the search box. */
sealed interface BrowseContent {
    /** The last search results, or the welcome message when there are none. */
    data object Results : BrowseContent
    data object Loading : BrowseContent
    data class Video(val selection: DownloadSelection) : BrowseContent
    data class Playlist(val playlist: PlaylistInfo, val owned: OwnedMedia) : BrowseContent
}
