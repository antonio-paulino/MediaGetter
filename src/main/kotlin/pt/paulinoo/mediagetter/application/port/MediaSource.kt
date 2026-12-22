package pt.paulinoo.mediagetter.application.port

import pt.paulinoo.mediagetter.domain.model.PlaylistInfo
import pt.paulinoo.mediagetter.domain.model.SearchResult
import pt.paulinoo.mediagetter.domain.model.VideoInfo

/** Finds media online. Every call is cancellable. */
interface MediaSource {
    suspend fun search(query: String): List<SearchResult>
    suspend fun video(url: String): VideoInfo
    suspend fun playlist(url: String): PlaylistInfo
}
