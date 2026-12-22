package pt.paulinoo.mediagetter.domain.model

/** The gist of a download, which can be repeated for any other video. */
data class DownloadChoice(
    val audioOnly: Boolean = false,
    /** Null for the best there is. */
    val maxHeight: Int? = null,
    val audioFormat: AudioOutputFormat = AudioOutputFormat.ORIGINAL
)
