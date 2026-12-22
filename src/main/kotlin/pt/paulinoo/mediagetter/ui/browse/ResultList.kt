package pt.paulinoo.mediagetter.ui.browse

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.model.SearchResult
import pt.paulinoo.mediagetter.ui.components.AppCard
import pt.paulinoo.mediagetter.ui.components.AppIcons
import pt.paulinoo.mediagetter.ui.components.HintedIconButton
import pt.paulinoo.mediagetter.ui.components.SecondaryText
import pt.paulinoo.mediagetter.ui.components.Thumbnail
import pt.paulinoo.mediagetter.ui.text.formatDuration

@Composable
fun ResultList(
    results: List<SearchResult>,
    listState: LazyListState,
    quickLabel: String,
    onOpen: (url: String) -> Unit,
    onQuickDownload: (url: String) -> Unit
) {
    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(results, key = { it.url }) { result ->
            ResultCard(
                result, quickLabel,
                onClick = { onOpen(result.url) },
                onQuickDownload = { onQuickDownload(result.url) }
            )
        }
    }
}

@Composable
private fun ResultCard(
    result: SearchResult,
    quickLabel: String,
    onClick: () -> Unit,
    onQuickDownload: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val elevation by animateDpAsState(if (hovered) 8.dp else 1.dp, label = "elevation")

    AppCard(
        elevation = elevation,
        modifier = Modifier.fillMaxWidth().clickable(interaction, LocalIndication.current, onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                Thumbnail(result.thumbnail, corner = 10.dp, modifier = Modifier.size(128.dp, 72.dp))
                DurationBadge(result.duration, modifier = Modifier.align(Alignment.BottomEnd))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    result.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (result.uploader.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    SecondaryText(result.uploader, maxLines = 1)
                }
            }
            HintedIconButton(AppIcons.Download, hint = "Descarregar já • $quickLabel", onQuickDownload)
        }
    }
}

@Composable
private fun DurationBadge(seconds: Long, modifier: Modifier) {
    val duration = formatDuration(seconds)
    if (duration.isBlank()) return
    Text(
        duration,
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    )
}
