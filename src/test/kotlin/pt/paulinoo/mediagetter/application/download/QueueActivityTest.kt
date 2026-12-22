package pt.paulinoo.mediagetter.application.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.domain.model.DownloadOptions
import pt.paulinoo.mediagetter.domain.model.DownloadProgress
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.TaskStatus

class QueueActivityTest {

    private fun task(id: String, status: TaskStatus, percent: Float? = null) = DownloadTask(
        id, "https://$id", id, null, "f", true, DownloadOptions(), status, percent?.let { DownloadProgress(it) }
    )

    @Test
    fun `follows a batch from start to finish`() {
        val old = task("old", TaskStatus.COMPLETED)
        var activity = QueueActivity().next(listOf(old))
        assertNull(activity.percent)
        assertNull(activity.result) // was already finished; nothing to announce

        activity = activity.next(
            listOf(old, task("a", TaskStatus.DOWNLOADING, 50f), task("b", TaskStatus.QUEUED))
        )
        assertEquals(25, activity.percent)

        // Finished downloads still count, or the bar would jump back.
        activity = activity.next(
            listOf(old, task("a", TaskStatus.COMPLETED), task("b", TaskStatus.DOWNLOADING, 50f))
        )
        assertEquals(75, activity.percent)

        val done = listOf(old, task("a", TaskStatus.COMPLETED), task("b", TaskStatus.FAILED))
        activity = activity.next(done)
        assertNull(activity.percent)
        assertEquals(QueueActivity.Result(completed = 1, failed = 1), activity.result)

        assertNull(activity.next(done).result)
    }

    @Test
    fun `words the outcome`() {
        assertEquals("1 download concluído", QueueAlerts.message(QueueActivity.Result(1, 0)))
        assertEquals("3 downloads concluídos, 1 com erro", QueueAlerts.message(QueueActivity.Result(3, 1)))
        assertNull(QueueAlerts.message(QueueActivity.Result(0, 0)))
    }
}
