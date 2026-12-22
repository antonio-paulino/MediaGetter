package pt.paulinoo.mediagetter.application.download

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import pt.paulinoo.mediagetter.application.port.DownloadRunner
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.domain.model.DownloadProgress
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.TaskStatus
import pt.paulinoo.mediagetter.domain.userMessage

/**
 * Runs downloads in order, at most [limit] at a time.
 *
 * Purely event-driven: [pump] starts whatever fits and is called whenever a
 * slot or a task may have become available, so an idle queue costs nothing.
 * Partial data is kept when a task fails (a retry resumes it) and dropped once
 * the user cancels or removes it.
 */
class DownloadQueue(
    private val scope: CoroutineScope,
    private val runner: DownloadRunner,
    private val limit: () -> Int,
    private val onCompleted: (DownloadTask) -> Unit = {}
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val lock = Any()
    private val jobs = mutableMapOf<String, Job>() // guarded by lock

    fun add(tasks: List<DownloadTask>) {
        _tasks.update { it + tasks }
        pump()
    }

    /** Starts queued tasks while there are free slots. */
    fun pump() {
        synchronized(lock) {
            while (jobs.size < limit()) {
                // A cancelled task can be re-queued while its old job still winds down.
                val next = _tasks.value.firstOrNull { it.status == TaskStatus.QUEUED && it.id !in jobs }
                    ?: return
                update(next.id) {
                    it.copy(status = TaskStatus.DOWNLOADING, progress = DownloadProgress(), error = null)
                }
                val job = scope.launch(start = CoroutineStart.LAZY) { execute(next) }
                jobs[next.id] = job
                job.invokeOnCompletion {
                    synchronized(lock) { jobs -= next.id }
                    if (scope.isActive) pump()
                }
                job.start()
            }
        }
    }

    private suspend fun execute(task: DownloadTask) {
        try {
            val file = runner.run(task) { p -> updateRunning(task.id) { it.copy(progress = p) } }
            updateRunning(task.id) {
                it.copy(
                    status = TaskStatus.COMPLETED,
                    progress = null,
                    outputFile = file,
                    fileSize = file.length()
                )
            }
            find(task.id)?.takeIf { it.status == TaskStatus.COMPLETED }?.let(onCompleted)
        } catch (e: CancellationException) {
            if (scope.isActive) runner.discard(task) // on shutdown, keep it to resume later
            throw e
        } catch (e: Exception) {
            // Expected failures were already logged where they were understood.
            if (e !is UserFacingException) log.error("Download failed: {}", task.url, e)
            updateRunning(task.id) {
                it.copy(
                    status = TaskStatus.FAILED,
                    progress = null,
                    error = e.userMessage
                )
            }
        }
    }

    fun cancel(id: String) {
        update(id) {
            if (it.isActive) it.copy(status = TaskStatus.CANCELLED, progress = null) else it
        }
        synchronized(lock) { jobs[id] }?.cancel()
    }

    fun retry(id: String) {
        update(id) {
            if (it.status == TaskStatus.FAILED || it.status == TaskStatus.CANCELLED)
                it.copy(status = TaskStatus.QUEUED, error = null, progress = null)
            else it
        }
        pump()
    }

    fun remove(id: String) = removeAll { it.id == id }

    fun clearFinished() = removeAll { true }

    /** Removes the inactive tasks matching [predicate]. */
    private fun removeAll(predicate: (DownloadTask) -> Boolean) {
        val removed = _tasks.value.filter { !it.isActive && predicate(it) }
        val ids = removed.mapTo(HashSet()) { it.id }
        _tasks.update { list -> list.filterNot { it.id in ids } }
        val unfinished = removed.filter { it.status != TaskStatus.COMPLETED }
        if (unfinished.isNotEmpty()) scope.launch { unfinished.forEach(runner::discard) }
    }

    private fun find(id: String) = _tasks.value.firstOrNull { it.id == id }

    private fun update(id: String, transform: (DownloadTask) -> DownloadTask) =
        _tasks.update { list -> list.map { if (it.id == id) transform(it) else it } }

    /** Like [update], but ignores late news from a task that is no longer running. */
    private fun updateRunning(id: String, transform: (DownloadTask) -> DownloadTask) =
        update(id) { if (it.status == TaskStatus.DOWNLOADING) transform(it) else it }
}
