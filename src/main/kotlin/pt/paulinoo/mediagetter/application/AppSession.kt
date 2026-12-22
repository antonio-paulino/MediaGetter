package pt.paulinoo.mediagetter.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import pt.paulinoo.mediagetter.application.download.DownloadService
import pt.paulinoo.mediagetter.application.download.QueueAlerts
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.application.tools.ToolsService
import pt.paulinoo.mediagetter.application.update.AppUpdates

/** Starts and stops the app's moving parts in the right order. */
class AppSession(
    private val scope: CoroutineScope,
    private val settings: SettingsRepository,
    private val tools: ToolsService,
    private val downloads: DownloadService,
    private val alerts: QueueAlerts,
    private val updates: AppUpdates,
    private val stopProcesses: () -> Unit
) {
    fun start() {
        scope.launch {
            settings.load()
            launch { settings.autosave() }
            launch { alerts.watch() }
            launch { updates.check() }
            tools.prepare()
            launch { tools.followJsRuntimeSetting() }
            // Before resuming downloads, so they benefit from a fresh version.
            tools.autoUpdate()
            downloads.restore()
        }
    }

    fun retryTools() {
        scope.launch { tools.prepare() }
    }

    /** Stops everything and saves; unfinished downloads resume on the next launch. */
    fun close() {
        scope.cancel()
        stopProcesses()
        settings.flush()
        downloads.flush()
    }
}
