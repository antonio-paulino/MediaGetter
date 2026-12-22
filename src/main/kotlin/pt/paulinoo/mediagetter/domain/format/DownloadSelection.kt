package pt.paulinoo.mediagetter.domain.format

import pt.paulinoo.mediagetter.domain.model.AudioFormat
import pt.paulinoo.mediagetter.domain.model.AudioOutputFormat
import pt.paulinoo.mediagetter.domain.model.DownloadChoice
import pt.paulinoo.mediagetter.domain.model.DownloadOptions
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.Resolution
import pt.paulinoo.mediagetter.domain.model.Settings
import pt.paulinoo.mediagetter.domain.model.VideoFormat
import pt.paulinoo.mediagetter.domain.model.VideoInfo

/** One-click choices offered for any video. */
enum class Preset { BEST, HD1080, SMALLEST, MP3 }

/** Everything the user has chosen so far for the video at [url]. */
data class DownloadSelection(
    val url: String,
    val info: VideoInfo,
    val video: VideoFormat?,
    val audio: AudioFormat?,
    val audioOnly: Boolean,
    val options: DownloadOptions
) {
    val isValid: Boolean get() = options.clip.isValid

    /** False when the sound comes inside the video track, so there is nothing to choose. */
    val hasAudioChoice: Boolean
        get() = info.audioFormats.isNotEmpty() && (audioOnly || video?.hasAudio != true)

    /** Approximate download size in bytes, or null when it can't be known. */
    val estimatedSize: Long?
        get() {
            if (!options.clip.isWholeVideo) return null
            val tracks = when {
                audioOnly -> listOf(audio?.filesize)
                video?.hasAudio == true -> listOf(video.filesize)
                else -> listOf(video?.filesize, audio?.filesize)
            }
            return tracks.filterNotNull().filter { it > 0 }
                .takeIf { it.size == tracks.size }
                ?.sum()
        }

    fun with(preset: Preset, preferCompatible: Boolean): DownloadSelection {
        val base = copy(
            audioOnly = preset == Preset.MP3,
            audio = FormatSelector.bestAudio(info, preferCompatible)
        )
        return when (preset) {
            Preset.BEST -> base.copy(video = FormatSelector.bestVideo(info, preferCompatible))
            Preset.HD1080 -> base.copy(video = FormatSelector.bestVideo(info, preferCompatible, maxHeight = 1080))
            Preset.SMALLEST -> base.copy(
                video = info.videoFormats.minByOrNull { it.height },
                audio = info.audioFormats.minByOrNull { it.bitrate }
            )
            Preset.MP3 -> base.copy(options = options.copy(audioFormat = AudioOutputFormat.MP3))
        }
    }

    /** What was chosen, in terms that make sense for other videos. */
    val choice: DownloadChoice
        get() = DownloadChoice(
            audioOnly = audioOnly,
            maxHeight = video?.height?.takeIf { height -> info.videoFormats.any { it.height > height } },
            audioFormat = options.audioFormat
        )

    /** The closest this video has to [choice]. */
    fun with(choice: DownloadChoice, preferCompatible: Boolean): DownloadSelection = copy(
        audioOnly = choice.audioOnly,
        video = FormatSelector.bestVideo(info, preferCompatible, choice.maxHeight ?: Int.MAX_VALUE),
        options = options.copy(audioFormat = choice.audioFormat)
    )

    fun toTask(id: String) = DownloadTask(
        id = id,
        url = url,
        title = info.title.ifBlank { "media" },
        thumbnail = info.thumbnail,
        format = if (audioOnly) FormatSelector.forAudio(audio) else FormatSelector.forVideo(video, audio),
        isVideo = !audioOnly,
        options = options,
        resolution = video?.takeIf { !audioOnly }?.let { Resolution(it.height) }
    )

    companion object {
        /** The starting point for a video: best tracks and the user's default options. */
        fun default(url: String, info: VideoInfo, settings: Settings, audioOnly: Boolean = false) =
            DownloadSelection(
                url = url,
                info = info,
                video = FormatSelector.bestVideo(info, settings.preferCompatible),
                audio = FormatSelector.bestAudio(info, settings.preferCompatible),
                audioOnly = audioOnly,
                options = DownloadOptions(
                    audioFormat = settings.defaultAudioFormat,
                    outputDir = settings.defaultOutputDir,
                    sponsorBlock = settings.sponsorBlockByDefault,
                    embedSubtitles = settings.embedSubtitlesByDefault
                )
            )
    }
}
