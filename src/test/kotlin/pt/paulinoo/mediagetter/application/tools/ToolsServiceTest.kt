package pt.paulinoo.mediagetter.application.tools

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.application.Notifications
import pt.paulinoo.mediagetter.application.port.UpdateResult
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.domain.model.Settings
import pt.paulinoo.mediagetter.testing.FakeSettingsStorage
import pt.paulinoo.mediagetter.testing.FakeToolbox
import kotlin.time.Duration.Companion.days

class ToolsServiceTest {

    private val now = 100.days.inWholeMilliseconds
    private val toolbox = FakeToolbox()

    private fun repository(settings: Settings = Settings()) =
        SettingsRepository(FakeSettingsStorage(settings)).apply { load() }

    private fun service(settings: SettingsRepository = repository()) =
        ToolsService(toolbox, settings, Notifications(), now = { now })

    @Test
    fun `a failed preparation says why and can be retried`() = runBlocking {
        val service = service()
        toolbox.failure = UserFacingException("sem rede")
        service.prepare()
        assertEquals(Readiness.Failed("sem rede"), service.state.value.readiness)

        toolbox.failure = null
        service.prepare()
        assertEquals(ToolsState(Readiness.Ready, "1.0", jsRuntime = "node"), service.state.value)
    }

    @Test
    fun `falls back to an installed runtime when deno can't be downloaded`() = runBlocking {
        toolbox.installFailure = UserFacingException("sem rede")
        val service = service(repository(Settings(installJsRuntime = true)))
        service.prepare()
        assertEquals("node", service.state.value.jsRuntime)
        assertEquals(Readiness.Ready, service.state.value.readiness)
    }

    @Test
    fun `updates automatically only when due, allowed and ours`() = runBlocking {
        suspend fun updates(settings: Settings, owned: Boolean = true): Int {
            toolbox.updates = 0
            toolbox.owned = owned
            service(repository(settings)).apply { prepare(); autoUpdate() }
            return toolbox.updates
        }
        val yesterday = now - 1.days.inWholeMilliseconds
        assertEquals(1, updates(Settings()))
        assertEquals(0, updates(Settings(lastUpdateCheck = yesterday)))
        assertEquals(0, updates(Settings(autoUpdateYtDlp = false)))
        assertEquals(0, updates(Settings(), owned = false))
    }

    @Test
    fun `an update is reflected in the state and remembered`() = runBlocking {
        val settings = repository()
        val service = service(settings)
        toolbox.update = UpdateResult.Updated("2.0")
        service.prepare()
        service.autoUpdate()
        assertEquals("2.0", service.state.value.ytDlpVersion)
        assertEquals(now, settings.current.lastUpdateCheck)
    }
}
