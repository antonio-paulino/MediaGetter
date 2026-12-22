package pt.paulinoo.mediagetter.ui.browse

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.model.DownloadChoice
import pt.paulinoo.mediagetter.ui.playlist.PlaylistScreen
import pt.paulinoo.mediagetter.ui.text.label
import pt.paulinoo.mediagetter.ui.video.VideoScreen

/** The main screen: a search box and whatever was found. */
@Composable
fun BrowseScreen(viewModel: BrowseViewModel) {
    val state by viewModel.state.collectAsState()
    val tools by viewModel.tools.collectAsState()
    val quickChoice by viewModel.quickChoice.collectAsState(DownloadChoice())
    // Remembered here so that going back from a video returns to the same spot.
    val resultsScroll = remember(state.results) { LazyListState() }

    Column(
        modifier = Modifier.fillMaxSize().acceptDroppedLinks(viewModel::openLink).padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        SearchBar(state.query, onQueryChange = viewModel::setQuery, onSubmit = viewModel::submit)
        Spacer(Modifier.height(14.dp))

        state.copiedLink?.let { url ->
            CopiedLinkBanner(
                url = url,
                quickLabel = quickChoice.label,
                onOpen = { viewModel.openLink(url) },
                onQuickDownload = { viewModel.downloadNow(url) },
                onDismiss = viewModel::dismissCopiedLink
            )
            Spacer(Modifier.height(12.dp))
        }
        state.error?.let {
            ErrorBanner(it, onDismiss = viewModel::dismissError)
            Spacer(Modifier.height(12.dp))
        }

        AnimatedContent(
            targetState = state.content,
            // Animate between kinds of content, not on every change within one.
            contentKey = { it::class },
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "content"
        ) { content ->
            when (content) {
                BrowseContent.Loading -> LoadingState(onCancel = viewModel::cancelLookup)
                BrowseContent.Results ->
                    if (state.results.isEmpty()) WelcomeState(tools.readiness, viewModel.retryTools)
                    else ResultList(
                        state.results, resultsScroll, quickChoice.label,
                        onOpen = viewModel::openResult,
                        onQuickDownload = viewModel::downloadNow
                    )
                is BrowseContent.Video -> VideoScreen(content.selection, viewModel)
                is BrowseContent.Playlist ->
                    PlaylistScreen(content.playlist, content.owned, onDownload = viewModel::downloadPlaylist)
            }
        }
    }
}
