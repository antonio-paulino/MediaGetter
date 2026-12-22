package pt.paulinoo.mediagetter.ui.browse

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import pt.paulinoo.mediagetter.application.download.DownloadService
import pt.paulinoo.mediagetter.application.download.QuickDownload
import pt.paulinoo.mediagetter.application.port.Desktop
import pt.paulinoo.mediagetter.application.port.MediaSource
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.application.tools.ToolsState
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.domain.attempt
import pt.paulinoo.mediagetter.domain.format.DownloadSelection
import pt.paulinoo.mediagetter.domain.format.PlaylistSelection
import pt.paulinoo.mediagetter.domain.format.Preset
import pt.paulinoo.mediagetter.domain.model.BrowseRequest
import pt.paulinoo.mediagetter.domain.model.DownloadChoice
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.MediaUrl
import pt.paulinoo.mediagetter.domain.userMessage
import java.util.UUID

/** Finding something to download and choosing how. */
class BrowseViewModel(
    private val scope: CoroutineScope,
    private val media: MediaSource,
    private val settings: SettingsRepository,
    private val downloads: DownloadService,
    private val quickDownload: QuickDownload,
    private val desktop: Desktop,
    val tools: StateFlow<ToolsState>,
    val retryTools: () -> Unit,
    private val onEnqueued: () -> Unit
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val _state = MutableStateFlow(BrowseState())
    val state: StateFlow<BrowseState> = _state.asStateFlow()

    /** What a one-click download does at the moment. */
    val quickChoice: Flow<DownloadChoice> = settings.settings.map { it.quickChoice }

    /** The lookup in progress; a new one replaces it. */
    private var lookup: Job? = null

    /** Remembered from one video to the next. */
    private var audioOnly = false

    /** The last copied link offered, so that it isn't offered again. */
    private var lastCopiedLink: String? = null

    fun setQuery(query: String) = _state.update { it.copy(query = query) }

    fun submit() {
        when (val request = BrowseRequest.parse(state.value.query)) {
            null -> Unit
            is BrowseRequest.Search -> search(request.query)
            is BrowseRequest.Video -> openVideo(request.url, keepResults = false)
            is BrowseRequest.Playlist -> openPlaylist(request.url)
        }
    }

    fun openResult(url: String) = openVideo(url, keepResults = true)

    fun openLink(url: String) {
        setQuery(url)
        dismissCopiedLink()
        submit()
    }

    /** Queues a video without opening it, with the choices made for the last one. */
    fun downloadNow(url: String) {
        dismissCopiedLink()
        scope.launch { quickDownload.start(url) }
    }

    /** Offers the link in the clipboard, if it is a new one from a site we know. */
    fun checkClipboard() {
        scope.launch {
            val link = desktop.clipboardText()?.let(MediaUrl::fromText)?.takeIf(MediaUrl::isMediaSite)
            if (link == null || link == lastCopiedLink) return@launch
            lastCopiedLink = link
            if (link != state.value.query.trim()) _state.update { it.copy(copiedLink = link) }
        }
    }

    fun dismissCopiedLink() = _state.update { it.copy(copiedLink = null) }

    fun cancelLookup() {
        lookup?.cancel()
        _state.update { it.copy(content = BrowseContent.Results) }
    }

    fun goBack() = _state.update { it.copy(content = BrowseContent.Results, error = null) }

    fun dismissError() = _state.update { it.copy(error = null) }

    // --- Choosing ---

    fun changeSelection(transform: (DownloadSelection) -> DownloadSelection) = _state.update { state ->
        val content = state.content as? BrowseContent.Video ?: return@update state
        val selection = transform(content.selection)
        audioOnly = selection.audioOnly
        state.copy(content = BrowseContent.Video(selection))
    }

    fun applyPreset(preset: Preset) =
        changeSelection { it.with(preset, settings.current.preferCompatible) }

    fun pickFolder() {
        val selection = (state.value.content as? BrowseContent.Video)?.selection ?: return
        scope.launch {
            desktop.pickFolder(selection.options.outputDir)?.let { folder ->
                changeSelection { it.copy(options = it.options.copy(outputDir = folder)) }
            }
        }
    }

    fun downloadVideo() {
        val selection = (state.value.content as? BrowseContent.Video)?.selection ?: return
        if (!selection.isValid) return
        settings.update { it.copy(lastChoice = selection.choice) }
        enqueue(listOf(selection.toTask(newId())))
    }

    fun downloadPlaylist(selection: PlaylistSelection) {
        if (selection.entries.isEmpty()) return
        enqueue(selection.toTasks(settings.current, ::newId))
        goBack()
    }

    private fun enqueue(tasks: List<DownloadTask>) {
        downloads.enqueue(tasks)
        onEnqueued()
    }

    // --- Looking up ---

    private fun search(query: String) = lookup(keepResults = false) {
        val results = media.search(query)
        _state.update {
            it.copy(
                content = BrowseContent.Results,
                results = results,
                error = if (results.isEmpty()) "Sem resultados para \"$query\"." else null
            )
        }
    }

    private fun openVideo(url: String, keepResults: Boolean) = lookup(keepResults) {
        val info = media.video(url)
        val selection = DownloadSelection.default(url, info, settings.current, audioOnly)
        _state.update { it.copy(content = BrowseContent.Video(selection)) }
    }

    private fun openPlaylist(url: String) = lookup(keepResults = false) {
        val playlist = media.playlist(url)
        val owned = withContext(Dispatchers.IO) { downloads.owned() }
        _state.update { it.copy(content = BrowseContent.Playlist(playlist, owned)) }
    }

    /** Runs [block], which must set the new content, in place of any other lookup. */
    private fun lookup(keepResults: Boolean, block: suspend () -> Unit) {
        lookup?.cancel()
        _state.update {
            it.copy(
                content = BrowseContent.Loading,
                results = if (keepResults) it.results else emptyList(),
                error = null
            )
        }
        lookup = scope.launch {
            attempt { block() }.onFailure { e ->
                // Expected failures were already logged where they were understood.
                if (e !is UserFacingException) log.error("Lookup failed", e)
                _state.update { it.copy(content = BrowseContent.Results, error = e.userMessage) }
            }
        }
    }

    private fun newId() = UUID.randomUUID().toString()
}
