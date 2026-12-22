package pt.paulinoo.mediagetter.ui.video

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.model.ClipRange
import pt.paulinoo.mediagetter.domain.model.DownloadOptions
import pt.paulinoo.mediagetter.ui.components.*
import pt.paulinoo.mediagetter.ui.components.AppIcons

/** The less common download options, folded away until needed. */
@Composable
fun AdvancedOptions(
    options: DownloadOptions,
    audioOnly: Boolean,
    onChange: (DownloadOptions) -> Unit,
    onPickFolder: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    AppCard {
        Header(expanded, onClick = { expanded = !expanded })
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                SwitchRow(
                    title = "Remover patrocínios",
                    subtitle = "SponsorBlock: corta sponsors, intros e outros segmentos",
                    checked = options.sponsorBlock,
                    onCheckedChange = { onChange(options.copy(sponsorBlock = it)) }
                )
                RowDivider()
                if (!audioOnly) {
                    VideoOnlyOptions(options, onChange)
                    RowDivider()
                }
                ClipFields(options.clip, onChange = { onChange(options.copy(clip = it)) })
                RowDivider()
                Text("Pasta de destino", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                FolderRow(options.outputDir, onPickFolder)
            }
        }
    }
}

@Composable
private fun Header(expanded: Boolean, onClick: () -> Unit) {
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(AppIcons.Tune, contentDescription = null)
        Spacer(Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) { SectionLabel("Opções avançadas") }
        Icon(
            AppIcons.ExpandMore,
            contentDescription = if (expanded) "Fechar" else "Abrir",
            modifier = Modifier.rotate(arrow)
        )
    }
}

@Composable
private fun VideoOnlyOptions(options: DownloadOptions, onChange: (DownloadOptions) -> Unit) {
    SwitchRow(
        title = "Embutir capítulos",
        subtitle = "Marca os capítulos do vídeo no ficheiro",
        checked = options.embedChapters,
        onCheckedChange = { onChange(options.copy(embedChapters = it)) }
    )
    RowDivider()
    SwitchRow(
        title = "Embutir legendas",
        subtitle = "Inclui legendas (também auto-geradas)",
        checked = options.embedSubtitles,
        onCheckedChange = { onChange(options.copy(embedSubtitles = it)) }
    )
    AnimatedVisibility(visible = options.embedSubtitles) {
        OutlinedTextField(
            value = options.subtitleLangs,
            onValueChange = { onChange(options.copy(subtitleLangs = it)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            label = { Text("Idiomas (ex.: pt,en)") },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        )
    }
}

@Composable
private fun ClipFields(clip: ClipRange, onChange: (ClipRange) -> Unit) {
    Text("Cortar troço (opcional)", fontWeight = FontWeight.Medium)
    Spacer(Modifier.height(4.dp))
    SecondaryText("Deixa em branco para o vídeo completo. Formato: 0:30 ou 1:05:20")
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TimeField("Início", clip.start, Modifier.weight(1f)) { onChange(clip.copy(start = it)) }
        TimeField("Fim", clip.end, Modifier.weight(1f)) { onChange(clip.copy(end = it)) }
    }
}

@Composable
private fun TimeField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        label = { Text(label) },
        isError = !ClipRange.isValidTime(value),
        modifier = modifier
    )
}
