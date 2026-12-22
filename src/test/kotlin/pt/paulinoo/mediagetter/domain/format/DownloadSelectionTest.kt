package pt.paulinoo.mediagetter.domain.format

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.domain.model.*
import pt.paulinoo.mediagetter.testing.audio
import pt.paulinoo.mediagetter.testing.video
import pt.paulinoo.mediagetter.testing.videoInfo

class DownloadSelectionTest {

    private val info = videoInfo(
        videos = listOf(
            video("4k", 2160, codec = "av01"),
            video("hd", 1080, size = 1000),
            video("sd", 360, size = 100)
        ),
        audios = listOf(audio("opus", 160, codec = "opus"), audio("aac", 130, size = 50), audio("low", 48))
    )

    private fun selection(settings: Settings = Settings()) = DownloadSelection.default("https://v", info, settings)

    @Test
    fun `starts with the best tracks and the user's defaults`() {
        val selection = selection(Settings(defaultOutputDir = "D:/x", sponsorBlockByDefault = true))
        assertEquals("4k+opus", selection.toTask("1").format)
        assertEquals("D:/x", selection.options.outputDir)
        assertTrue(selection.options.sponsorBlock)
    }

    @Test
    fun `compatible mode picks h264 and aac`() =
        assertEquals("hd+aac", selection(Settings(preferCompatible = true)).toTask("1").format)

    @Test
    fun `presets`() {
        fun format(preset: Preset) = selection().with(preset, preferCompatible = false).toTask("1").format
        assertEquals("4k+opus", format(Preset.BEST))
        assertEquals("hd+opus", format(Preset.HD1080))
        assertEquals("sd+low", format(Preset.SMALLEST))

        val mp3 = selection().with(Preset.MP3, preferCompatible = false).toTask("1")
        assertEquals("opus", mp3.format)
        assertFalse(mp3.isVideo)
        assertEquals(AudioOutputFormat.MP3, mp3.options.audioFormat)
    }

    @Test
    fun `size is only estimated when every part of it is known`() {
        val known = selection(Settings(preferCompatible = true))
        assertEquals(1050L, known.estimatedSize)
        assertEquals(50L, known.copy(audioOnly = true).estimatedSize)
        assertNull(selection().estimatedSize)
        assertNull(known.copy(options = DownloadOptions(clip = ClipRange("0:10"))).estimatedSize)
    }

    @Test
    fun `muxed and undescribed formats need no audio choice`() {
        val muxed = DownloadSelection.default("u", videoInfo(listOf(video("x", 720, hasAudio = true))), Settings())
        assertEquals("x", muxed.toTask("1").format)
        assertFalse(muxed.hasAudioChoice)

        val unknown = DownloadSelection.default("u", videoInfo(), Settings())
        assertEquals(FormatSelector.BEST_VIDEO, unknown.toTask("1").format)
        assertEquals(FormatSelector.BEST_AUDIO, unknown.copy(audioOnly = true).toTask("1").format)
    }

    @Test
    fun `an invalid clip can't be downloaded`() {
        val clip = ClipRange("abc")
        assertFalse(selection().copy(options = DownloadOptions(clip = clip)).isValid)
    }
}
