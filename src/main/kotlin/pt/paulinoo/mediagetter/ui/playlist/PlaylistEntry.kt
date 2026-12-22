package pt.paulinoo.mediagetter.ui.playlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.model.SearchResult
import pt.paulinoo.mediagetter.ui.components.AppCard
import pt.paulinoo.mediagetter.ui.components.SecondaryText
import pt.paulinoo.mediagetter.ui.components.Thumbnail
import pt.paulinoo.mediagetter.ui.text.formatDuration
import pt.paulinoo.mediagetter.ui.text.joinNotBlank

@Composable
fun PlaylistEntry(
    entry: SearchResult,
    checked: Boolean,
    owned: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onToggle)) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() }, enabled = enabled)
            Thumbnail(entry.thumbnail, corner = 6.dp, modifier = Modifier.size(80.dp, 45.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val details = listOf(
                    if (owned) "Já descarregado" else null,
                    entry.uploader,
                    formatDuration(entry.duration)
                ).joinNotBlank()
                if (details.isNotBlank()) SecondaryText(details, maxLines = 1)
            }
        }
    }
}
