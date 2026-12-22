package pt.paulinoo.mediagetter.infrastructure.tools

import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.infrastructure.platform.AppDirectories
import pt.paulinoo.mediagetter.infrastructure.platform.Platform
import pt.paulinoo.mediagetter.infrastructure.tools.LocatedTool.Origin
import java.io.File
import java.util.concurrent.TimeUnit

/** Builds the app's tools, each with its own order of preference. */
class ToolFactory(
    private val platform: Platform,
    private val directories: AppDirectories,
    private val installer: ToolInstaller,
    private val catalog: ToolCatalog
) {
    /** Not bundled on purpose: sites change constantly, so a shipped copy would soon be stale. */
    fun ytDlp() = tool("yt-dlp", listOf(system("yt-dlp"), managed("yt-dlp")), catalog.ytDlp())

    /** The bundled copy wins, as it is the one we test against. */
    fun ffmpeg() = tool(
        "ffmpeg", listOf(bundled("ffmpeg"), system("ffmpeg"), managed("ffmpeg")), catalog.ffmpeg()
    )

    fun deno() = tool("deno", listOf(system("deno"), managed("deno")), catalog.deno())

    /** Only ever used when already installed. */
    fun node(): ToolSource = system("node")

    private fun tool(name: String, sources: List<ToolSource>, downloads: List<ToolDownload>) =
        ExternalTool(sources) { onProgress ->
            downloads.forEach { installer.install(it, onProgress) }
            managed(name).find() ?: throw UserFacingException("Não foi possível instalar o $name.")
        }

    private fun managed(name: String) = inFolder(directories.home, name, Origin.MANAGED)

    private fun bundled(name: String) = inFolder(directories.bundled, name, Origin.BUNDLED)

    private fun inFolder(folder: File?, name: String, origin: Origin) = ToolSource {
        folder?.let { File(it, platform.executable(name)) }
            ?.takeIf { it.isFile }
            ?.let { LocatedTool(it, origin) }
    }

    private fun system(name: String) = ToolSource {
        findOnPath(name)?.let { LocatedTool(it, Origin.SYSTEM) }
    }

    private fun findOnPath(name: String): File? = runCatching {
        val process = ProcessBuilder(if (platform.isWindows) "where" else "which", name)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        if (!process.waitFor(5, TimeUnit.SECONDS) || process.exitValue() != 0) return null
        output.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }
            ?.let(::File)
            ?.takeIf { it.exists() }
    }.getOrNull()
}
