package pt.paulinoo.mediagetter.ui.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import pt.paulinoo.mediagetter.application.port.Desktop
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.application.tools.ToolsService
import pt.paulinoo.mediagetter.application.tools.ToolsState
import pt.paulinoo.mediagetter.domain.model.AppTheme
import pt.paulinoo.mediagetter.domain.model.AppVersion
import pt.paulinoo.mediagetter.domain.model.CookieSource
import pt.paulinoo.mediagetter.domain.model.Settings

class SettingsViewModel(
    private val scope: CoroutineScope,
    private val repository: SettingsRepository,
    private val toolsService: ToolsService,
    private val desktop: Desktop,
    val appVersion: AppVersion?
) {
    val settings: StateFlow<Settings> = repository.settings
    val tools: StateFlow<ToolsState> = toolsService.state

    fun update(transform: (Settings) -> Settings) = repository.update(transform)

    fun toggleTheme() = update {
        it.copy(theme = if (it.theme == AppTheme.DARK) AppTheme.LIGHT else AppTheme.DARK)
    }

    fun pickDefaultFolder() {
        scope.launch {
            desktop.pickFolder(repository.current.defaultOutputDir)?.let { folder ->
                update { it.copy(defaultOutputDir = folder) }
            }
        }
    }

    fun pickCookiesFile() {
        scope.launch {
            desktop.pickFile("Escolher ficheiro de cookies", extension = "txt")?.let { path ->
                update { it.copy(cookies = CookieSource.TextFile(path)) }
            }
        }
    }

    fun updateYtDlp() {
        scope.launch { toolsService.update() }
    }
}
