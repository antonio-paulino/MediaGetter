package pt.paulinoo.mediagetter.infrastructure.ytdlp

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class YtDlpErrorsTest {

    @Test
    fun `maps known errors to friendly messages`() {
        assertEquals("Este vídeo é privado. Se tens acesso, usa os cookies do teu browser (Definições > Conta).", YtDlpErrors.friendly("ERROR: Private video"))
        assertEquals("Este vídeo não está disponível.", YtDlpErrors.friendly("ERROR: Video unavailable"))
        assertTrue(YtDlpErrors.friendly("ERROR: Unsupported URL: x").startsWith("URL não suportado."))
        assertTrue("DRM" in YtDlpErrors.friendly("ERROR: [x] 1: This video is DRM protected"))
    }

    @Test
    fun `recognises errors however yt-dlp words them`() {
        assertEquals(
            "Este vídeo não está disponível.",
            YtDlpErrors.friendly("WARNING: x\nERROR: [youtube] abc: This video is unavailable")
        )
        assertTrue(
            "Firefox" in YtDlpErrors.friendly("ERROR: could not find chrome cookies database in \"C:\\x\"")
        )
        val noFormats = "ERROR: [RTP] 1475912: No video formats found!; please report this issue on  https://x"
        assertTrue("O site pode ter mudado" in YtDlpErrors.friendly(noFormats))
        assertEquals("Odd", YtDlpErrors.friendly("ERROR: [x] 1: Odd; please report this issue on  https://x"))
        assertEquals("Something new", YtDlpErrors.friendly("ERROR: [youtube] abc: Something new"))
    }

    @Test
    fun `falls back to a generic message when no error line is present`() {
        assertTrue(YtDlpErrors.friendly("just some logs").contains("erro inesperado"))
    }

    @Test
    fun `detects the thumbnail-embed-only failure`() {
        val out = "ERROR: Postprocessing: Supported filetypes for thumbnail embedding are: mp3, m4a"
        assertTrue(YtDlpErrors.isThumbnailEmbedFailure(out))
        assertFalse(YtDlpErrors.isThumbnailEmbedFailure("ERROR: Video unavailable"))
    }
}
