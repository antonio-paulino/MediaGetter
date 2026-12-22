package pt.paulinoo.mediagetter.infrastructure.ytdlp

import org.json.JSONObject
import pt.paulinoo.mediagetter.domain.model.AudioFormat
import pt.paulinoo.mediagetter.domain.model.VideoFormat
import pt.paulinoo.mediagetter.domain.model.VideoInfo

/** Turns yt-dlp's description of a video into a [VideoInfo]. Pure. */
object VideoParser {

    /** yt-dlp's way of saying a track is absent; a missing value means it can't tell. */
    private const val NO_CODEC = "none"

    fun parse(video: JSONObject, preferCompatible: Boolean): VideoInfo {
        val duration = video.optLong("duration")
        val formats = video.optJSONArray("formats")?.filterIsInstance<JSONObject>().orEmpty()
        val audios = formats.mapNotNull { audioFormat(it, duration) }
        val videos = formats.mapNotNull { videoFormat(it, duration) }

        return VideoInfo(
            title = video.optString("title"),
            thumbnail = video.optString("thumbnail"),
            uploader = video.optString("uploader"),
            duration = duration,
            videoFormats = bestPerResolution(videos, preferCompatible, hasSeparateAudio = audios.isNotEmpty()),
            audioFormats = audios.sortedByDescending { it.bitrate }
        )
    }

    private fun videoFormat(f: JSONObject, duration: Long): VideoFormat? {
        val id = f.optString("format_id")
        val codec = f.optString("vcodec")
        val height = f.optInt("height")
        if (id.isBlank() || codec == NO_CODEC || height <= 0) return null
        return VideoFormat(
            id = id,
            height = height,
            ext = f.optString("ext"),
            fps = f.optInt("fps"),
            codec = codec,
            bitrate = f.optDouble("tbr", 0.0),
            filesize = size(f, duration),
            hasAudio = f.optString("acodec") != NO_CODEC
        )
    }

    private fun audioFormat(f: JSONObject, duration: Long): AudioFormat? {
        val id = f.optString("format_id")
        val codec = f.optString("acodec")
        val bitrate = f.optInt("abr").takeIf { it > 0 } ?: f.optInt("tbr")
        if (id.isBlank() || f.optString("vcodec") != NO_CODEC || codec == NO_CODEC || bitrate <= 0) return null
        // These variants have their dynamic range squashed; never what we want.
        if (id.endsWith("-drc")) return null
        return AudioFormat(id, f.optString("ext"), bitrate, codec, size(f, duration))
    }

    /** Streamed (HLS) tracks carry no size, so work it out from the bitrate (kbit/s). */
    private fun size(f: JSONObject, duration: Long): Long =
        f.optLong("filesize").takeIf { it > 0 }
            ?: f.optLong("filesize_approx").takeIf { it > 0 }
            ?: (f.optDouble("tbr", 0.0) * 1000 / 8 * duration).toLong()

    private fun bestPerResolution(
        videos: List<VideoFormat>,
        preferCompatible: Boolean,
        hasSeparateAudio: Boolean
    ): List<VideoFormat> {
        val best = compareBy<VideoFormat>(
            // The sound of a muxed track is usually worse than a separate one.
            { !hasSeparateAudio || !it.hasAudio },
            { !preferCompatible || it.isWidelyCompatible },
            { it.ext == "mp4" },
            { it.bitrate }
        )
        return videos.groupBy { it.height }
            .map { (_, sameHeight) -> sameHeight.maxWith(best) }
            .sortedByDescending { it.height }
    }
}
