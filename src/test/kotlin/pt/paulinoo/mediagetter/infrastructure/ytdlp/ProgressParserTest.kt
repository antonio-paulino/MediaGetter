package pt.paulinoo.mediagetter.infrastructure.ytdlp

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.domain.model.DownloadProgress

class ProgressParserTest {

    @Test
    fun `parses a progress line into percent, speed and eta`() {
        val p = ProgressParser.parse("${ProgressParser.PREFIX}  42.1%| 1.20MiB/s|00:05")
        requireNotNull(p)
        assertEquals(42.1f, p.percent)
        assertEquals("1.20MiB/s", p.speed)
        assertEquals("00:05", p.eta)
        assertEquals(DownloadProgress.Phase.DOWNLOADING, p.phase)
    }

    @Test
    fun `recognizes post-processing phases`() {
        assertEquals(DownloadProgress.Phase.MERGING, ProgressParser.parse("[Merger] Merging formats")?.phase)
        assertEquals(DownloadProgress.Phase.PROCESSING, ProgressParser.parse("[ExtractAudio] Destination")?.phase)
    }

    @Test
    fun `ignores unrelated lines`() {
        assertNull(ProgressParser.parse("[youtube] Extracting URL"))
    }
}
