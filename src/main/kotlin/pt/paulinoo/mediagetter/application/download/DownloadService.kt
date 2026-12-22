package pt.paulinoo.mediagetter.application.download

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.launch
import pt.paulinoo.mediagetter.application.Notifications
import pt.paulinoo.mediagetter.application.port.DownloadRunner
import pt.paulinoo.mediagetter.application.port.QueueStorage
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.OwnedMedia
import kotlin.time.Duration.Companion.milliseconds

/** The app's download queue: follows the user's settings and survives restarts. */
class DownloadService(
    private val scope: CoroutineScope,
    private val storage: QueueStorage,
    private val settings: SettingsRepository,
    private val notifications: Notifications,
    private val history: DownloadHistory,
    runner: DownloadRunner
) {
    private val queue = DownloadQueue(
        scope = scope,
        runner = runner,
        limit = { settings.current.concurrentDownloads },
        onCompleted = { task ->
            history.record(task)
            notifications.show("Download concluído: ${task.outputFile?.name}", task.outputFile?.parentFile)
        }
    )
    val tasks: StateFlow<List<DownloadTask>> = queue.tasks

    /** The queue as a whole, starting from its present state. */
    val activity: Flow<QueueActivity> = tasks
        .runningFold(QueueActivity()) { activity, tasks -> activity.next(tasks) }
        .distinctUntilChanged()

    /** Guards against overwriting a saved queue that was never read. */
    @Volatile
    private var restored = false

    /** Brings back the last session's queue and resumes what was left unfinished. */
    fun restore() {
        val saved = storage.load()
        val pending = saved.count { it.isActive }
        if (pending > 0) notifications.show("A retomar $pending download(s) da última sessão")
        queue.add(saved)
        restored = true
        scope.launch { autosave() }
        scope.launch { followParallelLimit() }
    }

    fun enqueue(tasks: List<DownloadTask>) = queue.add(tasks)

    /** What was downloaded before and is still on disk. */
    fun owned(): OwnedMedia = history.owned()
    fun cancel(id: String) = queue.cancel(id)
    fun retry(id: String) = queue.retry(id)
    fun remove(id: String) = queue.remove(id)
    fun clearFinished() = queue.clearFinished()

    fun flush() {
        if (restored) storage.save(tasks.value)
    }

    private suspend fun autosave() = tasks
        // Progress ticks several times a second and isn't worth saving.
        .map { list -> list.map { it.copy(progress = null) } }
        .distinctUntilChanged()
        .collectLatest {
            delay(SAVE_DELAY)
            flush()
        }

    private suspend fun followParallelLimit() = settings.settings
        .map { it.concurrentDownloads }
        .distinctUntilChanged()
        .collect { queue.pump() }

    private companion object {
        val SAVE_DELAY = 400.milliseconds
    }
}
