package pt.paulinoo.mediagetter.application.download

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import pt.paulinoo.mediagetter.domain.model.ClipRange
import pt.paulinoo.mediagetter.domain.model.DownloadOptions
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.testing.FakeHistoryStorage
import java.io.File

class DownloadHistoryTest {

    @TempDir
    lateinit var dir: File

    private val url = "https://www.youtube.com/watch?v=jNQXAC9IVRw"
    private val storage = FakeHistoryStorage()

    private fun record(options: DownloadOptions = DownloadOptions()): File {
        val file = File(dir, "a.mp4").apply { writeText("x") }
        DownloadHistory(storage).record(DownloadTask("1", url, "a", null, "f", true, options, outputFile = file))
        return file
    }

    @Test
    fun `remembers a download across sessions, however its address is written`() {
        record()
        val owned = DownloadHistory(storage).owned()
        assertTrue(owned.has("https://youtu.be/jNQXAC9IVRw?si=x", isVideo = true))
        assertFalse(owned.has(url, isVideo = false))
        assertFalse(owned.has("https://youtu.be/xxxxxxxxxxx", isVideo = true))
    }

    @Test
    fun `deleted files and clips don't count`() {
        record().delete()
        assertFalse(DownloadHistory(storage).owned().has(url, isVideo = true))
        storage.saved = emptyMap()
        record(DownloadOptions(clip = ClipRange("0:01")))
        assertFalse(DownloadHistory(storage).owned().has(url, isVideo = true))
    }
}
