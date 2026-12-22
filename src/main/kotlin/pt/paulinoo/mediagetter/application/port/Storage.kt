package pt.paulinoo.mediagetter.application.port

import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.OwnedMedia
import pt.paulinoo.mediagetter.domain.model.Settings

/** Keeps the user's settings between sessions. */
interface SettingsStorage {
    /** Returns the saved settings, or the defaults when there are none. */
    fun load(): Settings
    fun save(settings: Settings)
}

/** Keeps the download queue between sessions. */
interface QueueStorage {
    /** Returns the saved queue, with interrupted downloads ready to start again. */
    fun load(): List<DownloadTask>
    fun save(tasks: List<DownloadTask>)
}

/** Remembers where finished downloads were saved, by [OwnedMedia] key. */
interface HistoryStorage {
    fun load(): Map<String, String>
    fun save(files: Map<String, String>)
}
