package pt.paulinoo.mediagetter.application.download

import kotlinx.coroutines.flow.mapNotNull
import pt.paulinoo.mediagetter.application.port.Desktop

/** Tells a user who is busy elsewhere that the queue has finished. */
class QueueAlerts(private val downloads: DownloadService, private val desktop: Desktop) {

    /** Runs until cancelled. */
    suspend fun watch() = downloads.activity.mapNotNull { it.result }.collect { result ->
        message(result)?.let(desktop::alertIfAway)
    }

    companion object {
        /** Null when everything was cancelled, which the user already knows. */
        fun message(result: QueueActivity.Result): String? = listOfNotNull(
            when (result.completed) {
                0 -> null
                1 -> "1 download concluído"
                else -> "${result.completed} downloads concluídos"
            },
            if (result.failed > 0) "${result.failed} com erro" else null
        ).joinToString(", ").ifEmpty { null }
    }
}
