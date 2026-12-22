package pt.paulinoo.mediagetter.application.port

import java.io.File

/** Interaction with the user's desktop environment. */
interface Desktop {
    /** Opens a file or folder in its default application. */
    suspend fun open(file: File)

    /** Opens a web page in the user's browser. */
    suspend fun browse(url: String)

    /** Asks for a folder, starting at [initial]; null when the user gives up. */
    suspend fun pickFolder(initial: String?): String?

    /** Asks for a file ending in [extension]; null when the user gives up. */
    suspend fun pickFile(title: String, extension: String): String?

    /** The text last copied by the user, if any. */
    suspend fun clipboardText(): String?

    /** Shows a system notification, unless the user is already looking at the app. */
    fun alertIfAway(text: String)
}
