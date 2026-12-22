package pt.paulinoo.mediagetter.infrastructure.ytdlp

import pt.paulinoo.mediagetter.application.port.ToolProgress
import pt.paulinoo.mediagetter.application.port.Toolbox
import pt.paulinoo.mediagetter.application.port.UpdateResult
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.domain.attempt
import pt.paulinoo.mediagetter.infrastructure.process.ProcessResult
import pt.paulinoo.mediagetter.infrastructure.process.ProcessRunner
import pt.paulinoo.mediagetter.infrastructure.tools.ExternalTool
import pt.paulinoo.mediagetter.infrastructure.tools.JsRuntime
import pt.paulinoo.mediagetter.infrastructure.tools.JsRuntimes
import pt.paulinoo.mediagetter.infrastructure.tools.LocatedTool

class YtDlpToolbox(
    private val ytDlp: ExternalTool,
    private val ffmpeg: ExternalTool,
    private val jsRuntimes: JsRuntimes,
    private val processes: ProcessRunner
) : Toolbox {

    /** The runtime last selected, for use in yt-dlp commands. */
    @Volatile
    var jsRuntime: JsRuntime? = null
        private set

    override suspend fun prepare(onProgress: (ToolProgress) -> Unit) {
        ytDlp.require { onProgress(ToolProgress("yt-dlp", it)) }
        ffmpeg.require { onProgress(ToolProgress("ffmpeg", it)) }
    }

    override suspend fun ytDlpVersion(): String? = attempt { run("--version") }.getOrNull()
        ?.takeIf { it.exitCode == 0 }
        ?.output?.trim()?.lines()?.last()

    override suspend fun ownsYtDlp(): Boolean = ytDlp.require().origin == LocatedTool.Origin.MANAGED

    override suspend fun updateYtDlp(): UpdateResult {
        if (!ownsYtDlp()) return UpdateResult.SystemManaged
        val before = ytDlpVersion()
        val result = run("-U")
        if (result.exitCode != 0) throw UserFacingException(YtDlpErrors.friendly(result.output))
        val after = ytDlpVersion()
        return if (after == null || after == before) UpdateResult.UpToDate else UpdateResult.Updated(after)
    }

    override suspend fun selectJsRuntime(install: Boolean): String? {
        jsRuntime = jsRuntimes.select(install)
        return jsRuntime?.name
    }

    private suspend fun run(argument: String): ProcessResult =
        processes.run(listOf(ytDlp.require().executable.absolutePath, argument))
}
