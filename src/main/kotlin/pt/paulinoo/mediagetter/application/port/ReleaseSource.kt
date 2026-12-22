package pt.paulinoo.mediagetter.application.port

import pt.paulinoo.mediagetter.domain.model.AppVersion

/** Where new versions of the app are published. */
interface ReleaseSource {
    /** The web page to download the latest version from. */
    val page: String

    suspend fun latest(): AppVersion?
}
