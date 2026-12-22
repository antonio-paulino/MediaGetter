package pt.paulinoo.mediagetter.ui.browse

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pt.paulinoo.mediagetter.application.Notifications
import pt.paulinoo.mediagetter.application.download.DownloadHistory
import pt.paulinoo.mediagetter.application.download.DownloadService
import pt.paulinoo.mediagetter.application.download.QuickDownload
import pt.paulinoo.mediagetter.application.settings.SettingsRepository
import pt.paulinoo.mediagetter.application.tools.ToolsState
import pt.paulinoo.mediagetter.domain.UserFacingException
import pt.paulinoo.mediagetter.domain.format.Preset
import pt.paulinoo.mediagetter.domain.model.SearchResult
import pt.paulinoo.mediagetter.testing.*

class BrowseViewModelTest {

    // Unconfined: with fakes that never wait, everything happens before each call returns.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val media = FakeMediaSource()
    private val settings = SettingsRepository(FakeSettingsStorage())
    private val downloads = DownloadService(
        scope, FakeQueueStorage(), settings, Notifications(), DownloadHistory(FakeHistoryStorage()), EndlessRunner()
    )
    private val desktop = FakeDesktop(folder = "D:/x")
    private var openedQueue = false
    private val viewModel = BrowseViewModel(
        scope, media, settings, downloads, QuickDownload(media, settings, downloads, Notifications()), desktop,
        tools = MutableStateFlow(ToolsState()), retryTools = {}, onEnqueued = { openedQueue = true }
    )
    private val state get() = viewModel.state.value

    private val url = "https://youtu.be/a"
    private val result = SearchResult("A", url, null)

    @AfterEach
    fun tearDown() = scope.cancel()

    private fun submit(query: String) {
        viewModel.setQuery(query)
        viewModel.submit()
    }

    @Test
    fun `going back from a result returns to the list`() {
        media.results = listOf(result)
        media.videos = mapOf(url to videoInfo(listOf(video("v", 720))))
        submit("cats")
        viewModel.openResult(url)
        assertTrue(state.content is BrowseContent.Video && state.canGoBack)
        viewModel.goBack()
        assertEquals(BrowseContent.Results, state.content)
        assertEquals(listOf(result), state.results)
    }

    @Test
    fun `failures are explained without technical details`() {
        media.failure = UserFacingException("Este vídeo é privado.")
        submit(url)
        assertEquals("Este vídeo é privado.", state.error)

        media.failure = IllegalStateException("NullPointer at 0x0")
        submit(url)
        assertEquals("Ocorreu um erro inesperado.", state.error)
        assertEquals(BrowseContent.Results, state.content)
    }

    @Test
    fun `a cancelled lookup never shows up later`() {
        val gate = CompletableDeferred<Unit>().also { media.gate = it }
        media.results = listOf(result)
        submit("cats")
        assertEquals(BrowseContent.Loading, state.content)
        viewModel.cancelLookup()
        gate.complete(Unit)
        assertEquals(BrowseContent.Results, state.content)
        assertTrue(state.results.isEmpty())
        assertNull(state.error)
    }

    @Test
    fun `choices end up in the queued download`() {
        media.videos = mapOf(url to videoInfo(listOf(video("v", 720)), listOf(audio("a", 128))))
        submit(url)
        viewModel.applyPreset(Preset.MP3)
        viewModel.pickFolder()
        viewModel.downloadVideo()

        val task = downloads.tasks.value.single()
        assertEquals("a", task.format)
        assertEquals("D:/x", task.options.outputDir)
        assertTrue(openedQueue)
    }

    @Test
    fun `a one-click download repeats the last choice`() {
        val other = "https://youtu.be/b"
        media.videos = listOf(url, other).associateWith {
            videoInfo(listOf(video("hd", 1080), video("sd", 480)), listOf(audio("a", 128)))
        }
        submit(url)
        viewModel.changeSelection { it.copy(video = it.info.videoFormats.last()) }
        viewModel.downloadVideo()
        viewModel.downloadNow(other)
        assertEquals(listOf("sd+a", "sd+a"), downloads.tasks.value.map { it.format })
        assertEquals(other, downloads.tasks.value.last().url)
    }

    @Test
    fun `offers a copied link once, and only from known sites`() {
        desktop.clipboard = "a password"
        viewModel.checkClipboard()
        desktop.clipboard = "https://mybank.example/secret"
        viewModel.checkClipboard()
        assertNull(state.copiedLink)

        desktop.clipboard = " $url\n"
        viewModel.checkClipboard()
        assertEquals(url, state.copiedLink)
        viewModel.dismissCopiedLink()
        viewModel.checkClipboard()
        assertNull(state.copiedLink)
    }
}
