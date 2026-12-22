package pt.paulinoo.mediagetter.domain.format

import pt.paulinoo.mediagetter.domain.model.AudioOutputFormat
import pt.paulinoo.mediagetter.domain.model.DownloadOptions
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.OwnedMedia
import pt.paulinoo.mediagetter.domain.model.PlaylistInfo
import pt.paulinoo.mediagetter.domain.model.Resolution
import pt.paulinoo.mediagetter.domain.model.SearchResult
import pt.paulinoo.mediagetter.domain.model.Settings

/** Which entries of a [playlist] to download, and how. Their exact formats aren't known. */
data class PlaylistSelection(
    val playlist: PlaylistInfo,
    val owned: OwnedMedia = OwnedMedia(),
    /** Addresses of the ticked entries. */
    val chosen: Set<String> = playlist.entries.mapTo(HashSet()) { it.url },
    val isVideo: Boolean = true,
    /** Null for the best there is. */
    val maxHeight: Int? = null,
    val audioFormat: AudioOutputFormat = AudioOutputFormat.MP3,
    /** Keep the files together in a folder named after the playlist. */
    val ownFolder: Boolean = true,
    /** Start file names with the position in the playlist. */
    val numbered: Boolean = true,
    val skipOwned: Boolean = true
) {
    fun isOwned(entry: SearchResult) = owned.has(entry.url, isVideo)

    fun isSkipped(entry: SearchResult) = skipOwned && isOwned(entry)

    /** The entries to download, in playlist order. */
    val entries: List<SearchResult>
        get() = playlist.entries.filter { it.url in chosen && !isSkipped(it) }

    fun toggle(entry: SearchResult) =
        copy(chosen = if (entry.url in chosen) chosen - entry.url else chosen + entry.url)

    fun selectAll(all: Boolean) =
        copy(chosen = if (all) playlist.entries.mapTo(HashSet()) { it.url } else emptySet())

    fun toTasks(settings: Settings, newId: () -> String): List<DownloadTask> {
        val options = DownloadOptions(
            audioFormat = if (isVideo) AudioOutputFormat.ORIGINAL else audioFormat,
            outputDir = settings.defaultOutputDir,
            subfolder = playlist.title.takeIf { ownFolder },
            sponsorBlock = settings.sponsorBlockByDefault,
            embedSubtitles = isVideo && settings.embedSubtitlesByDefault
        )
        val positions = playlist.entries.withIndex().associate { (index, entry) -> entry.url to index + 1 }
        val digits = playlist.entries.size.toString().length.coerceAtLeast(2)

        return entries.map { entry ->
            val position = positions.getValue(entry.url).toString().padStart(digits, '0')
            DownloadTask(
                id = newId(),
                url = entry.url,
                title = entry.title,
                thumbnail = entry.thumbnail,
                format = if (isVideo) FormatSelector.upTo(maxHeight) else FormatSelector.BEST_AUDIO,
                isVideo = isVideo,
                options = options,
                fileName = if (numbered) "$position - ${entry.title}" else entry.title,
                resolution = maxHeight?.takeIf { isVideo }?.let { Resolution(it, isLimit = true) }
            )
        }
    }
}
