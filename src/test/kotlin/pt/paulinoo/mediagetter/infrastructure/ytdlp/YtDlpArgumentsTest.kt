package pt.paulinoo.mediagetter.infrastructure.ytdlp

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.domain.model.*
import pt.paulinoo.mediagetter.infrastructure.tools.JsRuntime

class YtDlpArgumentsTest {

    private fun download(
        format: String,
        isVideo: Boolean,
        options: DownloadOptions = DownloadOptions(),
        preferCompatible: Boolean = false
    ) = YtDlpArguments.download(
        DownloadTask("1", "URL", "T", null, format, isVideo, options), "out.%(ext)s", "/ff", preferCompatible
    )

    private fun List<String>.valueOf(flag: String): String? =
        indexOf(flag).takeIf { it >= 0 }?.let { this[it + 1] }

    @Test
    fun `audio is converted and never merged`() {
        val arguments = download("140", isVideo = false, DownloadOptions(audioFormat = AudioOutputFormat.MP3))
        assertEquals("140", arguments.valueOf("-f"))
        assertEquals("mp3", arguments.valueOf("--audio-format"))
        assertEquals("/ff", arguments.valueOf("--ffmpeg-location"))
        assertFalse("--merge-output-format" in arguments)
        assertEquals("URL", arguments.last())
    }

    @Test
    fun `original audio is left alone, unless it may come inside a video`() {
        assertFalse("--extract-audio" in download("140", isVideo = false))
        assertTrue("--extract-audio" in download("ba/b", isVideo = false))
    }

    @Test
    fun `video applies every option`() {
        val options = DownloadOptions(
            sponsorBlock = true, embedSubtitles = true, subtitleLangs = "pt,en", embedChapters = true
        )
        val arguments = download("248+251", isVideo = true, options, preferCompatible = true)
        assertEquals("mp4", arguments.valueOf("--merge-output-format"))
        assertEquals("vcodec:h264,acodec:aac,ext:mp4", arguments.valueOf("--format-sort"))
        assertEquals("default", arguments.valueOf("--sponsorblock-remove"))
        assertEquals("pt,en", arguments.valueOf("--sub-langs"))
        assertTrue("--embed-chapters" in arguments)
    }

    @Test
    fun `clips fill in open ends`() {
        fun section(start: String, end: String) =
            download("v", isVideo = true, DownloadOptions(clip = ClipRange(start, end))).valueOf("--download-sections")
        assertEquals("*0:30-1:00", section("0:30", "1:00"))
        assertEquals("*0-1:00", section("", "1:00"))
        assertEquals("*0:30-inf", section("0:30", ""))
        assertEquals(null, section("", "  "))
    }

    @Test
    fun `general options`() {
        assertEquals(listOf("--encoding", "utf-8"), YtDlpOptions(rateLimit = RateLimit("abc")).toArguments())
        val arguments = YtDlpOptions(JsRuntime("node", "/bin/node"), RateLimit("2M")).toArguments()
        assertEquals("node:/bin/node", arguments.valueOf("--js-runtimes"))
        assertEquals("2M", arguments.valueOf("--limit-rate"))
    }
}
