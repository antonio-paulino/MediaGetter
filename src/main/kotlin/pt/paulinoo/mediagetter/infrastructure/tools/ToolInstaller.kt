package pt.paulinoo.mediagetter.infrastructure.tools

import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.infrastructure.platform.AtomicFiles
import pt.paulinoo.mediagetter.infrastructure.tools.ToolDownload.Packaging
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.URI
import java.util.zip.ZipInputStream
import kotlin.io.path.createTempDirectory

/**
 * Downloads tools into [directory].
 *
 * Everything is staged in a scratch folder and only moved into place once
 * complete, so an interrupted download can never be mistaken for a working tool.
 */
class ToolInstaller(private val directory: File) {

    fun install(download: ToolDownload, onProgress: (percent: Int) -> Unit = {}) {
        directory.mkdirs()
        val scratch = createTempDirectory(directory.toPath(), "install-").toFile()
        try {
            val archive = File(scratch, "download.archive")
            fetch(download.url, archive, onProgress)
            when (download.packaging) {
                Packaging.NONE -> AtomicFiles.move(archive, File(scratch, download.files.values.single()))
                Packaging.ZIP -> unzip(archive, scratch, download.files)
                Packaging.TAR_XZ -> untar(archive, scratch, download.files)
            }
            publish(download.files.values.map { File(scratch, it) })
        } catch (e: IOException) {
            throw UserFacingException(
                "Não foi possível descarregar as ferramentas. Verifica a ligação à internet.", e
            )
        } finally {
            scratch.deleteRecursively()
        }
    }

    private fun publish(files: List<File>) {
        files.firstOrNull { !it.isFile || it.length() == 0L }?.let {
            throw IOException("The download did not contain ${it.name}")
        }
        files.forEach {
            it.setExecutable(true)
            AtomicFiles.move(it, File(directory, it.name))
        }
    }

    private fun fetch(url: String, target: File, onProgress: (Int) -> Unit) {
        val connection = URI.create(url).toURL().openConnection().apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
        }
        val expected = connection.contentLengthLong
        connection.getInputStream().use { input ->
            target.outputStream().use { output -> copy(input, output, expected, onProgress) }
        }
        if (expected >= 0 && target.length() != expected) {
            throw IOException("Incomplete download: ${target.length()} of $expected bytes from $url")
        }
    }

    /** Copies everything, reporting each new percentage when the size is known. */
    private fun copy(input: InputStream, output: OutputStream, expected: Long, onProgress: (Int) -> Unit) {
        val buffer = ByteArray(64 * 1024)
        var copied = 0L
        var reported = -1
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return
            output.write(buffer, 0, count)
            copied += count
            val percent = if (expected > 0) (copied * 100 / expected).toInt() else reported
            if (percent != reported) {
                reported = percent
                onProgress(percent)
            }
        }
    }

    private fun unzip(archive: File, into: File, files: Map<String, String>) {
        ZipInputStream(archive.inputStream().buffered()).use { zip ->
            generateSequence { zip.nextEntry }.filterNot { it.isDirectory }.forEach { entry ->
                files.entries.firstOrNull { (path, _) -> entry.name.endsWith(path) }?.let { (_, name) ->
                    File(into, name).outputStream().use { zip.copyTo(it) }
                }
            }
        }
    }

    /** Uses the system tar, as the JDK can't read xz; only Linux needs this. */
    private fun untar(archive: File, into: File, files: Map<String, String>) {
        val command = listOf(
            "tar", "-xJf", archive.absolutePath, "-C", into.absolutePath,
            "--strip-components=1", "--wildcards"
        ) + files.keys.map { "*$it" }
        val exitCode = ProcessBuilder(command)
            .redirectErrorStream(true)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .start()
            .waitFor()
        if (exitCode != 0) throw IOException("tar exited with $exitCode")
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
    }
}
