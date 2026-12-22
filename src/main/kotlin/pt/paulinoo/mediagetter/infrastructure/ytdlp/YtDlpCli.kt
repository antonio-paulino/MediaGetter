package pt.paulinoo.mediagetter.infrastructure.ytdlp

import org.json.JSONObject
import org.slf4j.LoggerFactory
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.infrastructure.process.ProcessResult
import pt.paulinoo.mediagetter.infrastructure.process.ProcessRunner
import pt.paulinoo.mediagetter.infrastructure.tools.ExternalTool

/** Runs yt-dlp commands with the user's current [options]. */
class YtDlpCli(
    private val ytDlp: ExternalTool,
    private val processes: ProcessRunner,
    private val cookies: CookieJar,
    private val options: () -> YtDlpOptions
) {
    private val log = LoggerFactory.getLogger(javaClass)

    val preferCompatible: Boolean get() = options().preferCompatible

    /** Runs a command to completion, whatever its outcome. */
    suspend fun run(arguments: List<String>, onLine: (String) -> Unit = {}): ProcessResult {
        val executable = ytDlp.require().executable.absolutePath
        val options = options()
        return cookies.lend(options.cookies) { cookieArguments ->
            processes.run(listOf(executable) + options.toArguments() + cookieArguments + arguments, onLine)
        }
    }

    /** Runs a command that prints a JSON document. */
    suspend fun query(arguments: List<String>): JSONObject {
        val result = run(arguments)
        // Warnings share the output with the document, which takes up a single line.
        val document = result.output.lineSequence().firstOrNull { it.startsWith("{") }
        if (result.exitCode != 0 || document == null) throw failure(result)
        return JSONObject(document)
    }

    fun failure(result: ProcessResult): UserFacingException {
        log.warn("yt-dlp exited with {}:\n{}", result.exitCode, result.output)
        return UserFacingException(YtDlpErrors.friendly(result.output))
    }
}
