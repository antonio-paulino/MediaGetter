package pt.paulinoo.mediagetter.application.port

/** The external programs the app depends on. */
interface Toolbox {
    /** Makes sure the required tools are present, downloading what is missing. */
    suspend fun prepare(onProgress: (ToolProgress) -> Unit = {})

    /** The yt-dlp version in use, or null if it can't be determined. */
    suspend fun ytDlpVersion(): String?

    /** Whether yt-dlp is our own copy, which we may update freely. */
    suspend fun ownsYtDlp(): Boolean

    suspend fun updateYtDlp(): UpdateResult

    /** Picks the JavaScript runtime to use and returns its name; may download one if [install]. */
    suspend fun selectJsRuntime(install: Boolean): String?
}

/** A tool being downloaded; [percent] goes from 0 to 100. */
data class ToolProgress(val tool: String, val percent: Int)

sealed interface UpdateResult {
    data class Updated(val version: String) : UpdateResult
    data object UpToDate : UpdateResult

    /** Installed by a package manager, which is who should update it. */
    data object SystemManaged : UpdateResult
}
