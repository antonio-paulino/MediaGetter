package pt.paulinoo.mediagetter.application.port

import pt.paulinoo.mediagetter.domain.model.DownloadProgress
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import java.io.File

/** Carries out a single download. */
interface DownloadRunner {
    /** Performs the download and returns the finished file. Cancellable. */
    suspend fun run(task: DownloadTask, onProgress: (DownloadProgress) -> Unit): File

    /** Drops whatever partial data [task] left behind. */
    fun discard(task: DownloadTask)
}
