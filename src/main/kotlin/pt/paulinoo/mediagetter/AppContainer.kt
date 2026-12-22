package pt.paulinoo.mediagetter

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import pt.paulinoo.mediagetter.application.AppSession
import pt.paulinoo.mediagetter.application.Notifications
import pt.paulinoo.mediagetter.application.download.DownloadHistory
import pt.paulinoo.mediagetter.application.download.DownloadService
import pt.paulinoo.mediagetter.application.download.QueueAlerts
import pt.paulinoo.mediagetter.application.download.QuickDownload
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.application.tools.ToolsService
import pt.paulinoo.mediagetter.application.update.AppUpdates
import pt.paulinoo.mediagetter.infrastructure.download.YtDlpDownloadRunner
import pt.paulinoo.mediagetter.infrastructure.platform.AppDirectories
import pt.paulinoo.mediagetter.infrastructure.platform.AppInfo
import pt.paulinoo.mediagetter.infrastructure.platform.AwtDesktop
import pt.paulinoo.mediagetter.infrastructure.platform.Platform
import pt.paulinoo.mediagetter.infrastructure.process.ProcessRunner
import pt.paulinoo.mediagetter.infrastructure.storage.JsonHistoryStorage
import pt.paulinoo.mediagetter.infrastructure.storage.JsonQueueStorage
import pt.paulinoo.mediagetter.infrastructure.storage.JsonSettingsStorage
import pt.paulinoo.mediagetter.infrastructure.tools.JsRuntimes
import pt.paulinoo.mediagetter.infrastructure.tools.ToolCatalog
import pt.paulinoo.mediagetter.infrastructure.tools.ToolFactory
import pt.paulinoo.mediagetter.infrastructure.tools.ToolInstaller
import pt.paulinoo.mediagetter.infrastructure.update.GitHubReleases
import pt.paulinoo.mediagetter.infrastructure.ytdlp.CookieJar
import pt.paulinoo.mediagetter.infrastructure.ytdlp.YtDlpCli
import pt.paulinoo.mediagetter.infrastructure.ytdlp.YtDlpMediaSource
import pt.paulinoo.mediagetter.infrastructure.ytdlp.YtDlpOptions
import pt.paulinoo.mediagetter.infrastructure.ytdlp.YtDlpToolbox
import pt.paulinoo.mediagetter.ui.app.Navigator
import pt.paulinoo.mediagetter.ui.app.Screen
import pt.paulinoo.mediagetter.ui.browse.BrowseViewModel
import pt.paulinoo.mediagetter.ui.queue.QueueViewModel
import pt.paulinoo.mediagetter.ui.settings.SettingsViewModel

/**
 * The composition root: the one place that knows every concrete class and how
 * they fit together. Everything else receives what it needs.
 */
class AppContainer(directories: AppDirectories, platform: Platform = Platform.current) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Infrastructure
    private val processes = ProcessRunner()
    private val desktop = AwtDesktop(directories)
    private val toolFactory = ToolFactory(
        platform, directories, ToolInstaller(directories.home), ToolCatalog(platform)
    )
    private val ytDlp = toolFactory.ytDlp()
    private val ffmpeg = toolFactory.ffmpeg()
    private val toolbox = YtDlpToolbox(
        ytDlp, ffmpeg, JsRuntimes(toolFactory.deno(), toolFactory.node()), processes
    )

    // Application
    val notifications = Notifications()
    private val settings = SettingsRepository(JsonSettingsStorage(directories.home.resolve("settings.json")))
    private val cli = YtDlpCli(ytDlp, processes, CookieJar(directories.home)) {
        val current = settings.current
        YtDlpOptions(toolbox.jsRuntime, current.rateLimit, current.preferCompatible, current.cookies)
    }
    private val media = YtDlpMediaSource(cli)
    private val tools = ToolsService(toolbox, settings, notifications)
    private val downloads = DownloadService(
        scope = scope,
        storage = JsonQueueStorage(directories.home.resolve("queue.json")),
        settings = settings,
        notifications = notifications,
        history = DownloadHistory(JsonHistoryStorage(directories.home.resolve("history.json"))),
        runner = YtDlpDownloadRunner(cli, ffmpeg, directories.downloads)
    )
    val updates = AppUpdates(GitHubReleases(AppInfo.REPOSITORY), settings, desktop, AppInfo.version)

    val session = AppSession(
        scope, settings, tools, downloads,
        alerts = QueueAlerts(downloads, desktop),
        updates = updates,
        stopProcesses = processes::killAll
    )

    // Presentation
    val navigator = Navigator()
    val browseViewModel = BrowseViewModel(
        scope = scope,
        media = media,
        settings = settings,
        downloads = downloads,
        quickDownload = QuickDownload(media, settings, downloads, notifications),
        desktop = desktop,
        tools = tools.state,
        retryTools = session::retryTools,
        onEnqueued = { navigator.open(Screen.QUEUE) }
    )
    val queueViewModel = QueueViewModel(scope, downloads, desktop, notifications)
    val settingsViewModel = SettingsViewModel(scope, settings, tools, desktop, AppInfo.version)

    init {
        // Last line of defence, should the app die without closing: leave nothing running.
        Runtime.getRuntime().addShutdownHook(Thread(processes::killAll))
    }
}
