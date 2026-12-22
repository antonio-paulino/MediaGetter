package pt.paulinoo.mediagetter

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import pt.paulinoo.mediagetter.infrastructure.platform.AppDirectories
import pt.paulinoo.mediagetter.ui.app.App
import pt.paulinoo.mediagetter.ui.app.TaskbarProgress
import java.awt.Dimension
import javax.imageio.ImageIO

fun main() {
    val directories = AppDirectories.forCurrentUser()
    // Must happen before the first logger exists. Each session starts a fresh log.
    System.setProperty("org.slf4j.simpleLogger.logFile", directories.home.resolve("mediagetter.log").path)
    System.setProperty("org.slf4j.simpleLogger.showDateTime", "true")
    System.setProperty("org.slf4j.simpleLogger.dateTimeFormat", "yyyy-MM-dd HH:mm:ss")

    val container = AppContainer(directories)
    container.session.start()

    application {
        val icon = remember { loadIcon() }
        Window(
            onCloseRequest = {
                container.session.close()
                exitApplication()
            },
            state = rememberWindowState(
                size = DpSize(520.dp, 760.dp),
                position = WindowPosition(Alignment.Center)
            ),
            icon = icon,
            title = "MediaGetter"
        ) {
            window.minimumSize = Dimension(420, 600)
            val focused = LocalWindowInfo.current.isWindowFocused
            LaunchedEffect(focused) {
                if (focused) container.browseViewModel.checkClipboard()
            }
            TaskbarProgress(window, container.queueViewModel.activity)
            App(container)
        }
    }
}

private fun loadIcon(): BitmapPainter? =
    AppContainer::class.java.getResourceAsStream("/icon.png")
        ?.use { BitmapPainter(ImageIO.read(it).toComposeImageBitmap()) }
