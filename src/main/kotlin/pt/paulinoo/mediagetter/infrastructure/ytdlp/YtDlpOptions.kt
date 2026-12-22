package pt.paulinoo.mediagetter.infrastructure.ytdlp

import pt.paulinoo.mediagetter.domain.model.CookieSource
import pt.paulinoo.mediagetter.domain.model.RateLimit
import pt.paulinoo.mediagetter.infrastructure.tools.JsRuntime

/** Preferences that apply to every yt-dlp command. */
data class YtDlpOptions(
    val jsRuntime: JsRuntime? = null,
    val rateLimit: RateLimit = RateLimit(""),
    val preferCompatible: Boolean = false,
    /** Lent by the [CookieJar], hence not part of [toArguments]. */
    val cookies: CookieSource = CookieSource.None
) {
    fun toArguments(): List<String> = buildList {
        // Piped output otherwise uses the Windows ANSI code page, garbling accents.
        add("--encoding"); add("utf-8")
        jsRuntime?.let { add("--js-runtimes"); add("${it.name}:${it.path}") }
        rateLimit.effective?.let { add("--limit-rate"); add(it) }
    }
}
