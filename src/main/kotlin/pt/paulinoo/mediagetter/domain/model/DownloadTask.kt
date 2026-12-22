package pt.paulinoo.mediagetter.domain.model

import java.io.File

/** A single unit of work in the download queue. */
data class DownloadTask(
    val id: String,
    val url: String,
    val title: String,
    val thumbnail: String?,
    /** yt-dlp format selector: specific track ids or a rule such as "ba/b". */
    val format: String,
    val isVideo: Boolean,
    val options: DownloadOptions,
    val status: TaskStatus = TaskStatus.QUEUED,
    val progress: DownloadProgress? = null,
    val outputFile: File? = null,
    val error: String? = null,
    /** What to call the finished file, without its extension. */
    val fileName: String = title,
    /** The picture asked for, when known. */
    val resolution: Resolution? = null,
    /** Size in bytes of the finished file, or 0. */
    val fileSize: Long = 0
) {
    /** Waiting or running, as opposed to finished in any way. */
    val isActive: Boolean get() = status == TaskStatus.QUEUED || status == TaskStatus.DOWNLOADING
}

/** [height] is what the video has or, when it [isLimit], the most it may have. */
data class Resolution(val height: Int, val isLimit: Boolean = false)

enum class TaskStatus { QUEUED, DOWNLOADING, COMPLETED, FAILED, CANCELLED }

/** Snapshot of a running download. */
data class DownloadProgress(
    /** 0..100, or null while the phase has no measurable progress. */
    val percent: Float? = null,
    val speed: String = "",
    val eta: String = "",
    val phase: Phase = Phase.PREPARING
) {
    enum class Phase { PREPARING, DOWNLOADING, MERGING, PROCESSING }
}
