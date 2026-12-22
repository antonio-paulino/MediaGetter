package pt.paulinoo.mediagetter.domain.model

/** A single video and the tracks it can be downloaded in, best first. */
data class VideoInfo(
    val title: String,
    val thumbnail: String,
    val uploader: String,
    val duration: Long,
    val videoFormats: List<VideoFormat>,
    val audioFormats: List<AudioFormat>
)

data class VideoFormat(
    val id: String,
    val height: Int,
    val ext: String,
    val fps: Int,
    val codec: String,
    val bitrate: Double,
    val filesize: Long,
    /** Already muxed with sound, which is common outside YouTube. */
    val hasAudio: Boolean = false
) {
    /** H.264, which virtually every device can play. */
    val isWidelyCompatible: Boolean
        get() = codec.startsWith("avc") || codec.startsWith("h264")
}

data class AudioFormat(
    val id: String,
    val ext: String,
    val bitrate: Int,
    val codec: String,
    val filesize: Long
) {
    /** AAC, which virtually every device can play. */
    val isWidelyCompatible: Boolean get() = codec.startsWith("mp4a")
}
