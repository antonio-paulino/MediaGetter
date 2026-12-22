package pt.paulinoo.mediagetter.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UserInputTest {

    @Test
    fun `tells searches, videos and playlists apart`() {
        val yt = "https://www.youtube.com"
        assertNull(BrowseRequest.parse("  "))
        assertEquals(BrowseRequest.Search("lofi list=x"), BrowseRequest.parse(" lofi list=x "))
        assertEquals(BrowseRequest.Video("$yt/watch?v=a&list=b"), BrowseRequest.parse("$yt/watch?v=a&list=b"))
        assertEquals(BrowseRequest.Playlist("$yt/playlist?list=b"), BrowseRequest.parse("$yt/playlist?list=b"))
        assertEquals(BrowseRequest.Playlist("$yt/@someone"), BrowseRequest.parse("$yt/@someone"))
        assertEquals(BrowseRequest.Video("https://vimeo.com/1"), BrowseRequest.parse("https://vimeo.com/1"))
    }

    @Test
    fun `recognises links and the many spellings of a video`() {
        assertEquals("https://x.com/a", MediaUrl.fromText(" https://x.com/a\n"))
        assertNull(MediaUrl.fromText("see https://x.com/a"))
        assertTrue(MediaUrl.isMediaSite("https://m.youtube.com/watch?v=a"))
        assertTrue(MediaUrl.isMediaSite("https://www.rtp.pt/play/p1/e2/x"))
        assertTrue(listOf("https://notyoutube.com/a", "https://e.com/?u=youtube.com").none(MediaUrl::isMediaSite))

        val canonical = "https://www.youtube.com/watch?v=jNQXAC9IVRw"
        listOf(
            "https://youtu.be/jNQXAC9IVRw?si=1", "https://m.youtube.com/watch?list=x&v=jNQXAC9IVRw&t=3",
            "https://www.youtube.com/shorts/jNQXAC9IVRw", canonical
        ).forEach { assertEquals(canonical, MediaUrl.canonical(it)) }
        assertEquals("https://vimeo.com/1", MediaUrl.canonical("https://vimeo.com/1"))
    }

    @Test
    fun `validates rate limits`() {
        assertTrue(listOf("", "2M", "500k", "1.5M").all { RateLimit(it).isValid })
        assertTrue(listOf("fast", "2 MB", "M").none { RateLimit(it).isValid })
        assertEquals("2M", RateLimit(" 2M ").effective)
        assertNull(RateLimit("fast").effective)
    }

    @Test
    fun `validates clip times`() {
        assertTrue(listOf("", "90", "0:30", "90:00", "1:05:20").all(ClipRange::isValidTime))
        assertTrue(listOf("abc", "1:", "1:75", "-5").none(ClipRange::isValidTime))
    }
}
