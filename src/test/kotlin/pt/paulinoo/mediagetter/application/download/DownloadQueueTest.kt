package pt.paulinoo.mediagetter.application.download

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.application.port.DownloadRunner
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.domain.model.DownloadOptions
import pt.paulinoo.mediagetter.domain.model.DownloadProgress
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.TaskStatus
import pt.paulinoo.mediagetter.domain.model.TaskStatus.CANCELLED
import pt.paulinoo.mediagetter.domain.model.TaskStatus.COMPLETED
import pt.paulinoo.mediagetter.domain.model.TaskStatus.DOWNLOADING
import pt.paulinoo.mediagetter.domain.model.TaskStatus.FAILED
import pt.paulinoo.mediagetter.domain.model.TaskStatus.QUEUED
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

class DownloadQueueTest {

    /** Every task waits until the test decides its outcome. */
    private class FakeRunner : DownloadRunner {
        val outcomes = ConcurrentHashMap<String, CompletableDeferred<File>>()
        val discarded = CopyOnWriteArrayList<String>()
        fun outcome(id: String) = outcomes.computeIfAbsent(id) { CompletableDeferred() }
        override suspend fun run(task: DownloadTask, onProgress: (DownloadProgress) -> Unit) =
            outcome(task.id).await()
        override fun discard(task: DownloadTask) { discarded += task.id }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val runner = FakeRunner()
    private var limit = 2
    private val queue = DownloadQueue(scope, runner, { limit })

    @AfterEach
    fun tearDown() = scope.cancel()

    private fun task(id: String) =
        DownloadTask(id, "https://x/$id", id, null, "best", true, DownloadOptions())

    private fun await(vararg expected: TaskStatus) = runBlocking {
        withTimeout(5_000) { queue.tasks.first { list -> list.map { it.status } == expected.toList() } }
    }

    @Test
    fun `runs up to the limit and starts the next as slots free up`() {
        queue.add(listOf(task("a"), task("b"), task("c")))
        await(DOWNLOADING, DOWNLOADING, QUEUED)

        runner.outcome("a").complete(File("a.mp4"))
        await(COMPLETED, DOWNLOADING, DOWNLOADING)
        assertEquals(File("a.mp4"), queue.tasks.value.first().outputFile)
    }

    @Test
    fun `raising the limit starts waiting tasks`() {
        limit = 1
        queue.add(listOf(task("a"), task("b")))
        await(DOWNLOADING, QUEUED)
        limit = 2
        queue.pump()
        await(DOWNLOADING, DOWNLOADING)
    }

    @Test
    fun `cancelling frees the slot and discards partial data`() {
        limit = 1
        queue.add(listOf(task("a"), task("b")))
        await(DOWNLOADING, QUEUED)
        queue.cancel("a")
        await(CANCELLED, DOWNLOADING)
        assertEquals(listOf("a"), runner.discarded)
    }

    @Test
    fun `a failure keeps partial data until the task is removed`() {
        runner.outcome("a").completeExceptionally(UserFacingException("sem rede"))
        queue.add(listOf(task("a")))
        await(FAILED)
        assertEquals("sem rede", queue.tasks.value.single().error)
        assertTrue(runner.discarded.isEmpty())

        runner.outcomes["a"] = CompletableDeferred(File("a.mp4"))
        queue.retry("a")
        await(COMPLETED)
    }

    @Test
    fun `clearing keeps active tasks`() {
        runner.outcome("a").complete(File("a.mp4"))
        queue.add(listOf(task("a"), task("b")))
        await(COMPLETED, DOWNLOADING)
        queue.clearFinished()
        assertEquals(listOf("b"), queue.tasks.value.map { it.id })
    }

    @Test
    fun `shutting down keeps partial data so the download can resume`() {
        queue.add(listOf(task("a")))
        await(DOWNLOADING)
        scope.cancel()
        Thread.sleep(100)
        assertEquals(DOWNLOADING, queue.tasks.value.single().status)
        assertTrue(runner.discarded.isEmpty())
    }
}
