package pt.paulinoo.mediagetter.infrastructure.platform

import org.slf4j.LoggerFactory
import java.awt.AWTException
import java.awt.EventQueue
import java.awt.SystemTray
import java.awt.TrayIcon
import javax.imageio.ImageIO
import javax.swing.Timer
import kotlin.time.Duration.Companion.seconds

/**
 * System notifications. AWT can only send them from an icon in the notification
 * area, so one shows up for as long as the message does.
 */
class TrayAlerts {

    private val log = LoggerFactory.getLogger(javaClass)

    fun show(text: String) = EventQueue.invokeLater {
        if (!SystemTray.isSupported()) return@invokeLater
        val image = ImageIO.read(TrayAlerts::class.java.getResource("/icon.png"))
        val icon = TrayIcon(image, "MediaGetter").apply { isImageAutoSize = true }
        try {
            SystemTray.getSystemTray().add(icon)
            icon.displayMessage("MediaGetter", text, TrayIcon.MessageType.NONE)
        } catch (e: AWTException) {
            log.warn("Could not show a notification", e)
            return@invokeLater
        }
        Timer(VISIBLE_FOR.inWholeMilliseconds.toInt()) { SystemTray.getSystemTray().remove(icon) }
            .apply { isRepeats = false }
            .start()
    }

    private companion object {
        val VISIBLE_FOR = 10.seconds
    }
}
