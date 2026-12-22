package pt.paulinoo.mediagetter.infrastructure.platform

import java.io.File

/** Where the app keeps its things. */
data class AppDirectories(
    /** Settings, queue, log and downloaded tools. */
    val home: File,
    /** Default destination of downloads. */
    val downloads: File,
    /** Read-only resources shipped inside the packaged app, if running from one. */
    val bundled: File?
) {
    companion object {
        fun forCurrentUser(): AppDirectories {
            val user = File(System.getProperty("user.home"))
            return AppDirectories(
                home = File(user, ".mediagetter").apply { mkdirs() },
                downloads = File(user, "Downloads"),
                bundled = System.getProperty("compose.application.resources.dir")
                    ?.let(::File)
                    ?.takeIf { it.isDirectory }
            )
        }
    }
}
