package pt.paulinoo.mediagetter.domain.format

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.domain.model.OwnedMedia
import pt.paulinoo.mediagetter.domain.model.PlaylistInfo
import pt.paulinoo.mediagetter.domain.model.Resolution
import pt.paulinoo.mediagetter.domain.model.SearchResult
import pt.paulinoo.mediagetter.domain.model.Settings

class PlaylistSelectionTest {

    private val songs = listOf("A", "B", "C").map { SearchResult(it, "https://x/$it", null) }
    private val owned = OwnedMedia(setOf(OwnedMedia.key("https://x/A", isVideo = true)))
    private val selection = PlaylistSelection(PlaylistInfo("Mix", songs), owned)

    private fun PlaylistSelection.tasks() = toTasks(Settings()) { "id" }

    @Test
    fun `skips what is owned but keeps playlist numbers`() {
        assertEquals(listOf("02 - B", "03 - C"), selection.tasks().map { it.fileName })
        assertEquals(listOf("Mix"), selection.tasks().map { it.options.subfolder }.distinct())
        assertEquals(3, selection.copy(skipOwned = false).tasks().size)
        // Owning the video is not owning the audio.
        assertEquals(3, selection.copy(isVideo = false).tasks().size)
    }

    @Test
    fun `numbers line up in long playlists`() {
        val many = (1..120).map { SearchResult("S", "https://y/$it", null) }
        assertEquals("001 - S", PlaylistSelection(PlaylistInfo("P", many)).tasks().first().fileName)
    }

    @Test
    fun `every option can be turned off`() {
        val task = selection.copy(ownFolder = false, numbered = false, maxHeight = 720).tasks().first()
        assertEquals("B", task.fileName)
        assertNull(task.options.subfolder)
        assertEquals(Resolution(720, isLimit = true), task.resolution)
    }

    @Test
    fun `ticking keeps the playlist order`() {
        val ticked = selection.selectAll(false).toggle(songs[2]).toggle(songs[1])
        assertEquals(listOf("B", "C"), ticked.entries.map { it.title })
        assertEquals(listOf("C"), ticked.toggle(songs[1]).entries.map { it.title })
    }
}
