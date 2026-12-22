package pt.paulinoo.mediagetter.infrastructure.download

import pt.paulinoo.mediagetter.application.port.DownloadRunner
import pt.paulinoo.mediagetter.domain.model.DownloadProgress
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.infrastructure.tools.ExternalTool
import pt.paulinoo.mediagetter.infrastructure.ytdlp.ProgressParser
import pt.paulinoo.mediagetter.infrastructure.ytdlp.YtDlpArguments
import pt.paulinoo.mediagetter.infrastructure.ytdlp.YtDlpCli
import pt.paulinoo.mediagetter.infrastructure.ytdlp.YtDlpErrors
import java.io.File

/** Downloads with yt-dlp, each task in its own [DownloadWorkspace]. */
class YtDlpDownloadRunner(
    private val cli: YtDlpCli,
    private val ffmpeg: ExternalTool,
    private val defaultFolder: File
) : DownloadRunner {

    override suspend fun run(task: DownloadTask, onProgress: (DownloadProgress) -> Unit): File {
        val workspace = workspace(task)
        workspace.prepare()
        onProgress(DownloadProgress())

        val arguments = YtDlpArguments.download(
            task = task,
            outputTemplate = workspace.outputTemplate,
            ffmpegLocation = ffmpeg.require().executable.parentFile.absolutePath,
            preferCompatible = cli.preferCompatible
        )
        val result = cli.run(arguments) { line -> ProgressParser.parse(line)?.let(onProgress) }

        // When only embedding the thumbnail failed, the media itself is fine.
        if (result.exitCode != 0 && !YtDlpErrors.isThumbnailEmbedFailure(result.output)) {
            throw cli.failure(result)
        }
        return workspace.publish(task.fileName)
    }

    override fun discard(task: DownloadTask) {
        workspace(task).discard()
        // Only succeeds if nothing else was saved there.
        if (task.options.subfolder != null) folder(task).delete()
    }

    private fun workspace(task: DownloadTask) = DownloadWorkspace(folder(task), task.id)

    private fun folder(task: DownloadTask): File {
        val destination = task.options.outputDir?.let(::File) ?: defaultFolder
        return task.options.subfolder?.let { File(destination, DownloadWorkspace.safeFileName(it)) } ?: destination
    }
}
