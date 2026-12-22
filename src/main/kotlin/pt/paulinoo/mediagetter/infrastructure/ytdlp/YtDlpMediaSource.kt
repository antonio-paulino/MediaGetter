package pt.paulinoo.mediagetter.infrastructure.ytdlp

import pt.paulinoo.mediagetter.application.port.MediaSource
import pt.paulinoo.mediagetter.domain.model.PlaylistInfo
import pt.paulinoo.mediagetter.domain.model.SearchResult
import pt.paulinoo.mediagetter.domain.model.VideoInfo

class YtDlpMediaSource(private val cli: YtDlpCli) : MediaSource {

    override suspend fun search(query: String): List<SearchResult> =
        ListingParser.entries(cli.query(YtDlpArguments.search(query)))

    override suspend fun video(url: String): VideoInfo =
        VideoParser.parse(cli.query(YtDlpArguments.video(url)), cli.preferCompatible)

    override suspend fun playlist(url: String): PlaylistInfo =
        ListingParser.playlist(cli.query(YtDlpArguments.playlist(url)))
}
