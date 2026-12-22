package pt.paulinoo.mediagetter.infrastructure.tools

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.infrastructure.tools.ToolDownload.Packaging
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ToolInstallerTest {

    @TempDir
    lateinit var remote: File

    @TempDir
    lateinit var home: File

    private fun zip(vararg entries: Pair<String, String>): String {
        val file = File(remote, "tool.zip")
        ZipOutputStream(file.outputStream()).use { zip ->
            entries.forEach { (name, text) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray())
            }
        }
        return file.toURI().toString()
    }

    @Test
    fun `extracts only the wanted files`() {
        val url = zip("build/bin/tool" to "program", "build/README" to "text")
        val progress = mutableListOf<Int>()
        ToolInstaller(home).install(ToolDownload(url, Packaging.ZIP, mapOf("/tool" to "tool")), progress::add)
        assertEquals(100, progress.last())
        assertEquals(listOf("tool"), home.list()!!.toList())
        assertEquals("program", File(home, "tool").readText())
    }

    @Test
    fun `a bad download leaves nothing behind`() {
        val url = zip("build/README" to "text")
        assertThrows(UserFacingException::class.java) {
            ToolInstaller(home).install(ToolDownload(url, Packaging.ZIP, mapOf("/tool" to "tool")))
        }
        assertEquals(0, home.list()!!.size)
    }

    @Test
    fun `a tool comes from the first source that has it and is installed only on request`() = runBlocking {
        val installed = LocatedTool(File(home, "tool"), LocatedTool.Origin.MANAGED)
        val existing = LocatedTool(File(home, "other").apply { writeText("x") }, LocatedTool.Origin.SYSTEM)

        val missing = ExternalTool(listOf(ToolSource { null })) { installed }
        assertNull(missing.find())
        assertEquals(installed, missing.require())

        val present = ExternalTool(listOf(ToolSource { null }, ToolSource { existing })) { error("not needed") }
        assertEquals(existing, present.require())
    }
}
