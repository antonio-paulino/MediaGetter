package pt.paulinoo.mediagetter.ui.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FormatTest {

    @Test
    fun `file size is unknown for non-positive values`() {
        assertEquals("", formatFileSize(0))
        assertEquals("", formatFileSize(-10))
    }

    @Test
    fun `file size scales through units`() {
        assertEquals("512 B", formatFileSize(512))
        assertEquals("1.5 KB", formatFileSize(1536))
        assertEquals("1.0 MB", formatFileSize(1024L * 1024))
        assertEquals("2.0 GB", formatFileSize(2L * 1024 * 1024 * 1024))
    }

    @Test
    fun `duration is blank for non-positive values`() {
        assertEquals("", formatDuration(0))
        assertEquals("", formatDuration(-5))
    }

    @Test
    fun `duration uses m ss below an hour and h mm ss above`() {
        assertEquals("0:45", formatDuration(45))
        assertEquals("3:05", formatDuration(185))
        assertEquals("1:01:05", formatDuration(3665))
    }
}
