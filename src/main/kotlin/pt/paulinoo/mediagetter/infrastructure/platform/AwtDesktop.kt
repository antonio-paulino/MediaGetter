package pt.paulinoo.mediagetter.infrastructure.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.paulinoo.mediagetter.application.port.Desktop
import pt.paulinoo.mediagetter.domain.UserFacingException
import java.awt.EventQueue
import java.awt.KeyboardFocusManager
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.io.File
import java.io.IOException
import java.net.URI
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

class AwtDesktop(private val directories: AppDirectories) : Desktop {

    private val alerts = TrayAlerts()

    override suspend fun open(file: File) {
        if (!file.exists()) throw UserFacingException("${file.name} já não existe; foi movido ou apagado.")
        launching(file.name) { java.awt.Desktop.getDesktop().open(file) }
    }

    override suspend fun browse(url: String) = launching(url) { java.awt.Desktop.getDesktop().browse(URI(url)) }

    override suspend fun pickFolder(initial: String?): String? = pick {
        currentDirectory = initial?.let(::File) ?: directories.downloads
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        dialogTitle = "Escolher pasta de destino"
    }

    override suspend fun pickFile(title: String, extension: String): String? = pick {
        currentDirectory = directories.downloads
        fileFilter = FileNameExtensionFilter("*.$extension", extension)
        dialogTitle = title
    }

    override suspend fun clipboardText(): String? = withContext(Dispatchers.IO) {
        // Fails when it holds something else or another program is using it.
        runCatching { Toolkit.getDefaultToolkit().systemClipboard.getData(DataFlavor.stringFlavor) as? String }
            .getOrNull()
    }

    override fun alertIfAway(text: String) {
        val looking = KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow != null
        if (!looking) alerts.show(text)
    }

    private suspend fun launching(what: String, action: () -> Unit) = withContext(Dispatchers.IO) {
        try {
            action()
        } catch (e: IOException) {
            throw UserFacingException("Não foi possível abrir $what", e)
        } catch (e: UnsupportedOperationException) {
            throw UserFacingException("Não foi possível abrir $what", e)
        }
    }

    private suspend fun pick(configure: JFileChooser.() -> Unit): String? = withContext(Dispatchers.IO) {
        var picked: String? = null
        EventQueue.invokeAndWait {
            val chooser = JFileChooser().apply(configure)
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                picked = chooser.selectedFile.absolutePath
            }
        }
        picked
    }
}
