package pt.paulinoo.mediagetter.domain.model

/** Where to take the user's sign-ins from, for videos that need an account. */
sealed interface CookieSource {
    data object None : CookieSource
    data class Browser(val browser: WebBrowser) : CookieSource
    /** A cookies.txt file, as exported by browser extensions. */
    data class TextFile(val path: String) : CookieSource
}

/** Browsers whose cookies yt-dlp can read, by the [id] it knows them by. */
enum class WebBrowser(val id: String) {
    FIREFOX("firefox"),
    CHROME("chrome"),
    EDGE("edge"),
    BRAVE("brave"),
    OPERA("opera"),
    VIVALDI("vivaldi")
}
