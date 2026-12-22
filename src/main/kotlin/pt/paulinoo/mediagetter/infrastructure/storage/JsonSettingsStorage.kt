package pt.paulinoo.mediagetter.infrastructure.storage

import org.json.JSONObject
import org.slf4j.LoggerFactory
import pt.paulinoo.mediagetter.application.port.SettingsStorage
import pt.paulinoo.mediagetter.domain.model.AppTheme
import pt.paulinoo.mediagetter.domain.model.AudioOutputFormat
import pt.paulinoo.mediagetter.domain.model.CookieSource
import pt.paulinoo.mediagetter.domain.model.DownloadChoice
import pt.paulinoo.mediagetter.domain.model.RateLimit
import pt.paulinoo.mediagetter.domain.model.Settings
import pt.paulinoo.mediagetter.domain.model.WebBrowser
import pt.paulinoo.mediagetter.infrastructure.platform.AtomicFiles
import java.io.File

/** Settings as a JSON [file]. Anything missing or unreadable falls back to its default. */
class JsonSettingsStorage(private val file: File) : SettingsStorage {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun load(): Settings {
        if (!file.exists()) return Settings()
        return runCatching { decode(JSONObject(file.readText())) }
            .onFailure { log.warn("Unreadable settings, using the defaults", it) }
            .getOrDefault(Settings())
    }

    override fun save(settings: Settings) {
        runCatching { AtomicFiles.write(file, encode(settings).toString(2)) }
            .onFailure { log.warn("Could not save the settings", it) }
    }

    private fun encode(settings: Settings) = JSONObject()
        .put("theme", settings.theme.name)
        .put("defaultOutputDir", settings.defaultOutputDir)
        .put("defaultAudioFormat", settings.defaultAudioFormat.name)
        .put("rateLimit", settings.rateLimit.text)
        .put("concurrentDownloads", settings.concurrentDownloads)
        .put("preferCompatible", settings.preferCompatible)
        .put("sponsorBlockByDefault", settings.sponsorBlockByDefault)
        .put("embedSubtitlesByDefault", settings.embedSubtitlesByDefault)
        .put("jsRuntime", settings.installJsRuntime)
        .put("autoUpdateYtDlp", settings.autoUpdateYtDlp)
        .put("lastUpdateCheck", settings.lastUpdateCheck)
        .put("announceNewVersions", settings.announceNewVersions)
        .put("cookiesBrowser", (settings.cookies as? CookieSource.Browser)?.browser?.name)
        .put("cookiesFile", (settings.cookies as? CookieSource.TextFile)?.path)
        .put("lastChoice", settings.lastChoice?.let(::encode))

    private fun encode(choice: DownloadChoice) = JSONObject()
        .put("audioOnly", choice.audioOnly)
        .put("maxHeight", choice.maxHeight)
        .put("audioFormat", choice.audioFormat.name)

    private fun decode(o: JSONObject): Settings {
        val default = Settings()
        return Settings(
            theme = o.optEnum(AppTheme::class.java, "theme", default.theme),
            defaultOutputDir = o.optString("defaultOutputDir").ifBlank { null },
            defaultAudioFormat =
                o.optEnum(AudioOutputFormat::class.java, "defaultAudioFormat", default.defaultAudioFormat),
            rateLimit = RateLimit(o.optString("rateLimit")),
            concurrentDownloads = o.optInt("concurrentDownloads", default.concurrentDownloads)
                .coerceIn(Settings.CONCURRENT_DOWNLOADS),
            preferCompatible = o.optBoolean("preferCompatible", default.preferCompatible),
            sponsorBlockByDefault = o.optBoolean("sponsorBlockByDefault", default.sponsorBlockByDefault),
            embedSubtitlesByDefault = o.optBoolean("embedSubtitlesByDefault", default.embedSubtitlesByDefault),
            installJsRuntime = o.optBoolean("jsRuntime", default.installJsRuntime),
            autoUpdateYtDlp = o.optBoolean("autoUpdateYtDlp", default.autoUpdateYtDlp),
            lastUpdateCheck = o.optLong("lastUpdateCheck", default.lastUpdateCheck),
            cookies = decodeCookies(o),
            announceNewVersions = o.optBoolean("announceNewVersions", default.announceNewVersions),
            lastChoice = o.optJSONObject("lastChoice")?.let(::decodeChoice)
        )
    }

    private fun decodeCookies(o: JSONObject): CookieSource =
        o.optEnum(WebBrowser::class.java, "cookiesBrowser")?.let(CookieSource::Browser)
            ?: o.optString("cookiesFile").ifBlank { null }?.let(CookieSource::TextFile)
            ?: CookieSource.None

    private fun decodeChoice(o: JSONObject) = DownloadChoice(
        audioOnly = o.optBoolean("audioOnly"),
        maxHeight = o.optInt("maxHeight").takeIf { it > 0 },
        audioFormat = o.optEnum(AudioOutputFormat::class.java, "audioFormat", AudioOutputFormat.ORIGINAL)
    )
}
