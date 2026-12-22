package pt.paulinoo.mediagetter.application.update

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.domain.model.AppVersion
import pt.paulinoo.mediagetter.domain.model.Settings
import pt.paulinoo.mediagetter.testing.FakeDesktop
import pt.paulinoo.mediagetter.testing.FakeReleases
import pt.paulinoo.mediagetter.testing.FakeSettingsStorage

class AppUpdatesTest {

    private fun announced(latest: String, settings: Settings = Settings()): AppVersion? = runBlocking {
        val repository = SettingsRepository(FakeSettingsStorage(settings)).apply { load() }
        val releases = FakeReleases(AppVersion.parse(latest))
        AppUpdates(releases, repository, FakeDesktop(), AppVersion(2, 1, 0)).apply { check() }.available.value
    }

    @Test
    fun `announces only newer versions, unless told not to`() {
        assertEquals(AppVersion(2, 10, 0), announced("v2.10.0"))
        assertNull(announced("2.1.0"))
        assertNull(announced("2.0.0"))
        assertNull(announced("3.0.0-beta"))
        assertNull(announced("3.0.0", Settings(announceNewVersions = false)))
    }
}
