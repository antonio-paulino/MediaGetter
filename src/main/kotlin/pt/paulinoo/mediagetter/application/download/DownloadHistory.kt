package pt.paulinoo.mediagetter.application.download

import pt.paulinoo.mediagetter.application.port.HistoryStorage
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.OwnedMedia
import java.io.File

/** Knows what was downloaded before, so that it isn't downloaded twice. */
class DownloadHistory(private val storage: HistoryStorage) {

    private val files by lazy { storage.load().toMutableMap() } // guarded by this

    @Synchronized
    fun record(task: DownloadTask) {
        val file = task.outputFile ?: return
        // Part of a video is not the video.
        if (!task.options.clip.isWholeVideo) return
        files[OwnedMedia.key(task.url, task.isVideo)] = file.absolutePath
        storage.save(files)
    }

    /** What is still where we left it; anything moved or deleted counts as missing. */
    @Synchronized
    fun owned(): OwnedMedia = OwnedMedia(files.filterValues { File(it).isFile }.keys)
}
