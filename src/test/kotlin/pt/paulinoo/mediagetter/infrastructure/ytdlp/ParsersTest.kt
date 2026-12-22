package pt.paulinoo.mediagetter.infrastructure.ytdlp

import org.json.JSONObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.domain.UserFacingException

class ParsersTest {

    private val youtube = JSONObject(
        """{"title":"T","duration":10,"formats":[
        {"format_id":"sb0","vcodec":"none","acodec":"none","height":90},
        {"format_id":"140-drc","vcodec":"none","acodec":"mp4a.40.2","abr":130,"ext":"m4a"},
        {"format_id":"140","vcodec":"none","acodec":"mp4a.40.2","abr":130,"ext":"m4a","filesize":100},
        {"format_id":"251","vcodec":"none","acodec":"opus","abr":160,"ext":"webm","filesize":200},
        {"format_id":"18","vcodec":"avc1","acodec":"mp4a.40.2","height":360,"tbr":900,"ext":"mp4"},
        {"format_id":"134","vcodec":"avc1","acodec":"none","height":360,"tbr":300,"ext":"mp4"},
        {"format_id":"137","vcodec":"avc1","acodec":"none","height":1080,"tbr":2000,"ext":"mp4","filesize":1000},
        {"format_id":"399","vcodec":"av01","acodec":"none","height":1080,"tbr":2500,"ext":"mp4"}]}"""
    )

    @Test
    fun `keeps one track per resolution and drops storyboards and squashed audio`() {
        val info = VideoParser.parse(youtube, preferCompatible = false)
        assertEquals(listOf("399", "134"), info.videoFormats.map { it.id })
        assertEquals(listOf("251", "140"), info.audioFormats.map { it.id })
    }

    @Test
    fun `compatible mode prefers h264 within a resolution`() =
        assertEquals("137", VideoParser.parse(youtube, preferCompatible = true).videoFormats.first().id)

    @Test
    fun `works out missing sizes from the bitrate`() =
        assertEquals(3_125_000L, VideoParser.parse(youtube, preferCompatible = false).videoFormats.first().filesize)

    @Test
    fun `a track whose sound is unknown is taken as muxed`() {
        val json = """{"formats":[{"format_id":"hd","vcodec":"h264","acodec":null,"height":720,"ext":"mp4"}]}"""
        assertTrue(VideoParser.parse(JSONObject(json), false).videoFormats.single().hasAudio)
    }

    @Test
    fun `sites without format details still parse`() {
        val info = VideoParser.parse(JSONObject("""{"title":"x","formats":[{"format_id":"0"}]}"""), false)
        assertTrue(info.videoFormats.isEmpty() && info.audioFormats.isEmpty())
    }

    @Test
    fun `listings flatten channel tabs, drop repeats and skip unusable entries`() {
        val entries = ListingParser.entries(
            JSONObject(
                """{"entries":[
                {"title":"Videos","entries":[{"id":"a","title":"A"},{"id":"b","title":"B"}]},
                {"id":"a","title":"A"}, null, {"title":"nothing"},
                {"id":"9","url":"https://vimeo.com/9","thumbnails":[{"url":"https://t/9.jpg"}]}]}"""
            )
        )
        assertEquals(listOf("A", "B", "9"), entries.map { it.title })
        assertEquals("https://t/9.jpg", entries.last().thumbnail)
    }

    @Test
    fun `a single video is not a playlist`() {
        assertThrows(UserFacingException::class.java) { ListingParser.playlist(JSONObject("{}")) }
    }
}
