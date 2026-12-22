package pt.paulinoo.mediagetter.infrastructure.ytdlp

import pt.paulinoo.mediagetter.domain.format.FormatSelector
import pt.paulinoo.mediagetter.domain.model.ClipRange
import pt.paulinoo.mediagetter.domain.model.DownloadOptions
import pt.paulinoo.mediagetter.domain.model.DownloadTask

/** Builds yt-dlp argument lists. Pure, so the exact flags of every scenario can be tested. */
object YtDlpArguments {

    private const val SEARCH_RESULTS = 20

    fun video(url: String) = listOf("-J", "--no-playlist", url)

    fun search(query: String) = listOf("--flat-playlist", "-J", "ytsearch$SEARCH_RESULTS:$query")

    fun playlist(url: String) = listOf("--flat-playlist", "-J", url)

    fun download(
        task: DownloadTask,
        outputTemplate: String,
        ffmpegLocation: String,
        preferCompatible: Boolean
    ): List<String> = buildList {
        add("--ffmpeg-location"); add(ffmpegLocation)
        add("-f"); add(task.format)
        if (preferCompatible) { add("--format-sort"); add("vcodec:h264,acodec:aac,ext:mp4") }

        addAll(if (task.isVideo) videoArguments(task.options) else audioArguments(task))
        addAll(clipArguments(task.options.clip))
        if (task.options.sponsorBlock) { add("--sponsorblock-remove"); add("default") }

        add("--embed-metadata")
        add("--embed-thumbnail")
        add("--concurrent-fragments"); add("4")
        add("--newline")
        add("--progress-template"); add(ProgressParser.TEMPLATE)
        add("-o"); add(outputTemplate)
        add(task.url)
    }

    private fun videoArguments(options: DownloadOptions) = buildList {
        add("--merge-output-format"); add("mp4")
        if (options.embedSubtitles) {
            add("--embed-subs")
            add("--write-auto-subs")
            add("--sub-langs"); add(options.subtitleLangs.ifBlank { "en" })
        }
        if (options.embedChapters) add("--embed-chapters")
    }

    private fun audioArguments(task: DownloadTask): List<String> {
        val codec = task.options.audioFormat.codec
        return when {
            codec != null -> listOf("--extract-audio", "--audio-format", codec, "--audio-quality", "0")
            // This selector may match a muxed file; keep only its sound, as is.
            task.format == FormatSelector.BEST_AUDIO -> listOf("--extract-audio")
            else -> emptyList()
        }
    }

    private fun clipArguments(clip: ClipRange): List<String> {
        if (clip.isWholeVideo) return emptyList()
        val from = clip.start.trim().ifEmpty { "0" }
        val to = clip.end.trim().ifEmpty { "inf" }
        return listOf("--download-sections", "*$from-$to", "--force-keyframes-at-cuts")
    }
}
