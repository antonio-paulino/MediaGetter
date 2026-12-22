package pt.paulinoo.mediagetter.infrastructure.ytdlp

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.domain.model.CookieSource
import pt.paulinoo.mediagetter.domain.model.WebBrowser
import java.io.File

class CookieJarTest {

    @TempDir
    lateinit var dir: File

    @TempDir
    lateinit var userFolder: File

    @Test
    fun `lends a copy, protecting the user's file, and destroys it afterwards`() = runBlocking {
        val original = File(userFolder, "cookies.txt").apply { writeText("mine") }
        CookieJar(dir).lend(CookieSource.TextFile(original.path)) { (flag, path) ->
            assertEquals("--cookies", flag)
            assertEquals("mine", File(path).readText())
            File(path).writeText("rewritten by yt-dlp")
        }
        assertEquals("mine", original.readText())
        assertEquals(0, dir.list()!!.size)
    }

    @Test
    fun `cleans up after a failure or a crash`() {
        val original = File(userFolder, "cookies.txt").apply { writeText("mine") }
        assertThrows(IllegalStateException::class.java) {
            runBlocking { CookieJar(dir).lend(CookieSource.TextFile(original.path)) { error("boom") } }
        }
        assertEquals(0, dir.list()!!.size)

        File(dir, "cookies-123.txt").writeText("left by a crash")
        CookieJar(dir)
        assertEquals(0, dir.list()!!.size)
    }

    @Test
    fun `other sources need no file`() = runBlocking {
        val jar = CookieJar(dir)
        assertEquals(emptyList<String>(), jar.lend(CookieSource.None) { it })
        assertEquals(
            listOf("--cookies-from-browser", "firefox"),
            jar.lend(CookieSource.Browser(WebBrowser.FIREFOX)) { it }
        )
    }

    @Test
    fun `a missing file is explained`() {
        assertThrows(UserFacingException::class.java) {
            runBlocking { CookieJar(dir).lend(CookieSource.TextFile("gone.txt")) { } }
        }
    }
}
