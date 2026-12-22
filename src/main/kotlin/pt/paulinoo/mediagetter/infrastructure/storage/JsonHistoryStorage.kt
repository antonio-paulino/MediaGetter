package pt.paulinoo.mediagetter.infrastructure.storage

import org.json.JSONObject
import org.slf4j.LoggerFactory
import pt.paulinoo.mediagetter.application.port.HistoryStorage
import pt.paulinoo.mediagetter.infrastructure.platform.AtomicFiles
import java.io.File

/** The download history as a JSON [file]. */
class JsonHistoryStorage(private val file: File) : HistoryStorage {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun load(): Map<String, String> {
        if (!file.exists()) return emptyMap()
        return runCatching { JSONObject(file.readText()).let { o -> o.keySet().associateWith(o::getString) } }
            .onFailure { log.warn("Unreadable history, starting empty", it) }
            .getOrDefault(emptyMap())
    }

    override fun save(files: Map<String, String>) {
        runCatching { AtomicFiles.write(file, JSONObject(files).toString(2)) }
            .onFailure { log.warn("Could not save the history", it) }
    }
}
