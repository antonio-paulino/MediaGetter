package pt.paulinoo.mediagetter.testing

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import pt.paulinoo.mediagetter.application.port.*
import pt.paulinoo.mediagetter.domain.model.*
import java.io.File

/** In-memory stand-ins for the application's ports. */

class FakeMediaSource : MediaSource {
    var results = emptyList<SearchResult>()
    var videos = mapOf<String, VideoInfo>()
    var failure: Exception? = null
    /** While set, lookups wait for it. */
    var gate: CompletableDeferred<Unit>? = null

    private suspend fun <T> answer(value: () -> T): T {
        gate?.await()
        failure?.let { throw it }
        return value()
    }

    override suspend fun search(query: String) = answer { results }
    override suspend fun video(url: String) = answer { videos.getValue(url) }
    override suspend fun playlist(url: String) = answer { PlaylistInfo("Playlist", results) }
}

class FakeSettingsStorage(var saved: Settings = Settings()) : SettingsStorage {
    override fun load() = saved
    override fun save(settings: Settings) { saved = settings }
}

class FakeQueueStorage(var saved: List<DownloadTask> = emptyList()) : QueueStorage {
    override fun load() = saved
    override fun save(tasks: List<DownloadTask>) { saved = tasks }
}

/** Downloads that never end. */
class EndlessRunner : DownloadRunner {
    override suspend fun run(task: DownloadTask, onProgress: (DownloadProgress) -> Unit): File =
        awaitCancellation()
    override fun discard(task: DownloadTask) = Unit
}

class FakeToolbox : Toolbox {
    var failure: Exception? = null
    var installFailure: Exception? = null
    var update: UpdateResult = UpdateResult.UpToDate
    var owned = true
    var updates = 0

    override suspend fun prepare(onProgress: (ToolProgress) -> Unit) { failure?.let { throw it } }
    override suspend fun ytDlpVersion() = "1.0"
    override suspend fun ownsYtDlp() = owned
    override suspend fun updateYtDlp(): UpdateResult { updates++; return update }
    override suspend fun selectJsRuntime(install: Boolean): String {
        if (install) installFailure?.let { throw it }
        return if (install) "deno" else "node"
    }
}

class FakeDesktop(var folder: String? = null) : Desktop {
    var clipboard: String? = null
    val alerts = mutableListOf<String>()

    override suspend fun open(file: File) = Unit
    override suspend fun browse(url: String) = Unit
    override suspend fun pickFolder(initial: String?) = folder
    override suspend fun pickFile(title: String, extension: String): String? = null
    override suspend fun clipboardText() = clipboard
    override fun alertIfAway(text: String) { alerts += text }
}

class FakeHistoryStorage(var saved: Map<String, String> = emptyMap()) : HistoryStorage {
    override fun load() = saved
    override fun save(files: Map<String, String>) { saved = files.toMap() }
}

class FakeReleases(var version: AppVersion?) : ReleaseSource {
    override val page = "https://example.com"
    override suspend fun latest() = version
}

fun video(id: String, height: Int, codec: String = "avc1", size: Long = 0, hasAudio: Boolean = false) =
    VideoFormat(id, height, "mp4", 30, codec, 1000.0, size, hasAudio)

fun audio(id: String, bitrate: Int, codec: String = "mp4a.40.2", size: Long = 0) =
    AudioFormat(id, "m4a", bitrate, codec, size)

fun videoInfo(videos: List<VideoFormat> = emptyList(), audios: List<AudioFormat> = emptyList()) =
    VideoInfo("Title", "", "", 0, videos, audios)
