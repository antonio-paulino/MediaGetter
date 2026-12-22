package pt.paulinoo.mediagetter.application.download

import org.slf4j.LoggerFactory
import pt.paulinoo.mediagetter.application.Notifications
import pt.paulinoo.mediagetter.application.port.MediaSource
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.domain.attempt
import pt.paulinoo.mediagetter.domain.format.DownloadSelection
import pt.paulinoo.mediagetter.domain.userMessage
import java.util.UUID

/** Downloads a video in one step, the way the last one was. */
class QuickDownload(
    private val media: MediaSource,
    private val settings: SettingsRepository,
    private val downloads: DownloadService,
    private val notifications: Notifications
) {
    private val log = LoggerFactory.getLogger(javaClass)

    suspend fun start(url: String) {
        notifications.show("A preparar o download...")
        attempt {
            val info = media.video(url)
            val current = settings.current
            val selection = DownloadSelection.default(url, info, current)
                .with(current.quickChoice, current.preferCompatible)
            downloads.enqueue(listOf(selection.toTask(UUID.randomUUID().toString())))
            notifications.show("Adicionado à fila: ${info.title}")
        }.onFailure { e ->
            if (e !is UserFacingException) log.error("Quick download failed", e)
            notifications.show(e.userMessage)
        }
    }
}
