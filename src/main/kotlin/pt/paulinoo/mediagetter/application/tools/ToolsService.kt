package pt.paulinoo.mediagetter.application.tools

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.slf4j.LoggerFactory
import pt.paulinoo.mediagetter.application.Notifications
import pt.paulinoo.mediagetter.application.port.ToolProgress
import pt.paulinoo.mediagetter.application.port.Toolbox
import pt.paulinoo.mediagetter.application.port.UpdateResult
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.domain.attempt
import pt.paulinoo.mediagetter.domain.userMessage
import kotlin.time.Duration.Companion.days

/** Gets the external tools ready and keeps them up to date. */
class ToolsService(
    private val toolbox: Toolbox,
    private val settings: SettingsRepository,
    private val notifications: Notifications,
    private val now: () -> Long = System::currentTimeMillis
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val _state = MutableStateFlow(ToolsState())
    val state: StateFlow<ToolsState> = _state.asStateFlow()

    /** The setting the current JavaScript runtime was chosen under. */
    private var runtimeChosenFor: Boolean? = null

    /** Finds or downloads the tools. The outcome is reflected in [state]. */
    suspend fun prepare() {
        _state.update { it.copy(readiness = Readiness.Preparing()) }
        attempt { toolbox.prepare(onProgress = ::showProgress) }
            .onSuccess {
                selectJsRuntime(settings.current.installJsRuntime)
                val version = toolbox.ytDlpVersion()
                _state.update { it.copy(readiness = Readiness.Ready, ytDlpVersion = version) }
            }
            .onFailure { e ->
                log.error("Could not prepare the tools", e)
                _state.update { it.copy(readiness = Readiness.Failed(e.userMessage)) }
            }
    }

    /** Updates yt-dlp now, at the user's request. */
    suspend fun update() {
        val message = attempt { runUpdate() }.fold(
            onSuccess = { result ->
                when (result) {
                    is UpdateResult.Updated -> updatedMessage(result)
                    UpdateResult.UpToDate -> "O yt-dlp já está na versão mais recente"
                    UpdateResult.SystemManaged ->
                        "O yt-dlp está instalado no sistema; atualiza-o pelo gestor de pacotes."
                }
            },
            onFailure = { "Falha na atualização: ${it.userMessage}" }
        )
        notifications.show(message)
    }

    /** Updates yt-dlp if it is due and the user allows it. */
    suspend fun autoUpdate() {
        val current = settings.current
        if (!current.autoUpdateYtDlp || state.value.readiness != Readiness.Ready) return
        if (now() - current.lastUpdateCheck < UPDATE_INTERVAL.inWholeMilliseconds) return
        attempt { if (toolbox.ownsYtDlp()) runUpdate() else UpdateResult.SystemManaged }
            .onSuccess { result ->
                settings.update { it.copy(lastUpdateCheck = now()) }
                if (result is UpdateResult.Updated) notifications.show(updatedMessage(result))
            }
            // Offline or rate limited: the current version still works, try next time.
            .onFailure { log.info("Automatic yt-dlp update skipped", it) }
    }

    /** Reselects the JavaScript runtime whenever its setting changes, until cancelled. */
    suspend fun followJsRuntimeSetting() = settings.settings
        .map { it.installJsRuntime }
        .distinctUntilChanged()
        .collectLatest { if (it != runtimeChosenFor) selectJsRuntime(it) }

    private suspend fun selectJsRuntime(install: Boolean) {
        val name = attempt { toolbox.selectJsRuntime(install) }.getOrElse { e ->
            log.warn("Could not install a JavaScript runtime", e)
            notifications.show("Não foi possível obter o deno: ${e.userMessage}")
            attempt { toolbox.selectJsRuntime(install = false) }.getOrNull()
        }
        runtimeChosenFor = install
        _state.update { it.copy(jsRuntime = name) }
    }

    private fun showProgress(progress: ToolProgress) =
        _state.update { it.copy(readiness = Readiness.Preparing(progress)) }

    private suspend fun runUpdate(): UpdateResult {
        _state.update { it.copy(updating = true) }
        try {
            val result = toolbox.updateYtDlp()
            if (result is UpdateResult.Updated) _state.update { it.copy(ytDlpVersion = result.version) }
            return result
        } finally {
            _state.update { it.copy(updating = false) }
        }
    }

    private fun updatedMessage(result: UpdateResult.Updated) = "yt-dlp atualizado para ${result.version}"

    private companion object {
        val UPDATE_INTERVAL = 3.days
    }
}
