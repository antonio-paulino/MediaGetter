package pt.paulinoo.mediagetter.application

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.File

/** A short, passing message, optionally offering to open [folder]. */
data class Notification(val text: String, val folder: File? = null)

/** Carries messages from anywhere in the app to whoever shows them. */
class Notifications {
    private val _messages = MutableSharedFlow<Notification>(extraBufferCapacity = 16)
    val messages: SharedFlow<Notification> = _messages.asSharedFlow()

    fun show(text: String, folder: File? = null) {
        _messages.tryEmit(Notification(text, folder))
    }
}
