package pt.paulinoo.mediagetter.infrastructure.ytdlp

import pt.paulinoo.mediagetter.domain.model.DownloadProgress

/**
 * Turns a single line of yt-dlp output into a [DownloadProgress], or null when
 * the line carries no progress signal. Pure and side-effect free.
 */
object ProgressParser {

    /** Marker emitted via --progress-template so progress lines are unambiguous. */
    const val PREFIX = "MGPROGRESS"

    /** The matching `--progress-template` value to pass to yt-dlp. */
    const val TEMPLATE =
        "download:$PREFIX %(progress._percent_str)s|%(progress._speed_str)s|%(progress._eta_str)s"

    fun parse(line: String): DownloadProgress? {
        val trimmed = line.trim()
        return when {
            trimmed.startsWith(PREFIX) -> {
                val parts = trimmed.removePrefix(PREFIX).trim().split("|")
                DownloadProgress(
                    percent = parts.getOrNull(0)?.replace("%", "")?.trim()?.toFloatOrNull(),
                    speed = parts.getOrNull(1)?.trim().orEmpty(),
                    eta = parts.getOrNull(2)?.trim().orEmpty(),
                    phase = DownloadProgress.Phase.DOWNLOADING
                )
            }
            trimmed.startsWith("[Merger]") ->
                DownloadProgress(phase = DownloadProgress.Phase.MERGING)
            trimmed.startsWith("[ExtractAudio]") ||
                trimmed.startsWith("[EmbedThumbnail]") ||
                trimmed.startsWith("[Metadata]") ||
                trimmed.startsWith("[FixupM4a]") ->
                DownloadProgress(phase = DownloadProgress.Phase.PROCESSING)
            else -> null
        }
    }
}
