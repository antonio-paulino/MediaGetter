package pt.paulinoo.mediagetter.ui.video

import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.format.DownloadSelection
import pt.paulinoo.mediagetter.domain.model.AudioOutputFormat
import pt.paulinoo.mediagetter.domain.model.VideoFormat
import pt.paulinoo.mediagetter.ui.components.DropdownSelector
import pt.paulinoo.mediagetter.ui.components.SecondaryText
import pt.paulinoo.mediagetter.ui.components.SectionLabel
import pt.paulinoo.mediagetter.ui.text.formatFileSize
import pt.paulinoo.mediagetter.ui.text.joinNotBlank
import pt.paulinoo.mediagetter.ui.text.label

/** Chooses the tracks to download and, for audio, the format to convert to. */
@Composable
fun FormatPicker(
    selection: DownloadSelection,
    onChange: ((DownloadSelection) -> DownloadSelection) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        when {
            selection.audioOnly -> OutputFormatPicker(
                selected = selection.options.audioFormat,
                onSelected = { format ->
                    onChange { it.copy(options = it.options.copy(audioFormat = format)) }
                }
            )
            selection.info.videoFormats.isEmpty() -> SecondaryText(
                "Este site não indica as qualidades; é usada a melhor disponível.",
                style = MaterialTheme.typography.bodyMedium
            )
            else -> ResolutionPicker(
                formats = selection.info.videoFormats,
                selected = selection.video,
                onSelected = { format -> onChange { it.copy(video = format) } }
            )
        }

        if (selection.hasAudioChoice) {
            LabelledControl(if (selection.audioOnly) "Faixa de áudio (origem)" else "Faixa de áudio") {
                DropdownSelector(
                    options = selection.info.audioFormats,
                    selected = selection.audio,
                    label = { it.label },
                    onSelected = { format -> onChange { it.copy(audio = format) } }
                )
            }
        }
    }
}

@Composable
private fun ResolutionPicker(
    formats: List<VideoFormat>,
    selected: VideoFormat?,
    onSelected: (VideoFormat) -> Unit
) = LabelledControl("Resolução") {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        formats.forEach { format ->
            FilterChip(
                selected = format == selected,
                onClick = { onSelected(format) },
                label = { Text("${format.height}p") }
            )
        }
    }
    if (selected != null) {
        Spacer(Modifier.height(8.dp))
        SecondaryText(
            listOf(
                selected.ext.uppercase(),
                if (selected.fps > 0) "${selected.fps} fps" else null,
                formatFileSize(selected.filesize)
            ).joinNotBlank()
        )
    }
}

@Composable
private fun OutputFormatPicker(selected: AudioOutputFormat, onSelected: (AudioOutputFormat) -> Unit) =
    LabelledControl("Formato de saída") {
        DropdownSelector(AudioOutputFormat.entries, selected, label = { it.label }, onSelected = onSelected)
    }

@Composable
private fun LabelledControl(label: String, content: @Composable () -> Unit) {
    Column {
        SectionLabel(label)
        Spacer(Modifier.height(10.dp))
        content()
    }
}
