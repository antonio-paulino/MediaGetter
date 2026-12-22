package pt.paulinoo.mediagetter.ui.playlist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.format.PlaylistSelection
import pt.paulinoo.mediagetter.domain.model.AudioOutputFormat
import pt.paulinoo.mediagetter.domain.model.OwnedMedia
import pt.paulinoo.mediagetter.domain.model.PlaylistInfo
import pt.paulinoo.mediagetter.ui.components.DownloadButton
import pt.paulinoo.mediagetter.ui.components.MediaTypeSelector
import pt.paulinoo.mediagetter.ui.components.SecondaryText
import pt.paulinoo.mediagetter.ui.text.label

private val RESOLUTIONS = listOf(null, 1080, 720, 480)

/** Chooses which entries of a playlist to download, and in what quality. */
@Composable
fun PlaylistScreen(playlist: PlaylistInfo, owned: OwnedMedia, onDownload: (PlaylistSelection) -> Unit) {
    var selection by remember(playlist, owned) { mutableStateOf(PlaylistSelection(playlist, owned)) }
    val entries = remember(selection) { selection.entries }

    Column(modifier = Modifier.fillMaxSize()) {
        PlaylistHeader(playlist)
        Spacer(Modifier.height(14.dp))
        MediaTypeSelector(
            audioOnly = !selection.isVideo,
            onChange = { audioOnly -> selection = selection.copy(isVideo = !audioOnly) }
        )
        Spacer(Modifier.height(8.dp))
        QualitySelector(selection, onChange = { selection = it })
        FileOptions(selection, onChange = { selection = it })
        SelectAllRow(
            selected = entries.size,
            allChosen = selection.chosen.size == playlist.entries.size,
            onSelectAll = { all -> selection = selection.selectAll(all) }
        )
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(playlist.entries, key = { it.url }) { entry ->
                val skipped = selection.isSkipped(entry)
                PlaylistEntry(
                    entry = entry,
                    checked = entry.url in selection.chosen && !skipped,
                    owned = selection.isOwned(entry),
                    enabled = !skipped,
                    onToggle = { selection = selection.toggle(entry) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        DownloadButton(
            text = "Adicionar ${entries.size} à fila",
            enabled = entries.isNotEmpty(),
            onClick = { onDownload(selection) }
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun QualitySelector(selection: PlaylistSelection, onChange: (PlaylistSelection) -> Unit) {
    if (selection.isVideo) {
        ChipSelector(
            RESOLUTIONS, selection.maxHeight,
            label = { height -> height?.let { "${it}p" } ?: "Melhor" },
            onSelected = { onChange(selection.copy(maxHeight = it)) }
        )
    } else {
        ChipSelector(
            AudioOutputFormat.entries, selection.audioFormat,
            label = { it.label },
            onSelected = { onChange(selection.copy(audioFormat = it)) }
        )
    }
}

/** How the files are organised, and whether to repeat downloads. */
@Composable
private fun FileOptions(selection: PlaylistSelection, onChange: (PlaylistSelection) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToggleChip("Pasta própria", selection.ownFolder) { onChange(selection.copy(ownFolder = it)) }
        ToggleChip("Numerar", selection.numbered) { onChange(selection.copy(numbered = it)) }
        ToggleChip("Saltar os que já tenho", selection.skipOwned) { onChange(selection.copy(skipOwned = it)) }
    }
}

@Composable
private fun ToggleChip(text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    FilterChip(selected = on, onClick = { onChange(!on) }, label = { Text(text) })
}

@Composable
private fun PlaylistHeader(playlist: PlaylistInfo) {
    Text(
        playlist.title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    SecondaryText("${playlist.entries.size} vídeos", style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun <T> ChipSelector(options: List<T>, selected: T, label: (T) -> String, onSelected: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelected(option) },
                label = { Text(label(option)) }
            )
        }
    }
}

@Composable
private fun SelectAllRow(selected: Int, allChosen: Boolean, onSelectAll: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { onSelectAll(!allChosen) }) {
            Text(if (allChosen) "Desmarcar todos" else "Selecionar todos")
        }
        Spacer(Modifier.weight(1f))
        SecondaryText("$selected selecionados")
    }
}
