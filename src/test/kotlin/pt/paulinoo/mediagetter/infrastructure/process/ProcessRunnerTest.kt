package pt.paulinoo.mediagetter.infrastructure.process

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.infrastructure.platform.Platform

class ProcessRunnerTest {

    private val processes = ProcessRunner()

    private fun shell(script: String) =
        if (Platform.current.isWindows) listOf("cmd", "/c", script) else listOf("sh", "-c", script)

    @Test
    fun `collects output and exit code`() = runBlocking {
        val lines = mutableListOf<String>()
        val result = processes.run(shell("echo hello&& exit 3")) { lines += it.trim() }
        assertEquals(3, result.exitCode)
        assertEquals(listOf("hello"), lines)
    }

    @Test
    fun `cancelling kills the whole process tree`() = runBlocking {
        val before = ProcessHandle.current().descendants().map { it.pid() }.toList().toSet()
        fun spawned() = ProcessHandle.current().descendants().toList().filter { it.pid() !in before }

        // The shell is the launcher; ping is the grandchild doing the "work".
        val ping = if (Platform.current.isWindows) "ping -n 30 127.0.0.1" else "sleep 30; true"
        val job = launch(Dispatchers.IO) { processes.run(shell(ping)) }
        withTimeout(10_000) { while (spawned().size < 2) delay(50) }
        val tree = spawned()

        withTimeout(5_000) { job.cancelAndJoin() }
        withTimeout(5_000) { while (tree.any { it.isAlive }) delay(50) }
        assertTrue(tree.none { it.isAlive })
    }
}
