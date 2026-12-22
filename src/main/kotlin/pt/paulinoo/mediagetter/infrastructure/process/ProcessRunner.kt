package pt.paulinoo.mediagetter.infrastructure.process

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

data class ProcessResult(
    val exitCode: Int,
    val output: String
)

/**
 * Runs an external process, streaming its (merged stdout+stderr) output line by
 * line to `onLine` while also collecting it for the returned [ProcessResult].
 *
 * Cancelling the calling coroutine kills the process *and its descendants*:
 * yt-dlp's standalone build is a launcher that spawns the real program, which in
 * turn spawns ffmpeg, so killing only the direct child would leave them running.
 */
class ProcessRunner {

    private val live = ConcurrentHashMap.newKeySet<Process>()

    suspend fun run(
        command: List<String>,
        onLine: (String) -> Unit = {}
    ): ProcessResult = withContext(Dispatchers.IO) {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        live += process

        // The read below blocks and can't observe cancellation, so a sibling does.
        val killer = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                process.killTree()
            }
        }

        // Keep only the tail of the output so long downloads (thousands of
        // progress lines) can't grow memory without bound; it's only needed
        // for error reporting.
        val tail = ArrayDeque<String>()
        try {
            process.outputStream.close()
            process.inputStream.bufferedReader().forEachLine { line ->
                if (tail.size >= MAX_OUTPUT_LINES) tail.removeFirst()
                tail.addLast(line)
                onLine(line)
            }
            val exitCode = process.waitFor()
            ensureActive()
            ProcessResult(exitCode, tail.joinToString("\n"))
        } catch (e: IOException) {
            ensureActive() // a killed process surfaces as a broken stream
            throw e
        } finally {
            killer.cancel()
            live -= process
        }
    }

    /** Kills every process started here, together with its children. */
    fun killAll() = live.forEach { it.killTree() }

    private fun Process.killTree() {
        if (!isAlive) return
        val children = descendants().toList() // must be read before the parent dies
        destroyForcibly()
        children.forEach { it.destroyForcibly() }
    }

    private companion object {
        const val MAX_OUTPUT_LINES = 400
    }
}
