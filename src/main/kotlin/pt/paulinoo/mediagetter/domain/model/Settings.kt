package pt.paulinoo.mediagetter.domain.model

enum class AppTheme { DARK, LIGHT }

/** Persisted, app-wide preferences. */
data class Settings(
    val theme: AppTheme = AppTheme.DARK,
    val defaultOutputDir: String? = null,
    val defaultAudioFormat: AudioOutputFormat = AudioOutputFormat.ORIGINAL,
    val rateLimit: RateLimit = RateLimit(""),
    val concurrentDownloads: Int = 2,
    /** Prefer H.264/AAC, for playback on any device. */
    val preferCompatible: Boolean = false,
    val sponsorBlockByDefault: Boolean = false,
    val embedSubtitlesByDefault: Boolean = false,
    /** Download a JavaScript runtime when the system has none. */
    val installJsRuntime: Boolean = false,
    /** Keep our yt-dlp copy fresh; sites change often. */
    val autoUpdateYtDlp: Boolean = true,
    /** Epoch millis of the last automatic update check. */
    val lastUpdateCheck: Long = 0,
    val cookies: CookieSource = CookieSource.None,
    /** Tell the user when a new version of the app is out. */
    val announceNewVersions: Boolean = true,
    /** What the user last downloaded, if anything. */
    val lastChoice: DownloadChoice? = null
) {
    /** What a one-click download does. */
    val quickChoice: DownloadChoice
        get() = lastChoice ?: DownloadChoice(audioFormat = defaultAudioFormat)

    companion object {
        val CONCURRENT_DOWNLOADS = 1..4
    }
}
