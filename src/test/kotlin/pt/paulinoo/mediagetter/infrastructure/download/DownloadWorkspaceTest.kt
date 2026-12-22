package pt.paulinoo.mediagetter.infrastructure.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import pt.paulinoo.mediagetter.domain.UserFacingException
import java.io.File

class DownloadWorkspaceTest {

    @TempDir
    lateinit var target: File

    private fun workspace(id: String = "1") = DownloadWorkspace(target, id).apply { prepare() }

    @Test
    fun `publishes only the media and leaves the user's files alone`() {
        val photo = File(target, "Férias.jpg").apply { writeText("a user photo") }
        val ws = workspace()
        File(ws.dir, "media.mp4").writeText("video")
        File(ws.dir, "media.webp").writeText("a thumbnail larger than the video")
        File(ws.dir, "media.f137.mp4").writeText("an intermediate track")

        val file = ws.publish("Férias")

        assertEquals("video", file.readText())
        assertEquals(setOf("Férias.jpg", "Férias.mp4"), target.list()!!.toSet())
        assertEquals("a user photo", photo.readText())
    }

    @Test
    fun `never overwrites an existing file`() {
        val names = listOf("1", "2", "3").map { id ->
            workspace(id).also { File(it.dir, "media.mp3").writeText(id) }.publish("Song").name
        }
        assertEquals(listOf("Song.mp3", "Song (1).mp3", "Song (2).mp3"), names)
        assertEquals("1", File(target, "Song.mp3").readText())
    }

    @Test
    fun `publishing without a result fails`() {
        val ws = workspace()
        File(ws.dir, "media.mp4.part").writeText("x")
        assertThrows(UserFacingException::class.java) { ws.publish("x") }
        ws.discard()
        assertFalse(ws.dir.exists())
    }

    @Test
    fun `escapes percent signs in the output template`() {
        val template = DownloadWorkspace(File(target, "100% real"), "1").outputTemplate
        assertTrue("100%% real" in template)
        assertTrue(template.endsWith("media.%(ext)s"))
    }

    @Test
    fun `file names are valid everywhere`() {
        assertEquals("a_b_c_", DownloadWorkspace.safeFileName("a/b:c?"))
        assertEquals("Wait", DownloadWorkspace.safeFileName(" Wait... "))
        assertEquals("_CON", DownloadWorkspace.safeFileName("CON"))
        assertEquals("media", DownloadWorkspace.safeFileName("..."))
        assertTrue(DownloadWorkspace.safeFileName("x".repeat(500)).length <= 150)
    }
}
