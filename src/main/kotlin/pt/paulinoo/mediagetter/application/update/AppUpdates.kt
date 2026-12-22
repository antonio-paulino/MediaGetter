package pt.paulinoo.mediagetter.application.update

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.slf4j.LoggerFactory
import pt.paulinoo.mediagetter.application.port.Desktop
import pt.paulinoo.mediagetter.application.port.ReleaseSource
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.domain.attempt
import pt.paulinoo.mediagetter.domain.model.AppVersion

/** Finds out when a newer version of the app is out. Installing it is up to the user. */
class AppUpdates(
    private val releases: ReleaseSource,
    private val settings: SettingsRepository,
    private val desktop: Desktop,
    val currentVersion: AppVersion?
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val _available = MutableStateFlow<AppVersion?>(null)

    /** The newer version, if there is one to tell the user about. */
    val available: StateFlow<AppVersion?> = _available.asStateFlow()

    suspend fun check() {
        if (currentVersion == null || !settings.current.announceNewVersions) return
        attempt { releases.latest() }
            .onSuccess { latest -> _available.value = latest?.takeIf { it > currentVersion } }
            // Nothing the user needs to know; there is always the next launch.
            .onFailure { log.info("Could not check for a new version: {}", it.toString()) }
    }

    fun dismiss() {
        _available.value = null
    }

    suspend fun openDownloadPage() = desktop.browse(releases.page)
}
