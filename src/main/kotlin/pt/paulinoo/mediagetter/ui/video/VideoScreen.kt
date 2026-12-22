package pt.paulinoo.mediagetter.ui.video

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.format.DownloadSelection
import pt.paulinoo.mediagetter.domain.format.Preset
import pt.paulinoo.mediagetter.domain.model.VideoInfo
import pt.paulinoo.mediagetter.ui.browse.BrowseViewModel
import pt.paulinoo.mediagetter.ui.components.*
import pt.paulinoo.mediagetter.ui.text.formatDuration
import pt.paulinoo.mediagetter.ui.text.formatFileSize
import pt.paulinoo.mediagetter.ui.text.joinNotBlank
import pt.paulinoo.mediagetter.ui.text.label

/** One video: what it is and how to download it. */
@Composable
fun VideoScreen(selection: DownloadSelection, viewModel: BrowseViewModel) {
    Column {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            VideoHeader(selection.info)
            PresetPicker(onPick = viewModel::applyPreset)
            MediaTypeSelector(
                audioOnly = selection.audioOnly,
                onChange = { audioOnly -> viewModel.changeSelection { it.copy(audioOnly = audioOnly) } }
            )
            FormatPicker(selection, onChange = viewModel::changeSelection)
            AdvancedOptions(
                options = selection.options,
                audioOnly = selection.audioOnly,
                onChange = { options -> viewModel.changeSelection { it.copy(options = options) } },
                onPickFolder = viewModel::pickFolder
            )
        }

        // Outside the scrolling area, so it is always in reach.
        Spacer(Modifier.height(12.dp))
        DownloadButton(downloadLabel(selection), selection.isValid, onClick = viewModel::downloadVideo)
        Spacer(Modifier.height(16.dp))
    }
}

private fun downloadLabel(selection: DownloadSelection) = listOf(
    if (selection.audioOnly) "Descarregar áudio" else "Descarregar vídeo",
    selection.estimatedSize?.let { "~${formatFileSize(it)}" }
).joinNotBlank()

@Composable
private fun VideoHeader(info: VideoInfo) {
    Column {
        Thumbnail(info.thumbnail, corner = 16.dp, modifier = Modifier.fillMaxWidth().height(210.dp))
        Spacer(Modifier.height(14.dp))
        Text(
            info.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val subtitle = listOf(info.uploader, formatDuration(info.duration)).joinNotBlank()
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            SecondaryText(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PresetPicker(onPick: (Preset) -> Unit) {
    Column {
        SectionLabel("Presets")
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Preset.entries.forEach { preset ->
                AssistChip(onClick = { onPick(preset) }, label = { Text(preset.label) })
            }
        }
    }
}
