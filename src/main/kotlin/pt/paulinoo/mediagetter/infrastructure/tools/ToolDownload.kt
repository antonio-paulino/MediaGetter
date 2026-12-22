package pt.paulinoo.mediagetter.infrastructure.tools

import pt.paulinoo.mediagetter.infrastructure.platform.Os
import pt.paulinoo.mediagetter.infrastructure.platform.Platform

/**
 * A file to fetch and what to take from it: [files] maps the end of a path
 * inside the archive to the name to install it as.
 */
data class ToolDownload(val url: String, val packaging: Packaging, val files: Map<String, String>) {

    enum class Packaging { NONE, ZIP, TAR_XZ }
}

/** Where to download each tool from, on every platform. */
class ToolCatalog(private val platform: Platform) {

    fun ytDlp(): List<ToolDownload> {
        val asset = when (platform.os) {
            Os.WINDOWS -> "yt-dlp.exe"
            Os.MACOS -> "yt-dlp_macos"
            Os.LINUX -> if (platform.isArm) "yt-dlp_linux_aarch64" else "yt-dlp_linux"
        }
        return listOf(
            ToolDownload(
                url = "https://github.com/yt-dlp/yt-dlp/releases/latest/download/$asset",
                packaging = ToolDownload.Packaging.NONE,
                files = mapOf(asset to platform.executable("yt-dlp"))
            )
        )
    }

    fun ffmpeg(): List<ToolDownload> = when (platform.os) {
        Os.WINDOWS -> listOf(
            ToolDownload(
                url = "https://www.gyan.dev/ffmpeg/builds/ffmpeg-release-essentials.zip",
                packaging = ToolDownload.Packaging.ZIP,
                files = mapOf("/ffmpeg.exe" to "ffmpeg.exe", "/ffprobe.exe" to "ffprobe.exe")
            )
        )
        Os.LINUX -> listOf(
            ToolDownload(
                url = "https://johnvansickle.com/ffmpeg/releases/" +
                    "ffmpeg-release-${if (platform.isArm) "arm64" else "amd64"}-static.tar.xz",
                packaging = ToolDownload.Packaging.TAR_XZ,
                files = mapOf("/ffmpeg" to "ffmpeg", "/ffprobe" to "ffprobe")
            )
        )
        // evermeet.cx ships each program in its own zip.
        Os.MACOS -> listOf("ffmpeg", "ffprobe").map { name ->
            ToolDownload(
                url = "https://evermeet.cx/ffmpeg/getrelease/$name/zip",
                packaging = ToolDownload.Packaging.ZIP,
                files = mapOf(name to name)
            )
        }
    }

    fun deno(): List<ToolDownload> {
        val target = when (platform.os) {
            Os.WINDOWS -> "x86_64-pc-windows-msvc"
            Os.MACOS -> if (platform.isArm) "aarch64-apple-darwin" else "x86_64-apple-darwin"
            Os.LINUX -> if (platform.isArm) "aarch64-unknown-linux-gnu" else "x86_64-unknown-linux-gnu"
        }
        val file = platform.executable("deno")
        return listOf(
            ToolDownload(
                url = "https://github.com/denoland/deno/releases/latest/download/deno-$target.zip",
                packaging = ToolDownload.Packaging.ZIP,
                files = mapOf(file to file)
            )
        )
    }
}
