package pt.paulinoo.mediagetter.infrastructure.download

import pt.paulinoo.mediagetter.domain.UserFacingException
import java.io.File
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files

/**
 * A private folder for a single download, next to its final destination.
 *
 * yt-dlp scatters fragments, thumbnails and intermediate tracks around its
 * output. Giving each task its own folder means that debris can be dropped
 * without ever touching the user's files, tasks with the same title can't
 * clash, and a failed download can be resumed from where it stopped.
 */
class DownloadWorkspace(private val targetDir: File, taskId: String) {

    val dir = File(targetDir, ".mediagetter-$taskId")

    /** Value for yt-dlp's `-o`. A literal '%' in the path must be escaped. */
    val outputTemplate: String
        get() = File(dir, STEM).absolutePath.replace("%", "%%") + ".%(ext)s"

    fun prepare() {
        dir.mkdirs()
        if (!dir.isDirectory) throw UserFacingException("Não é possível escrever em $targetDir")
        // Elsewhere the leading dot is enough, and this attribute doesn't exist.
        runCatching { Files.setAttribute(dir.toPath(), "dos:hidden", true) }
    }

    /** The finished media file, ignoring thumbnails and intermediate tracks. */
    fun result(): File? = dir.listFiles { f ->
        f.isFile && f.nameWithoutExtension == STEM && f.extension.lowercase() !in NON_MEDIA
    }?.maxByOrNull { it.length() }

    /** Moves the finished file to the destination under a free name based on [title]. */
    fun publish(title: String): File {
        val media = result() ?: throw UserFacingException("O download terminou sem produzir um ficheiro.")
        val base = safeFileName(title)
        var attempt = 0
        while (true) {
            val suffix = if (attempt == 0) "" else " ($attempt)"
            val target = File(targetDir, "$base$suffix.${media.extension}")
            try {
                Files.move(media.toPath(), target.toPath())
                discard()
                return target
            } catch (_: FileAlreadyExistsException) {
                attempt++
            }
        }
    }

    /** Deletes the folder. Retries briefly: Windows releases a killed process's files late. */
    fun discard() {
        repeat(10) {
            if (!dir.exists() || dir.deleteRecursively()) return
            Thread.sleep(100)
        }
    }

    companion object {
        private const val STEM = "media"
        private const val MAX_NAME_LENGTH = 150

        private val NON_MEDIA = setOf(
            "webp", "jpg", "jpeg", "png", "part", "ytdl", "temp", "vtt", "srt", "json"
        )
        private val ILLEGAL = Regex("""[\\/:*?"<>|\p{Cntrl}]""")
        private val RESERVED = Regex("(?i)(con|prn|aux|nul|com[1-9]|lpt[1-9])(\\..*)?")

        /** Turns a video title into a file name that is valid on every platform. */
        fun safeFileName(title: String): String {
            val cleaned = title.replace(ILLEGAL, "_")
                .take(MAX_NAME_LENGTH)
                .trimEnd { it.isHighSurrogate() } // don't cut an emoji in half
                .trim()
                .trimEnd('.', ' ')
            return when {
                cleaned.isBlank() -> "media"
                RESERVED.matches(cleaned) -> "_$cleaned"
                else -> cleaned
            }
        }
    }
}
