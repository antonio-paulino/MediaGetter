package pt.paulinoo.mediagetter.domain.model

/** What to do with a download besides choosing its tracks. */
data class DownloadOptions(
    val audioFormat: AudioOutputFormat = AudioOutputFormat.ORIGINAL,
    val sponsorBlock: Boolean = false,
    val embedSubtitles: Boolean = false,
    val subtitleLangs: String = "en",
    val embedChapters: Boolean = false,
    val clip: ClipRange = ClipRange(),
    val outputDir: String? = null,
    /** Folder to create inside the destination, such as the name of a playlist. */
    val subfolder: String? = null
)

/** Format to convert audio-only downloads to; a null [codec] keeps the source untouched. */
enum class AudioOutputFormat(val codec: String?) {
    ORIGINAL(null),
    MP3("mp3"),
    M4A("m4a"),
    OPUS("opus"),
    FLAC("flac"),
    WAV("wav")
}
