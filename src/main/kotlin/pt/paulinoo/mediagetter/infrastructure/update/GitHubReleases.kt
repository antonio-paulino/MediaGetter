package pt.paulinoo.mediagetter.infrastructure.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pt.paulinoo.mediagetter.application.port.ReleaseSource
import pt.paulinoo.mediagetter.domain.model.AppVersion
import java.net.URI

/** The releases of a GitHub [repository], given as "owner/name". */
class GitHubReleases(private val repository: String) : ReleaseSource {

    override val page = "https://github.com/$repository/releases/latest"

    override suspend fun latest(): AppVersion? = withContext(Dispatchers.IO) {
        val url = URI("https://api.github.com/repos/$repository/releases/latest").toURL()
        val connection = url.openConnection().apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
        }
        val release = connection.getInputStream().use { JSONObject(it.reader().readText()) }
        AppVersion.parse(release.optString("tag_name"))
    }

    private companion object {
        const val TIMEOUT_MS = 10_000
    }
}
