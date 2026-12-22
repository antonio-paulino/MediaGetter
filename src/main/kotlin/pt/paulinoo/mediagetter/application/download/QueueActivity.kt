package pt.paulinoo.mediagetter.application.download

import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.TaskStatus

/**
 * The queue seen as a whole. Downloads that overlap in time form a batch, which
 * starts when the queue wakes up and ends, with a [result], when it goes idle.
 */
data class QueueActivity(
    private val batch: Set<String> = emptySet(),
    /** Overall progress of the batch, or null when idle. */
    val percent: Int? = null,
    /** Present only at the moment a batch ends. */
    val result: Result? = null
) {
    data class Result(val completed: Int, val failed: Int)

    fun next(tasks: List<DownloadTask>): QueueActivity {
        val active = tasks.filter { it.isActive }
        val batch = batch + active.map { it.id }
        if (batch.isEmpty()) return QueueActivity()

        val members = tasks.filter { it.id in batch }
        if (active.isEmpty()) return QueueActivity(
            result = Result(
                completed = members.count { it.status == TaskStatus.COMPLETED },
                failed = members.count { it.status == TaskStatus.FAILED }
            )
        )
        val done = members.map { if (it.isActive) it.progress?.percent ?: 0f else 100f }
        return QueueActivity(batch, percent = done.average().toInt().coerceIn(0, 100))
    }
}
