package pt.paulinoo.mediagetter.infrastructure.storage

import org.json.JSONArray
import org.json.JSONObject
import org.slf4j.LoggerFactory
import pt.paulinoo.mediagetter.application.port.QueueStorage
import pt.paulinoo.mediagetter.domain.model.AudioOutputFormat
import pt.paulinoo.mediagetter.domain.model.ClipRange
import pt.paulinoo.mediagetter.domain.model.DownloadOptions
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.Resolution
import pt.paulinoo.mediagetter.domain.model.TaskStatus
import pt.paulinoo.mediagetter.infrastructure.platform.AtomicFiles
import java.io.File

/** The download queue as a JSON [file]. */
class JsonQueueStorage(private val file: File) : QueueStorage {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun load(): List<DownloadTask> {
        if (!file.exists()) return emptyList()
        return runCatching {
            JSONArray(file.readText()).filterIsInstance<JSONObject>().mapNotNull { item ->
                // Skip an unreadable entry rather than losing the whole queue.
                runCatching { decode(item) }
                    .onFailure { log.warn("Skipping an unreadable queue entry", it) }
                    .getOrNull()
            }
        }.onFailure { log.warn("Unreadable queue, starting empty", it) }.getOrDefault(emptyList())
    }

    override fun save(tasks: List<DownloadTask>) {
        runCatching { AtomicFiles.write(file, JSONArray(tasks.map(::encode)).toString(2)) }
            .onFailure { log.warn("Could not save the queue", it) }
    }

    private fun encode(task: DownloadTask) = JSONObject()
        .put("id", task.id)
        .put("url", task.url)
        .put("title", task.title)
        .put("thumbnail", task.thumbnail)
        .put("format", task.format)
        .put("isVideo", task.isVideo)
        .put("status", task.status.name)
        .put("outputFile", task.outputFile?.path)
        .put("error", task.error)
        .put("fileName", task.fileName)
        .put("height", task.resolution?.height)
        .put("heightIsLimit", task.resolution?.isLimit)
        .put("fileSize", task.fileSize)
        .put("options", encode(task.options))

    private fun encode(options: DownloadOptions) = JSONObject()
        .put("audioFormat", options.audioFormat.name)
        .put("sponsorBlock", options.sponsorBlock)
        .put("embedSubtitles", options.embedSubtitles)
        .put("subtitleLangs", options.subtitleLangs)
        .put("embedChapters", options.embedChapters)
        .put("clipStart", options.clip.start)
        .put("clipEnd", options.clip.end)
        .put("outputDir", options.outputDir)
        .put("subfolder", options.subfolder)

    private fun decode(o: JSONObject): DownloadTask {
        val status = o.getEnum(TaskStatus::class.java, "status")
        return DownloadTask(
            id = o.getString("id"),
            url = o.getString("url"),
            title = o.getString("title"),
            thumbnail = o.optString("thumbnail").ifBlank { null },
            format = o.getString("format"),
            isVideo = o.getBoolean("isVideo"),
            options = decodeOptions(o.getJSONObject("options")),
            // Interrupted by the app closing: pick it up again.
            status = if (status == TaskStatus.DOWNLOADING) TaskStatus.QUEUED else status,
            outputFile = o.optString("outputFile").ifBlank { null }?.let(::File),
            error = o.optString("error").ifBlank { null },
            fileName = o.optString("fileName").ifBlank { o.getString("title") },
            resolution = o.optInt("height").takeIf { it > 0 }
                ?.let { Resolution(it, o.optBoolean("heightIsLimit")) },
            fileSize = o.optLong("fileSize")
        )
    }

    private fun decodeOptions(o: JSONObject) = DownloadOptions(
        audioFormat = o.getEnum(AudioOutputFormat::class.java, "audioFormat"),
        sponsorBlock = o.optBoolean("sponsorBlock"),
        embedSubtitles = o.optBoolean("embedSubtitles"),
        subtitleLangs = o.optString("subtitleLangs"),
        embedChapters = o.optBoolean("embedChapters"),
        clip = ClipRange(o.optString("clipStart"), o.optString("clipEnd")),
        outputDir = o.optString("outputDir").ifBlank { null },
        subfolder = o.optString("subfolder").ifBlank { null }
    )
}
