package pt.paulinoo.mediagetter.ui.queue

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import pt.paulinoo.mediagetter.application.Notifications
import pt.paulinoo.mediagetter.application.download.DownloadService
import pt.paulinoo.mediagetter.application.download.QueueActivity
import pt.paulinoo.mediagetter.application.port.Desktop
import pt.paulinoo.mediagetter.domain.attempt
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.userMessage
import java.io.File

class QueueViewModel(
    private val scope: CoroutineScope,
    private val downloads: DownloadService,
    private val desktop: Desktop,
    private val notifications: Notifications
) {
    val tasks: StateFlow<List<DownloadTask>> = downloads.tasks
    val activity: Flow<QueueActivity> = downloads.activity

    fun cancel(task: DownloadTask) = downloads.cancel(task.id)
    fun retry(task: DownloadTask) = downloads.retry(task.id)
    fun remove(task: DownloadTask) = downloads.remove(task.id)
    fun clearFinished() = downloads.clearFinished()

    /** Opens a file or folder in its default application. */
    fun open(file: File) {
        scope.launch {
            attempt { desktop.open(file) }.onFailure { notifications.show(it.userMessage) }
        }
    }
}
