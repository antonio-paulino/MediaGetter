package pt.paulinoo.mediagetter.infrastructure.tools

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.infrastructure.platform.Os
import pt.paulinoo.mediagetter.infrastructure.platform.Platform

class ToolCatalogTest {

    @Test
    fun `detects the platform`() {
        assertEquals(Platform(Os.WINDOWS, isArm = false), Platform.detect("Windows 11", "amd64"))
        assertEquals(Platform(Os.MACOS, isArm = true), Platform.detect("Mac OS X", "aarch64"))
        assertEquals(Platform(Os.MACOS, isArm = false), Platform.detect("Darwin", "x86_64"))
        assertEquals(Platform(Os.LINUX, isArm = false), Platform.detect("Linux", "amd64"))
    }

    @Test
    fun `every platform installs every program it needs`() {
        for (os in Os.entries) for (arm in listOf(true, false)) {
            val platform = Platform(os, arm)
            val catalog = ToolCatalog(platform)
            fun List<ToolDownload>.installs() = flatMap { it.files.values }.toSet()

            assertEquals(setOf(platform.executable("yt-dlp")), catalog.ytDlp().installs())
            assertEquals(setOf(platform.executable("deno")), catalog.deno().installs())
            assertEquals(
                setOf(platform.executable("ffmpeg"), platform.executable("ffprobe")),
                catalog.ffmpeg().installs()
            )
            assertTrue((catalog.ytDlp() + catalog.ffmpeg() + catalog.deno()).all { it.url.startsWith("https://") })
        }
    }

    @Test
    fun `arm machines get arm builds`() {
        val linux = ToolCatalog(Platform(Os.LINUX, isArm = true))
        assertTrue(linux.ytDlp().single().url.endsWith("yt-dlp_linux_aarch64"))
        assertTrue("arm64" in linux.ffmpeg().single().url)
        assertTrue("aarch64" in linux.deno().single().url)
    }
}
