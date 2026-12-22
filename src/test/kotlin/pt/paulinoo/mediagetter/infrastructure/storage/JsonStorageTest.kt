package pt.paulinoo.mediagetter.infrastructure.storage

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import pt.paulinoo.mediagetter.domain.model.*
import java.io.File

class JsonStorageTest {

    @TempDir
    lateinit var dir: File

    private val file get() = File(dir, "data.json")

    @Test
    fun `queue round-trips and interrupted downloads are queued again`() {
        val done = DownloadTask(
            "1", "https://x", "Canção", "https://t", "137+140", true,
            DownloadOptions(
                AudioOutputFormat.MP3, sponsorBlock = true, embedSubtitles = true, subtitleLangs = "pt",
                embedChapters = true, clip = ClipRange("0:10", "0:20"), outputDir = "C:\\Música", subfolder = "Mix"
            ),
            TaskStatus.COMPLETED, outputFile = File("a.mp4"),
            fileName = "01 - Canção", resolution = Resolution(720, isLimit = true), fileSize = 9
        )
        val interrupted =
            DownloadTask("2", "https://y", "B", null, "ba/b", false, DownloadOptions(), TaskStatus.DOWNLOADING)
        JsonQueueStorage(file).save(listOf(done, interrupted))
        assertEquals(
            listOf(done, interrupted.copy(status = TaskStatus.QUEUED)),
            JsonQueueStorage(file).load()
        )
    }

    @Test
    fun `settings round-trip`() {
        val settings = Settings(
            AppTheme.LIGHT, "D:/x", AudioOutputFormat.FLAC, RateLimit("2M"), 4,
            preferCompatible = true, sponsorBlockByDefault = true, embedSubtitlesByDefault = true,
            installJsRuntime = true, autoUpdateYtDlp = false, lastUpdateCheck = 42,
            cookies = CookieSource.Browser(WebBrowser.FIREFOX), announceNewVersions = false,
            lastChoice = DownloadChoice(audioOnly = true, maxHeight = 720, AudioOutputFormat.MP3)
        )
        for (cookies in listOf(settings.cookies, CookieSource.TextFile("c.txt"), CookieSource.None)) {
            JsonSettingsStorage(file).save(settings.copy(cookies = cookies))
            assertEquals(settings.copy(cookies = cookies), JsonSettingsStorage(file).load())
        }
    }

    @Test
    fun `reads settings saved by older versions`() {
        file.writeText("""{"theme":"LIGHT","defaultOutputDir":"","jsRuntime":true,"concurrentDownloads":99}""")
        assertEquals(
            Settings(theme = AppTheme.LIGHT, installJsRuntime = true, concurrentDownloads = 4),
            JsonSettingsStorage(file).load()
        )
    }

    @Test
    fun `history round-trips`() {
        val files = mapOf("video https://x" to "C:\\Música\\a.mp4")
        JsonHistoryStorage(file).save(files)
        assertEquals(files, JsonHistoryStorage(file).load())
    }

    @Test
    fun `missing or corrupt files mean defaults`() {
        assertEquals(Settings(), JsonSettingsStorage(file).load())
        assertEquals(emptyList<DownloadTask>(), JsonQueueStorage(file).load())
        file.writeText("{ not json")
        assertEquals(Settings(), JsonSettingsStorage(file).load())
        assertEquals(emptyList<DownloadTask>(), JsonQueueStorage(file).load())
    }
}
