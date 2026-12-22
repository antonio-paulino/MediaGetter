package pt.paulinoo.mediagetter.domain.format

import pt.paulinoo.mediagetter.domain.model.AudioFormat
import pt.paulinoo.mediagetter.domain.model.VideoFormat
import pt.paulinoo.mediagetter.domain.model.VideoInfo

/** Picks the best tracks of a video and expresses a choice as a yt-dlp format selector. */
object FormatSelector {

    /** Let yt-dlp choose, for sites whose formats it can't describe in detail. */
    const val BEST_VIDEO = "bv*+ba/b"
    const val BEST_AUDIO = "ba/b"

    /** The best video up to [maxHeight], or the smallest one when all exceed it. */
    fun bestVideo(info: VideoInfo, preferCompatible: Boolean, maxHeight: Int = Int.MAX_VALUE): VideoFormat? {
        val fitting = info.videoFormats.filter { it.height <= maxHeight }
        return fitting.filter { preferCompatible && it.isWidelyCompatible }.maxByOrNull { it.height }
            ?: fitting.maxByOrNull { it.height }
            ?: info.videoFormats.minByOrNull { it.height }
    }

    fun bestAudio(info: VideoInfo, preferCompatible: Boolean): AudioFormat? =
        info.audioFormats.filter { preferCompatible && it.isWidelyCompatible }.maxByOrNull { it.bitrate }
            ?: info.audioFormats.maxByOrNull { it.bitrate }

    fun forVideo(video: VideoFormat?, audio: AudioFormat?): String = when {
        video == null -> BEST_VIDEO
        video.hasAudio -> video.id
        audio == null -> "${video.id}+ba/${video.id}"
        else -> "${video.id}+${audio.id}"
    }

    fun forAudio(audio: AudioFormat?): String = audio?.id ?: BEST_AUDIO

    /** The best video up to [maxHeight] (null = no cap), for videos not looked up yet. */
    fun upTo(maxHeight: Int?): String =
        if (maxHeight == null) BEST_VIDEO
        else "bv*[height<=$maxHeight]+ba/b[height<=$maxHeight]/b"
}
