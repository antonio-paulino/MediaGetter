package pt.paulinoo.mediagetter.infrastructure.ytdlp

import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.domain.model.CookieSource
import java.io.File
import java.nio.file.Files

/**
 * Hands the user's cookies to yt-dlp.
 *
 * yt-dlp rewrites the cookie file it is given, so it only ever sees a temporary
 * copy in [directory]: the user's own file is never touched, and simultaneous
 * downloads don't overwrite each other's.
 */
class CookieJar(private val directory: File) {

    init {
        // Copies hold sign-ins, so don't leave behind any that a crash may have.
        directory.listFiles { f -> f.name.startsWith(PREFIX) }?.forEach { it.delete() }
    }

    /** Runs [block] with the yt-dlp arguments that give it access to [source]. */
    suspend fun <T> lend(source: CookieSource, block: suspend (arguments: List<String>) -> T): T = when (source) {
        CookieSource.None -> block(emptyList())
        is CookieSource.Browser -> block(listOf("--cookies-from-browser", source.browser.id))
        is CookieSource.TextFile -> {
            val copy = copyOf(File(source.path))
            try {
                block(listOf("--cookies", copy.absolutePath))
            } finally {
                copy.delete()
            }
        }
    }

    private fun copyOf(original: File): File {
        if (!original.isFile) {
            throw UserFacingException("O ficheiro de cookies já não existe. Escolhe outro nas Definições.")
        }
        // Created readable by the user alone, wherever the system supports it.
        val copy = Files.createTempFile(directory.toPath(), PREFIX, ".txt").toFile()
        original.inputStream().use { input -> copy.outputStream().use { input.copyTo(it) } }
        return copy
    }

    private companion object {
        const val PREFIX = "cookies-"
    }
}
